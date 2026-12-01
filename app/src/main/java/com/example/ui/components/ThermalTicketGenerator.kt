// Casaceram POS — Elegant Customizable Ticket de Caisse (58mm / 80mm) & Depot Delivery Slip Generator
package com.example.ui.components

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.data.model.Invoice
import com.example.data.model.PosSeeds
import com.example.data.model.StoreInfo
import com.example.data.model.TicketTemplateConfig
import com.example.data.model.formatCartItemDesignation
import com.example.data.model.formatDa
import com.example.data.model.formatM2
import com.example.data.model.isPlinthe8x45
import com.example.data.model.isSoldByBag
import com.example.util.QrCodeGenerator
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Generates boutique-grade customizable thermal receipts ("Ticket de Caisse" 58mm / 80mm)
 * in PDF & crisp PNG formats, plus zero-price "Bon d'Enlèvement Dépôt" loading slips.
 */
object ThermalTicketGenerator {

    private fun resolveTypeface(family: String, bold: Boolean = false, italic: Boolean = false): Typeface {
        val base = when (family) {
            "serif" -> Typeface.SERIF
            "mono" -> Typeface.MONOSPACE
            else -> Typeface.SANS_SERIF
        }
        val style = when {
            bold && italic -> Typeface.BOLD_ITALIC
            bold -> Typeface.BOLD
            italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        return Typeface.create(base, style)
    }

    private fun wrapTextToWidth(text: String, paint: Paint, maxWidth: Float): List<String> {
        val clean = text.trim()
        if (clean.isEmpty()) return emptyList()
        if (paint.measureText(clean) <= maxWidth) return listOf(clean)
        val out = mutableListOf<String>()
        clean.split("\n").forEach { para ->
            val words = para.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            var current = ""
            for (word in words) {
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (paint.measureText(candidate) <= maxWidth) {
                    current = candidate
                } else {
                    if (current.isNotEmpty()) out.add(current)
                    current = word
                }
            }
            if (current.isNotEmpty()) out.add(current)
        }
        return out
    }

    fun buildThermalText(
        invoice: Invoice,
        storeInfo: StoreInfo,
        hidePrices: Boolean = invoice.hidePrices
    ): String = buildString {
        val docTitle = when {
            invoice.isDevis -> "DEVIS / PROFORMA"
            invoice.isAvoir -> "AVOIR / RETOUR"
            else -> "TICKET DE CAISSE"
        }
        appendLine("================================")
        appendLine("      ★ CASACERAM POS ★")
        appendLine("  ${storeInfo.nom.ifBlank { "CASACERAM" }.uppercase()}")
        appendLine("  Tél : ${storeInfo.tel.ifBlank { "0676754124" }} / 0674369056")
        if (storeInfo.adresse.isNotBlank()) appendLine("  ${storeInfo.adresse}")
        appendLine("================================")
        appendLine("$docTitle  #${invoice.reference}")
        appendLine("Date : ${invoice.date.take(10)}  Vendeur : ${invoice.vendeur}")
        appendLine("Client : ${invoice.client.nom}")
        if (invoice.client.tel.isNotBlank()) appendLine("Tél : ${invoice.client.tel}")
        if (invoice.destination.isNotBlank()) appendLine("Destination : ${invoice.destination}")
        appendLine("--------------------------------")
        invoice.articles.forEach { item ->
            val label = formatCartItemDesignation(item)
            appendLine("• $label")
            val isBag = isSoldByBag(item.name)
            val unitShort = if (isBag) "sac" else "pc"
            val isPieceOnly = item.isSoldByPiece && item.cartons == 0
            val qtyDesc = when {
                isPieceOnly -> "${item.pieces} $unitShort(s)"
                item.cartons > 0 && item.pieces > 0 -> "${item.cartons} crt + ${item.pieces} $unitShort (${formatM2(item.m2Total)} m²)"
                item.cartons > 0 -> "${item.cartons} crt (${formatM2(item.m2Total)} m²)"
                item.pieces > 0 -> "${item.pieces} $unitShort(s) (${formatM2(item.m2Total)} m²)"
                else -> "${formatM2(item.m2Total)} m²"
            }
            if (hidePrices) {
                appendLine("   Qté: $qtyDesc")
            } else {
                val unitPriceStr = if (isPieceOnly) "${formatDa(item.prixPiece)}/$unitShort" else "${formatDa(item.prixUnitaire)}/m²"
                appendLine("   $qtyDesc × $unitPriceStr")
                appendLine("   = ${formatDa(item.sousTotal)}")
            }
        }
        invoice.lignesLibres.forEach { fl ->
            appendLine("• ${fl.designation}")
            if (hidePrices) {
                appendLine("   Qté: ${formatM2(fl.quantite)} ${fl.unite}")
            } else {
                appendLine("   ${formatM2(fl.quantite)} ${fl.unite} × ${formatDa(fl.prixUnitaire)}/u = ${formatDa(fl.sousTotal)}")
            }
        }
        appendLine("--------------------------------")
        if (!hidePrices) {
            if (invoice.remise > 0.01 || invoice.deductionRetour > 0.01) {
                appendLine("Brut     : ${formatDa(invoice.totalBrut)}")
            }
            if (invoice.remise > 0.01) {
                appendLine("Remise   : -${formatDa(invoice.remise)}")
            }
            if (invoice.deductionRetour > 0.01) {
                appendLine("Retour   : -${formatDa(invoice.deductionRetour)}")
            }
            appendLine("TOTAL NET: ${formatDa(invoice.totalNet)}")
            if (invoice.isRealSale) {
                appendLine("Mode     : ${invoice.modePaiement}")
                appendLine("Payé     : ${formatDa(invoice.montantPaye)}")
                if (invoice.resteAPayer > 0.01) {
                    appendLine("Reste dû : ${formatDa(invoice.resteAPayer)}")
                }
            }
        }
        if (invoice.notes.isNotBlank()) {
            appendLine("Note: ${invoice.notes}")
        }
        appendLine("================================")
        appendLine("   Merci de votre confiance !")
    }

    /**
     * Measures or draws a boutique-quality customizable Ticket de Caisse on any Android Canvas.
     * Pass `canvas = null` for a fast exact-height measurement pass.
     */
    private fun layoutOrDrawElegantTicket(
        context: Context,
        canvas: Canvas?,
        invoice: Invoice,
        storeInfo: StoreInfo,
        rawConfig: TicketTemplateConfig,
        hidePrices: Boolean,
        prePrintNote: String
    ): Float {
        val cfg = rawConfig.normalized()
        val is58 = cfg.paperWidthMm <= 62
        val pageW = if (is58) 164f else 226f
        val pad = if (is58) 8f else 11f
        val cw = pageW - pad * 2f
        val fs = cfg.fontScale * (if (is58) 0.86f else 1.0f)

        val inkBlack = Color.parseColor("#0F172A")
        val inkDark = Color.parseColor("#1E293B")
        val inkMuted = Color.parseColor("#475569")
        val lightSurface = Color.parseColor("#F8FAFC")
        val isModern = cfg.stylePreset == "modern"
        val isElegance = cfg.stylePreset == "elegance"

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = inkBlack }
        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = inkMuted
            strokeWidth = 0.7f
            pathEffect = DashPathEffect(floatArrayOf(3f, 2.5f), 0f)
        }

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = resolveTypeface(cfg.fontFamily, bold = true)
            textSize = 13.5f * fs
            color = if (isModern) Color.WHITE else inkBlack
            textAlign = Paint.Align.CENTER
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = resolveTypeface(cfg.fontFamily, bold = true)
            textSize = 6.8f * fs
            color = if (isModern) Color.parseColor("#E2E8F0") else inkMuted
            textAlign = Paint.Align.CENTER
        }
        val metaCenterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = resolveTypeface(cfg.fontFamily, bold = false)
            textSize = 7.0f * fs
            color = if (isModern) Color.parseColor("#CBD5E1") else inkDark
            textAlign = Paint.Align.CENTER
        }
        val sectionBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = resolveTypeface(cfg.fontFamily, bold = true)
            textSize = 8.4f * fs
            color = inkBlack
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = resolveTypeface(cfg.fontFamily, bold = false)
            textSize = 7.6f * fs
            color = inkDark
        }
        val bodyBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = resolveTypeface(cfg.fontFamily, bold = true)
            textSize = 7.8f * fs
            color = inkBlack
        }
        val smallMuted = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = resolveTypeface(cfg.fontFamily, bold = false)
            textSize = 6.9f * fs
            color = inkMuted
        }
        val rightBold = Paint(bodyBold).apply { textAlign = Paint.Align.RIGHT }
        val rightRegular = Paint(bodyPaint).apply { textAlign = Paint.Align.RIGHT }

        canvas?.drawColor(Color.WHITE)

        var y = if (isModern) 0f else 10f

        // --- 1. ELEGANT HEADER ---
        val logoBitmap = if (cfg.showLogo) InvoicePdfGenerator.loadEcoInvoiceLogoBitmap(context) else null
        val logoH = if (logoBitmap != null) (cfg.logoSizeDp * (if (is58) 0.56f else 0.72f)).coerceIn(22f, 54f) else 0f
        val mainTel = storeInfo.tel.trim().ifBlank { "0676754124" }
        val secondTel = storeInfo.tel2.trim().takeIf { it.isNotBlank() && it != mainTel } ?: "0674369056".takeIf { it != mainTel }
        val cleanAddress = storeInfo.adresse.replace(Regex("[\u0600-\u06FF]+"), "").replace(Regex("\\s+"), " ").trim()
        val headerTitle = cfg.headerTitle.ifBlank { storeInfo.nom.ifBlank { "CASACERAM" } }.uppercase()
        val headerSub = cfg.headerSubtitle.trim()
        val telText = if (!secondTel.isNullOrBlank()) "Tél : $mainTel / $secondTel" else "Tél : $mainTel"

        // Precompute header height for banner/frame
        var headerInnerH = 8f
        if (logoH > 0f) headerInnerH += logoH + 5f
        headerInnerH += 15f * fs
        if (headerSub.isNotBlank()) headerInnerH += 10f * fs
        if (cfg.showStoreAddress && cleanAddress.isNotBlank()) headerInnerH += 9.5f * fs
        if (cfg.showStorePhones) headerInnerH += 10f * fs
        headerInnerH += 6f

        if (isModern) {
            fillPaint.color = inkBlack
            canvas?.drawRect(0f, 0f, pageW, headerInnerH + 4f, fillPaint)
            y = 8f
        } else if (isElegance) {
            val frameRect = RectF(pad, y, pageW - pad, y + headerInnerH)
            strokePaint.strokeWidth = 1.2f
            canvas?.drawRoundRect(frameRect, 5f, 5f, strokePaint)
            strokePaint.strokeWidth = 0.5f
            canvas?.drawRoundRect(
                RectF(frameRect.left + 2.5f, frameRect.top + 2.5f, frameRect.right - 2.5f, frameRect.bottom - 2.5f),
                3.5f,
                3.5f,
                strokePaint
            )
            y += 7f
        } else {
            y += 2f
        }

        if (logoBitmap != null && logoH > 0f) {
            val ratio = logoH / logoBitmap.height.coerceAtLeast(1)
            val lw = (logoBitmap.width * ratio).coerceAtMost(cw * 0.72f)
            val lh = (lw / logoBitmap.width.coerceAtLeast(1)) * logoBitmap.height
            val cx = pageW / 2f
            val cy = y + lh / 2f
            if (canvas != null) {
                canvas.save()
                if (isModern) {
                    fillPaint.color = Color.WHITE
                    canvas.drawRoundRect(RectF(cx - lw / 2f - 4f, y - 2f, cx + lw / 2f + 4f, y + lh + 2f), 4f, 4f, fillPaint)
                }
                if (cfg.logoRotation != 0) {
                    canvas.rotate(cfg.logoRotation.toFloat(), cx, cy)
                }
                canvas.drawBitmap(logoBitmap, null, RectF(cx - lw / 2f, y, cx + lw / 2f, y + lh), Paint(Paint.FILTER_BITMAP_FLAG))
                canvas.restore()
            }
            y += lh + 5f
        }

        y += 12f * fs
        canvas?.drawText(headerTitle, pageW / 2f, y, titlePaint)
        if (headerSub.isNotBlank()) {
            y += 9.5f * fs
            canvas?.drawText(headerSub.take(36), pageW / 2f, y, subtitlePaint)
        }
        if (cfg.showStoreAddress && cleanAddress.isNotBlank()) {
            y += 9.2f * fs
            canvas?.drawText(cleanAddress.take(36), pageW / 2f, y, metaCenterPaint)
        }
        if (cfg.showStorePhones) {
            y += 9.5f * fs
            canvas?.drawText(telText, pageW / 2f, y, metaCenterPaint)
        }

        y = if (isModern) headerInnerH + 12f else y + (if (isElegance) 14f else 10f)

        // --- 2. DOCUMENT BADGE (TICKET DE CAISSE #REF) ---
        val docLabel = when {
            invoice.isDevis -> "DEVIS / PROFORMA"
            invoice.isAvoir -> "AVOIR / RETOUR"
            hidePrices -> "TICKET DÉPÔT (SANS PRIX)"
            else -> "TICKET DE CAISSE"
        }
        if (isElegance || isModern) {
            val badgeH = 19f * fs
            fillPaint.color = if (isModern) Color.parseColor("#E2E8F0") else lightSurface
            val badgeRect = RectF(pad, y, pageW - pad, y + badgeH)
            canvas?.drawRoundRect(badgeRect, 4f, 4f, fillPaint)
            strokePaint.strokeWidth = 0.85f
            canvas?.drawRoundRect(badgeRect, 4f, 4f, strokePaint)
            val badgePaint = Paint(sectionBold).apply {
                textAlign = Paint.Align.CENTER
                textSize = 8.4f * fs
            }
            canvas?.drawText("$docLabel  #${invoice.reference}", pageW / 2f, y + badgeH * 0.68f, badgePaint)
            y += badgeH + 7f
        } else {
            val badgePaint = Paint(sectionBold).apply { textAlign = Paint.Align.CENTER }
            y += 9f * fs
            canvas?.drawText("$docLabel #${invoice.reference}", pageW / 2f, y, badgePaint)
            y += 6f
        }

        // Meta rows (Date, Site, Vendeur, Client)
        val dateStr = invoice.date.take(16).replace("T", " ")
        canvas?.drawText("Date : $dateStr", pad, y + 8f * fs, smallMuted)
        if (cfg.showSeller) {
            val rightSmall = Paint(smallMuted).apply { textAlign = Paint.Align.RIGHT }
            canvas?.drawText(invoice.vendeur.take(16), pageW - pad, y + 8f * fs, rightSmall)
        }
        y += 11f * fs

        if (cfg.showClientInfo) {
            val clientLine = buildString {
                append("Client : ${invoice.client.nom}")
                if (invoice.client.tel.isNotBlank()) append(" (${invoice.client.tel})")
            }
            wrapTextToWidth(clientLine, bodyBold, cw).forEach { line ->
                canvas?.drawText(line, pad, y + 8f * fs, bodyBold)
                y += 10f * fs
            }
            if (invoice.destination.isNotBlank()) {
                canvas?.drawText("Dest. : ${invoice.destination.take(30)}", pad, y + 7.5f * fs, smallMuted)
                y += 9.5f * fs
            }
        }

        // Ornamental divider
        y += 3f
        if (isElegance) {
            val mid = pageW / 2f
            strokePaint.strokeWidth = 0.7f
            canvas?.drawLine(pad, y, mid - 12f, y, strokePaint)
            canvas?.drawLine(mid + 12f, y, pageW - pad, y, strokePaint)
            val diaPaint = Paint(sectionBold).apply { textAlign = Paint.Align.CENTER; textSize = 7.5f * fs }
            canvas?.drawText("◆", mid, y + 2.5f, diaPaint)
            y += 7f
        } else {
            canvas?.drawLine(pad, y, pageW - pad, y, dashPaint)
            y += 6f
        }

        // --- 3. ITEMS TABLE HEADER ---
        val colHeadPaint = Paint(smallMuted).apply { typeface = resolveTypeface(cfg.fontFamily, bold = true) }
        val colHeadRight = Paint(colHeadPaint).apply { textAlign = Paint.Align.RIGHT }
        canvas?.drawText("ARTICLE / QTÉ", pad, y + 7.5f * fs, colHeadPaint)
        canvas?.drawText(if (hidePrices) "QTÉ" else "MONTANT", pageW - pad, y + 7.5f * fs, colHeadRight)
        y += 10.5f * fs
        strokePaint.strokeWidth = 0.9f
        canvas?.drawLine(pad, y, pageW - pad, y, strokePaint)
        y += 5f

        // --- 4. ITEMS LIST ---
        val priceColW = if (hidePrices) cw * 0.30f else cw * 0.36f
        val nameColW = cw - priceColW - 4f

        invoice.articles.forEachIndexed { idx, item ->
            val label = formatCartItemDesignation(item)
            val isBag = isSoldByBag(item.name)
            val isPlintheCrt = isPlinthe8x45(item.dimension)
            val unitShort = if (isBag) "sac" else "pc"
            val isPieceOnly = item.isSoldByPiece && item.cartons == 0
            val qtyDesc = when {
                isPlintheCrt -> "${item.cartons} crt"
                isPieceOnly -> "${item.pieces} $unitShort"
                item.cartons > 0 && item.pieces > 0 ->
                    if (cfg.showM2Details) "${item.cartons} crt + ${item.pieces} $unitShort (${formatM2(item.m2Total)} m²)"
                    else "${item.cartons} crt + ${item.pieces} $unitShort"
                item.cartons > 0 ->
                    if (cfg.showM2Details) "${item.cartons} crt • ${formatM2(item.m2Total)} m²"
                    else "${item.cartons} crt"
                item.pieces > 0 -> "${item.pieces} $unitShort"
                else -> "${formatM2(item.m2Total)} m²"
            }
            val puDesc = when {
                hidePrices -> ""
                isPlintheCrt -> " × ${formatDa(item.prixUnitaire)}/crt"
                isPieceOnly -> " × ${formatDa(item.prixPiece)}/$unitShort"
                else -> " × ${formatDa(item.prixUnitaire)}/m²"
            }
            val wrappedName = wrapTextToWidth(label, bodyBold, nameColW)
            val rowTop = y
            val rowLinesH = wrappedName.size * (9.5f * fs) + (9.2f * fs) + 4f

            if (isElegance && idx % 2 == 1) {
                fillPaint.color = lightSurface
                canvas?.drawRoundRect(RectF(pad - 2f, rowTop - 1f, pageW - pad + 2f, rowTop + rowLinesH - 1f), 3f, 3f, fillPaint)
            }

            wrappedName.forEachIndexed { lineIdx, txt ->
                canvas?.drawText(txt, pad, y + 8f * fs, bodyBold)
                if (lineIdx == 0) {
                    val rightText = if (hidePrices) qtyDesc else formatDa(item.sousTotal)
                    canvas?.drawText(rightText, pageW - pad, y + 8f * fs, rightBold)
                }
                y += 9.5f * fs
            }
            if (!hidePrices) {
                canvas?.drawText("$qtyDesc$puDesc", pad + 3f, y + 7.2f * fs, smallMuted)
                y += 9.2f * fs
            } else {
                y += 2f
            }
            y += 3f
        }

        invoice.lignesLibres.forEach { fl ->
            val wrapped = wrapTextToWidth(fl.designation, bodyBold, nameColW)
            wrapped.forEachIndexed { lineIdx, txt ->
                canvas?.drawText(txt, pad, y + 8f * fs, bodyBold)
                if (lineIdx == 0) {
                    val rightText = if (hidePrices) "${formatM2(fl.quantite)} ${fl.unite}" else formatDa(fl.sousTotal)
                    canvas?.drawText(rightText, pageW - pad, y + 8f * fs, rightBold)
                }
                y += 9.5f * fs
            }
            if (!hidePrices) {
                canvas?.drawText("${formatM2(fl.quantite)} ${fl.unite} × ${formatDa(fl.prixUnitaire)}", pad + 3f, y + 7.2f * fs, smallMuted)
                y += 9.2f * fs
            }
            y += 3f
        }

        // --- 5. TOTALS CARD ---
        y += 2f
        canvas?.drawLine(pad, y, pageW - pad, y, dashPaint)
        y += 7f

        if (!hidePrices) {
            if (invoice.remise > 0.01 || invoice.deductionRetour > 0.01) {
                canvas?.drawText("Total Brut", pad, y + 8f * fs, bodyPaint)
                canvas?.drawText(formatDa(invoice.totalBrut), pageW - pad, y + 8f * fs, rightRegular)
                y += 10.5f * fs
            }
            if (invoice.remise > 0.01) {
                canvas?.drawText("Remise", pad, y + 8f * fs, bodyPaint)
                canvas?.drawText("−${formatDa(invoice.remise)}", pageW - pad, y + 8f * fs, rightRegular)
                y += 10.5f * fs
            }
            if (invoice.deductionRetour > 0.01) {
                canvas?.drawText("Déduction Retour", pad, y + 8f * fs, bodyPaint)
                canvas?.drawText("−${formatDa(invoice.deductionRetour)}", pageW - pad, y + 8f * fs, rightRegular)
                y += 10.5f * fs
            }

            // Highlighted TOTAL NET box
            val totBoxH = 22f * fs
            val totRect = RectF(pad, y, pageW - pad, y + totBoxH)
            if (isModern) {
                fillPaint.color = inkBlack
                canvas?.drawRoundRect(totRect, 4f, 4f, fillPaint)
            } else {
                fillPaint.color = lightSurface
                canvas?.drawRoundRect(totRect, 4f, 4f, fillPaint)
                strokePaint.strokeWidth = 1.25f
                canvas?.drawRoundRect(totRect, 4f, 4f, strokePaint)
            }
            val totLabelPaint = Paint(sectionBold).apply {
                textSize = 9.5f * fs
                color = if (isModern) Color.WHITE else inkBlack
            }
            val totValPaint = Paint(totLabelPaint).apply {
                textSize = 10.8f * fs
                textAlign = Paint.Align.RIGHT
            }
            canvas?.drawText("TOTAL NET", pad + 6f, y + totBoxH * 0.68f, totLabelPaint)
            canvas?.drawText(formatDa(invoice.totalNet), pageW - pad - 6f, y + totBoxH * 0.68f, totValPaint)
            y += totBoxH + 7f

            if (invoice.isRealSale) {
                canvas?.drawText("Paiement : ${invoice.modePaiement}", pad, y + 8f * fs, bodyPaint)
                canvas?.drawText("Payé : ${formatDa(invoice.montantPaye)}", pageW - pad, y + 8f * fs, rightBold)
                y += 10.5f * fs
                if (invoice.resteAPayer > 0.01) {
                    canvas?.drawText("RESTE À PAYER", pad, y + 8.5f * fs, bodyBold)
                    canvas?.drawText(formatDa(invoice.resteAPayer), pageW - pad, y + 8.5f * fs, rightBold)
                    y += 11.5f * fs
                }
            }
        } else {
            val totalCrt = invoice.articles.sumOf { it.cartons }
            val totalM2 = invoice.articles.sumOf { it.m2Total }
            canvas?.drawText("Total Colis : $totalCrt crt • ${formatM2(totalM2)} m²", pad, y + 8.5f * fs, bodyBold)
            y += 12f * fs
        }

        // --- 6. NOTES (Invoice note + Pre-print note + Saved extra note) ---
        val notes = listOf(
            invoice.notes.trim(),
            prePrintNote.trim(),
            cfg.extraNote.trim()
        ).filter { it.isNotBlank() }

        if (notes.isNotEmpty()) {
            y += 2f
            val noteLines = notes.flatMap { wrapTextToWidth(it, smallMuted, cw - 8f) }
            val noteBoxH = noteLines.size * (8.8f * fs) + 8f
            val noteRect = RectF(pad, y, pageW - pad, y + noteBoxH)
            canvas?.drawRoundRect(noteRect, 3f, 3f, dashPaint)
            var ny = y + 9.5f * fs
            noteLines.forEach { ln ->
                canvas?.drawText(ln, pad + 4f, ny, smallMuted)
                ny += 8.8f * fs
            }
            y += noteBoxH + 7f
        }

        // --- 7. QR CODES (WhatsApp & Dépôt GPS) ---
        if (cfg.showQrCodes) {
            val qrSide = if (is58) 46f else 58f
            val colW = pageW / 2f
            val waLeft = (colW - qrSide) / 2f
            val depotLeft = colW + (colW - qrSide) / 2f
            if (canvas != null) {
                val qrCrisp = Paint().apply { isFilterBitmap = false; isAntiAlias = false }
                val waPayload = QrCodeGenerator.buildWhatsAppQrUrl(storeInfo.whatsappQrPhone.ifBlank { mainTel })
                val depotPayload = QrCodeGenerator.buildDepotLocationQrUrl(storeInfo.depotLocationUrl.ifBlank { PosSeeds.DEFAULT_DEPOT_LOCATION_URL })
                QrCodeGenerator.generateQrBitmap(waPayload, sizePx = 320)?.takeIf { !it.isRecycled }?.let {
                    canvas.drawBitmap(it, null, RectF(waLeft, y, waLeft + qrSide, y + qrSide), qrCrisp)
                }
                QrCodeGenerator.generateQrBitmap(depotPayload, sizePx = 320)?.takeIf { !it.isRecycled }?.let {
                    canvas.drawBitmap(it, null, RectF(depotLeft, y, depotLeft + qrSide, y + qrSide), qrCrisp)
                }
                val qrLbl = Paint(smallMuted).apply {
                    typeface = resolveTypeface(cfg.fontFamily, bold = true)
                    textAlign = Paint.Align.CENTER
                    color = inkBlack
                }
                canvas.drawText("WhatsApp", colW / 2f, y + qrSide + 8.5f, qrLbl)
                canvas.drawText("Dépôt GPS", colW * 1.5f, y + qrSide + 8.5f, qrLbl)
            }
            y += qrSide + 14f
        }

        // --- 8. FOOTER THANK YOU ---
        val footerMsg = cfg.footerMessage.trim().ifBlank { "Merci de votre confiance !" }
        val footerPaint = Paint(bodyBold).apply {
            textAlign = Paint.Align.CENTER
            textSize = 7.4f * fs
            color = inkDark
        }
        canvas?.drawLine(pad, y, pageW - pad, y, dashPaint)
        y += 9f * fs
        wrapTextToWidth(footerMsg, footerPaint, cw).forEach { ln ->
            canvas?.drawText(ln, pageW / 2f, y, footerPaint)
            y += 9.5f * fs
        }
        y += 8f
        return y.coerceAtLeast(220f)
    }

    /**
     * Renders an in-memory Bitmap of the elegant Ticket de Caisse for live Compose preview & Studio.
     */
    fun renderElegantTicketBitmap(
        context: Context,
        invoice: Invoice,
        storeInfo: StoreInfo,
        ticketTemplate: TicketTemplateConfig = TicketTemplateConfig(),
        hidePrices: Boolean = invoice.hidePrices,
        prePrintNote: String = "",
        scale: Float = 2.6f
    ): Bitmap {
        val cfg = ticketTemplate.normalized()
        val pageW = if (cfg.paperWidthMm <= 62) 164f else 226f
        val pageH = layoutOrDrawElegantTicket(context, null, invoice, storeInfo, cfg, hidePrices, prePrintNote)
        val bmpW = (pageW * scale).toInt().coerceIn(200, 1200)
        val bmpH = (pageH * scale).toInt().coerceIn(300, 6000)
        val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(scale, scale)
        layoutOrDrawElegantTicket(context, canvas, invoice, storeInfo, cfg, hidePrices, prePrintNote)
        return bitmap
    }

    fun generateElegantTicketPng(
        context: Context,
        invoice: Invoice,
        storeInfo: StoreInfo,
        ticketTemplate: TicketTemplateConfig = TicketTemplateConfig(),
        hidePrices: Boolean = invoice.hidePrices,
        prePrintNote: String = ""
    ): File {
        val dir = File(context.filesDir, "invoices_photo").apply { mkdirs() }
        val safeRef = invoice.reference.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { invoice.id }
        val outFile = File(dir, "Ticket_$safeRef.png")
        val bmp = renderElegantTicketBitmap(
            context = context,
            invoice = invoice,
            storeInfo = storeInfo,
            ticketTemplate = ticketTemplate,
            hidePrices = hidePrices,
            prePrintNote = prePrintNote,
            scale = 3.0f
        )
        FileOutputStream(outFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
        bmp.recycle()
        return outFile
    }

    fun shareTicketPngToWhatsApp(context: Context, pngFile: File, invoiceRef: String) {
        val canonical = runCatching { pngFile.canonicalFile }.getOrDefault(pngFile)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", canonical)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "Ticket de Caisse #$invoiceRef — CASACERAM")
            clipData = ClipData.newRawUri("Ticket #$invoiceRef", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val pm = context.packageManager
        val waPkg = listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull { pkg ->
            runCatching { pm.getPackageInfo(pkg, 0) }.isSuccess
        }
        if (waPkg != null) {
            runCatching { context.grantUriPermission(waPkg, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            intent.setPackage(waPkg)
            runCatching { context.startActivity(intent) }.onFailure {
                context.startActivity(
                    Intent.createChooser(intent.apply { setPackage(null) }, "Partager Ticket de Caisse")
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                )
            }
        } else {
            context.startActivity(
                Intent.createChooser(intent, "Partager Ticket de Caisse")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            )
        }
    }

    fun generateThermal80mmPdf(
        context: Context,
        invoice: Invoice,
        storeInfo: StoreInfo,
        hidePrices: Boolean = invoice.hidePrices,
        ticketTemplate: TicketTemplateConfig = TicketTemplateConfig(),
        prePrintNote: String = ""
    ): File {
        val cfg = ticketTemplate.normalized()
        val widthPt = if (cfg.paperWidthMm <= 62) 164 else 226
        val pageHeight = runCatching {
            layoutOrDrawElegantTicket(context, null, invoice, storeInfo, cfg, hidePrices, prePrintNote).toInt()
        }.getOrDefault(420).coerceAtLeast(240)

        val outDir = File(context.cacheDir, "thermal_tickets").apply { mkdirs() }
        val safeRef = invoice.reference.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val outFile = File(outDir, "Ticket${cfg.paperWidthMm}mm_$safeRef.pdf")

        val wroteNativePdf = runCatching {
            val document = PdfDocument()
            try {
                val pageInfo = PdfDocument.PageInfo.Builder(widthPt, pageHeight, 1).create()
                val page = document.startPage(pageInfo)
                layoutOrDrawElegantTicket(context, page.canvas, invoice, storeInfo, cfg, hidePrices, prePrintNote)
                document.finishPage(page)
                FileOutputStream(outFile).use { document.writeTo(it) }
            } finally {
                runCatching { document.close() }
            }
            outFile.exists() && outFile.length() > 100L
        }.getOrDefault(false)

        if (!wroteNativePdf) {
            val fallbackBody = buildString {
                appendLine("%PDF-1.4")
                appendLine("1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj")
                appendLine("2 0 obj << /Type /Pages /Kids [3 0 R] /Count 1 >> endobj")
                appendLine("3 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 $widthPt $pageHeight] >> endobj")
                appendLine("% CASACERAM TICKET #${invoice.reference} | Width=${cfg.paperWidthMm}mm | Style=${cfg.stylePreset} | HidePrices=$hidePrices")
                appendLine("%%EOF")
            }
            outFile.writeText(fallbackBody, Charsets.UTF_8)
        }
        return outFile
    }

    fun buildDepotDeliveryWhatsAppText(
        invoice: Invoice,
        storeInfo: StoreInfo,
        deliveredNowMap: Map<String, Int>,
        totalDeliveredMap: Map<String, Int>
    ): String = buildString {
        appendLine("*${storeInfo.nom.ifBlank { "CASACERAM" }} — BON D'ENLÈVEMENT DÉPÔT*")
        appendLine("Réf Facture : ${invoice.reference}")
        appendLine("Date : ${invoice.date.take(10)} • Vendeur : ${invoice.vendeur}")
        appendLine("Client : ${invoice.client.nom}${invoice.client.tel.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""}")
        appendLine("--------------------------------")
        var totalThisTime = 0
        var totalRemaining = 0
        invoice.articles.filter { it.cartons > 0 }.forEach { item ->
            val maxCrt = (item.cartons - item.returnedCartons).coerceAtLeast(0)
            val totalDeliv = (totalDeliveredMap[item.id] ?: item.effectiveDeliveredCartons).coerceIn(0, maxCrt)
            val thisTime = (deliveredNowMap[item.id] ?: 0).coerceAtLeast(0)
            val remaining = (maxCrt - totalDeliv).coerceAtLeast(0)
            totalThisTime += thisTime
            totalRemaining += remaining
            appendLine("• ${formatCartItemDesignation(item)}")
            val nowPart = if (thisTime > 0) "Enlevé ce jour: *$thisTime crt* | " else ""
            appendLine("  ${nowPart}Livré: $totalDeliv/$maxCrt crt | Reste: *$remaining crt*")
        }
        appendLine("--------------------------------")
        if (totalThisTime > 0) appendLine("Total enlevé ce jour : *$totalThisTime crt*")
        appendLine("Reste global à livrer : *$totalRemaining crt*")
        appendLine("Document Dépôt — Sans Prix")
    }

    fun generateDepotDeliverySlipPdf(
        context: Context,
        invoice: Invoice,
        storeInfo: StoreInfo,
        deliveredNowMap: Map<String, Int>,
        totalDeliveredMap: Map<String, Int>
    ): File {
        val pageWidth = 595 // A4 width (eco-ink white)
        val articles = invoice.articles.filter { it.cartons > 0 }
        val pageHeight = (290 + articles.size * 38).coerceAtLeast(420)
        val outDir = File(context.cacheDir, "depot_slips").apply { mkdirs() }
        val safeRef = invoice.reference.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val outFile = File(outDir, "Bon_Enlevement_$safeRef.pdf")

        val wroteNativePdf = runCatching {
            val document = PdfDocument()
            try {
                val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
                val page = document.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.BLACK
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textSize = 16f
                }
                val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.BLACK
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                    textSize = 10.5f
                }
                val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.DKGRAY
                    textSize = 9.5f
                }
                val linePaint = Paint().apply {
                    color = Color.LTGRAY
                    strokeWidth = 1f
                }

                var y = 34f
                canvas.drawText("${storeInfo.nom.ifBlank { "CASACERAM" }} — BON D'ENLÈVEMENT DÉPÔT (SANS PRIX)", 28f, y, titlePaint)
                y += 18f
                canvas.drawText("Réf Facture : ${invoice.reference}   •   Date : ${invoice.date.take(10)}   •   Vendeur : ${invoice.vendeur}", 28f, y, bodyPaint)
                y += 15f
                canvas.drawText("Client : ${invoice.client.nom}${invoice.client.tel.takeIf { it.isNotBlank() }?.let { " • Tél: $it" } ?: ""}", 28f, y, boldPaint)
                y += 12f
                canvas.drawLine(28f, y, pageWidth - 28f, y, linePaint)
                y += 18f

                // Table headers
                canvas.drawText("DÉSIGNATION", 28f, y, boldPaint)
                canvas.drawText("CE JOUR", 355f, y, boldPaint)
                canvas.drawText("LIVRÉ", 430f, y, boldPaint)
                canvas.drawText("RESTE", 505f, y, boldPaint)
                y += 8f
                canvas.drawLine(28f, y, pageWidth - 28f, y, linePaint)
                y += 18f

                var sumNow = 0
                var sumRem = 0
                articles.forEach { item ->
                    val maxCrt = (item.cartons - item.returnedCartons).coerceAtLeast(0)
                    val totalDeliv = (totalDeliveredMap[item.id] ?: item.effectiveDeliveredCartons).coerceIn(0, maxCrt)
                    val thisTime = (deliveredNowMap[item.id] ?: 0).coerceAtLeast(0)
                    val remaining = (maxCrt - totalDeliv).coerceAtLeast(0)
                    sumNow += thisTime
                    sumRem += remaining

                    val title = formatCartItemDesignation(item).take(46)
                    canvas.drawText(title, 28f, y, boldPaint)
                    canvas.drawText(if (thisTime > 0) "+$thisTime crt" else "-", 355f, y, boldPaint)
                    canvas.drawText("$totalDeliv / $maxCrt", 430f, y, bodyPaint)
                    canvas.drawText("$remaining crt", 505f, y, boldPaint)
                    y += 10f
                    canvas.drawLine(28f, y, pageWidth - 28f, y, linePaint)
                    y += 16f
                }

                y += 8f
                canvas.drawText("Total enlevé ce jour : $sumNow crt     |     Reste total à livrer : $sumRem crt", 28f, y, boldPaint)
                y += 38f
                canvas.drawText("Signature Magasinier / Dépôt : _____________________", 28f, y, bodyPaint)
                canvas.drawText("Signature Client / Chauffeur : _____________________", 315f, y, bodyPaint)

                document.finishPage(page)
                FileOutputStream(outFile).use { document.writeTo(it) }
            } finally {
                runCatching { document.close() }
            }
            outFile.exists() && outFile.length() > 100L
        }.getOrDefault(false)

        if (!wroteNativePdf) {
            val fallbackBody = buildString {
                appendLine("%PDF-1.4")
                appendLine("1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj")
                appendLine("2 0 obj << /Type /Pages /Kids [3 0 R] /Count 1 >> endobj")
                appendLine("3 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 $pageWidth $pageHeight] >> endobj")
                appendLine("% CASACERAM BON ENLEVEMENT DEPOT SANS PRIX #${invoice.reference} | Articles=${articles.size}")
                appendLine("%%EOF")
            }
            outFile.writeText(fallbackBody, Charsets.UTF_8)
        }
        return outFile
    }

    fun printPdfFile(context: Context, pdfFile: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback?,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback?.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback?.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback?
            ) {
                if (destination == null) {
                    callback?.onWriteFailed("Destination unavailable")
                    return
                }
                runCatching {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback?.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }.onFailure {
                    callback?.onWriteFailed(it.message)
                }
            }
        }
        printManager.print(jobName, adapter, null)
    }

    fun sharePdfViaIntent(context: Context, pdfFile: File, title: String) {
        val canonical = runCatching { pdfFile.canonicalFile }.getOrDefault(pdfFile)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", canonical)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            clipData = ClipData.newRawUri(title, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

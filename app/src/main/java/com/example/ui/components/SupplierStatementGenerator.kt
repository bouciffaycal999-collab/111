// Casaceram POS — Cumulative Supplier Statement PDF & WhatsApp PNG Receipt Generator
package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.model.PosSeeds
import com.example.data.model.StoreInfo
import com.example.data.model.Supplier
import com.example.data.model.SupplierMovement
import com.example.data.model.SupplierOperationReceipt
import com.example.data.model.formatDa
import com.example.util.DailyClosingReportEngine
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object SupplierStatementGenerator {

    private fun statementsDir(context: Context): File {
        val dir = File(context.filesDir, "supplier_statements")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun formatShortDate(iso: String): String {
        return try {
            val cleaned = iso.take(19).replace("T", " ")
            if (cleaned.length >= 16) {
                val y = cleaned.substring(0, 4)
                val m = cleaned.substring(5, 7)
                val d = cleaned.substring(8, 10)
                val hm = cleaned.substring(11, 16)
                "$d/$m/$y $hm"
            } else {
                iso.take(10)
            }
        } catch (_: Exception) {
            iso.take(16)
        }
    }

    private fun formatBalanceLabel(solde: Double): String = when {
        solde > 0.01 -> "-${formatDa(solde)} (Dû)"
        solde < -0.01 -> "+${formatDa(abs(solde))} (Avance)"
        else -> "0 DA (Soldé)"
    }

    /**
     * Generates a CUMULATIVE multi-page PDF containing:
     *  1. Active balances table for ALL suppliers (Chargements, Versements, Solde Actuel)
     *  2. Complete chronological history of ALL supplier transactions (previous + new)
     *     with Date, Fournisseur, Type (Chargement / Versement), Note/Motif, BL, Montant, and Running Balance.
     * Automatically saves a copy to the public Downloads folder so no record is ever lost.
     */
    fun generateCumulativeSuppliersPdf(
        context: Context,
        storeInfo: StoreInfo,
        suppliers: List<Supplier>,
        movements: List<SupplierMovement>,
        filterSupplierId: String? = null
    ): File? {
        return try {
            val filteredSuppliers = if (filterSupplierId.isNullOrBlank()) {
                suppliers.sortedBy { it.nom.lowercase(Locale.ROOT) }
            } else {
                suppliers.filter { it.id == filterSupplierId }
            }
            val supplierById = suppliers.associateBy { it.id }
            val filteredMoves = (if (filterSupplierId.isNullOrBlank()) {
                movements
            } else {
                movements.filter { it.supplierId == filterSupplierId }
            }).sortedBy { it.date }

            val dateStamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val nowDisplay = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE).format(Date())
            val suffix = if (filterSupplierId.isNullOrBlank()) "Tous" else {
                supplierById[filterSupplierId]?.nom
                    ?.replace(Regex("[^A-Za-z0-9_-]"), "_")
                    ?.take(24)
                    ?.ifBlank { "Fournisseur" } ?: "Fournisseur"
            }
            val file = File(statementsDir(context), "Suivi_Fournisseurs_${suffix}_$dateStamp.pdf")

            val pageW = 595
            val pageH = 842
            val margin = 28f
            val contentW = pageW - margin * 2f

            val doc = PdfDocument()
            var pageNum = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
            var canvas = page.canvas
            var y = margin

            val navyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F172A") }
            val slatePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#475569") }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD5E1")
                style = Paint.Style.STROKE
                strokeWidth = 0.8f
            }
            val zebraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F8FAFC") }
            val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E293B") }
            val redText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#B91C1C")
                typeface = Typeface.DEFAULT_BOLD
                textSize = 9f
            }
            val greenText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#047857")
                typeface = Typeface.DEFAULT_BOLD
                textSize = 9f
            }
            val amberText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#B45309")
                typeface = Typeface.DEFAULT_BOLD
                textSize = 9f
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 8.5f
            }
            val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                typeface = Typeface.DEFAULT_BOLD
                textSize = 9f
            }
            val whiteBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                typeface = Typeface.DEFAULT_BOLD
                textSize = 8.5f
            }

            fun drawPageFooter() {
                val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#64748B")
                    textSize = 7.5f
                }
                canvas.drawLine(margin, pageH - 26f, pageW - margin, pageH - 26f, borderPaint)
                canvas.drawText(
                    "${storeInfo.nom} — Suivi Cumulatif Fournisseurs (Indépendant Caisse)",
                    margin,
                    pageH - 14f,
                    footPaint
                )
                val pText = "Page $pageNum • Généré le $nowDisplay"
                canvas.drawText(pText, pageW - margin - footPaint.measureText(pText), pageH - 14f, footPaint)
            }

            fun startNextPage(sectionBanner: String) {
                drawPageFooter()
                doc.finishPage(page)
                pageNum += 1
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
                canvas = page.canvas
                y = margin
                val sub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#0F172A")
                    typeface = Typeface.DEFAULT_BOLD
                    textSize = 10f
                }
                canvas.drawText("$sectionBanner (suite)", margin, y + 10f, sub)
                y += 18f
            }

            // Title Banner
            val bannerRect = RectF(margin, y, pageW - margin, y + 54f)
            canvas.drawRoundRect(bannerRect, 6f, 6f, navyPaint)
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                typeface = Typeface.DEFAULT_BOLD
                textSize = 14f
            }
            val subWhitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD5E1")
                textSize = 8.5f
            }
            val titleLabel = if (filterSupplierId.isNullOrBlank()) {
                "ÉTAT DES SOLDES & SUIVI FOURNISSEURS"
            } else {
                "RELEVÉ FOURNISSEUR : ${filteredSuppliers.firstOrNull()?.nom?.uppercase(Locale.ROOT) ?: ""}"
            }
            canvas.drawText(titleLabel, margin + 12f, y + 22f, titlePaint)
            canvas.drawText(
                "${storeInfo.nom} • Mise à jour : $nowDisplay • Compte indépendant de la caisse journalière",
                margin + 12f,
                y + 39f,
                subWhitePaint
            )
            y += 64f

            // KPI Summary Boxes
            val totalDettes = filteredSuppliers.filter { it.soldeDette > 0.01 }.sumOf { it.soldeDette }
            val totalAvances = filteredSuppliers.filter { it.soldeDette < -0.01 }.sumOf { abs(it.soldeDette) }
            val totalChargements = filteredMoves.filter { it.type != "versement" }.sumOf { it.montant }
            val totalVersements = filteredMoves.filter { it.type == "versement" }.sumOf { it.montant }

            val boxW = (contentW - 18f) / 4f
            val kpis = listOf(
                Triple("TOTAL DETTES DUES", formatDa(totalDettes), "#FEF2F2" to "#B91C1C"),
                Triple("AVANCES (POUR VOUS)", formatDa(totalAvances), "#ECFDF5" to "#047857"),
                Triple("TOTAL CHARGEMENTS", formatDa(totalChargements), "#FFFBEB" to "#B45309"),
                Triple("TOTAL VERSEMENTS", formatDa(totalVersements), "#EFF6FF" to "#1D4ED8")
            )
            kpis.forEachIndexed { idx, (label, value, colors) ->
                val bx = margin + idx * (boxW + 6f)
                val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(colors.first) }
                val fg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor(colors.second)
                    typeface = Typeface.DEFAULT_BOLD
                    textSize = 10f
                }
                val lblP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#475569")
                    typeface = Typeface.DEFAULT_BOLD
                    textSize = 6.8f
                }
                canvas.drawRoundRect(RectF(bx, y, bx + boxW, y + 38f), 5f, 5f, bg)
                canvas.drawRoundRect(RectF(bx, y, bx + boxW, y + 38f), 5f, 5f, borderPaint)
                canvas.drawText(label, bx + 6f, y + 13f, lblP)
                canvas.drawText(value, bx + 6f, y + 29f, fg)
            }
            y += 48f

            // SECTION 1: Active Balances Table
            val secPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                typeface = Typeface.DEFAULT_BOLD
                textSize = 11f
            }
            canvas.drawText("1. SOLDES ACTIFS DES FOURNISSEURS (${filteredSuppliers.size})", margin, y + 10f, secPaint)
            y += 16f

            fun drawSupplierTableHeader() {
                canvas.drawRect(margin, y, pageW - margin, y + 20f, headerBgPaint)
                canvas.drawText("Fournisseur", margin + 6f, y + 13f, whiteBoldPaint)
                canvas.drawText("Usine / Contact", margin + 150f, y + 13f, whiteBoldPaint)
                canvas.drawText("Chargements", margin + 275f, y + 13f, whiteBoldPaint)
                canvas.drawText("Versements", margin + 365f, y + 13f, whiteBoldPaint)
                canvas.drawText("Solde Actuel", margin + 450f, y + 13f, whiteBoldPaint)
                y += 20f
            }

            drawSupplierTableHeader()
            filteredSuppliers.forEachIndexed { idx, sup ->
                if (y > pageH - 60f) {
                    startNextPage("1. SOLDES ACTIFS DES FOURNISSEURS")
                    drawSupplierTableHeader()
                }
                val supMoves = movements.filter { it.supplierId == sup.id }
                val supCharg = supMoves.filter { it.type != "versement" }.sumOf { it.montant }
                val supVers = supMoves.filter { it.type == "versement" }.sumOf { it.montant }

                if (idx % 2 == 1) {
                    canvas.drawRect(margin, y, pageW - margin, y + 20f, zebraPaint)
                }
                canvas.drawLine(margin, y + 20f, pageW - margin, y + 20f, borderPaint)
                canvas.drawText(sup.nom.take(24), margin + 6f, y + 13f, boldPaint)
                val usineTxt = listOf(sup.usineRepresentee.trim(), sup.tel.trim()).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "-" }
                canvas.drawText(usineTxt.take(22), margin + 150f, y + 13f, bodyPaint)
                canvas.drawText(formatDa(supCharg), margin + 275f, y + 13f, bodyPaint)
                canvas.drawText(formatDa(supVers), margin + 365f, y + 13f, greenText)
                val soldePaint = when {
                    sup.soldeDette > 0.01 -> redText
                    sup.soldeDette < -0.01 -> greenText
                    else -> bodyPaint
                }
                canvas.drawText(formatBalanceLabel(sup.soldeDette).take(22), margin + 450f, y + 13f, soldePaint)
                y += 20f
            }

            y += 16f
            if (y > pageH - 110f) {
                startNextPage("2. JOURNAL CUMULATIF DES TRANSACTIONS")
            } else {
                canvas.drawText(
                    "2. HISTORIQUE COMPLET & CUMULATIF DES TRANSACTIONS (${filteredMoves.size})",
                    margin,
                    y + 10f,
                    secPaint
                )
                y += 16f
            }

            fun drawLedgerHeader() {
                canvas.drawRect(margin, y, pageW - margin, y + 20f, headerBgPaint)
                canvas.drawText("Date", margin + 5f, y + 13f, whiteBoldPaint)
                canvas.drawText("Fournisseur", margin + 84f, y + 13f, whiteBoldPaint)
                canvas.drawText("Opération", margin + 178f, y + 13f, whiteBoldPaint)
                canvas.drawText("Note / BL", margin + 245f, y + 13f, whiteBoldPaint)
                canvas.drawText("Montant", margin + 398f, y + 13f, whiteBoldPaint)
                canvas.drawText("Solde Après", margin + 468f, y + 13f, whiteBoldPaint)
                y += 20f
            }

            drawLedgerHeader()

            // Reconstruct continuous running balance per supplier chronologically (never resets to 0)
            val runningBySup = mutableMapOf<String, Double>()
            filteredSuppliers.forEach { sup ->
                val netMoves = filteredMoves
                    .filter { it.supplierId == sup.id }
                    .sumOf { if (it.type == "versement") -it.montant else it.montant }
                val opening = kotlin.math.round((sup.soldeDette - netMoves) * 100.0) / 100.0
                runningBySup[sup.id] = if (abs(opening) < 0.01) 0.0 else opening
            }
            if (filteredMoves.isEmpty()) {
                canvas.drawText("Aucune transaction enregistrée.", margin + 8f, y + 14f, slatePaint)
                y += 22f
            } else {
                filteredMoves.forEachIndexed { idx, mv ->
                    val isVers = mv.type == "versement"
                    val prev = runningBySup[mv.supplierId] ?: 0.0
                    val next = kotlin.math.round((if (isVers) prev - mv.montant else prev + mv.montant) * 100.0) / 100.0
                    runningBySup[mv.supplierId] = next

                    val noteBase = buildString {
                        if (!mv.pieceJointeRef.isNullOrBlank()) append("BL:${mv.pieceJointeRef} • ")
                        append(mv.motif.ifBlank { if (isVers) "Versement" else "Chargement" })
                    }
                    // Wrap note into max 2 concise lines so nothing clips
                    val maxChars = 32
                    val line1 = noteBase.take(maxChars)
                    val line2 = if (noteBase.length > maxChars) noteBase.drop(maxChars).take(maxChars) else ""
                    val rowH = if (line2.isNotBlank()) 28f else 19f

                    if (y + rowH > pageH - 42f) {
                        startNextPage("2. HISTORIQUE COMPLET DES TRANSACTIONS")
                        drawLedgerHeader()
                    }
                    if (idx % 2 == 1) {
                        canvas.drawRect(margin, y, pageW - margin, y + rowH, zebraPaint)
                    }
                    canvas.drawLine(margin, y + rowH, pageW - margin, y + rowH, borderPaint)

                    val supName = supplierById[mv.supplierId]?.nom ?: "Fournisseur"
                    canvas.drawText(formatShortDate(mv.date).take(16), margin + 4f, y + 12.5f, bodyPaint)
                    canvas.drawText(supName.take(16), margin + 84f, y + 12.5f, boldPaint)
                    canvas.drawText(
                        if (isVers) "VERSEMENT" else "CHARGEMENT",
                        margin + 178f,
                        y + 12.5f,
                        if (isVers) greenText else amberText
                    )
                    canvas.drawText(line1, margin + 245f, y + 12.5f, bodyPaint)
                    if (line2.isNotBlank()) {
                        canvas.drawText(line2, margin + 245f, y + 23f, bodyPaint)
                    }
                    val amtTxt = (if (isVers) "+" else "-") + formatDa(mv.montant)
                    canvas.drawText(amtTxt, margin + 398f, y + 12.5f, if (isVers) greenText else redText)
                    val balPaint = when {
                        next > 0.01 -> redText
                        next < -0.01 -> greenText
                        else -> bodyPaint
                    }
                    val shortBal = when {
                        next > 0.01 -> "-${formatDa(next)}"
                        next < -0.01 -> "+${formatDa(abs(next))}"
                        else -> "0 DA"
                    }
                    canvas.drawText(shortBal, margin + 468f, y + 12.5f, balPaint)
                    y += rowH
                }
            }

            drawPageFooter()
            doc.finishPage(page)
            FileOutputStream(file).use { out -> doc.writeTo(out) }
            doc.close()

            // Save a downloadable copy into public Downloads/Casaceram
            runCatching {
                DailyClosingReportEngine.saveFileToPublicDownloads(context, file, "application/pdf")
            }
            file
        } catch (e: Exception) {
            android.util.Log.e("SupplierStatement", "PDF generation failed", e)
            null
        }
    }

    /**
     * Generates a crisp, high-contrast PNG receipt card for a Supplier Versement or Chargement
     * showing: Fournisseur, Date, Opération, Montant, Note, Ancien Solde, and Nouveau Solde.
     */
    fun generateSupplierMovementReceiptPng(
        context: Context,
        storeInfo: StoreInfo,
        receipt: SupplierOperationReceipt
    ): File? {
        return try {
            val isVersement = receipt.type == "versement"
            val w = 960
            val noteLines = receipt.note.trim()
                .takeIf { it.isNotBlank() }
                ?.chunked(46)
                ?.take(3) ?: emptyList()
            val h = 760 + (noteLines.size * 34)

            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            c.drawColor(Color.parseColor("#F8FAFC"))

            val accentColor = if (isVersement) Color.parseColor("#047857") else Color.parseColor("#B45309")
            val accentSoft = if (isVersement) Color.parseColor("#ECFDF5") else Color.parseColor("#FFFBEB")

            // Top Header
            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F172A") }
            c.drawRect(0f, 0f, w.toFloat(), 170f, headerPaint)

            val storePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                typeface = Typeface.DEFAULT_BOLD
                textSize = 40f
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD5E1")
                textSize = 24f
            }
            val badgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
            val badgeTxt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                typeface = Typeface.DEFAULT_BOLD
                textSize = 24f
            }

            c.drawText(storeInfo.nom.uppercase(Locale.ROOT), 44f, 70f, storePaint)
            c.drawText("SUIVI FOURNISSEUR • ${formatShortDate(receipt.date)}", 44f, 114f, subPaint)

            val opLabel = if (isVersement) "VERSEMENT FOURNISSEUR" else "CHARGEMENT USINE"
            val badgeW = badgeTxt.measureText(opLabel) + 44f
            c.drawRoundRect(RectF(w - badgeW - 44f, 44f, w - 44f, 100f), 14f, 14f, badgeBg)
            c.drawText(opLabel, w - badgeW - 22f, 80f, badgeTxt)

            // Main Card
            val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E2E8F0")
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            }
            var y = 200f
            c.drawRoundRect(RectF(36f, y, w - 36f, h - 74f), 24f, 24f, cardPaint)
            c.drawRoundRect(RectF(36f, y, w - 36f, h - 74f), 24f, 24f, strokePaint)

            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#64748B")
                typeface = Typeface.DEFAULT_BOLD
                textSize = 22f
            }
            val valBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                typeface = Typeface.DEFAULT_BOLD
                textSize = 32f
            }
            val bigAmtPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentColor
                typeface = Typeface.DEFAULT_BOLD
                textSize = 52f
            }

            y += 56f
            c.drawText("FOURNISSEUR", 72f, y, labelPaint)
            y += 42f
            val supTitle = buildString {
                append(receipt.supplierName)
                if (receipt.usine.isNotBlank()) append("  (${receipt.usine})")
            }
            c.drawText(supTitle.take(40), 72f, y, valBoldPaint)

            // Amount Highlight Box
            y += 32f
            val amtBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentSoft }
            c.drawRoundRect(RectF(72f, y, w - 72f, y + 120f), 18f, 18f, amtBoxPaint)
            c.drawText(
                if (isVersement) "MONTANT VERSÉ" else "MONTANT CHARGEMENT",
                100f,
                y + 38f,
                labelPaint
            )
            val sign = if (isVersement) "+ " else "- "
            c.drawText("$sign${formatDa(receipt.montant)}", 100f, y + 98f, bigAmtPaint)
            y += 148f

            if (receipt.paidNow > 0.01 && !isVersement) {
                val paidP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#047857")
                    typeface = Typeface.DEFAULT_BOLD
                    textSize = 25f
                }
                c.drawText("Payé sur place : ${formatDa(receipt.paidNow)}", 72f, y, paidP)
                y += 36f
            }

            // Old vs New Balance Comparison Row
            val halfW = (w - 144f - 24f) / 2f
            val oldRect = RectF(72f, y, 72f + halfW, y + 116f)
            val newRect = RectF(72f + halfW + 24f, y, w - 72f, y + 116f)

            val oldBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F1F5F9") }
            val newBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = when {
                    receipt.nouveauSolde > 0.01 -> Color.parseColor("#FEF2F2")
                    receipt.nouveauSolde < -0.01 -> Color.parseColor("#ECFDF5")
                    else -> Color.parseColor("#F1F5F9")
                }
            }
            c.drawRoundRect(oldRect, 16f, 16f, oldBg)
            c.drawRoundRect(newRect, 16f, 16f, newBg)
            c.drawRoundRect(newRect, 16f, 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (receipt.nouveauSolde > 0.01) Color.parseColor("#DC2626") else Color.parseColor("#059669")
                style = Paint.Style.STROKE
                strokeWidth = 3f
            })

            c.drawText("ANCIEN SOLDE", oldRect.left + 22f, oldRect.top + 38f, labelPaint)
            val oldValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#334155")
                typeface = Typeface.DEFAULT_BOLD
                textSize = 29f
            }
            c.drawText(formatBalanceLabel(receipt.ancienSolde), oldRect.left + 22f, oldRect.top + 86f, oldValPaint)

            c.drawText("NOUVEAU SOLDE", newRect.left + 22f, newRect.top + 38f, labelPaint)
            val newValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = when {
                    receipt.nouveauSolde > 0.01 -> Color.parseColor("#B91C1C")
                    receipt.nouveauSolde < -0.01 -> Color.parseColor("#047857")
                    else -> Color.parseColor("#0F172A")
                }
                typeface = Typeface.DEFAULT_BOLD
                textSize = 30f
            }
            c.drawText(formatBalanceLabel(receipt.nouveauSolde), newRect.left + 22f, newRect.top + 86f, newValPaint)
            y += 146f

            if (!receipt.blRef.isNullOrBlank()) {
                c.drawText("N° BL / Réf : ${receipt.blRef}", 72f, y, valBoldPaint.apply { textSize = 24f })
                y += 34f
            }

            if (noteLines.isNotEmpty()) {
                c.drawText("NOTE / MOTIF", 72f, y, labelPaint)
                y += 32f
                val noteP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#1E293B")
                    textSize = 24f
                }
                noteLines.forEach { ln ->
                    c.drawText(ln, 72f, y, noteP)
                    y += 32f
                }
            }

            val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#64748B")
                textSize = 20f
            }
            c.drawText(
                "Compte Fournisseur indépendant de la caisse • Par ${receipt.auteur}",
                44f,
                h - 28f,
                footPaint
            )

            val file = File(statementsDir(context), "Fournisseur_${receipt.id}.png")
            FileOutputStream(file).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            bmp.recycle()
            file
        } catch (e: Exception) {
            android.util.Log.e("SupplierStatement", "PNG generation failed", e)
            null
        }
    }

    private fun toContentUri(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    fun shareSupplierReceiptPngToWhatsApp(
        context: Context,
        pngFile: File,
        storeInfo: StoreInfo,
        receipt: SupplierOperationReceipt
    ) {
        try {
            val uri = toContentUri(context, pngFile)
            val rawPhone = storeInfo.gerantWaPhone.ifBlank { PosSeeds.WHATSAPP_MANAGEMENT }
            val phone213 = rawPhone.filter { it.isDigit() }.let { digits ->
                when {
                    digits.startsWith("213") -> digits
                    digits.startsWith("0") && digits.length >= 9 -> "213" + digits.drop(1)
                    digits.length == 9 -> "213$digits"
                    else -> digits
                }
            }
            val opWord = if (receipt.type == "versement") "Versement" else "Chargement"
            val caption = buildString {
                append("$opWord Fournisseur : ${receipt.supplierName}\n")
                append("Montant : ${formatDa(receipt.montant)}\n")
                append("Ancien Solde : ${formatBalanceLabel(receipt.ancienSolde)}\n")
                append("Nouveau Solde : ${formatBalanceLabel(receipt.nouveauSolde)}")
                if (receipt.note.isNotBlank()) append("\nNote : ${receipt.note}")
            }
            val waPackages = listOf("com.whatsapp", "com.whatsapp.w4b")
            var launched = false
            for (pkg in waPackages) {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    setPackage(pkg)
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, caption)
                    if (phone213.isNotBlank()) {
                        putExtra("jid", "$phone213@s.whatsapp.net")
                    }
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (intent.resolveActivity(context.packageManager) != null) {
                    context.startActivity(intent)
                    launched = true
                    break
                }
            }
            if (!launched) {
                val fallback = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, caption)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(Intent.createChooser(fallback, "Envoyer Reçu Fournisseur (WhatsApp)"))
            }
        } catch (_: Exception) {
            Toast.makeText(context, "Impossible d'ouvrir WhatsApp pour le reçu photo", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareOrOpenCumulativePdf(context: Context, pdfFile: File) {
        try {
            val uri = toContentUri(context, pdfFile)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Suivi Soldes & Transactions Fournisseurs")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(shareIntent, "PDF Suivi Fournisseurs").apply {
                putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(viewIntent))
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: Exception) {
            Toast.makeText(context, "PDF enregistré dans Téléchargements : ${pdfFile.name}", Toast.LENGTH_LONG).show()
        }
    }
}

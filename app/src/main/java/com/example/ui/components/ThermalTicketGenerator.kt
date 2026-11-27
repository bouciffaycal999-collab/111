// Casaceram POS
package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.graphics.Color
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
import com.example.data.model.StoreInfo
import com.example.data.model.formatCartItemDesignation
import com.example.data.model.formatDa
import com.example.data.model.formatM2
import com.example.data.model.isSoldByBag
import com.example.data.model.PosSeeds
import com.example.util.QrCodeGenerator
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Generates compact 80mm monochrome thermal receipts (ESC/POS-ready PDF/Text)
 * and zero-price "Bon d'Enlèvement Dépôt" loading slips with Bain/Calibre tracking.
 */
object ThermalTicketGenerator {

    private const val THERMAL_WIDTH_PT = 226 // 80mm thermal paper width (72 DPI)
    private const val MARGIN_X = 10f

    fun buildThermalText(
        invoice: Invoice,
        storeInfo: StoreInfo,
        hidePrices: Boolean = invoice.hidePrices
    ): String = buildString {
        val docTitle = when {
            invoice.isDevis -> "DEVIS / PROFORMA"
            invoice.isAvoir -> "AVOIR / RETOUR"
            else -> "TICKET DE VENTE"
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

    fun generateThermal80mmPdf(
        context: Context,
        invoice: Invoice,
        storeInfo: StoreInfo,
        hidePrices: Boolean = invoice.hidePrices
    ): File {
        val rawLines = buildThermalText(invoice, storeInfo, hidePrices).lines()
        val wrappedLines = mutableListOf<String>()
        rawLines.forEach { line ->
            if (line.startsWith("====") || line.startsWith("----")) {
                wrappedLines.add(line.take(32))
            } else if (line.length <= 32) {
                wrappedLines.add(line)
            } else {
                var rem = line.trimEnd()
                val indent = if (line.startsWith("   ")) "   " else ""
                while (rem.length > 32) {
                    val splitIdx = rem.lastIndexOf(' ', 32).takeIf { it > 8 } ?: 32
                    wrappedLines.add(rem.substring(0, splitIdx).trimEnd())
                    rem = indent + rem.substring(splitIdx).trimStart()
                }
                if (rem.isNotBlank()) wrappedLines.add(rem)
            }
        }

        val lineHeight = 11.5f
        val qrSectionHeight = 96f
        val pageHeight = (wrappedLines.size * lineHeight + 38f + qrSectionHeight).toInt().coerceAtLeast(250)

        val outDir = File(context.cacheDir, "thermal_tickets").apply { mkdirs() }
        val safeRef = invoice.reference.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val outFile = File(outDir, "Ticket80mm_$safeRef.pdf")

        val wroteNativePdf = runCatching {
            val document = PdfDocument()
            try {
                val pageInfo = PdfDocument.PageInfo.Builder(THERMAL_WIDTH_PT, pageHeight, 1).create()
                val page = document.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.BLACK
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
                    textSize = 7.4f
                }
                val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.BLACK
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    textSize = 8.2f
                }

                var y = 16f
                wrappedLines.forEachIndexed { index, rawLine ->
                    val trimmed = rawLine.trim()
                    val isHeaderOrTotal = index <= 3 ||
                        trimmed.startsWith("TOTAL NET") ||
                        trimmed.startsWith("DEVIS") ||
                        trimmed.startsWith("AVOIR") ||
                        trimmed.startsWith("TICKET")
                    val paint = if (isHeaderOrTotal) boldPaint else monoPaint
                    canvas.drawText(rawLine, MARGIN_X, y, paint)
                    y += lineHeight
                }

                // Dedicated direct QR codes: WhatsApp & Dépôt GPS (large & pixel-sharp for 80mm thermal printers)
                y += 6f
                val mainTel = storeInfo.tel.trim().ifBlank { "0676754124" }
                val waPayload = QrCodeGenerator.buildWhatsAppQrUrl(storeInfo.whatsappQrPhone.ifBlank { mainTel })
                val depotPayload = QrCodeGenerator.buildDepotLocationQrUrl(storeInfo.depotLocationUrl.ifBlank { PosSeeds.DEFAULT_DEPOT_LOCATION_URL })

                val qrSide = 68f
                val colWidth = THERMAL_WIDTH_PT / 2f
                val waLeft = (colWidth - qrSide) / 2f
                val depotLeft = colWidth + (colWidth - qrSide) / 2f
                val qrCrispPaint = Paint().apply {
                    isFilterBitmap = false
                    isAntiAlias = false
                }

                val waQr = QrCodeGenerator.generateQrBitmap(waPayload, sizePx = 320)
                if (waQr != null && !waQr.isRecycled) {
                    canvas.drawBitmap(waQr, null, RectF(waLeft, y, waLeft + qrSide, y + qrSide), qrCrispPaint)
                }

                val depotQr = QrCodeGenerator.generateQrBitmap(depotPayload, sizePx = 320)
                if (depotQr != null && !depotQr.isRecycled) {
                    canvas.drawBitmap(depotQr, null, RectF(depotLeft, y, depotLeft + qrSide, y + qrSide), qrCrispPaint)
                }

                val qrLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.BLACK
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    textSize = 7.2f
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawText("WhatsApp", colWidth / 2f, y + qrSide + 10f, qrLabelPaint)
                canvas.drawText("Dépôt GPS", colWidth * 1.5f, y + qrSide + 10f, qrLabelPaint)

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
                appendLine("3 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 $THERMAL_WIDTH_PT $pageHeight] >> endobj")
                appendLine("% CASACERAM 80MM TICKET #${invoice.reference} | HidePrices=$hidePrices")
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
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", pdfFile)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

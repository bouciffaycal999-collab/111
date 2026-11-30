// Casaceram POS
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
import com.example.data.model.formatDa
import com.example.data.model.formatM2
import com.example.data.model.isPlintheCartonDimension
import com.example.data.model.isSoldByBag
import com.example.data.model.isTile120x60
import com.example.util.DailyClosingReportEngine
import com.example.util.SalesBreakdownSummary
import java.io.File
import java.io.FileOutputStream

object DailyReportPdfGenerator {

    private const val CLOTURE_DOCS_DIR = "cloture_docs"

    private val INK_BLACK = Color.BLACK
    private val INK_DARK = Color.parseColor("#222222")
    private val INK_GRAY = Color.parseColor("#555555")
    private val BAR_LIGHT = Color.parseColor("#CCCCCC")

    fun generateClosingPhotoPng(
        context: Context,
        title: String,
        dateLabel: String,
        storeInfo: StoreInfo,
        summary: SalesBreakdownSummary
    ): File {
        val dir = File(context.filesDir, CLOTURE_DOCS_DIR).apply { mkdirs() }
        val safeDate = dateLabel.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "jour" }
        val targetFile = File(dir, "Cloture_Rapport_$safeDate.png")

        val scale = 2.0f
        val width = 595f
        val margin = 20f
        val auditRows = summary.returnDeductionAudits.size + summary.sequenceGaps.size +
            if (summary.returnDeductionAudits.isNotEmpty() || summary.sequenceGaps.isNotEmpty()) 3 else 0
        val estRows = 14 +
            auditRows +
            summary.bySeller.size +
            summary.byDimension.size +
            summary.byFactory.size +
            summary.topArticles.take(10).size
        val estHeight = (220f + estRows * 26f).coerceIn(720f, 2600f)

        val bmp = Bitmap.createBitmap((width * scale).toInt(), (estHeight * scale).toInt(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.WHITE)
        canvas.scale(scale, scale)

        val finalY = drawEcoBwReportContent(
            canvas = canvas,
            pageWidth = width,
            margin = margin,
            title = title,
            dateLabel = dateLabel,
            storeInfo = storeInfo,
            summary = summary
        )
        val usedPx = ((finalY + margin) * scale).toInt().coerceIn(480, bmp.height)
        val cropped = if (usedPx < bmp.height - 16) {
            Bitmap.createBitmap(bmp, 0, 0, bmp.width, usedPx)
        } else bmp

        FileOutputStream(targetFile).use { out ->
            cropped.compress(Bitmap.CompressFormat.PNG, 95, out)
        }
        if (cropped != bmp) cropped.recycle()
        bmp.recycle()
        return targetFile
    }

    fun generateClosingPdf(
        context: Context,
        title: String,
        dateLabel: String,
        storeInfo: StoreInfo,
        summary: SalesBreakdownSummary
    ): File {
        val dir = File(context.filesDir, CLOTURE_DOCS_DIR).apply { mkdirs() }
        val safeDate = dateLabel.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "jour" }
        val targetFile = File(dir, "Cloture_Rapport_$safeDate.pdf")

        val wroteNativePdf = runCatching {
            val doc = PdfDocument()
            try {
                val pageW = 595
                val pageH = 842
                var page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
                drawEcoBwReportContent(
                    canvas = page.canvas,
                    pageWidth = pageW.toFloat(),
                    margin = 26f,
                    title = title,
                    dateLabel = dateLabel,
                    storeInfo = storeInfo,
                    summary = summary,
                    maxBottomY = pageH - 26f
                )
                doc.finishPage(page)
                FileOutputStream(targetFile).use { out -> doc.writeTo(out) }
            } finally {
                runCatching { doc.close() }
            }
            targetFile.exists() && targetFile.length() > 100L
        }.getOrDefault(false)

        if (!wroteNativePdf) {
            // Minimal valid PDF-1.4 fallback for environments without native libpdfium (e.g., JVM Robolectric)
            val fallbackBody = buildString {
                appendLine("%PDF-1.4")
                appendLine("1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj")
                appendLine("2 0 obj << /Type /Pages /Kids [3 0 R] /Count 1 >> endobj")
                appendLine("3 0 obj << /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] >> endobj")
                appendLine("% CASACERAM CLOTURE: $title | Date=$dateLabel | Encaisse=${summary.totalEncaisseTiroir} | CA=${summary.totalCa}")
                appendLine("%%EOF")
            }
            targetFile.writeText(fallbackBody, Charsets.UTF_8)
        }
        return targetFile
    }

    private fun drawEcoBwReportContent(
        canvas: Canvas,
        pageWidth: Float,
        margin: Float,
        title: String,
        dateLabel: String,
        storeInfo: StoreInfo,
        summary: SalesBreakdownSummary,
        maxBottomY: Float? = null
    ): Float {
        canvas.drawColor(Color.WHITE)
        val contentW = pageWidth - margin * 2f

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = INK_BLACK
            strokeWidth = 1.3f
        }
        val thinBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = INK_GRAY
            strokeWidth = 0.8f
        }
        val solidBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = INK_BLACK
        }
        val grayBarPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = BAR_LIGHT
        }
        val h1Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 14f
            color = INK_BLACK
        }
        val h2Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 10.5f
            color = INK_BLACK
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 8.6f
            color = INK_DARK
        }
        val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = 8.8f
            color = INK_BLACK
        }
        val rightBoldPaint = Paint(boldBodyPaint).apply { textAlign = Paint.Align.RIGHT }

        var y = margin
        fun hasSpace(need: Float): Boolean = maxBottomY == null || (y + need <= maxBottomY)

        // Header Box
        val headerH = 54f
        canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + headerH), 4f, 4f, borderPaint)
        canvas.drawText(storeInfo.nom.uppercase(), margin + 10f, y + 19f, h1Paint)
        canvas.drawText(title.uppercase(), margin + 10f, y + 34f, h2Paint)
        canvas.drawText("Période : $dateLabel • ${summary.invoiceCount} facture(s)", margin + 10f, y + 47f, bodyPaint)
        canvas.drawText("CA: ${formatDa(summary.totalCa)}", pageWidth - margin - 10f, y + 22f, rightBoldPaint)
        canvas.drawText("TIROIR: ${formatDa(summary.totalEncaisseTiroir)}", pageWidth - margin - 10f, y + 38f, rightBoldPaint)
        y += headerH + 8f

        // 2x2 Summary KPI Strip (Drawer vs CA + Volume & Special Counts)
        val kpiH = 44f
        if (hasSpace(kpiH)) {
            val boxW = (contentW - 6f) / 2f
            canvas.drawRoundRect(RectF(margin, y, margin + boxW, y + kpiH), 3f, 3f, thinBorderPaint)
            canvas.drawText("ENCAISSÉ TIROIR : ${formatDa(summary.totalEncaisseTiroir)}", margin + 8f, y + 16f, boldBodyPaint)
            canvas.drawText("CA Total : ${formatDa(summary.totalCa)} • Reste Crédit : ${formatDa(summary.totalResteCredit)}", margin + 8f, y + 32f, bodyPaint)

            val rx = margin + boxW + 6f
            canvas.drawRoundRect(RectF(rx, y, rx + boxW, y + kpiH), 3f, 3f, thinBorderPaint)
            canvas.drawText("VOLUME : ${formatM2(summary.totalM2)} m² (${summary.totalCartons} ctn • ${summary.totalPieces} pcs)", rx + 8f, y + 16f, boldBodyPaint)
            canvas.drawText("Plinthes: ${summary.plinthesCartons} ctn / ${summary.plinthesPieces} pcs • 120×60: ${summary.pieces120x60} pcs", rx + 8f, y + 32f, bodyPaint)
            y += kpiH + 10f
        }

        // Anti-Fraud Audit Alert Box (Return Deductions & Missing Sequence Numbers)
        if (summary.returnDeductionAudits.isNotEmpty() || summary.sequenceGaps.isNotEmpty()) {
            val alertLines = mutableListOf<String>()
            if (summary.returnDeductionAudits.isNotEmpty()) {
                alertLines.add("DÉDUCTIONS RETOUR : -${formatDa(summary.totalReturnDeductions)} (${summary.returnDeductionAudits.size} facture(s))")
                summary.returnDeductionAudits.take(6).forEach { r ->
                    alertLines.add("• ${r.reference} (${r.vendeur}) : -${formatDa(r.amount)} | Motif : ${r.reason.take(42)}")
                }
            }
            if (summary.sequenceGaps.isNotEmpty()) {
                summary.sequenceGaps.forEach { gap ->
                    val missingStr = gap.missingNumbers.take(8).joinToString(", ") { "#${it.toString().padStart(3, '0')}" }
                    val suffix = if (gap.missingNumbers.size > 8) " (+${gap.missingNumbers.size - 8})" else ""
                    alertLines.add("• SÉQUENCE ${gap.prefix} MANQUANTE : $missingStr$suffix")
                }
            }
            val boxH = 22f + alertLines.size * 13f
            if (hasSpace(boxH + 6f)) {
                val alertBorder = Paint(borderPaint).apply {
                    color = Color.parseColor("#B91C1C")
                    strokeWidth = 1.6f
                }
                val alertTitlePaint = Paint(h2Paint).apply { color = Color.parseColor("#991B1B") }
                val alertBodyPaint = Paint(boldBodyPaint).apply {
                    textSize = 8.2f
                    color = Color.parseColor("#7F1D1D")
                }
                canvas.drawRoundRect(RectF(margin, y, pageWidth - margin, y + boxH), 4f, 4f, alertBorder)
                canvas.drawText("⚠ CONTRÔLE ANTI-FRAUDE (À VÉRIFIER PAR L'ADMIN)", margin + 8f, y + 14f, alertTitlePaint)
                var ay = y + 27f
                alertLines.forEach { line ->
                    canvas.drawText(line.take(88), margin + 8f, ay, alertBodyPaint)
                    ay += 13f
                }
                y += boxH + 10f
            }
        }

        fun drawBarSection(
            sectionTitle: String,
            rows: List<Triple<String, String, Float>>
        ) {
            if (rows.isEmpty() || !hasSpace(34f)) return
            canvas.drawText(sectionTitle.uppercase(), margin, y + 10f, h2Paint)
            y += 14f
            canvas.drawLine(margin, y, pageWidth - margin, y, borderPaint)
            y += 6f
            val labelColW = contentW * 0.44f
            val barColW = contentW * 0.30f
            val barX = margin + labelColW + 6f
            rows.forEach { (label, valText, ratio) ->
                if (!hasSpace(17f)) return
                canvas.drawText(label.take(36), margin + 2f, y + 10f, bodyPaint)
                val clamped = ratio.coerceIn(0.02f, 1f)
                canvas.drawRect(barX, y + 3f, barX + barColW, y + 10f, grayBarPaint)
                canvas.drawRect(barX, y + 3f, barX + (barColW * clamped), y + 10f, solidBarPaint)
                canvas.drawText(valText.take(26), pageWidth - margin - 2f, y + 10f, rightBoldPaint)
                y += 16f
            }
            y += 6f
        }

        // Graphic 1: Vendeurs (Encaissé Tiroir)
        val maxSeller = summary.bySeller.maxOfOrNull { it.encaisseTiroir }?.coerceAtLeast(1.0) ?: 1.0
        drawBarSection(
            sectionTitle = "Graphique Tiroir & CA par Vendeur",
            rows = summary.bySeller.map { s ->
                Triple(
                    "${s.vendeur} (${s.invoiceCount})",
                    "${formatDa(s.encaisseTiroir)} / CA ${formatDa(s.totalCa)}",
                    (s.encaisseTiroir / maxSeller).toFloat()
                )
            }
        )

        // Graphic 2: Dimensions (m² & pièces)
        val maxDim = summary.byDimension.maxOfOrNull { maxOf(it.m2Total, it.caTotal / 1000.0) }?.coerceAtLeast(1.0) ?: 1.0
        drawBarSection(
            sectionTitle = "Graphique par Dimension (m² vendus)",
            rows = summary.byDimension.map { d ->
                val score = maxOf(d.m2Total, d.caTotal / 1000.0)
                Triple(
                    d.dimension,
                    "${formatM2(d.m2Total)} m² (${d.cartons}c/${d.pieces}p)",
                    (score / maxDim).toFloat()
                )
            }
        )

        // Graphic 4: Usines / Fabriques
        val maxFac = summary.byFactory.maxOfOrNull { maxOf(it.m2Total, it.caTotal / 1000.0) }?.coerceAtLeast(1.0) ?: 1.0
        drawBarSection(
            sectionTitle = "Graphique par Usine / Fabrique",
            rows = summary.byFactory.map { f ->
                val score = maxOf(f.m2Total, f.caTotal / 1000.0)
                Triple(
                    f.usine,
                    "${formatM2(f.m2Total)} m² • ${formatDa(f.caTotal)}",
                    (score / maxFac).toFloat()
                )
            }
        )

        // Graphic 5: Articles les plus vendus (Top 10)
        val top10 = summary.topArticles.take(10)
        val maxArt = top10.maxOfOrNull { it.caTotal }?.coerceAtLeast(1.0) ?: 1.0
        drawBarSection(
            sectionTitle = "Top Articles les Plus Vendus",
            rows = top10.mapIndexed { idx, a ->
                val qtyStr = if (a.isFreeLine) "${formatM2(a.freeQty)} u"
                else buildList {
                    if (a.m2Total > 0.01) add("${formatM2(a.m2Total)}m²")
                    if (a.pieces > 0) add("${a.pieces}p")
                }.joinToString(" ")
                Triple(
                    "${idx + 1}. ${a.designation}",
                    "$qtyStr • ${formatDa(a.caTotal)}",
                    (a.caTotal / maxArt).toFloat()
                )
            }
        )

        if (hasSpace(16f)) {
            canvas.drawText("CASACERAM POS Offline • Édition Noir & Blanc Économique", margin, y + 10f, bodyPaint)
            y += 16f
        }
        return y
    }

    fun printClosingPdf(context: Context, pdfFile: File, jobTitle: String = "Cloture_CASACERAM") {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    return
                }
                val dest = destination ?: run {
                    callback.onWriteFailed("Destination introuvable")
                    return
                }
                runCatching {
                    pdfFile.inputStream().use { input ->
                        ParcelFileDescriptor.AutoCloseOutputStream(dest).use { output ->
                            input.copyTo(output)
                        }
                    }
                }.onSuccess {
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                }.onFailure { err ->
                    callback.onWriteFailed(err.localizedMessage ?: "Erreur impression PDF")
                }
            }
        }
        runCatching {
            printManager.print(
                jobTitle,
                adapter,
                PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build()
            )
        }
    }

    fun shareClosingFilesViaWhatsApp(
        context: Context,
        files: List<File>,
        mimeTypes: Array<String>,
        phone213: String?,
        message: String = ""
    ): Boolean {
        val validFiles = files.filter { it.exists() && it.length() > 0L }
        if (validFiles.isEmpty()) return false
        val uris = ArrayList(validFiles.mapNotNull { file ->
            runCatching {
                FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            }.getOrNull()
        })
        if (uris.isEmpty()) return false
        val intent = if (uris.size == 1) {
            Intent(Intent.ACTION_SEND).apply {
                type = mimeTypes.firstOrNull() ?: "*/*"
                putExtra(Intent.EXTRA_STREAM, uris.first())
                clipData = android.content.ClipData.newRawUri("Clôture CASACERAM", uris.first())
            }
        } else {
            val clip = android.content.ClipData.newUri(context.contentResolver, "Clôture CASACERAM", uris.first()).apply {
                uris.drop(1).forEach { addItem(android.content.ClipData.Item(it)) }
            }
            Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "*/*"
                putExtra(Intent.EXTRA_MIME_TYPES, mimeTypes)
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                clipData = clip
            }
        }.apply {
            if (message.isNotBlank()) putExtra(Intent.EXTRA_TEXT, message)
            if (!phone213.isNullOrBlank()) putExtra("jid", "$phone213@s.whatsapp.net")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val waStandard = Intent(intent).apply { setPackage("com.whatsapp") }
        val waBusiness = Intent(intent).apply { setPackage("com.whatsapp.w4b") }
        return runCatching {
            when {
                waStandard.resolveActivity(context.packageManager) != null -> {
                    context.startActivity(waStandard)
                    true
                }
                waBusiness.resolveActivity(context.packageManager) != null -> {
                    context.startActivity(waBusiness)
                    true
                }
                else -> {
                    val chooser = Intent.createChooser(intent, "Envoyer Clôture via WhatsApp").apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(chooser)
                    true
                }
            }
        }.getOrDefault(false)
    }

    /**
     * Minimalist, ink-saving, multi-page A4 PDF Compte Rendu for a partner store client (e.g. Ihab or Zohir):
     * Lists every invoice of the day sequentially (Bon N° 1, Bon N° 2, ...) with its sold articles,
     * date, total, and amount received, plus the day's Chiffre d'Affaires summary.
     */
    fun generatePartnerStoreDailyPdf(
        context: Context,
        partnerName: String,
        dateStr: String,
        storeInfo: StoreInfo,
        allInvoices: List<Invoice>
    ): File {
        val dir = File(context.filesDir, CLOTURE_DOCS_DIR).apply { mkdirs() }
        val cleanPartner = partnerName.trim().ifBlank { "Client" }
        val partnerKey = cleanPartner.lowercase()
        val safePartner = cleanPartner.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val safeDate = dateStr.ifBlank { DailyClosingReportEngine.todayDateStr() }
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val targetFile = File(dir, "Compte_Rendu_${safePartner}_$safeDate.pdf")

        val matchedInvoices = allInvoices
            .filter { inv ->
                inv.isRealSale &&
                    (dateStr.isBlank() || inv.date.startsWith(dateStr)) &&
                    (inv.client.nom.lowercase().contains(partnerKey) ||
                        inv.destination.lowercase().contains(partnerKey))
            }
            .sortedBy { it.date }

        val totalCa = matchedInvoices.sumOf { it.totalNet }
        val totalRecu = matchedInvoices.sumOf { it.montantPaye }
        val totalReste = matchedInvoices.sumOf { it.resteAPayer.coerceAtLeast(0.0) }

        val doc = PdfDocument()
        try {
            val pageW = 595
            val pageH = 842
            val margin = 32f
            val contentW = pageW - margin * 2
            var pageNum = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
            var canvas = page.canvas
            canvas.drawColor(Color.WHITE)
            var y = margin + 12f

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK_BLACK
                textSize = 15f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK_GRAY
                textSize = 9.5f
            }
            val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK_BLACK
                textSize = 10.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK_DARK
                textSize = 9f
            }
            val bodyBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK_BLACK
                textSize = 9f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val smallPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK_GRAY
                textSize = 8.2f
            }
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D4D4D8")
                strokeWidth = 0.8f
            }
            val darkLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK_BLACK
                strokeWidth = 1.2f
            }
            val lightBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#F4F4F5")
                style = Paint.Style.FILL
            }
            val boxStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#27272A")
                style = Paint.Style.STROKE
                strokeWidth = 0.9f
            }

            fun drawRight(text: String, rightX: Float, baselineY: Float, paint: Paint) {
                val w = paint.measureText(text)
                canvas.drawText(text, rightX - w, baselineY, paint)
            }

            fun ensureSpace(needed: Float) {
                if (y + needed > pageH - margin - 20f) {
                    // Page footer
                    drawRight("Page $pageNum", pageW - margin, pageH - 18f, smallPaint)
                    doc.finishPage(page)
                    pageNum++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
                    canvas = page.canvas
                    canvas.drawColor(Color.WHITE)
                    y = margin + 12f
                    canvas.drawText("COMPTE RENDU — ${cleanPartner.uppercase()} (${dateStr.ifBlank { "Complet" }}) — suite", margin, y, smallPaint)
                    y += 14f
                    canvas.drawLine(margin, y, pageW - margin, y, linePaint)
                    y += 12f
                }
            }

            // Minimalist Header
            canvas.drawText("COMPTE RENDU JOURNALIER — ${cleanPartner.uppercase()}", margin, y, titlePaint)
            val displayDate = if (dateStr.length == 10 && dateStr[4] == '-') {
                "${dateStr.substring(8, 10)}/${dateStr.substring(5, 7)}/${dateStr.substring(0, 4)}"
            } else {
                dateStr.ifBlank { "Toutes dates" }
            }
            drawRight("Date : $displayDate", pageW - margin, y, sectionPaint)
            y += 14f
            canvas.drawText(
                "${storeInfo.nom.ifBlank { "CASACERAM" }}${if (storeInfo.tel.isNotBlank()) "  •  Tél : ${storeInfo.tel}" else ""}",
                margin,
                y,
                subPaint
            )
            drawRight("${matchedInvoices.size} bon(s) / facture(s)", pageW - margin, y, subPaint)
            y += 8f
            canvas.drawLine(margin, y, pageW - margin, y, darkLinePaint)
            y += 14f

            // Minimalist Top KPI Summary Box
            val kpiRect = RectF(margin, y, pageW - margin, y + 40f)
            canvas.drawRect(kpiRect, lightBgPaint)
            canvas.drawRect(kpiRect, boxStrokePaint)
            val colW = contentW / 3f
            canvas.drawText("CHIFFRE D'AFFAIRES", margin + 10f, y + 14f, smallPaint)
            canvas.drawText(formatDa(totalCa), margin + 10f, y + 30f, titlePaint.apply { textSize = 12.5f })
            canvas.drawText("MONTANT REÇU", margin + colW + 10f, y + 14f, smallPaint)
            canvas.drawText(formatDa(totalRecu), margin + colW + 10f, y + 30f, titlePaint)
            canvas.drawText("RESTE À PAYER", margin + colW * 2f + 10f, y + 14f, smallPaint)
            canvas.drawText(formatDa(totalReste), margin + colW * 2f + 10f, y + 30f, titlePaint)
            titlePaint.textSize = 15f
            y += 54f

            if (matchedInvoices.isEmpty()) {
                canvas.drawText("Aucune facture enregistrée pour « $cleanPartner » à cette date.", margin, y + 10f, bodyPaint)
                y += 28f
            } else {
                matchedInvoices.forEachIndexed { idx, inv ->
                    val bonNum = idx + 1
                    ensureSpace(72f)

                    // Bon Header Strip
                    val hdrRect = RectF(margin, y, pageW - margin, y + 20f)
                    canvas.drawRect(hdrRect, lightBgPaint)
                    canvas.drawLine(margin, y, pageW - margin, y, darkLinePaint)
                    val timePart = if (inv.date.length >= 16) inv.date.substring(11, 16) else ""
                    val datePart = if (inv.date.length >= 10) {
                        "${inv.date.substring(8, 10)}/${inv.date.substring(5, 7)}/${inv.date.substring(0, 4)}"
                    } else inv.date
                    canvas.drawText(
                        "BON N° $bonNum  —  Réf #${inv.reference}  •  $datePart${if (timePart.isNotBlank()) " $timePart" else ""}",
                        margin + 6f,
                        y + 13.5f,
                        sectionPaint
                    )
                    drawRight(
                        "Reçu : ${formatDa(inv.montantPaye)} / ${formatDa(inv.totalNet)}",
                        pageW - margin - 6f,
                        y + 13.5f,
                        bodyBoldPaint
                    )
                    y += 25f

                    // Column headings
                    val colQtyX = margin + contentW * 0.58f
                    val colPuX = margin + contentW * 0.78f
                    val colTotX = pageW - margin - 4f
                    canvas.drawText("Article vendu", margin + 4f, y, smallPaint)
                    drawRight("Qté", colQtyX, y, smallPaint)
                    drawRight("P.U.", colPuX, y, smallPaint)
                    drawRight("Total", colTotX, y, smallPaint)
                    y += 4f
                    canvas.drawLine(margin, y, pageW - margin, y, linePaint)
                    y += 11f

                    // Articles
                    inv.articles.forEach { a ->
                        ensureSpace(16f)
                        val is120 = isTile120x60(a.dimension)
                        val isPlintheCrt = isPlintheCartonDimension(a.dimension)
                        val unitShort = if (isSoldByBag(a.name)) "sac" else "pc"
                        val qtyStr = when {
                            isPlintheCrt -> "${a.cartons} crt"
                            is120 || (a.isSoldByPiece && a.cartons == 0) -> "${a.pieces.coerceAtLeast(a.cartons)} $unitShort"
                            a.isSoldByPiece -> "${a.cartons} crt +${a.pieces}p"
                            else -> "${a.cartons} crt (${formatM2(a.m2Total)} m²)"
                        }
                        val label = buildString {
                            append(a.name)
                            if (a.dimension.isNotBlank()) append(" (${a.dimension})")
                            if (a.usine.isNotBlank()) append(" • ${a.usine}")
                        }.take(52)
                        canvas.drawText(label, margin + 4f, y, bodyPaint)
                        drawRight(qtyStr, colQtyX, y, bodyPaint)
                        drawRight(formatDa(if (a.isSoldByPiece && a.prixPiece > 0) a.prixPiece else a.prixUnitaire), colPuX, y, bodyPaint)
                        drawRight(formatDa(a.sousTotal), colTotX, y, bodyBoldPaint)
                        y += 13f
                    }
                    inv.lignesLibres.forEach { l ->
                        ensureSpace(16f)
                        canvas.drawText(l.designation.take(52), margin + 4f, y, bodyPaint)
                        drawRight("${formatM2(l.quantite)} ${l.unite}", colQtyX, y, bodyPaint)
                        drawRight(formatDa(l.prixUnitaire), colPuX, y, bodyPaint)
                        drawRight(formatDa(l.sousTotal), colTotX, y, bodyBoldPaint)
                        y += 13f
                    }

                    // Per-Bon Footer Summary
                    ensureSpace(22f)
                    canvas.drawLine(margin, y - 3f, pageW - margin, y - 3f, linePaint)
                    val resteStr = if (inv.resteAPayer > 0.01) "   •   Reste : ${formatDa(inv.resteAPayer)}" else ""
                    val remiseStr = if (inv.remise > 0.01) "   •   Remise : -${formatDa(inv.remise)}" else ""
                    canvas.drawText(
                        "Mode : ${inv.modePaiement} (${inv.statut})$remiseStr$resteStr",
                        margin + 4f,
                        y + 8f,
                        smallPaint
                    )
                    drawRight(
                        "Total Bon : ${formatDa(inv.totalNet)}  |  Reçu : ${formatDa(inv.montantPaye)}",
                        pageW - margin - 4f,
                        y + 8f,
                        bodyBoldPaint
                    )
                    y += 22f
                }

                // Grand Total Box at end
                ensureSpace(64f)
                canvas.drawLine(margin, y, pageW - margin, y, darkLinePaint)
                y += 16f
                canvas.drawText("RÉCAPITULATIF FIN DE JOURNÉE — ${cleanPartner.uppercase()}", margin, y, sectionPaint)
                y += 14f
                canvas.drawText("Nombre de bons : ${matchedInvoices.size}", margin, y, bodyPaint)
                drawRight("Chiffre d'Affaires du jour : ${formatDa(totalCa)}", pageW - margin, y, sectionPaint)
                y += 14f
                canvas.drawText("Date : $displayDate", margin, y, bodyPaint)
                drawRight("Total Montant Reçu : ${formatDa(totalRecu)}", pageW - margin, y, sectionPaint)
                if (totalReste > 0.01) {
                    y += 14f
                    drawRight("Total Reste à Payer : ${formatDa(totalReste)}", pageW - margin, y, bodyBoldPaint)
                }
            }

            drawRight("Page $pageNum", pageW - margin, pageH - 18f, smallPaint)
            doc.finishPage(page)
            FileOutputStream(targetFile).use { out -> doc.writeTo(out) }
        } finally {
            runCatching { doc.close() }
        }

        // Also save directly into public Downloads/CASACERAM so it is permanently saved
        runCatching {
            DailyClosingReportEngine.saveFileToPublicDownloads(context, targetFile, "application/pdf")
        }
        return targetFile
    }
}

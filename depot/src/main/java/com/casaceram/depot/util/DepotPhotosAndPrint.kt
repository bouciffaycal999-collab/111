package com.casaceram.depot.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.media.ExifInterface
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.casaceram.depot.data.AdjustmentCategory
import com.casaceram.depot.data.DateKeyUtils
import com.casaceram.depot.data.DeliveryStatus
import com.casaceram.depot.data.PeriodCaisseReport
import com.casaceram.depot.data.PrintFormat
import com.casaceram.depot.data.StoreInfo
import com.casaceram.depot.data.formatDa
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Private photo storage for Bon d'Achat scans/captures + native Android PrintManager adapter
 * for Day / Week / Month Caisse reports (Page A4 and Thermal Ticket 80mm).
 * No WhatsApp or social sharing code by design.
 */
object DepotPhotosAndPrint {

    private fun photosDir(context: Context): File =
        File(context.filesDir, "bon_achat_photos").apply { mkdirs() }

    fun createTempCameraPhotoUri(context: Context): Pair<Uri, File> {
        val tmpDir = File(context.cacheDir, "camera_tmp").apply { mkdirs() }
        val tmpFile = File(tmpDir, "bon_cam_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tmpFile
        )
        return uri to tmpFile
    }

    fun persistBonPhoto(context: Context, sourceUri: Uri): String? {
        return try {
            val resolver = context.contentResolver
            val rawBytes = resolver.openInputStream(sourceUri)?.use { it.readBytes() } ?: return null
            if (rawBytes.isEmpty()) return null

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            val maxDim = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            var sampleSize = 1
            while (maxDim / sampleSize > 2200) sampleSize *= 2

            val decoded = BitmapFactory.decodeByteArray(
                rawBytes,
                0,
                rawBytes.size,
                BitmapFactory.Options().apply { inSampleSize = sampleSize }
            ) ?: return null

            val tmpForExif = File(context.cacheDir, "exif_${UUID.randomUUID()}.jpg")
            tmpForExif.writeBytes(rawBytes)
            val rotation = try {
                when (ExifInterface(tmpForExif.absolutePath).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } catch (_: Exception) {
                0f
            } finally {
                tmpForExif.delete()
            }

            val rotated = if (rotation != 0f) {
                val matrix = Matrix().apply { postRotate(rotation) }
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
                    .also { if (it !== decoded) decoded.recycle() }
            } else {
                decoded
            }

            val finalMax = max(rotated.width, rotated.height)
            val scaled = if (finalMax > 1600) {
                val ratio = 1600f / finalMax.toFloat()
                Bitmap.createScaledBitmap(
                    rotated,
                    (rotated.width * ratio).roundToInt().coerceAtLeast(1),
                    (rotated.height * ratio).roundToInt().coerceAtLeast(1),
                    true
                ).also { if (it !== rotated) rotated.recycle() }
            } else {
                rotated
            }

            val outFile = File(
                photosDir(context),
                "bon_achat_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(5)}.jpg"
            )
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 84, fos)
            }
            scaled.recycle()
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun deletePhotoIfExists(path: String?) {
        if (path.isNullOrBlank()) return
        try {
            val f = File(path)
            if (f.exists()) f.delete()
        } catch (_: Exception) {
        }
    }

    fun loadBitmapThumbnail(path: String?, maxPx: Int = 420): Bitmap? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val largest = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            var sample = 1
            while (largest / sample > maxPx * 2) sample *= 2
            BitmapFactory.decodeFile(
                file.absolutePath,
                BitmapFactory.Options().apply { inSampleSize = sample }
            )
        } catch (_: Exception) {
            null
        }
    }

    fun printCaisseReport(
        context: Context,
        depotName: String,
        report: PeriodCaisseReport,
        stores: List<StoreInfo>,
        format: PrintFormat
    ): Boolean {
        return try {
            val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                ?: return false
            val jobName = "Caisse_${report.period.label}_${report.startDate}"
            val mediaSize = when (format) {
                PrintFormat.THERMAL_80MM -> PrintAttributes.MediaSize(
                    "THERMAL_80MM",
                    "Ticket 80mm",
                    3150,
                    11800
                )
                PrintFormat.A4 -> PrintAttributes.MediaSize.ISO_A4
            }
            val attrs = PrintAttributes.Builder()
                .setMediaSize(mediaSize)
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                .build()

            val adapter = CaisseReportPrintAdapter(
                jobName = jobName,
                depotName = depotName,
                report = report,
                stores = stores,
                format = format
            )
            printManager.print(jobName, adapter, attrs)
            true
        } catch (_: Exception) {
            false
        }
    }

    private class CaisseReportPrintAdapter(
        private val jobName: String,
        private val depotName: String,
        private val report: PeriodCaisseReport,
        private val stores: List<StoreInfo>,
        private val format: PrintFormat
    ) : PrintDocumentAdapter() {

        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes,
            cancellationSignal: CancellationSignal?,
            callback: LayoutResultCallback,
            extras: Bundle?
        ) {
            if (cancellationSignal?.isCanceled == true) {
                callback.onLayoutCancelled()
                return
            }
            val info = PrintDocumentInfo.Builder("$jobName.pdf")
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                .build()
            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal?,
            callback: WriteResultCallback
        ) {
            val doc = PdfDocument()
            try {
                if (format == PrintFormat.THERMAL_80MM) {
                    renderThermal80mm(doc)
                } else {
                    renderA4Report(doc)
                }
                if (cancellationSignal?.isCanceled == true) {
                    callback.onWriteCancelled()
                    return
                }
                FileOutputStream(destination.fileDescriptor).use { out ->
                    doc.writeTo(out)
                }
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: Exception) {
                callback.onWriteFailed(e.message ?: "Erreur d'impression")
            } finally {
                doc.close()
            }
        }

        private fun renderThermal80mm(doc: PdfDocument) {
            val w = 226 // ~80mm in PDF points (72 dpi)
            val estHeight = (340 + report.storeSummaries.size * 38 + report.bonsInPeriod.size * 22 +
                report.adjustmentsInPeriod.size * 20 + report.dailyBreakdown.size * 16 +
                report.deferredPickupsInPeriod.size * 20).coerceAtLeast(420)
            val pageInfo = PdfDocument.PageInfo.Builder(w, estHeight, 1).create()
            val page = doc.startPage(pageInfo)
            val c = page.canvas

            val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK; textSize = 11f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
            }
            val subP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.DKGRAY; textSize = 7.5f; textAlign = Paint.Align.CENTER
            }
            val boldL = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK; textSize = 8f; typeface = Typeface.DEFAULT_BOLD
            }
            val boldR = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK; textSize = 8f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.RIGHT
            }
            val bodyL = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK; textSize = 7.3f
            }
            val bodyR = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK; textSize = 7.3f; textAlign = Paint.Align.RIGHT
            }
            val mutedL = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.DKGRAY; textSize = 6.8f
            }
            val lineP = Paint().apply { color = Color.BLACK; strokeWidth = 0.7f }

            val m = 10f
            var y = 18f
            c.drawText(depotName.uppercase(), w / 2f, y, titleP); y += 12f
            c.drawText(report.title, w / 2f, y, subP); y += 10f
            c.drawText("Magasin : ${report.storeFilterName}", w / 2f, y, subP); y += 10f
            c.drawLine(m, y, w - m, y, lineP); y += 12f

            // Delivery status line
            val statusStr = if (report.allDeliveredComplete) {
                "LIVRAISON : TOUT LIVRÉ (${report.completeBonsCount}/${report.bonsCount})"
            } else {
                "ATTENTION : ${report.incompleteBonsCount} BON(S) INCOMPLET(S)"
            }
            c.drawText(statusStr, m, y, boldL); y += 12f
            c.drawLine(m, y, w - m, y, lineP); y += 12f

            // Totals
            c.drawText("Total Bons (${report.bonsCount})", m, y, bodyL)
            c.drawText(formatDa(report.totalBons), w - m, y, bodyR); y += 11f
            if (report.totalAdditions > 0.0) {
                c.drawText("Ajouts caisse (+)", m, y, bodyL)
                c.drawText(formatDa(report.totalAdditions, showSign = true), w - m, y, bodyR); y += 11f
            }
            if (report.totalRemovals > 0.0) {
                c.drawText("Retraits / Remb. (-)", m, y, bodyL)
                c.drawText(formatDa(-report.totalRemovals), w - m, y, bodyR); y += 11f
            }
            y += 2f
            c.drawLine(m, y, w - m, y, lineP); y += 13f
            c.drawText("CAISSE NETTE", m, y, boldL.apply { textSize = 9.5f })
            c.drawText(formatDa(report.caisseNette), w - m, y, boldR.apply { textSize = 9.5f }); y += 14f
            boldL.textSize = 8f; boldR.textSize = 8f

            // Store breakdown
            if (report.storeSummaries.size > 1) {
                c.drawLine(m, y, w - m, y, lineP); y += 11f
                c.drawText("PAR SHOWROOM :", m, y, boldL); y += 11f
                report.storeSummaries.forEach { ss ->
                    c.drawText("${ss.store.name} (${ss.bonsCount})", m, y, bodyL)
                    c.drawText(formatDa(ss.caisseNette), w - m, y, boldR); y += 10f
                }
            }

            // Day breakdown for week/month
            if (report.dailyBreakdown.size > 1) {
                c.drawLine(m, y, w - m, y, lineP); y += 11f
                c.drawText("PAR JOUR :", m, y, boldL); y += 11f
                report.dailyBreakdown.forEach { row ->
                    c.drawText("${DateKeyUtils.formatFrShort(row.dateKey)} (${row.bonsCount} bons)", m, y, bodyL)
                    c.drawText(formatDa(row.caisseNette), w - m, y, boldR); y += 10f
                }
            }

            // Bons list (compact)
            if (report.bonsInPeriod.isNotEmpty() && report.bonsInPeriod.size <= 35) {
                c.drawLine(m, y, w - m, y, lineP); y += 11f
                c.drawText("BONS D'ACHAT :", m, y, boldL); y += 11f
                val storeMap = stores.associateBy { it.id }
                report.bonsInPeriod.forEach { bon ->
                    val sName = storeMap[bon.storeId]?.name?.take(10) ?: ""
                    val ref = bon.reference.ifBlank { bon.clientName }.take(14)
                    val flag = if (bon.isIncomplete()) " [!]" else ""
                    c.drawText("$sName $ref$flag".trim(), m, y, bodyL)
                    c.drawText(formatDa(bon.montant), w - m, y, bodyR); y += 10f
                    if (bon.note.isNotBlank()) {
                        c.drawText("  Note: ${bon.note.take(34)}", m, y, mutedL); y += 9f
                    }
                }
            }

            // Adjustments
            if (report.adjustmentsInPeriod.isNotEmpty()) {
                c.drawLine(m, y, w - m, y, lineP); y += 11f
                c.drawText("AJUSTEMENTS CAISSE :", m, y, boldL); y += 11f
                report.adjustmentsInPeriod.forEach { adj ->
                    val lbl = AdjustmentCategory.label(adj.category, adj.direction).take(22)
                    c.drawText(lbl, m, y, bodyL)
                    c.drawText(formatDa(adj.signedAmount, showSign = true), w - m, y, bodyR); y += 10f
                    if (adj.note.isNotBlank()) {
                        c.drawText("  ${adj.note.take(36)}", m, y, mutedL); y += 9f
                    }
                }
            }

            y += 8f
            c.drawLine(m, y, w - m, y, lineP); y += 11f
            c.drawText("Imprimé le ${DateKeyUtils.formatFrShort(DateKeyUtils.todayKey())}", w / 2f, y, subP)
            doc.finishPage(page)
        }

        private fun renderA4Report(doc: PdfDocument) {
            val pageW = 595
            val pageH = 842
            val margin = 32f
            val bottomLimit = pageH - 42f
            val storeMap = stores.associateBy { it.id }

            var pageNumber = 1
            var page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNumber).create())
            var c: Canvas = page.canvas
            var y = 0f

            val whiteTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE; textSize = 17f; typeface = Typeface.DEFAULT_BOLD
            }
            val whiteSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FDE68A"); textSize = 10f
            }
            val darkBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111827"); textSize = 11f; typeface = Typeface.DEFAULT_BOLD
            }
            val darkBody = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1F2937"); textSize = 9.5f
            }
            val darkRight = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#111827"); textSize = 9.5f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.RIGHT
            }
            val mutedBody = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#6B7280"); textSize = 8.5f
            }
            val divider = Paint().apply { color = Color.parseColor("#E5E7EB"); strokeWidth = 0.8f }

            fun newPageIfNeeded(neededHeight: Float) {
                if (y + neededHeight > bottomLimit) {
                    doc.finishPage(page)
                    pageNumber++
                    page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNumber).create())
                    c = page.canvas
                    y = 36f
                    c.drawText("${report.title} (suite — page $pageNumber)", margin, y, mutedBody)
                    y += 16f
                    c.drawLine(margin, y, pageW - margin, y, divider)
                    y += 14f
                }
            }

            // Header banner
            c.drawRect(0f, 0f, pageW.toFloat(), 76f, Paint().apply { color = Color.parseColor("#1B1510") })
            c.drawText(depotName.uppercase(), margin, 32f, whiteTitle)
            c.drawText(report.title, margin, 50f, whiteSub)
            c.drawText(
                "Périmètre : ${report.storeFilterName}   •   Édité le ${DateKeyUtils.formatFrShort(DateKeyUtils.todayKey())}",
                margin,
                65f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#D6D3D1"); textSize = 8.5f }
            )
            y = 92f

            // Delivery readiness banner
            val statusBg = Color.parseColor(if (report.allDeliveredComplete) "#ECFDF5" else "#FFFBEB")
            val statusFg = Color.parseColor(if (report.allDeliveredComplete) "#047857" else "#B45309")
            c.drawRoundRect(RectF(margin, y, pageW - margin, y + 28f), 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = statusBg })
            c.drawText(
                if (report.allDeliveredComplete) {
                    "✓ TOUS LES BONS SONT LIVRÉS COMPLETS (${report.completeBonsCount}/${report.bonsCount}) — PRÊT POUR CLÔTURE"
                } else {
                    "! ATTENTION : ${report.incompleteBonsCount} BON(S) AVEC ARTICLES MANQUANTS OU EN ATTENTE SUR ${report.bonsCount}"
                },
                margin + 12f,
                y + 18f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = statusFg; textSize = 9.5f; typeface = Typeface.DEFAULT_BOLD }
            )
            y += 40f

            // Summary KPI Row (4 cards)
            val cardW = (pageW - margin * 2 - 24f) / 4f
            val kpis = listOf(
                Triple("BONS (${report.bonsCount})", formatDa(report.totalBons), "#1E293B"),
                Triple("AJOUTS (+)", formatDa(report.totalAdditions, showSign = true), "#047857"),
                Triple("RETRAITS (-)", formatDa(-report.totalRemovals), "#B91C1C"),
                Triple("CAISSE NETTE", formatDa(report.caisseNette), "#B45309")
            )
            kpis.forEachIndexed { idx, (lbl, valStr, fgHex) ->
                val left = margin + idx * (cardW + 8f)
                val rect = RectF(left, y, left + cardW, y + 48f)
                c.drawRoundRect(rect, 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F8FAFC") })
                c.drawRoundRect(rect, 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE; strokeWidth = 1f; color = Color.parseColor("#CBD5E1")
                })
                c.drawText(lbl, left + 8f, y + 16f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#64748B"); textSize = 7.5f; typeface = Typeface.DEFAULT_BOLD
                })
                c.drawText(valStr, left + 8f, y + 36f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor(fgHex); textSize = 11.5f; typeface = Typeface.DEFAULT_BOLD
                })
            }
            y += 62f

            // Per-Store Comparison Table
            c.drawText("VENTILATION PAR MAGASIN / SHOWROOM", margin, y, darkBold)
            y += 14f
            c.drawRect(margin, y, pageW - margin, y + 18f, Paint().apply { color = Color.parseColor("#F1F5F9") })
            c.drawText("Magasin", margin + 6f, y + 12f, mutedBody)
            c.drawText("Bons", margin + 175f, y + 12f, mutedBody)
            c.drawText("Total Bons", margin + 290f, y + 12f, Paint(mutedBody).apply { textAlign = Paint.Align.RIGHT })
            c.drawText("Ajust. (+/-)", margin + 400f, y + 12f, Paint(mutedBody).apply { textAlign = Paint.Align.RIGHT })
            c.drawText("Caisse Nette", pageW - margin - 6f, y + 12f, Paint(mutedBody).apply { textAlign = Paint.Align.RIGHT })
            y += 22f

            report.storeSummaries.forEach { ss ->
                newPageIfNeeded(20f)
                val netAdj = ss.totalAdditions - ss.totalRemovals
                c.drawText(ss.store.name, margin + 6f, y + 11f, darkBody)
                c.drawText("${ss.bonsCount} bon(s)", margin + 175f, y + 11f, darkBody)
                c.drawText(formatDa(ss.totalBons), margin + 290f, y + 11f, Paint(darkBody).apply { textAlign = Paint.Align.RIGHT })
                c.drawText(formatDa(netAdj, showSign = true), margin + 400f, y + 11f, Paint(darkBody).apply { textAlign = Paint.Align.RIGHT })
                c.drawText(formatDa(ss.caisseNette), pageW - margin - 6f, y + 11f, darkRight)
                y += 18f
                c.drawLine(margin, y, pageW - margin, y, divider)
                y += 4f
            }
            y += 12f

            // Daily Breakdown (for Week / Month)
            if (report.dailyBreakdown.size > 1) {
                newPageIfNeeded(44f)
                c.drawText("RÉCAPITULATIF PAR JOUR", margin, y, darkBold)
                y += 14f
                c.drawRect(margin, y, pageW - margin, y + 18f, Paint().apply { color = Color.parseColor("#F1F5F9") })
                c.drawText("Date", margin + 6f, y + 12f, mutedBody)
                c.drawText("Bons", margin + 120f, y + 12f, mutedBody)
                c.drawText("Ventes Bons", margin + 260f, y + 12f, Paint(mutedBody).apply { textAlign = Paint.Align.RIGHT })
                c.drawText("Ajust. (+/-)", margin + 390f, y + 12f, Paint(mutedBody).apply { textAlign = Paint.Align.RIGHT })
                c.drawText("Caisse Jour", pageW - margin - 6f, y + 12f, Paint(mutedBody).apply { textAlign = Paint.Align.RIGHT })
                y += 22f
                report.dailyBreakdown.forEach { row ->
                    newPageIfNeeded(20f)
                    val flag = if (row.incompleteCount > 0) " (${row.incompleteCount} inc.)" else ""
                    c.drawText(DateKeyUtils.formatFrShort(row.dateKey), margin + 6f, y + 11f, darkBody)
                    c.drawText("${row.bonsCount}$flag", margin + 120f, y + 11f, darkBody)
                    c.drawText(formatDa(row.totalBons), margin + 260f, y + 11f, Paint(darkBody).apply { textAlign = Paint.Align.RIGHT })
                    c.drawText(formatDa(row.totalAdditions - row.totalRemovals, showSign = true), margin + 390f, y + 11f, Paint(darkBody).apply { textAlign = Paint.Align.RIGHT })
                    c.drawText(formatDa(row.caisseNette), pageW - margin - 6f, y + 11f, darkRight)
                    y += 17f
                    c.drawLine(margin, y, pageW - margin, y, divider)
                    y += 3f
                }
                y += 12f
            }

            // Detailed Bons List
            if (report.bonsInPeriod.isNotEmpty()) {
                newPageIfNeeded(40f)
                c.drawText("DÉTAIL DES BONS D'ACHAT COMPTABILISÉS (${report.bonsInPeriod.size})", margin, y, darkBold)
                y += 14f
                report.bonsInPeriod.forEach { bon ->
                    val hasNote = bon.note.isNotBlank()
                    newPageIfNeeded(if (hasNote) 32f else 20f)
                    val storeName = storeMap[bon.storeId]?.name ?: ""
                    val titleText = buildString {
                        append(DateKeyUtils.formatFrShort(bon.bonDate))
                        append(" • ")
                        append(storeName)
                        if (bon.reference.isNotBlank()) append(" • Bon ${bon.reference}")
                        if (bon.clientName.isNotBlank()) append(" (${bon.clientName})")
                    }
                    c.drawText(titleText.take(64), margin + 4f, y + 10f, darkBody)
                    val statusTag = DeliveryStatus.label(bon.deliveryStatus) +
                        if (bon.isDeferredPickup()) " • Enlevé ${DateKeyUtils.formatFrShort(bon.pickupDate)}" else ""
                    c.drawText(formatDa(bon.montant), pageW - margin - 4f, y + 10f, darkRight)
                    y += 13f
                    val subLine = buildString {
                        append(statusTag)
                        if (hasNote) append("  |  Note : ${bon.note}")
                    }
                    c.drawText(subLine.take(92), margin + 8f, y + 8f, Paint(mutedBody).apply {
                        color = if (bon.isIncomplete()) Color.parseColor("#B45309") else Color.parseColor("#6B7280")
                    })
                    y += 13f
                    c.drawLine(margin, y, pageW - margin, y, divider)
                    y += 3f
                }
                y += 10f
            }

            // Deferred Pickups collected in this period (NOT counted!)
            if (report.deferredPickupsInPeriod.isNotEmpty()) {
                newPageIfNeeded(38f)
                c.drawText(
                    "ENLÈVEMENTS DIFFÉRÉS SUR LA PÉRIODE (0 DA — DÉJÀ COMPTÉS À LEUR DATE D'ACHAT)",
                    margin,
                    y,
                    Paint(darkBold).apply { color = Color.parseColor("#B45309"); textSize = 9.5f }
                )
                y += 14f
                report.deferredPickupsInPeriod.forEach { bon ->
                    newPageIfNeeded(22f)
                    val storeName = storeMap[bon.storeId]?.name ?: ""
                    val txt = "$storeName • Bon du ${DateKeyUtils.formatFrShort(bon.bonDate)} enlevé le ${DateKeyUtils.formatFrShort(bon.pickupDate)} ${bon.reference} ${bon.clientName}"
                    c.drawText(txt.trim().take(72), margin + 4f, y + 10f, darkBody)
                    c.drawText("${formatDa(bon.montant)} (0 DA ici)", pageW - margin - 4f, y + 10f, Paint(mutedBody).apply { textAlign = Paint.Align.RIGHT })
                    y += 16f
                }
                y += 10f
            }

            // Adjustments section
            if (report.adjustmentsInPeriod.isNotEmpty()) {
                newPageIfNeeded(38f)
                c.drawText("AJUSTEMENTS DE CAISSE (${report.adjustmentsInPeriod.size})", margin, y, darkBold)
                y += 14f
                report.adjustmentsInPeriod.forEach { adj ->
                    newPageIfNeeded(22f)
                    val storeName = storeMap[adj.storeId]?.name ?: ""
                    val lbl = "${DateKeyUtils.formatFrShort(adj.entryDate)} • $storeName • ${AdjustmentCategory.label(adj.category, adj.direction)}" +
                        if (adj.note.isNotBlank()) " — ${adj.note}" else ""
                    c.drawText(lbl.take(74), margin + 4f, y + 10f, darkBody)
                    c.drawText(
                        formatDa(adj.signedAmount, showSign = true),
                        pageW - margin - 4f,
                        y + 10f,
                        Paint(darkRight).apply {
                            color = Color.parseColor(if (adj.isAdd) "#047857" else "#B91C1C")
                        }
                    )
                    y += 16f
                    c.drawLine(margin, y, pageW - margin, y, divider)
                    y += 3f
                }
            }

            // Signature area
            newPageIfNeeded(48f)
            y += 18f
            c.drawText("Visa Dépôt : _____________________", margin, y, mutedBody)
            c.drawText("Visa Showroom : _____________________", pageW - margin - 175f, y, mutedBody)

            doc.finishPage(page)
        }
    }
}

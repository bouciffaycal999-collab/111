package com.casaceram.clients.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
import androidx.core.content.FileProvider
import com.casaceram.clients.data.ClientAppSettings
import com.casaceram.clients.data.ClientMovement
import com.casaceram.clients.data.ClientOperationSummary
import com.casaceram.clients.data.CreditClient
import com.casaceram.clients.data.ReceiptPaperFormat
import com.casaceram.clients.data.computeClientRunningLedger
import com.casaceram.clients.data.formatClientBalance
import com.casaceram.clients.data.formatClientBalanceShort
import com.casaceram.clients.data.formatDa
import com.casaceram.clients.data.formatShortDate
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object ClientPrintAndPhotos {

    fun bonPhotosDir(context: Context): File {
        val dir = File(context.filesDir, "bon_photos")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun backupsDir(context: Context): File {
        val dir = File(context.filesDir, "clients_backups")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    private fun toContentUri(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    fun createTempCameraPhoto(context: Context): Pair<File, Uri> {
        val dir = File(context.cacheDir, "camera_captures").apply { if (!exists()) mkdirs() }
        val file = File(dir, "bon_cam_${System.currentTimeMillis()}.jpg")
        return file to toContentUri(context, file)
    }

    /**
     * Copies and downscales a Bon photo into private app storage so it remains viewable
     * when the client comes back to pay or make another advance.
     */
    fun persistBonPhoto(context: Context, sourceUri: Uri): String? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, bounds)
            }
            val maxDim = 1600
            var sampleSize = 1
            while (bounds.outWidth / sampleSize > maxDim || bounds.outHeight / sampleSize > maxDim) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOpts)
            } ?: return null

            val scale = minOf(1f, maxDim.toFloat() / maxOf(decoded.width, decoded.height).coerceAtLeast(1))
            val finalBmp = if (scale < 0.99f) {
                Bitmap.createScaledBitmap(
                    decoded,
                    (decoded.width * scale).toInt().coerceAtLeast(1),
                    (decoded.height * scale).toInt().coerceAtLeast(1),
                    true
                ).also { if (it !== decoded) decoded.recycle() }
            } else {
                decoded
            }

            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val outFile = File(bonPhotosDir(context), "Bon_Client_${stamp}_${System.currentTimeMillis() % 10000}.jpg")
            FileOutputStream(outFile).use { out ->
                finalBmp.compress(Bitmap.CompressFormat.JPEG, 86, out)
            }
            finalBmp.recycle()
            outFile.absolutePath
        } catch (e: Exception) {
            Log.e("ClientPrintAndPhotos", "Failed to persist bon photo", e)
            null
        }
    }

    fun loadScaledBitmap(filePath: String, maxSizePx: Int = 1400): Bitmap? {
        return try {
            val f = File(filePath)
            if (!f.exists()) return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(filePath, bounds)
            var sample = 1
            while (bounds.outWidth / sample > maxSizePx || bounds.outHeight / sample > maxSizePx) {
                sample *= 2
            }
            BitmapFactory.decodeFile(filePath, BitmapFactory.Options().apply { inSampleSize = sample })
        } catch (_: Exception) {
            null
        }
    }

    fun saveToPublicDownloads(context: Context, sourceFile: File, mimeType: String) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, sourceFile.name)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/ClientsCredit")
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        sourceFile.inputStream().use { it.copyTo(out) }
                    }
                }
            }
        } catch (e: Exception) {
            Log.w("ClientPrintAndPhotos", "Public Downloads mirror skipped: ${e.message}")
        }
    }

    fun shareBackupFile(context: Context, file: File) {
        try {
            val uri = toContentUri(context, file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Sauvegarde Clients Crédit")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(
                Intent.createChooser(intent, "Enregistrer / Copier Sauvegarde (.json)")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) {
            Toast.makeText(context, "Sauvegarde enregistrée : ${file.name}", Toast.LENGTH_LONG).show()
        }
    }

    fun dialPhone(context: Context, phone: String) {
        val clean = phone.filter { it.isDigit() || it == '+' }
        if (clean.isBlank()) return
        try {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Numéro : $clean", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Launches Android's native Print dialog to print a clean receipt of a Versement / Avance
     * or Bon Marchandise along with the client's previous and current balance.
     * Supports 80mm thermal tickets, A5 receipts, and full A4 pages.
     */
    fun printOperationReceipt(
        context: Context,
        summary: ClientOperationSummary,
        settings: ClientAppSettings,
        formatOverride: ReceiptPaperFormat = settings.paperFormat
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (printManager == null) {
            Toast.makeText(context, "Service d'impression indisponible sur cet appareil", Toast.LENGTH_SHORT).show()
            return
        }

        val jobName = "Recu_${summary.clientName.replace(Regex("[^A-Za-z0-9_-]"), "_").take(20)}_${summary.id.takeLast(5)}"
        val attributes = buildPrintAttributes(formatOverride)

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
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val doc = PdfDocument()
                try {
                    when (formatOverride) {
                        ReceiptPaperFormat.TICKET_80MM -> drawThermalReceiptPage(doc, summary, settings)
                        ReceiptPaperFormat.A5_HALF -> drawSheetReceiptPage(doc, summary, settings, pageW = 420, pageH = 595)
                        ReceiptPaperFormat.A4_FULL -> drawSheetReceiptPage(doc, summary, settings, pageW = 595, pageH = 842)
                    }
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        doc.writeTo(out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    Log.e("ClientPrintAndPhotos", "Print write failed", e)
                    callback.onWriteFailed(e.message ?: "Erreur d'impression")
                } finally {
                    doc.close()
                }
            }
        }

        try {
            printManager.print(jobName, adapter, attributes)
        } catch (e: Exception) {
            Toast.makeText(context, "Impossible d'ouvrir l'impression : ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    /**
     * Optional: prints the client's complete cumulative statement (Relevé de compte client)
     * directly via Android PrintManager when the client visits.
     */
    fun printClientStatement(
        context: Context,
        client: CreditClient,
        movements: List<ClientMovement>,
        settings: ClientAppSettings
    ) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
        if (printManager == null) {
            Toast.makeText(context, "Service d'impression indisponible", Toast.LENGTH_SHORT).show()
            return
        }
        val jobName = "Releve_${client.nom.replace(Regex("[^A-Za-z0-9_-]"), "_").take(20)}"
        val attributes = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()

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
                val info = PrintDocumentInfo.Builder("$jobName.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                val doc = PdfDocument()
                try {
                    drawClientStatementPages(doc, client, movements, settings)
                    FileOutputStream(destination.fileDescriptor).use { out ->
                        doc.writeTo(out)
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    Log.e("ClientPrintAndPhotos", "Statement print failed", e)
                    callback.onWriteFailed(e.message ?: "Erreur d'impression")
                } finally {
                    doc.close()
                }
            }
        }

        try {
            printManager.print(jobName, adapter, attributes)
        } catch (e: Exception) {
            Toast.makeText(context, "Impossible d'ouvrir l'impression : ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun buildPrintAttributes(format: ReceiptPaperFormat): PrintAttributes {
        val mediaSize = when (format) {
            ReceiptPaperFormat.TICKET_80MM -> PrintAttributes.MediaSize("TICKET_80MM", "Ticket 80mm", 3150, 5200)
            ReceiptPaperFormat.A5_HALF -> PrintAttributes.MediaSize.ISO_A5
            ReceiptPaperFormat.A4_FULL -> PrintAttributes.MediaSize.ISO_A4
        }
        return PrintAttributes.Builder()
            .setMediaSize(mediaSize)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()
    }

    private fun drawThermalReceiptPage(
        doc: PdfDocument,
        s: ClientOperationSummary,
        settings: ClientAppSettings
    ) {
        val w = 226 // ~80mm at 72 dpi
        val noteLines = s.note.trim().takeIf { it.isNotBlank() }?.chunked(28)?.take(3) ?: emptyList()
        val h = 340 + (noteLines.size * 13) + (if (s.paidNow > 0.01) 18 else 0) + (if (!s.bonRef.isNullOrBlank()) 16 else 0)
        val page = doc.startPage(PdfDocument.PageInfo.Builder(w, h, 1).create())
        val c = page.canvas
        c.drawColor(Color.WHITE)

        val centerBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            typeface = Typeface.DEFAULT_BOLD
            textSize = 13f
            textAlign = Paint.Align.CENTER
        }
        val centerSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 8.5f
            textAlign = Paint.Align.CENTER
        }
        val leftBody = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 9f
        }
        val leftBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            typeface = Typeface.DEFAULT_BOLD
            textSize = 9.5f
        }
        val rightBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            typeface = Typeface.DEFAULT_BOLD
            textSize = 10f
            textAlign = Paint.Align.RIGHT
        }
        val bigBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            typeface = Typeface.DEFAULT_BOLD
            textSize = 13.5f
            textAlign = Paint.Align.CENTER
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            strokeWidth = 0.8f
        }

        val m = 10f
        var y = 20f
        val company = settings.companyName.ifBlank { "CASACERAM" }.uppercase(Locale.ROOT)
        c.drawText(company, w / 2f, y, centerBold)
        y += 12f
        if (settings.companyPhone.isNotBlank()) {
            c.drawText("Tél : ${settings.companyPhone}", w / 2f, y, centerSub)
            y += 11f
        }
        if (settings.companyAddress.isNotBlank()) {
            c.drawText(settings.companyAddress.take(32), w / 2f, y, centerSub)
            y += 11f
        }

        y += 2f
        c.drawLine(m, y, w - m, y, linePaint)
        y += 14f

        val isVers = s.type == "versement"
        val docTitle = if (isVers) "REÇU DE VERSEMENT / AVANCE" else "BON MARCHANDISE / CRÉDIT"
        c.drawText(docTitle, w / 2f, y, centerBold.apply { textSize = 10.5f })
        y += 13f
        c.drawText(formatShortDate(s.date), w / 2f, y, centerSub)
        y += 10f
        c.drawLine(m, y, w - m, y, linePaint)
        y += 15f

        c.drawText("Client :", m, y, leftBody)
        c.drawText(s.clientName.take(22), w - m, y, rightBold)
        y += 14f
        if (s.chantier.isNotBlank()) {
            c.drawText("Chantier :", m, y, leftBody)
            c.drawText(s.chantier.take(20), w - m, y, rightBold.apply { textSize = 8.5f })
            rightBold.textSize = 10f
            y += 13f
        }
        if (!s.bonRef.isNullOrBlank()) {
            c.drawText("Réf / N° Bon :", m, y, leftBody)
            c.drawText(s.bonRef.take(18), w - m, y, rightBold)
            y += 14f
        }

        y += 2f
        c.drawLine(m, y, w - m, y, linePaint)
        y += 16f

        c.drawText(if (isVers) "MONTANT REÇU" else "MONTANT BON", w / 2f, y, centerSub)
        y += 16f
        val prefix = if (isVers) "+ " else ""
        c.drawText("$prefix${formatDa(s.montant)}", w / 2f, y, bigBold)
        y += 14f

        if (!isVers && s.paidNow > 0.01) {
            c.drawText("Payé sur place :", m, y, leftBody)
            c.drawText(formatDa(s.paidNow), w - m, y, rightBold)
            y += 14f
        }

        y += 2f
        c.drawLine(m, y, w - m, y, linePaint)
        y += 15f

        c.drawText("Ancien solde :", m, y, leftBody)
        c.drawText(formatClientBalanceShort(s.ancienSolde), w - m, y, rightBold.apply { textSize = 9f })
        y += 16f

        val boxRect = RectF(m, y - 10f, w - m, y + 26f)
        c.drawRect(boxRect, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.STROKE
            strokeWidth = 1.2f
        })
        c.drawText("SOLDE ACTUEL", w / 2f, y + 2f, centerSub)
        c.drawText(formatClientBalance(s.nouveauSolde), w / 2f, y + 18f, centerBold.apply { textSize = 11f })
        y += 38f

        if (noteLines.isNotEmpty()) {
            c.drawText("Note :", m, y, leftBold)
            y += 12f
            noteLines.forEach { ln ->
                c.drawText(ln, m, y, leftBody)
                y += 12f
            }
            y += 4f
        }

        c.drawLine(m, y, w - m, y, linePaint)
        y += 14f
        c.drawText("Merci pour votre confiance", w / 2f, y, centerSub)
        y += 11f
        c.drawText("Cachet / Signature", w / 2f, y, centerSub)

        doc.finishPage(page)
    }

    private fun drawSheetReceiptPage(
        doc: PdfDocument,
        s: ClientOperationSummary,
        settings: ClientAppSettings,
        pageW: Int,
        pageH: Int
    ) {
        val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
        val c = page.canvas
        c.drawColor(Color.WHITE)

        val margin = 28f
        var y = margin
        val isVers = s.type == "versement"
        val company = settings.companyName.ifBlank { "CASACERAM" }.uppercase(Locale.ROOT)

        val headerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0A2E2A") }
        val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.DEFAULT_BOLD
            textSize = 16f
        }
        val subWhite = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#A7F3D0")
            textSize = 9.5f
        }
        val borderP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val labelP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            typeface = Typeface.DEFAULT_BOLD
            textSize = 9.5f
        }
        val valP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            typeface = Typeface.DEFAULT_BOLD
            textSize = 12f
        }
        val rightValP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            typeface = Typeface.DEFAULT_BOLD
            textSize = 13f
            textAlign = Paint.Align.RIGHT
        }

        c.drawRoundRect(RectF(margin, y, pageW - margin, y + 60f), 8f, 8f, headerBg)
        c.drawText(company, margin + 14f, y + 25f, titleP)
        val opBanner = if (isVers) "REÇU DE VERSEMENT / AVANCE CLIENT" else "BON MARCHANDISE / SUIVI CRÉDIT"
        c.drawText(opBanner, margin + 14f, y + 44f, subWhite)
        val datePaint = Paint(subWhite).apply { textAlign = Paint.Align.RIGHT }
        c.drawText(formatShortDate(s.date), pageW - margin - 14f, y + 25f, datePaint)
        if (settings.companyPhone.isNotBlank()) {
            c.drawText("Tél : ${settings.companyPhone}", pageW - margin - 14f, y + 44f, datePaint)
        }
        y += 76f

        // Client box
        val infoH = if (s.chantier.isNotBlank() || !s.bonRef.isNullOrBlank()) 64f else 44f
        c.drawRoundRect(RectF(margin, y, pageW - margin, y + infoH), 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F8FAFC") })
        c.drawRoundRect(RectF(margin, y, pageW - margin, y + infoH), 6f, 6f, borderP)
        c.drawText("CLIENT", margin + 12f, y + 16f, labelP)
        c.drawText(s.clientName, margin + 12f, y + 33f, valP)
        var extraY = y + 49f
        if (s.chantier.isNotBlank()) {
            c.drawText("Chantier : ${s.chantier}", margin + 12f, extraY, Paint(labelP).apply { typeface = Typeface.DEFAULT })
            extraY += 13f
        }
        if (!s.bonRef.isNullOrBlank()) {
            c.drawText("N° Bon : ${s.bonRef}", pageW - margin - 12f, y + 33f, rightValP.apply { textSize = 11f })
        }
        y += infoH + 16f

        // Operation Amount Highlight
        val accentBg = Color.parseColor(if (isVers) "#ECFDF5" else "#FEF2F2")
        val accentFg = Color.parseColor(if (isVers) "#047857" else "#B91C1C")
        c.drawRoundRect(RectF(margin, y, pageW - margin, y + 66f), 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentBg })
        c.drawRoundRect(RectF(margin, y, pageW - margin, y + 66f), 8f, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentFg
            style = Paint.Style.STROKE
            strokeWidth = 1.5f
        })
        c.drawText(if (isVers) "MONTANT VERSÉ / AVANCE REÇUE" else "MONTANT MARCHANDISE (BON)", margin + 14f, y + 22f, labelP)
        c.drawText(
            (if (isVers) "+ " else "") + formatDa(s.montant),
            margin + 14f,
            y + 50f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentFg
                typeface = Typeface.DEFAULT_BOLD
                textSize = 22f
            }
        )
        y += 80f

        if (!isVers && s.paidNow > 0.01) {
            c.drawText("Payé sur place :", margin + 8f, y, labelP)
            c.drawText(formatDa(s.paidNow), pageW - margin - 8f, y, rightValP.apply { color = Color.parseColor("#047857") })
            y += 22f
        }

        // Balance comparison boxes
        val halfW = (pageW - margin * 2f - 12f) / 2f
        val oldRect = RectF(margin, y, margin + halfW, y + 58f)
        val newRect = RectF(margin + halfW + 12f, y, pageW - margin, y + 58f)

        c.drawRoundRect(oldRect, 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F1F5F9") })
        c.drawRoundRect(oldRect, 6f, 6f, borderP)
        c.drawText("ANCIEN SOLDE", oldRect.left + 10f, oldRect.top + 18f, labelP)
        c.drawText(formatClientBalance(s.ancienSolde), oldRect.left + 10f, oldRect.top + 42f, valP)

        val newBgCol = when {
            s.nouveauSolde > 0.01 -> Color.parseColor("#FEF2F2")
            s.nouveauSolde < -0.01 -> Color.parseColor("#ECFDF5")
            else -> Color.parseColor("#F1F5F9")
        }
        val newFgCol = when {
            s.nouveauSolde > 0.01 -> Color.parseColor("#B91C1C")
            s.nouveauSolde < -0.01 -> Color.parseColor("#047857")
            else -> Color.parseColor("#0F172A")
        }
        c.drawRoundRect(newRect, 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = newBgCol })
        c.drawRoundRect(newRect, 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = newFgCol
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
        })
        c.drawText("SOLDE ACTUEL", newRect.left + 10f, newRect.top + 18f, labelP)
        c.drawText(formatClientBalance(s.nouveauSolde), newRect.left + 10f, newRect.top + 42f, Paint(valP).apply { color = newFgCol })
        y += 76f

        if (s.note.isNotBlank()) {
            c.drawText("Note / Détail : ${s.note}", margin + 4f, y, Paint(labelP).apply { typeface = Typeface.DEFAULT; textSize = 10f })
            y += 24f
        }

        // Signature row
        y += 20f
        c.drawLine(margin, y, margin + 130f, y, borderP)
        c.drawLine(pageW - margin - 130f, y, pageW - margin, y, borderP)
        c.drawText("Signature Client", margin, y + 14f, labelP)
        c.drawText("Cachet $company", pageW - margin - 130f, y + 14f, labelP)

        doc.finishPage(page)
    }

    private fun drawClientStatementPages(
        doc: PdfDocument,
        client: CreditClient,
        movements: List<ClientMovement>,
        settings: ClientAppSettings
    ) {
        val pageW = 595
        val pageH = 842
        val margin = 28f
        val company = settings.companyName.ifBlank { "CASACERAM" }.uppercase(Locale.ROOT)
        val nowDisplay = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE).format(Date())
        val ledger = computeClientRunningLedger(client, movements)

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
        var c = page.canvas
        var y = margin

        val headerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0A2E2A") }
        val tableHeaderBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#114B44") }
        val borderP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#CBD5E1"); style = Paint.Style.STROKE; strokeWidth = 0.8f }
        val zebraP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F8FAFC") }
        val whiteBold = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; typeface = Typeface.DEFAULT_BOLD; textSize = 9f }
        val bodyP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0F172A"); textSize = 8.5f }
        val greenP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#047857"); typeface = Typeface.DEFAULT_BOLD; textSize = 9f }
        val redP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#B91C1C"); typeface = Typeface.DEFAULT_BOLD; textSize = 9f }

        fun drawFooter() {
            val fp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#64748B"); textSize = 7.5f }
            c.drawLine(margin, pageH - 26f, pageW - margin, pageH - 26f, borderP)
            c.drawText("$company • Relevé Client : ${client.nom}", margin, pageH - 14f, fp)
            val right = "Page $pageNum • $nowDisplay"
            c.drawText(right, pageW - margin - fp.measureText(right), pageH - 14f, fp)
        }

        fun drawTableHeader() {
            c.drawRect(margin, y, pageW - margin, y + 20f, tableHeaderBg)
            c.drawText("Date", margin + 5f, y + 13f, whiteBold)
            c.drawText("Opération", margin + 92f, y + 13f, whiteBold)
            c.drawText("Détail / N° Bon", margin + 175f, y + 13f, whiteBold)
            c.drawText("Montant", margin + 390f, y + 13f, whiteBold)
            c.drawText("Solde Après", margin + 465f, y + 13f, whiteBold)
            y += 20f
        }

        c.drawRoundRect(RectF(margin, y, pageW - margin, y + 54f), 6f, 6f, headerBg)
        c.drawText("RELEVÉ DE COMPTE CLIENT — ${client.nom.uppercase(Locale.ROOT)}", margin + 12f, y + 22f, Paint(whiteBold).apply { textSize = 13f })
        val phones = client.allPhones().joinToString(" / ") { it.number }
        val subLine = listOf(company, client.chantier, phones).filter { it.isNotBlank() }.joinToString(" • ")
        c.drawText(subLine.take(78), margin + 12f, y + 40f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#A7F3D0"); textSize = 8.5f })
        y += 64f

        val totBon = ledger.filter { it.movement.type != "versement" }.sumOf { it.movement.montant }
        val totVers = ledger.filter { it.movement.type == "versement" }.sumOf { it.movement.montant }
        c.drawText("Total Bons : ${formatDa(totBon)}    •    Total Versé / Avances : ${formatDa(totVers)}    •    Solde Actuel : ${formatClientBalance(client.soldeCredit)}", margin, y + 10f, Paint(bodyP).apply { typeface = Typeface.DEFAULT_BOLD; textSize = 9.5f })
        y += 22f

        drawTableHeader()
        ledger.forEachIndexed { idx, entry ->
            val m = entry.movement
            val isVers = m.type == "versement"
            if (y > pageH - 46f) {
                drawFooter()
                doc.finishPage(page)
                pageNum += 1
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
                c = page.canvas
                y = margin
                drawTableHeader()
            }
            if (idx % 2 == 1) c.drawRect(margin, y, pageW - margin, y + 19f, zebraP)
            c.drawLine(margin, y + 19f, pageW - margin, y + 19f, borderP)
            c.drawText(formatShortDate(m.date).take(16), margin + 4f, y + 13f, bodyP)
            c.drawText(if (isVers) "VERSEMENT" else "BON / CRÉDIT", margin + 92f, y + 13f, if (isVers) greenP else redP)
            val detail = buildString {
                if (!m.bonRef.isNullOrBlank()) append("Bon:${m.bonRef} • ")
                if (!m.photoPath.isNullOrBlank()) append("[Photo] ")
                append(m.motif)
            }
            c.drawText(detail.take(36), margin + 175f, y + 13f, bodyP)
            c.drawText((if (isVers) "+" else "-") + formatDa(m.montant), margin + 390f, y + 13f, if (isVers) greenP else redP)
            val bPaint = when {
                entry.balanceAfter > 0.01 -> redP
                entry.balanceAfter < -0.01 -> greenP
                else -> bodyP
            }
            c.drawText(formatClientBalanceShort(entry.balanceAfter), margin + 465f, y + 13f, bPaint)
            y += 19f
        }

        drawFooter()
        doc.finishPage(page)
    }
}

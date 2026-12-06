package com.casaceram.fournisseurs.util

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
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
import androidx.core.content.FileProvider
import com.casaceram.fournisseurs.data.PrivateAppSettings
import com.casaceram.fournisseurs.data.Supplier
import com.casaceram.fournisseurs.data.SupplierMovement
import com.casaceram.fournisseurs.data.SupplierOperationReceipt
import com.casaceram.fournisseurs.data.formatDa
import com.casaceram.fournisseurs.data.formatShortDate
import com.casaceram.fournisseurs.data.formatSignedBalance
import com.casaceram.fournisseurs.data.round2
import com.casaceram.fournisseurs.data.toDzWhatsAppDigits
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

object SupplierDocuments {

    private fun statementsDir(context: Context): File {
        val dir = File(context.filesDir, "supplier_statements")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun backupsDir(context: Context): File {
        val dir = File(context.filesDir, "fournisseurs_backups")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun chargementPhotosDir(context: Context): File {
        val dir = File(context.filesDir, "chargement_photos")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun createTempCameraPhoto(context: Context): Pair<File, Uri> {
        val dir = File(context.cacheDir, "camera_captures").apply { if (!exists()) mkdirs() }
        val file = File(dir, "bl_cam_${System.currentTimeMillis()}.jpg")
        return file to toContentUri(context, file)
    }

    /**
     * Copies and downscales a captured or picked Facture/BL image into private app storage
     * so it remains accessible offline even if removed from the phone gallery.
     */
    fun persistChargementPhoto(context: Context, sourceUri: Uri): String? {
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
            val outFile = File(chargementPhotosDir(context), "Facture_BL_${stamp}_${System.currentTimeMillis() % 10000}.jpg")
            FileOutputStream(outFile).use { out ->
                finalBmp.compress(Bitmap.CompressFormat.JPEG, 86, out)
            }
            finalBmp.recycle()
            outFile.absolutePath
        } catch (e: Exception) {
            Log.e("SupplierDocuments", "Failed to persist chargement photo", e)
            null
        }
    }

    fun loadScaledBitmap(filePath: String, maxSizePx: Int = 1280): Bitmap? {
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

    fun shareFacturePhoto(context: Context, photoFile: File, title: String) {
        if (!photoFile.exists()) return
        shareOrOpenFile(context, photoFile, "image/jpeg", title)
    }

    private fun toContentUri(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    fun saveToPublicDownloads(context: Context, sourceFile: File, mimeType: String) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, sourceFile.name)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Fournisseurs")
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        sourceFile.inputStream().use { it.copyTo(out) }
                    }
                }
            }
        } catch (e: Exception) {
            Log.w("SupplierDocuments", "Public Downloads mirror skipped: ${e.message}")
        }
    }

    /**
     * Generates a cumulative multi-page PDF statement for all suppliers or a single supplier.
     * Preserves continuous cumulative running balances across every movement.
     */
    fun generateCumulativePdf(
        context: Context,
        settings: PrivateAppSettings,
        suppliers: List<Supplier>,
        movements: List<SupplierMovement>,
        filterSupplierId: String? = null
    ): File? {
        return try {
            val company = settings.companyName.ifBlank { "CASACERAM" }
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

            val navyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0E144D") }
            val slatePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#475569") }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD5E1")
                style = Paint.Style.STROKE
                strokeWidth = 0.8f
            }
            val zebraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F8FAFC") }
            val headerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#17206B") }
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
                    "$company — Carnet Privé Fournisseurs (Suivi Cumulatif)",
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

            // Banner
            val bannerRect = RectF(margin, y, pageW - margin, y + 54f)
            canvas.drawRoundRect(bannerRect, 6f, 6f, navyPaint)
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                typeface = Typeface.DEFAULT_BOLD
                textSize = 14f
            }
            val subWhitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBC5FA")
                textSize = 8.5f
            }
            val titleLabel = if (filterSupplierId.isNullOrBlank()) {
                "ÉTAT DES SOLDES & SUIVI FOURNISSEURS"
            } else {
                "RELEVÉ FOURNISSEUR : ${filteredSuppliers.firstOrNull()?.nom?.uppercase(Locale.ROOT) ?: ""}"
            }
            canvas.drawText(titleLabel, margin + 12f, y + 22f, titlePaint)
            canvas.drawText(
                "$company • Mise à jour : $nowDisplay • Suivi privé gérant",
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

                if (idx % 2 == 1) canvas.drawRect(margin, y, pageW - margin, y + 20f, zebraPaint)
                canvas.drawLine(margin, y + 20f, pageW - margin, y + 20f, borderPaint)
                canvas.drawText(sup.displayTitle().take(24), margin + 6f, y + 13f, boldPaint)
                val phonesJoined = sup.allPhones().joinToString(" / ") { it.number }
                val usineTxt = listOf(sup.displaySubtitle(), phonesJoined)
                    .filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "-" }
                canvas.drawText(usineTxt.take(24), margin + 150f, y + 13f, bodyPaint)
                canvas.drawText(formatDa(supCharg), margin + 275f, y + 13f, bodyPaint)
                canvas.drawText(formatDa(supVers), margin + 365f, y + 13f, greenText)
                val soldePaint = when {
                    sup.soldeDette > 0.01 -> redText
                    sup.soldeDette < -0.01 -> greenText
                    else -> bodyPaint
                }
                canvas.drawText(formatSignedBalance(sup.soldeDette).take(22), margin + 450f, y + 13f, soldePaint)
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

            val runningBySup = mutableMapOf<String, Double>()
            filteredSuppliers.forEach { sup ->
                val netMoves = filteredMoves
                    .filter { it.supplierId == sup.id }
                    .sumOf { if (it.type == "versement") -it.montant else it.montant }
                val opening = round2(sup.soldeDette - netMoves)
                runningBySup[sup.id] = if (abs(opening) < 0.01) 0.0 else opening
            }

            if (filteredMoves.isEmpty()) {
                canvas.drawText("Aucune transaction enregistrée.", margin + 8f, y + 14f, slatePaint)
                y += 22f
            } else {
                filteredMoves.forEachIndexed { idx, mv ->
                    val isVers = mv.type == "versement"
                    val prev = runningBySup[mv.supplierId] ?: 0.0
                    val next = round2(if (isVers) prev - mv.montant else prev + mv.montant)
                    runningBySup[mv.supplierId] = next

                    val noteBase = buildString {
                        if (!mv.pieceJointeRef.isNullOrBlank()) append("BL:${mv.pieceJointeRef} • ")
                        if (!mv.photoPath.isNullOrBlank()) append("[Photo] ")
                        append(mv.motif.ifBlank { if (isVers) "Versement" else "Chargement" })
                    }
                    val maxChars = 32
                    val line1 = noteBase.take(maxChars)
                    val line2 = if (noteBase.length > maxChars) noteBase.drop(maxChars).take(maxChars) else ""
                    val rowH = if (line2.isNotBlank()) 28f else 19f

                    if (y + rowH > pageH - 42f) {
                        startNextPage("2. HISTORIQUE COMPLET DES TRANSACTIONS")
                        drawLedgerHeader()
                    }
                    if (idx % 2 == 1) canvas.drawRect(margin, y, pageW - margin, y + rowH, zebraPaint)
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
                    if (line2.isNotBlank()) canvas.drawText(line2, margin + 245f, y + 23f, bodyPaint)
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

            saveToPublicDownloads(context, file, "application/pdf")
            file
        } catch (e: Exception) {
            Log.e("SupplierDocuments", "PDF generation failed", e)
            null
        }
    }

    /**
     * Generates a crisp PNG receipt card for a Supplier Versement or Chargement.
     */
    fun generateMovementReceiptPng(
        context: Context,
        settings: PrivateAppSettings,
        receipt: SupplierOperationReceipt
    ): File? {
        return try {
            val company = settings.companyName.ifBlank { "CASACERAM" }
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

            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0E144D") }
            c.drawRect(0f, 0f, w.toFloat(), 170f, headerPaint)

            val storePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                typeface = Typeface.DEFAULT_BOLD
                textSize = 40f
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBC5FA")
                textSize = 24f
            }
            val badgeBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
            val badgeTxt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                typeface = Typeface.DEFAULT_BOLD
                textSize = 24f
            }

            c.drawText(company.uppercase(Locale.ROOT), 44f, 70f, storePaint)
            c.drawText("SUIVI FOURNISSEUR • ${formatShortDate(receipt.date)}", 44f, 114f, subPaint)

            val opLabel = if (isVersement) "VERSEMENT FOURNISSEUR" else "CHARGEMENT USINE"
            val badgeW = badgeTxt.measureText(opLabel) + 44f
            c.drawRoundRect(RectF(w - badgeW - 44f, 44f, w - 44f, 100f), 14f, 14f, badgeBg)
            c.drawText(opLabel, w - badgeW - 22f, 80f, badgeTxt)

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
            c.drawText(formatSignedBalance(receipt.ancienSolde), oldRect.left + 22f, oldRect.top + 86f, oldValPaint)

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
            c.drawText(formatSignedBalance(receipt.nouveauSolde), newRect.left + 22f, newRect.top + 86f, newValPaint)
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
                "Carnet Privé Fournisseurs • Par ${receipt.auteur}",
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
            Log.e("SupplierDocuments", "PNG generation failed", e)
            null
        }
    }

    fun shareReceiptPngToWhatsApp(
        context: Context,
        pngFile: File,
        targetPhone: String,
        receipt: SupplierOperationReceipt
    ) {
        try {
            val uri = toContentUri(context, pngFile)
            val phone213 = toDzWhatsAppDigits(targetPhone)
            val opWord = if (receipt.type == "versement") "Versement" else "Chargement"
            val caption = buildString {
                append("$opWord Fournisseur : ${receipt.supplierName}\n")
                append("Montant : ${formatDa(receipt.montant)}\n")
                append("Ancien Solde : ${formatSignedBalance(receipt.ancienSolde)}\n")
                append("Nouveau Solde : ${formatSignedBalance(receipt.nouveauSolde)}")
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
                    if (phone213.isNotBlank()) putExtra("jid", "$phone213@s.whatsapp.net")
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
                context.startActivity(Intent.createChooser(fallback, "Envoyer Reçu Fournisseur"))
            }
        } catch (_: Exception) {
            Toast.makeText(context, "Impossible d'ouvrir WhatsApp", Toast.LENGTH_SHORT).show()
        }
    }

    fun shareOrOpenFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        try {
            val uri = toContentUri(context, file)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, chooserTitle)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(shareIntent, chooserTitle).apply {
                if (mimeType == "application/pdf") {
                    putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(viewIntent))
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (_: Exception) {
            Toast.makeText(context, "Fichier enregistré : ${file.name}", Toast.LENGTH_LONG).show()
        }
    }

    fun openWhatsAppText(context: Context, phone: String, text: String) {
        try {
            val digits = toDzWhatsAppDigits(phone)
            val encoded = URLEncoder.encode(text, "UTF-8")
            val url = if (digits.isNotBlank()) "https://wa.me/$digits?text=$encoded" else "https://wa.me/?text=$encoded"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Impossible d'ouvrir WhatsApp", Toast.LENGTH_SHORT).show()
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
}

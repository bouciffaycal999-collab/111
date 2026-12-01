// Casaceram POS
package com.example.ui.components

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.model.StoreInfo
import com.example.data.model.TileProduct
import com.example.data.model.formatDimensionSlash
import com.example.data.model.formatFinitionLabel
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ZeroStockExportResult(
    val shareFile: File,
    val savedDisplayPath: String,
    val mediaStoreUri: android.net.Uri? = null
)

/**
 * Renders a high-contrast PNG photo of all articles in the informational "Articles Zéro" list
 * so the store manager can send it via WhatsApp to the team ("NE PAS VENDRE").
 */
object ZeroStockPhotoGenerator {

    fun generateAndSavePng(
        context: Context,
        products: List<TileProduct>,
        storeInfo: StoreInfo
    ): ZeroStockExportResult {
        val grouped = products
            .sortedWith(
                compareBy<TileProduct>(
                    { it.usine.ifBlank { "AUTRES" }.uppercase(Locale.ROOT) },
                    { it.name.lowercase(Locale.ROOT) },
                    { it.dimension }
                )
            )
            .groupBy { it.usine.ifBlank { "AUTRES / DIVERS" }.uppercase(Locale.ROOT) }

        val width = 1080
        val margin = 44f
        val headerHeight = 235f
        val groupHeaderHeight = 64f
        val rowHeight = 86f
        val footerHeight = 90f

        var totalHeight = headerHeight + footerHeight + 36f
        grouped.forEach { (_, items) ->
            totalHeight += groupHeaderHeight + (items.size * rowHeight) + 24f
        }
        val bitmapHeight = totalHeight.toInt().coerceIn(520, 14000)

        val bitmap = Bitmap.createBitmap(width, bitmapHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Crisp obsidian marble background
        canvas.drawColor(Color.parseColor("#0A0D12"))

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Header banner
        bgPaint.color = Color.parseColor("#131822")
        canvas.drawRect(0f, 0f, width.toFloat(), headerHeight, bgPaint)

        // Top ruby-rose accent bar
        bgPaint.color = Color.parseColor("#F43F5E")
        canvas.drawRect(0f, 0f, width.toFloat(), 14f, bgPaint)

        // Official CASACERAM logo badge in top-right of header
        runCatching {
            val logoBmp = android.graphics.BitmapFactory.decodeResource(
                context.resources,
                com.example.R.drawable.img_casaceram_minimal_logo
            )
            if (logoBmp != null) {
                val badgeRect = RectF(width - margin - 108f, 24f, width - margin, 94f)
                bgPaint.color = Color.WHITE
                canvas.drawRoundRect(badgeRect, 12f, 12f, bgPaint)
                strokePaint.color = Color.parseColor("#F0B429")
                strokePaint.strokeWidth = 2f
                canvas.drawRoundRect(badgeRect, 12f, 12f, strokePaint)
                val destRect = RectF(badgeRect.left + 6f, badgeRect.top + 4f, badgeRect.right - 6f, badgeRect.bottom - 4f)
                canvas.drawBitmap(logoBmp, null, destRect, Paint(Paint.FILTER_BITMAP_FLAG))
                logoBmp.recycle()
            }
        }

        // Store title
        textPaint.color = Color.parseColor("#F7CA5C")
        textPaint.textSize = 40f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(
            "${storeInfo.nom.ifBlank { "CASACERAM" }.uppercase(Locale.ROOT)}  •  ARTICLES ZÉRO",
            margin,
            74f,
            textPaint
        )

        // Alert badge
        val alertRect = RectF(margin, 106f, width - margin, 168f)
        bgPaint.color = Color.parseColor("#3B0A16")
        canvas.drawRoundRect(alertRect, 14f, 14f, bgPaint)
        strokePaint.color = Color.parseColor("#FB7185")
        strokePaint.strokeWidth = 2.5f
        canvas.drawRoundRect(alertRect, 14f, 14f, strokePaint)

        textPaint.color = Color.parseColor("#FDA4AF")
        textPaint.textSize = 27f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(
            "STOCK ZÉRO — NE PAS VENDRE CES ARTICLES (INFO ÉQUIPE)",
            margin + 22f,
            144f,
            textPaint
        )

        // Date & count line
        val nowStr = SimpleDateFormat("dd/MM/yyyy  HH:mm", Locale.FRANCE).format(Date())
        textPaint.color = Color.parseColor("#94A3B8")
        textPaint.textSize = 24f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("Date : $nowStr", margin, 208f, textPaint)

        val countLabel = "${products.size} article(s) signalé(s)"
        textPaint.color = Color.parseColor("#FBBF24")
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val countW = textPaint.measureText(countLabel)
        canvas.drawText(countLabel, width - margin - countW, 208f, textPaint)

        var y = headerHeight + 24f

        grouped.forEach { (usineName, items) ->
            // Usine section pill
            val grpRect = RectF(margin, y, width - margin, y + groupHeaderHeight - 10f)
            bgPaint.color = Color.parseColor("#172554")
            canvas.drawRoundRect(grpRect, 12f, 12f, bgPaint)
            strokePaint.color = Color.parseColor("#38BDF8")
            strokePaint.strokeWidth = 1.8f
            canvas.drawRoundRect(grpRect, 12f, 12f, strokePaint)

            textPaint.color = Color.parseColor("#7DD3FC")
            textPaint.textSize = 28f
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("USINE : $usineName (${items.size})", margin + 20f, y + 37f, textPaint)

            y += groupHeaderHeight

            items.forEachIndexed { idx, prod ->
                val rowRect = RectF(margin, y, width - margin, y + rowHeight - 10f)
                bgPaint.color = if (idx % 2 == 0) Color.parseColor("#111827") else Color.parseColor("#162033")
                canvas.drawRoundRect(rowRect, 12f, 12f, bgPaint)
                strokePaint.color = Color.parseColor("#334155")
                strokePaint.strokeWidth = 1.2f
                canvas.drawRoundRect(rowRect, 12f, 12f, strokePaint)

                // Color swatch dot
                val swatchColor = runCatching {
                    Color.parseColor(prod.color.trim().ifBlank { "#94A3B8" })
                }.getOrDefault(Color.parseColor("#94A3B8"))
                bgPaint.color = swatchColor
                canvas.drawCircle(margin + 32f, y + (rowHeight - 10f) / 2f, 16f, bgPaint)
                strokePaint.color = Color.parseColor("#E2E8F0")
                strokePaint.strokeWidth = 1.5f
                canvas.drawCircle(margin + 32f, y + (rowHeight - 10f) / 2f, 16f, strokePaint)

                // Model name
                val dimStr = formatDimensionSlash(prod.dimension).ifBlank { "-" }
                textPaint.color = Color.parseColor("#F8FAFC")
                textPaint.textSize = 27f
                textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                val maxNameChars = 34
                val cleanName = prod.name.trim().let {
                    if (it.length > maxNameChars) it.take(maxNameChars - 1) + "…" else it
                }
                canvas.drawText(cleanName, margin + 66f, y + 36f, textPaint)

                // Subtitle: color + finition + choix
                val finStr = formatFinitionLabel(prod.finition)
                val subParts = listOf(
                    prod.colorName.trim(),
                    finStr,
                    prod.choix.takeIf { it.equals("CC", ignoreCase = true) || it.contains("2", ignoreCase = true) }.orEmpty()
                ).filter { it.isNotBlank() }
                val subText = if (subParts.isEmpty()) "Rupture signalée" else subParts.joinToString(" • ")
                textPaint.color = Color.parseColor("#94A3B8")
                textPaint.textSize = 21f
                textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                canvas.drawText(subText.take(46), margin + 66f, y + 64f, textPaint)

                // Right Dimension pill + "ZÉRO" pill
                val zeroPillW = 112f
                val zeroRect = RectF(width - margin - zeroPillW - 12f, y + 18f, width - margin - 12f, y + 58f)
                bgPaint.color = Color.parseColor("#9F1239")
                canvas.drawRoundRect(zeroRect, 10f, 10f, bgPaint)
                textPaint.color = Color.WHITE
                textPaint.textSize = 22f
                textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                val zLabel = "ZÉRO"
                val zW = textPaint.measureText(zLabel)
                canvas.drawText(zLabel, zeroRect.centerX() - zW / 2f, zeroRect.centerY() + 8f, textPaint)

                textPaint.textSize = 23f
                val dimW = (textPaint.measureText(dimStr) + 28f).coerceAtLeast(100f)
                val dimRect = RectF(zeroRect.left - dimW - 12f, y + 18f, zeroRect.left - 12f, y + 58f)
                bgPaint.color = Color.parseColor("#0F172A")
                canvas.drawRoundRect(dimRect, 10f, 10f, bgPaint)
                strokePaint.color = Color.parseColor("#F59E0B")
                strokePaint.strokeWidth = 1.6f
                canvas.drawRoundRect(dimRect, 10f, 10f, strokePaint)
                textPaint.color = Color.parseColor("#FCD34D")
                val dTextW = textPaint.measureText(dimStr)
                canvas.drawText(dimStr, dimRect.centerX() - dTextW / 2f, dimRect.centerY() + 8f, textPaint)

                y += rowHeight
            }
            y += 18f
        }

        // Footer
        textPaint.color = Color.parseColor("#64748B")
        textPaint.textSize = 21f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val footer = "Liste informative interne — ${storeInfo.nom.ifBlank { "CASACERAM" }} • ${storeInfo.tel}"
        canvas.drawText(footer, margin, bitmapHeight - 36f, textPaint)

        val dateSlug = SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(Date())
        val fileName = "Articles_Zero_$dateSlug.png"

        val shareDir = File(context.filesDir, "invoices_photo").apply { mkdirs() }
        val shareFile = File(shareDir, fileName)
        FileOutputStream(shareFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
        }

        val (savedDisplay, mediaUri) = saveToDownloads(context, bitmap, fileName)
        bitmap.recycle()

        return ZeroStockExportResult(
            shareFile = shareFile,
            savedDisplayPath = savedDisplay,
            mediaStoreUri = mediaUri
        )
    }

    private fun saveToDownloads(context: Context, bitmap: Bitmap, fileName: String): Pair<String, android.net.Uri?> {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "image/png")
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/CASACERAM")
                }
                val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                    }
                    "Téléchargements/CASACERAM/$fileName" to uri
                } else {
                    fileName to null
                }
            } else {
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "CASACERAM"
                ).apply { mkdirs() }
                val dest = File(dir, fileName)
                FileOutputStream(dest).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
                }
                dest.absolutePath to null
            }
        }.getOrDefault(fileName to null)
    }

    fun sharePngToWhatsApp(
        context: Context,
        file: File,
        count: Int,
        fallbackUri: android.net.Uri? = null
    ) {
        val canonical = runCatching { file.canonicalFile }.getOrDefault(file)
        val uri = runCatching {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", canonical)
        }.getOrElse {
            fallbackUri ?: throw it
        }
        val caption = "⚠️ LISTE ARTICLES ZÉRO ($count article(s)) — NE PAS VENDRE (Info Équipe)"
        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            clipData = android.content.ClipData.newRawUri("Articles Zéro", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val pm = context.packageManager
        val waPackage = listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull { pkg ->
            runCatching { pm.getPackageInfo(pkg, 0) }.isSuccess
        }
        if (waPackage != null) {
            runCatching {
                context.grantUriPermission(waPackage, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            baseIntent.setPackage(waPackage)
            runCatching {
                context.startActivity(baseIntent)
            }.onFailure {
                val chooser = Intent.createChooser(baseIntent.apply { setPackage(null) }, "Partager Photo Articles Zéro")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                context.startActivity(chooser)
            }
        } else {
            val chooser = Intent.createChooser(baseIntent, "Partager Photo Articles Zéro")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(chooser)
        }
    }
}

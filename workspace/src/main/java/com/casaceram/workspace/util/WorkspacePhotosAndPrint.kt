package com.casaceram.workspace.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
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
import androidx.core.content.FileProvider
import com.casaceram.workspace.data.*
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max

enum class PhotoFolder(val dirName: String) {
  CAISSE("bon_achat_photos"),
  CLIENTS("client_bon_photos"),
  FOURNISSEURS("chargement_photos")
}

object WorkspacePhotoStore {
  fun authority(context: Context): String = "${context.packageName}.fileprovider"

  fun createTempCameraCapture(context: Context, folder: PhotoFolder): Pair<File, Uri> {
    val dir = File(context.filesDir, folder.dirName).apply { mkdirs() }
    val file = File(dir, "cap_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
    val uri = FileProvider.getUriForFile(context, authority(context), file)
    return file to uri
  }

  fun importAndCompressFromUri(context: Context, uri: Uri, folder: PhotoFolder): String? {
    return runCatching {
      val dir = File(context.filesDir, folder.dirName).apply { mkdirs() }
      val dest = File(dir, "doc_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
      val bmp = decodeScaledBitmapFromUri(context, uri, 1600) ?: return null
      FileOutputStream(dest).use { out ->
        bmp.compress(Bitmap.CompressFormat.JPEG, 84, out)
      }
      bmp.recycle()
      dest.absolutePath
    }.getOrNull()
  }

  fun normalizeCapturedFile(file: File): String? {
    if (!file.exists() || file.length() == 0L) {
      file.delete()
      return null
    }
    return runCatching {
      val bmp = decodeScaledBitmapFromFile(file, 1600) ?: return file.absolutePath
      FileOutputStream(file).use { out ->
        bmp.compress(Bitmap.CompressFormat.JPEG, 84, out)
      }
      bmp.recycle()
      file.absolutePath
    }.getOrDefault(file.absolutePath)
  }

  fun loadThumbnail(path: String, maxSize: Int = 520): Bitmap? {
    if (path.isBlank()) return null
    val f = File(path)
    if (!f.exists() || f.length() == 0L) return null
    return runCatching { decodeScaledBitmapFromFile(f, maxSize) }.getOrNull()
  }

  fun deleteOwnedPhoto(context: Context, path: String) {
    if (path.isBlank()) return
    runCatching {
      val file = File(path).canonicalFile
      val root = context.filesDir.canonicalFile
      if (file.path.startsWith(root.path) && file.exists()) {
        file.delete()
      }
    }
  }

  private fun decodeScaledBitmapFromFile(file: File, maxDim: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(file.absolutePath, bounds)
    val sample = computeSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    val raw = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
    val orientation = runCatching {
      ExifInterface(file.absolutePath).getAttributeInt(
        ExifInterface.TAG_ORIENTATION,
        ExifInterface.ORIENTATION_NORMAL
      )
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    return rotateIfNeeded(raw, orientation)
  }

  private fun decodeScaledBitmapFromUri(context: Context, uri: Uri, maxDim: Int): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    val sample = computeSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    val raw = context.contentResolver.openInputStream(uri)?.use {
      BitmapFactory.decodeStream(it, null, opts)
    } ?: return null
    val orientation = runCatching {
      context.contentResolver.openInputStream(uri)?.use {
        ExifInterface(it).getAttributeInt(
          ExifInterface.TAG_ORIENTATION,
          ExifInterface.ORIENTATION_NORMAL
        )
      } ?: ExifInterface.ORIENTATION_NORMAL
    }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    return rotateIfNeeded(raw, orientation)
  }

  private fun computeSampleSize(w: Int, h: Int, maxDim: Int): Int {
    if (w <= 0 || h <= 0) return 1
    var s = 1
    while (max(w / s, h / s) > maxDim) s *= 2
    return s
  }

  private fun rotateIfNeeded(bmp: Bitmap, orientation: Int): Bitmap {
    val deg = when (orientation) {
      ExifInterface.ORIENTATION_ROTATE_90 -> 90f
      ExifInterface.ORIENTATION_ROTATE_180 -> 180f
      ExifInterface.ORIENTATION_ROTATE_270 -> 270f
      else -> 0f
    }
    if (deg == 0f) return bmp
    val m = Matrix().apply { postRotate(deg) }
    val rotated = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
    if (rotated != bmp) bmp.recycle()
    return rotated
  }
}

// ── Phone Dialer & File Backup Mirror ───────────────────────────────────────

object WorkspaceSystemActions {
  fun dialPhone(context: Context, phone: String): Boolean {
    val clean = phone.trim()
    if (clean.isBlank()) return false
    return runCatching {
      val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      context.startActivity(intent)
      true
    }.getOrDefault(false)
  }

  fun saveAndShareBackupJson(context: Context, json: String): Pair<File, Boolean> {
    val dir = File(context.filesDir, "workspace_backups").apply { mkdirs() }
    val stamp = SimpleDateFormat("yyyy-MM-dd_HHmm", Locale.US).format(Date())
    val fileName = "Workspace_Backup_$stamp.json"
    val file = File(dir, fileName)
    file.writeText(json, Charsets.UTF_8)
    mirrorToDownloads(context, file, fileName, "application/json")
    val uri = FileProvider.getUriForFile(context, WorkspacePhotoStore.authority(context), file)
    val share = Intent(Intent.ACTION_SEND).apply {
      type = "application/json"
      putExtra(Intent.EXTRA_STREAM, uri)
      putExtra(Intent.EXTRA_SUBJECT, fileName)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val launched = runCatching {
      context.startActivity(Intent.createChooser(share, "Exporter la sauvegarde Workspace").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
      true
    }.getOrDefault(false)
    return file to launched
  }

  fun mirrorToDownloads(context: Context, sourceFile: File, displayName: String, mimeType: String) {
    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val values = ContentValues().apply {
          put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
          put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
          put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Workspace")
        }
        val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return
        context.contentResolver.openOutputStream(uri)?.use { out ->
          FileInputStream(sourceFile).use { it.copyTo(out) }
        }
      }
    }
  }
}

// ── Native Android PrintManager Adapter Helper ──────────────────────────────

private class PdfFilePrintAdapter(
  private val pdfFile: File,
  private val jobName: String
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
    val info = PrintDocumentInfo.Builder(jobName)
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
    runCatching {
      FileInputStream(pdfFile).use { input ->
        FileOutputStream(destination.fileDescriptor).use { output ->
          input.copyTo(output)
        }
      }
      callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
    }.onFailure { err ->
      callback.onWriteFailed(err.message ?: "Erreur d'impression")
    }
  }
}

// ── Caisse Print Manager (A4 & 80mm — NO WhatsApp) ──────────────────────────

object CaissePrintManager {
  fun printPeriodReport(
    context: Context,
    report: PeriodCaisseReport,
    settings: WorkspaceSettings,
    storesById: Map<String, StoreInfo>,
    thermal80mm: Boolean
  ): Boolean = runCatching {
    val file = File(context.cacheDir, "caisse_report_${System.currentTimeMillis()}.pdf")
    val doc = PdfDocument()
    val pageW = if (thermal80mm) 226 else 595
    val pageH = if (thermal80mm) (420 + report.bons.size * 24 + report.adjustments.size * 22).coerceAtLeast(460) else 842
    val margin = if (thermal80mm) 12f else 36f
    val contentW = pageW - margin * 2f

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#252A2C")
      textSize = if (thermal80mm) 11f else 18f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#252A2C")
      textSize = if (thermal80mm) 8.5f else 11f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#3E4548")
      textSize = if (thermal80mm) 8f else 10f
    }
    val linePaint = Paint().apply {
      color = Color.parseColor("#BCB5A7")
      strokeWidth = 1f
    }

    var pageNum = 1
    var page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
    var canvas = page.canvas
    var y = margin + 12f

    fun ensureSpace(needed: Float) {
      if (!thermal80mm && y + needed > pageH - margin) {
        doc.finishPage(page)
        pageNum++
        page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
        canvas = page.canvas
        y = margin + 16f
      }
    }

    canvas.drawText(settings.companyName.uppercase(Locale.FRENCH), margin, y, titlePaint)
    y += if (thermal80mm) 14f else 20f
    val periodLabel = if (report.startKey == report.endKey) {
      "Caisse du ${DateKeyUtils.formatFrenchShort(report.startKey)}"
    } else {
      "Caisse ${report.period.label}: ${DateKeyUtils.formatFrenchShort(report.startKey)} → ${DateKeyUtils.formatFrenchShort(report.endKey)}"
    }
    canvas.drawText("$periodLabel • ${report.storeName}", margin, y, boldPaint)
    y += if (thermal80mm) 12f else 16f
    val deliveryLine = if (report.allItemsDelivered) {
      "Statut livraison : TOUTE LA MARCHANDISE LIVRÉE ✓"
    } else {
      "Attention : ${report.incompleteBonsCount} bon(s) incomplet(s) / manquant(s)"
    }
    canvas.drawText(deliveryLine, margin, y, bodyPaint)
    y += 10f
    canvas.drawLine(margin, y, margin + contentW, y, linePaint)
    y += 14f

    // Summary Box
    canvas.drawText("Total Bons (${report.bons.size}) : ${formatDa(report.bonsTotal)}", margin, y, bodyPaint)
    y += if (thermal80mm) 12f else 15f
    canvas.drawText("Ajouts Caisse (+) : ${formatDa(report.additionsTotal)}", margin, y, bodyPaint)
    y += if (thermal80mm) 12f else 15f
    canvas.drawText("Retraits / Remboursements (-) : ${formatDa(report.subtractionsTotal)}", margin, y, bodyPaint)
    y += if (thermal80mm) 13f else 17f
    canvas.drawText("CAISSE NETTE : ${formatDa(report.netCaisse)}", margin, y, boldPaint)
    y += 10f
    canvas.drawLine(margin, y, margin + contentW, y, linePaint)
    y += 14f

    if (report.perStore.size > 1) {
      canvas.drawText("Détail par Showroom", margin, y, boldPaint)
      y += if (thermal80mm) 12f else 15f
      report.perStore.forEach { sb ->
        ensureSpace(16f)
        canvas.drawText(
          "${sb.store.name} (${sb.bonsCount} bons) : ${formatDa(sb.netCaisse)}",
          margin,
          y,
          bodyPaint
        )
        y += if (thermal80mm) 11f else 14f
      }
      y += 4f
      canvas.drawLine(margin, y, margin + contentW, y, linePaint)
      y += 14f
    }

    canvas.drawText("Bons d'Achat (${report.bons.size})", margin, y, boldPaint)
    y += if (thermal80mm) 12f else 15f
    report.bons.forEach { b ->
      ensureSpace(26f)
      val storeTag = storesById[b.storeId]?.name?.take(12) ?: ""
      val ref = b.bonRef.ifBlank { b.clientName.ifBlank { "Bon" } }
      val flag = if (b.hasDeliveryIssue) " [MANQUANT]" else ""
      canvas.drawText(
        "${DateKeyUtils.formatFrenchShort(b.bonDate)} • $storeTag • $ref$flag",
        margin,
        y,
        bodyPaint
      )
      y += if (thermal80mm) 10f else 13f
      val extra = buildString {
        append("Montant: ${formatDa(b.amount)}")
        if (b.isDeferredPickup) append(" • Retrait: ${DateKeyUtils.formatFrenchShort(b.pickupDate)}")
        if (b.note.isNotBlank()) append(" • ${b.note.take(40)}")
      }
      canvas.drawText(extra, margin + 6f, y, bodyPaint)
      y += if (thermal80mm) 12f else 15f
    }

    if (report.adjustments.isNotEmpty()) {
      ensureSpace(24f)
      canvas.drawLine(margin, y, margin + contentW, y, linePaint)
      y += 14f
      canvas.drawText("Ajustements Caisse (${report.adjustments.size})", margin, y, boldPaint)
      y += if (thermal80mm) 12f else 15f
      report.adjustments.forEach { a ->
        ensureSpace(20f)
        val sign = if (a.direction == AdjustmentDirection.ADD) "+" else "-"
        val noteSuffix = if (a.note.isNotBlank()) " — ${a.note.take(36)}" else ""
        canvas.drawText(
          "${DateKeyUtils.formatFrenchShort(a.dateKey)} • ${a.reason} ($sign${formatDa(a.amount)})$noteSuffix",
          margin,
          y,
          bodyPaint
        )
        y += if (thermal80mm) 12f else 14f
      }
    }

    doc.finishPage(page)
    FileOutputStream(file).use { doc.writeTo(it) }
    doc.close()

    val pm = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
    val attrs = PrintAttributes.Builder()
      .setMediaSize(if (thermal80mm) PrintAttributes.MediaSize.ISO_A7 else PrintAttributes.MediaSize.ISO_A4)
      .setColorMode(PrintAttributes.COLOR_MODE_MONOCHROME)
      .build()
    pm.print("Workspace_Caisse_${report.startKey}", PdfFilePrintAdapter(file, "Caisse_${report.startKey}.pdf"), attrs)
    true
  }.getOrDefault(false)
}

// ── Clients Print Manager (Receipt 80mm/A5/A4 & Statement A4 — NO WhatsApp) ─

object ClientPrintManager {
  fun printOperationReceipt(
    context: Context,
    summary: ClientOperationSummary,
    settings: WorkspaceSettings,
    paper: ReceiptPaperFormat = settings.clientPaperFormat
  ): Boolean = runCatching {
    val file = File(context.cacheDir, "client_receipt_${System.currentTimeMillis()}.pdf")
    val doc = PdfDocument()
    val (pageW, pageH) = when (paper) {
      ReceiptPaperFormat.THERMAL_80MM -> 226 to 400
      ReceiptPaperFormat.A5 -> 420 to 595
      ReceiptPaperFormat.A4 -> 595 to 842
    }
    val margin = if (paper == ReceiptPaperFormat.THERMAL_80MM) 12f else 32f
    val page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, 1).create())
    val c = page.canvas

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#252A2C")
      textSize = if (paper == ReceiptPaperFormat.THERMAL_80MM) 11f else 17f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#252A2C")
      textSize = if (paper == ReceiptPaperFormat.THERMAL_80MM) 8.5f else 12f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#3E4548")
      textSize = if (paper == ReceiptPaperFormat.THERMAL_80MM) 8f else 11f
    }
    val linePaint = Paint().apply {
      color = Color.parseColor("#BCB5A7")
      strokeWidth = 1f
    }

    var y = margin + 14f
    val step = if (paper == ReceiptPaperFormat.THERMAL_80MM) 13f else 18f

    c.drawText(settings.companyName.uppercase(Locale.FRENCH), margin, y, titlePaint)
    y += step
    if (settings.companyPhone.isNotBlank()) {
      c.drawText("Tél : ${settings.companyPhone}", margin, y, bodyPaint)
      y += step
    }
    val opTitle = if (summary.movement.type == "versement") "REÇU DE VERSEMENT / AVANCE" else "BON MARCHANDISE CRÉDIT"
    c.drawText(opTitle, margin, y, boldPaint)
    y += step - 2f
    c.drawLine(margin, y, pageW - margin, y, linePaint)
    y += step

    c.drawText("Client : ${summary.client.nom}", margin, y, boldPaint)
    y += step
    if (summary.client.chantierOuProjet.isNotBlank()) {
      c.drawText("Chantier : ${summary.client.chantierOuProjet}", margin, y, bodyPaint)
      y += step
    }
    c.drawText("Date : ${formatShortDate(summary.movement.createdAt)}", margin, y, bodyPaint)
    y += step
    if (summary.movement.bonRef.isNotBlank()) {
      c.drawText("Réf Bon : ${summary.movement.bonRef}", margin, y, bodyPaint)
      y += step
    }
    c.drawLine(margin, y, pageW - margin, y, linePaint)
    y += step

    c.drawText("Ancien Solde : ${formatClientSoldeLabel(summary.previousSolde)}", margin, y, bodyPaint)
    y += step
    val amtLabel = if (summary.movement.type == "versement") "Montant Versé" else "Montant Bon"
    c.drawText("$amtLabel : ${formatDa(summary.movement.amount)}", margin, y, boldPaint)
    y += step
    if (summary.movement.type == "marchandise" && summary.movement.paidNow > 0.0) {
      c.drawText("Payé comptant : ${formatDa(summary.movement.paidNow)}", margin, y, bodyPaint)
      y += step
    }
    if (summary.movement.note.isNotBlank()) {
      c.drawText("Note : ${summary.movement.note.take(46)}", margin, y, bodyPaint)
      y += step
    }
    c.drawLine(margin, y, pageW - margin, y, linePaint)
    y += step + 2f
    c.drawText("NOUVEAU SOLDE : ${formatClientSoldeLabel(summary.newSolde)}", margin, y, boldPaint)

    doc.finishPage(page)
    FileOutputStream(file).use { doc.writeTo(it) }
    doc.close()

    val pm = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
    val media = when (paper) {
      ReceiptPaperFormat.THERMAL_80MM -> PrintAttributes.MediaSize.ISO_A7
      ReceiptPaperFormat.A5 -> PrintAttributes.MediaSize.ISO_A5
      ReceiptPaperFormat.A4 -> PrintAttributes.MediaSize.ISO_A4
    }
    pm.print(
      "Recu_${summary.client.nom}",
      PdfFilePrintAdapter(file, "Recu_${summary.client.nom}.pdf"),
      PrintAttributes.Builder().setMediaSize(media).build()
    )
    true
  }.getOrDefault(false)

  fun printClientStatementA4(
    context: Context,
    client: CreditClient,
    ledger: List<ClientMovementWithBalance>,
    settings: WorkspaceSettings
  ): Boolean = runCatching {
    val file = File(context.cacheDir, "client_statement_${System.currentTimeMillis()}.pdf")
    val doc = PdfDocument()
    val pageW = 595
    val pageH = 842
    val margin = 36f

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#252A2C")
      textSize = 18f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#252A2C")
      textSize = 11f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#3E4548")
      textSize = 10f
    }
    val linePaint = Paint().apply {
      color = Color.parseColor("#BCB5A7")
      strokeWidth = 1f
    }

    var pageNum = 1
    var page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
    var c = page.canvas
    var y = margin + 16f

    c.drawText("${settings.companyName.uppercase(Locale.FRENCH)} — RELEVÉ CLIENT", margin, y, titlePaint)
    y += 22f
    c.drawText("Client : ${client.nom} ${if (client.chantierOuProjet.isNotBlank()) "• ${client.chantierOuProjet}" else ""}", margin, y, boldPaint)
    y += 16f
    c.drawText("Solde Actuel : ${formatClientSoldeLabel(client.soldeCredit)}   |   Total Marchandise : ${formatDa(client.totalMarchandise)}", margin, y, bodyPaint)
    y += 12f
    c.drawLine(margin, y, pageW - margin, y, linePaint)
    y += 18f

    ledger.reversed().forEach { row ->
      if (y > pageH - margin - 26f) {
        doc.finishPage(page)
        pageNum++
        page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
        c = page.canvas
        y = margin + 18f
      }
      val typeLbl = if (row.movement.type == "versement") "Versement (+)" else "Bon Marchandise"
      val ref = if (row.movement.bonRef.isNotBlank()) " [${row.movement.bonRef}]" else ""
      c.drawText(
        "${formatShortDate(row.movement.createdAt)} • $typeLbl$ref : ${formatDa(row.movement.amount)}",
        margin,
        y,
        boldPaint
      )
      y += 14f
      val extra = buildString {
        if (row.movement.paidNow > 0) append("Payé: ${formatDa(row.movement.paidNow)} • ")
        append("Solde après: ${formatClientSoldeLabel(row.balanceAfter)}")
        if (row.movement.note.isNotBlank()) append(" • ${row.movement.note.take(40)}")
      }
      c.drawText(extra, margin + 8f, y, bodyPaint)
      y += 17f
    }

    doc.finishPage(page)
    FileOutputStream(file).use { doc.writeTo(it) }
    doc.close()

    val pm = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
    pm.print(
      "Releve_${client.nom}",
      PdfFilePrintAdapter(file, "Releve_${client.nom}.pdf"),
      PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build()
    )
    true
  }.getOrDefault(false)

  fun formatClientSoldeLabel(solde: Double): String = when {
    solde > 0.005 -> "Crédit dû ${formatDa(solde)}"
    solde < -0.005 -> "Avance client ${formatDa(abs(solde))}"
    else -> "Soldé (0 DA)"
  }
}

// ── Fournisseurs PDF Statement, PNG Receipt, & WhatsApp Share ───────────────

object SupplierExportManager {
  fun generateCumulativePdf(
    context: Context,
    supplier: Supplier,
    ledger: List<SupplierMovementWithBalance>,
    settings: WorkspaceSettings
  ): File? = runCatching {
    val dir = File(context.filesDir, "supplier_statements").apply { mkdirs() }
    val safeName = supplier.nom.replace(Regex("[^A-Za-z0-9_-]"), "_").take(24)
    val fileName = "Releve_${safeName}_${DateKeyUtils.todayKey()}.pdf"
    val file = File(dir, fileName)

    val doc = PdfDocument()
    val pageW = 595
    val pageH = 842
    val margin = 36f

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#2E4A52")
      textSize = 18f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#252A2C")
      textSize = 11f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#454C4F")
      textSize = 10f
    }
    val linePaint = Paint().apply {
      color = Color.parseColor("#BCB5A7")
      strokeWidth = 1f
    }

    var pageNum = 1
    var page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
    var c = page.canvas
    var y = margin + 16f

    c.drawText("${settings.companyName.uppercase(Locale.FRENCH)} — RELEVÉ FOURNISSEUR", margin, y, titlePaint)
    y += 22f
    val factoryLine = if (supplier.usineRepresentee.isNotBlank()) " • Usine : ${supplier.usineRepresentee}" else ""
    c.drawText("Fournisseur : ${supplier.nom}$factoryLine", margin, y, boldPaint)
    y += 16f
    val soldeStr = formatSupplierDetteLabel(supplier.soldeDette)
    c.drawText("Situation actuelle : $soldeStr  |  Total Achats : ${formatDa(supplier.totalAchats)}", margin, y, bodyPaint)
    y += 12f
    c.drawLine(margin, y, pageW - margin, y, linePaint)
    y += 18f

    ledger.reversed().forEach { row ->
      if (y > pageH - margin - 28f) {
        doc.finishPage(page)
        pageNum++
        page = doc.startPage(PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create())
        c = page.canvas
        y = margin + 18f
      }
      val op = if (row.movement.type == "versement") "Versement (+)" else "Chargement / Facture"
      val ref = if (row.movement.reference.isNotBlank()) " [${row.movement.reference}]" else ""
      c.drawText("${formatShortDate(row.movement.createdAt)} • $op$ref : ${formatDa(row.movement.amount)}", margin, y, boldPaint)
      y += 14f
      val extra = buildString {
        if (row.movement.paidNow > 0) append("Versé sur place: ${formatDa(row.movement.paidNow)} • ")
        append("Solde après: ${formatSupplierDetteLabel(row.balanceAfter)}")
        if (row.movement.note.isNotBlank()) append(" • ${row.movement.note.take(40)}")
      }
      c.drawText(extra, margin + 8f, y, bodyPaint)
      y += 17f
    }

    doc.finishPage(page)
    FileOutputStream(file).use { doc.writeTo(it) }
    doc.close()
    WorkspaceSystemActions.mirrorToDownloads(context, file, fileName, "application/pdf")
    file
  }.getOrNull()

  fun generateReceiptPng(
    context: Context,
    receipt: SupplierOperationReceipt,
    settings: WorkspaceSettings
  ): File? = runCatching {
    val dir = File(context.filesDir, "supplier_statements").apply { mkdirs() }
    val file = File(dir, "recu_fournisseur_${System.currentTimeMillis()}.png")

    val w = 780
    val h = 620
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    // Warm Travertine stone receipt background (not harsh white)
    c.drawColor(Color.parseColor("#EAE6DE"))

    val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2E4A52") }
    c.drawRect(0f, 0f, w.toFloat(), 110f, headerPaint)

    val hText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#ECE8DF")
      textSize = 28f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val subText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#D8B06A")
      textSize = 18f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#5A6164")
      textSize = 20f
    }
    val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.parseColor("#252A2C")
      textSize = 22f
      typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#DFDBD2") }

    c.drawText(settings.companyName.uppercase(Locale.FRENCH), 32f, 52f, hText)
    val opType = if (receipt.movement.type == "versement") "REÇU DE VERSEMENT FOURNISSEUR" else "BON DE CHARGEMENT / FACTURE"
    c.drawText(opType, 32f, 86f, subText)

    var y = 160f
    c.drawText("Fournisseur", 32f, y, labelPaint)
    c.drawText(receipt.supplier.nom, 260f, y, valPaint)
    y += 42f
    if (receipt.supplier.usineRepresentee.isNotBlank()) {
      c.drawText("Usine", 32f, y, labelPaint)
      c.drawText(receipt.supplier.usineRepresentee, 260f, y, valPaint)
      y += 42f
    }
    c.drawText("Date", 32f, y, labelPaint)
    c.drawText(formatShortDate(receipt.movement.createdAt), 260f, y, valPaint)
    y += 42f
    if (receipt.movement.reference.isNotBlank()) {
      c.drawText("Référence BL", 32f, y, labelPaint)
      c.drawText(receipt.movement.reference, 260f, y, valPaint)
      y += 42f
    }
    c.drawRoundRect(RectF(28f, y - 10f, w - 28f, y + 180f), 18f, 18f, cardPaint)
    y += 32f
    c.drawText("Ancien Solde :", 48f, y, labelPaint)
    c.drawText(formatSupplierDetteLabel(receipt.previousDette), 300f, y, valPaint)
    y += 44f
    c.drawText("Montant :", 48f, y, labelPaint)
    c.drawText(formatDa(receipt.movement.amount), 300f, y, valPaint)
    y += 44f
    if (receipt.movement.paidNow > 0.0) {
      c.drawText("Versé comptant :", 48f, y, labelPaint)
      c.drawText(formatDa(receipt.movement.paidNow), 300f, y, valPaint)
      y += 44f
    }
    c.drawText("Nouveau Solde :", 48f, y, labelPaint)
    c.drawText(formatSupplierDetteLabel(receipt.newDette), 300f, y, valPaint)

    FileOutputStream(file).use { out ->
      bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
    }
    bmp.recycle()
    file
  }.getOrNull()

  fun shareFileViaWhatsAppOrChooser(
    context: Context,
    file: File,
    mimeType: String,
    caption: String,
    targetPhone: String?
  ): Boolean {
    val uri = FileProvider.getUriForFile(context, WorkspacePhotoStore.authority(context), file)
    val digits = targetPhone?.let { toDzWhatsAppDigits(it) }
    val waPackages = listOf("com.whatsapp.w4b", "com.whatsapp")
    for (pkg in waPackages) {
      val intent = Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        setPackage(pkg)
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, caption)
        if (!digits.isNullOrBlank()) {
          putExtra("jid", "$digits@s.whatsapp.net")
        }
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      if (intent.resolveActivity(context.packageManager) != null) {
        return runCatching {
          context.startActivity(intent)
          true
        }.getOrDefault(false)
      }
    }
    val chooser = Intent(Intent.ACTION_SEND).apply {
      type = mimeType
      putExtra(Intent.EXTRA_STREAM, uri)
      putExtra(Intent.EXTRA_TEXT, caption)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching {
      context.startActivity(Intent.createChooser(chooser, "Partager document fournisseur").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
      true
    }.getOrDefault(false)
  }

  fun formatSupplierDetteLabel(dette: Double): String = when {
    dette > 0.005 -> "Dette ${formatDa(dette)}"
    dette < -0.005 -> "Avance ${formatDa(abs(dette))}"
    else -> "Soldé (0 DA)"
  }
}

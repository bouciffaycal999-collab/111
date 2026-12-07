package com.casaceram.workspace.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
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

  fun launchPdfPrint(
    context: Context,
    pdfFile: File,
    jobName: String,
    mediaSize: PrintAttributes.MediaSize,
    monochrome: Boolean = false
  ) {
    val pm = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
    val attrs = PrintAttributes.Builder()
      .setMediaSize(mediaSize)
      .setColorMode(if (monochrome) PrintAttributes.COLOR_MODE_MONOCHROME else PrintAttributes.COLOR_MODE_COLOR)
      .build()
    pm.print(jobName, PdfFilePrintAdapter(pdfFile, "$jobName.pdf"), attrs)
  }
}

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

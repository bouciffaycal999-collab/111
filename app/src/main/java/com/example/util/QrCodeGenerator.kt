// Casaceram POS
package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.util.LruCache
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

object QrCodeGenerator {

    private val qrCache = LruCache<String, Bitmap>(16)

    const val DEFAULT_WHATSAPP_PHONE = "0676754124"
    const val DEFAULT_DEPOT_LOCATION_URL = "https://goo.gl/maps/nv4dvTfngu8WgYKy8"

    fun getCachedQrBitmap(content: String, sizePx: Int = 320): Bitmap? {
        val clean = content.trim()
        if (clean.isBlank()) return null
        val key = "$sizePx:$clean"
        return qrCache.get(key)?.takeIf { !it.isRecycled }
    }

    /**
     * Builds a pure-B&W crisp QR Code Bitmap for the given URI/payload (with in-memory LRU cache).
     * Uses quiet zone MARGIN = 2 and ErrorCorrectionLevel.M for instant camera scanning on screens & paper.
     */
    fun generateQrBitmap(content: String, sizePx: Int = 320): Bitmap? {
        val clean = content.trim()
        if (clean.isBlank()) return null
        val cacheKey = "$sizePx:$clean"
        qrCache.get(cacheKey)?.takeIf { !it.isRecycled }?.let { return it }
        return runCatching {
            val hints = mapOf(
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 2,
                EncodeHintType.CHARACTER_SET to "UTF-8"
            )
            val matrix = QRCodeWriter().encode(clean, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val w = matrix.width
            val h = matrix.height
            val pixels = IntArray(w * h)
            for (y in 0 until h) {
                val offset = y * w
                for (x in 0 until w) {
                    pixels[offset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
                }
            }
            Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, w, 0, 0, w, h)
                qrCache.put(cacheKey, this)
            }
        }.getOrNull()
    }

    /**
     * Normalizes an Algerian / international WhatsApp phone into a `https://wa.me/...` link.
     */
    fun buildWhatsAppUrl(rawPhone: String): String {
        val digits = rawPhone.filter { it.isDigit() }
        val normalized = when {
            digits.startsWith("00") -> digits.drop(2)
            digits.startsWith("0") && digits.length == 10 -> "213${digits.drop(1)}"
            digits.length == 9 && (digits.startsWith("5") || digits.startsWith("6") || digits.startsWith("7")) -> "213$digits"
            else -> digits
        }
        return if (normalized.isNotBlank()) "https://wa.me/$normalized" else "https://wa.me/213676754124"
    }

    /**
     * Builds ONE unified scannable QR code payload (vCard 3.0) containing CASACERAM WhatsApp + both store numbers + Depot GPS location.
     */
    fun buildUnifiedDepotAndWhatsappPayload(
        storeName: String,
        mainPhone: String,
        secondPhone: String,
        depotUrl: String
    ): String {
        val cleanName = storeName.trim().ifBlank { "CASACERAM" }
        val cleanMain = mainPhone.trim().ifBlank { DEFAULT_WHATSAPP_PHONE }
        val cleanSecond = secondPhone.trim().takeIf { it.isNotBlank() && it != cleanMain }
        val waUrl = buildWhatsAppUrl(cleanMain)
        val cleanDepot = buildDepotLocationQrUrl(depotUrl)
        return buildString {
            appendLine("BEGIN:VCARD")
            appendLine("VERSION:3.0")
            appendLine("FN:$cleanName - DEPOT")
            appendLine("TEL;TYPE=CELL:$cleanMain")
            if (!cleanSecond.isNullOrBlank()) {
                appendLine("TEL;TYPE=WORK:$cleanSecond")
            }
            appendLine("URL:$waUrl")
            appendLine("URL:$cleanDepot")
            appendLine("NOTE:WhatsApp: $waUrl | Localisation Depot: $cleanDepot")
            append("END:VCARD")
        }
    }

    /**
     * Builds a pure, direct WhatsApp URL that camera/barcode scanners open immediately in WhatsApp.
     */
    fun buildWhatsAppQrUrl(rawPhone: String): String = buildWhatsAppUrl(rawPhone)

    /**
     * Builds a pure, direct Google Maps URL that camera/barcode scanners open immediately in Maps.
     */
    fun buildDepotLocationQrUrl(rawUrl: String): String {
        val clean = rawUrl.trim()
        return when {
            clean.startsWith("http://") || clean.startsWith("https://") -> clean
            clean.contains(",") && clean.all { it.isDigit() || it == '.' || it == ',' || it == '-' || it == ' ' } -> {
                val parts = clean.split(',').map { it.trim() }
                if (parts.size == 2) "https://www.google.com/maps/search/?api=1&query=${parts[0]},${parts[1]}"
                else DEFAULT_DEPOT_LOCATION_URL
            }
            clean.isNotBlank() -> "https://www.google.com/maps/search/?api=1&query=${Uri.encode(clean)}"
            else -> DEFAULT_DEPOT_LOCATION_URL
        }
    }

    /**
     * Directly opens the WhatsApp app or web interface for the specified phone number.
     */
    fun openWhatsAppDirect(context: Context, rawPhone: String, initialMessage: String = ""): Boolean {
        val base = buildWhatsAppUrl(rawPhone)
        val finalUrl = if (initialMessage.isNotBlank()) "$base?text=${Uri.encode(initialMessage)}" else base
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(finalUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    /**
     * Opens Google Maps / external maps app on the configured Depot GPS URL.
     */
    fun openDepotLocationInMaps(context: Context, depotUrl: String): Boolean {
        val url = buildDepotLocationQrUrl(depotUrl)
        val mapIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(mapIntent)
            true
        }.getOrDefault(false)
    }
}

// Casaceram POS — Customizable Invoice & Elegant Receipt Template Configurations + Customer Ledger Movement
package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject

data class InvoiceTemplateConfig(
    val paperFormat: String = "A4", // "A4" | "A5"
    val orientation: String = "portrait", // "portrait" | "landscape"
    val fontFamily: String = "sans", // "sans" | "serif" | "mono"
    val fontScale: Float = 1.0f, // 0.80f..1.25f
    val accentColorHex: String = "#111827",
    val logoVisible: Boolean = true,
    val logoPlacement: String = "left", // "left" | "center" | "right"
    val logoSizeDp: Int = 52, // 28..96
    val logoOffsetX: Int = 0, // -60..60
    val logoOffsetY: Int = 0, // -30..40
    val logoRotation: Int = 0, // -180..180
    val numberVisible: Boolean = true,
    val numberLabel: String = "FACTURE",
    val numberPlacement: String = "right", // "left" | "center" | "right"
    val numberStyle: String = "boxed", // "boxed" | "badge" | "plain"
    val numberRotation: Int = 0, // -180..180
    val headerAlign: String = "left", // "left" | "center" | "right"
    val headerRotation: Int = 0, // -45..45
    val showQrCodes: Boolean = true,
    val showSignatures: Boolean = true,
    val footerNote: String = "Marchandise vérifiée et livrée conforme. Merci pour votre confiance.",
    val watermarkText: String = "",
    val watermarkRotation: Int = -30
) {
    fun normalized(): InvoiceTemplateConfig = copy(
        paperFormat = if (paperFormat.equals("A5", ignoreCase = true)) "A5" else "A4",
        orientation = if (orientation.equals("landscape", ignoreCase = true)) "landscape" else "portrait",
        fontFamily = if (fontFamily in listOf("sans", "serif", "mono")) fontFamily else "sans",
        fontScale = fontScale.coerceIn(0.80f, 1.25f),
        accentColorHex = if (Regex("^#[0-9A-Fa-f]{6}$").matches(accentColorHex)) accentColorHex else "#111827",
        logoPlacement = if (logoPlacement in listOf("left", "center", "right")) logoPlacement else "left",
        logoSizeDp = logoSizeDp.coerceIn(28, 96),
        logoOffsetX = logoOffsetX.coerceIn(-60, 60),
        logoOffsetY = logoOffsetY.coerceIn(-30, 40),
        logoRotation = logoRotation.coerceIn(-180, 180),
        numberLabel = numberLabel.trim().ifBlank { "FACTURE" }.take(28),
        numberPlacement = if (numberPlacement in listOf("left", "center", "right")) numberPlacement else "right",
        numberStyle = if (numberStyle in listOf("boxed", "badge", "plain")) numberStyle else "boxed",
        numberRotation = numberRotation.coerceIn(-180, 180),
        headerAlign = if (headerAlign in listOf("left", "center", "right")) headerAlign else "left",
        headerRotation = headerRotation.coerceIn(-45, 45),
        watermarkRotation = watermarkRotation.coerceIn(-90, 90)
    )

    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("paperFormat", paperFormat)
        put("orientation", orientation)
        put("fontFamily", fontFamily)
        put("fontScale", fontScale.toDouble())
        put("accentColorHex", accentColorHex)
        put("logoVisible", logoVisible)
        put("logoPlacement", logoPlacement)
        put("logoSizeDp", logoSizeDp)
        put("logoOffsetX", logoOffsetX)
        put("logoOffsetY", logoOffsetY)
        put("logoRotation", logoRotation)
        put("numberVisible", numberVisible)
        put("numberLabel", numberLabel)
        put("numberPlacement", numberPlacement)
        put("numberStyle", numberStyle)
        put("numberRotation", numberRotation)
        put("headerAlign", headerAlign)
        put("headerRotation", headerRotation)
        put("showQrCodes", showQrCodes)
        put("showSignatures", showSignatures)
        put("footerNote", footerNote)
        put("watermarkText", watermarkText)
        put("watermarkRotation", watermarkRotation)
    }

    companion object {
        val PRESET_CLASSIC = InvoiceTemplateConfig()
        val PRESET_LUXURY_GOLD = InvoiceTemplateConfig(
            fontFamily = "serif",
            accentColorHex = "#B45309",
            logoPlacement = "center",
            logoSizeDp = 62,
            numberPlacement = "center",
            numberStyle = "badge",
            headerAlign = "center",
            showSignatures = true
        )
        val PRESET_COMPACT_A5 = InvoiceTemplateConfig(
            paperFormat = "A5",
            orientation = "portrait",
            fontScale = 0.92f,
            logoSizeDp = 42,
            numberStyle = "plain",
            showSignatures = false
        )
        val PRESET_LANDSCAPE_PRO = InvoiceTemplateConfig(
            paperFormat = "A5",
            orientation = "landscape",
            fontScale = 0.94f,
            accentColorHex = "#0E7490",
            logoSizeDp = 44,
            numberStyle = "boxed"
        )

        fun fromJsonObject(o: JSONObject?): InvoiceTemplateConfig {
            if (o == null) return InvoiceTemplateConfig()
            val def = InvoiceTemplateConfig()
            return InvoiceTemplateConfig(
                paperFormat = o.optString("paperFormat", def.paperFormat),
                orientation = o.optString("orientation", def.orientation),
                fontFamily = o.optString("fontFamily", def.fontFamily),
                fontScale = o.optDouble("fontScale", def.fontScale.toDouble()).toFloat(),
                accentColorHex = o.optString("accentColorHex", def.accentColorHex),
                logoVisible = o.optBoolean("logoVisible", def.logoVisible),
                logoPlacement = o.optString("logoPlacement", def.logoPlacement),
                logoSizeDp = o.optInt("logoSizeDp", def.logoSizeDp),
                logoOffsetX = o.optInt("logoOffsetX", def.logoOffsetX),
                logoOffsetY = o.optInt("logoOffsetY", def.logoOffsetY),
                logoRotation = o.optInt("logoRotation", def.logoRotation),
                numberVisible = o.optBoolean("numberVisible", def.numberVisible),
                numberLabel = o.optString("numberLabel", def.numberLabel),
                numberPlacement = o.optString("numberPlacement", def.numberPlacement),
                numberStyle = o.optString("numberStyle", def.numberStyle),
                numberRotation = o.optInt("numberRotation", def.numberRotation),
                headerAlign = o.optString("headerAlign", def.headerAlign),
                headerRotation = o.optInt("headerRotation", def.headerRotation),
                showQrCodes = o.optBoolean("showQrCodes", def.showQrCodes),
                showSignatures = o.optBoolean("showSignatures", def.showSignatures),
                footerNote = o.optString("footerNote", def.footerNote),
                watermarkText = o.optString("watermarkText", def.watermarkText),
                watermarkRotation = o.optInt("watermarkRotation", def.watermarkRotation)
            ).normalized()
        }
    }
}

data class TicketTemplateConfig(
    val paperWidthMm: Int = 80, // 80 | 58
    val stylePreset: String = "elegance", // "elegance" | "modern" | "minimal"
    val fontFamily: String = "sans", // "sans" | "serif" | "mono"
    val fontScale: Float = 1.0f, // 0.85f..1.20f
    val showLogo: Boolean = true,
    val logoSizeDp: Int = 46, // 28..76
    val logoRotation: Int = 0, // -180..180
    val headerTitle: String = "CASACERAM",
    val headerSubtitle: String = "DDS FAI DECO • CÉRAMIQUE & SANITAIRE",
    val showStoreAddress: Boolean = true,
    val showStorePhones: Boolean = true,
    val showSeller: Boolean = true,
    val showClientInfo: Boolean = true,
    val showM2Details: Boolean = true,
    val showQrCodes: Boolean = true,
    val footerMessage: String = "Merci pour votre confiance — À bientôt !",
    val extraNote: String = "Marchandise vérifiée avant départ"
) {
    fun normalized(): TicketTemplateConfig = copy(
        paperWidthMm = if (paperWidthMm <= 62) 58 else 80,
        stylePreset = if (stylePreset in listOf("elegance", "modern", "minimal")) stylePreset else "elegance",
        fontFamily = if (fontFamily in listOf("sans", "serif", "mono")) fontFamily else "sans",
        fontScale = fontScale.coerceIn(0.85f, 1.20f),
        logoSizeDp = logoSizeDp.coerceIn(28, 76),
        logoRotation = logoRotation.coerceIn(-180, 180)
    )

    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("paperWidthMm", paperWidthMm)
        put("stylePreset", stylePreset)
        put("fontFamily", fontFamily)
        put("fontScale", fontScale.toDouble())
        put("showLogo", showLogo)
        put("logoSizeDp", logoSizeDp)
        put("logoRotation", logoRotation)
        put("headerTitle", headerTitle)
        put("headerSubtitle", headerSubtitle)
        put("showStoreAddress", showStoreAddress)
        put("showStorePhones", showStorePhones)
        put("showSeller", showSeller)
        put("showClientInfo", showClientInfo)
        put("showM2Details", showM2Details)
        put("showQrCodes", showQrCodes)
        put("footerMessage", footerMessage)
        put("extraNote", extraNote)
    }

    companion object {
        val PRESET_ELEGANCE = TicketTemplateConfig(
            stylePreset = "elegance",
            fontFamily = "serif",
            showLogo = true,
            logoSizeDp = 50
        )
        val PRESET_MODERN_DARK = TicketTemplateConfig(
            stylePreset = "modern",
            fontFamily = "sans",
            showLogo = true,
            logoSizeDp = 46
        )
        val PRESET_MINIMAL = TicketTemplateConfig(
            stylePreset = "minimal",
            fontFamily = "mono",
            showLogo = true,
            logoSizeDp = 38,
            showQrCodes = false
        )

        fun fromJsonObject(o: JSONObject?): TicketTemplateConfig {
            if (o == null) return TicketTemplateConfig()
            val def = TicketTemplateConfig()
            return TicketTemplateConfig(
                paperWidthMm = o.optInt("paperWidthMm", def.paperWidthMm),
                stylePreset = o.optString("stylePreset", def.stylePreset),
                fontFamily = o.optString("fontFamily", def.fontFamily),
                fontScale = o.optDouble("fontScale", def.fontScale.toDouble()).toFloat(),
                showLogo = o.optBoolean("showLogo", def.showLogo),
                logoSizeDp = o.optInt("logoSizeDp", def.logoSizeDp),
                logoRotation = o.optInt("logoRotation", def.logoRotation),
                headerTitle = o.optString("headerTitle", def.headerTitle),
                headerSubtitle = o.optString("headerSubtitle", def.headerSubtitle),
                showStoreAddress = o.optBoolean("showStoreAddress", def.showStoreAddress),
                showStorePhones = o.optBoolean("showStorePhones", def.showStorePhones),
                showSeller = o.optBoolean("showSeller", def.showSeller),
                showClientInfo = o.optBoolean("showClientInfo", def.showClientInfo),
                showM2Details = o.optBoolean("showM2Details", def.showM2Details),
                showQrCodes = o.optBoolean("showQrCodes", def.showQrCodes),
                footerMessage = o.optString("footerMessage", def.footerMessage),
                extraNote = o.optString("extraNote", def.extraNote)
            ).normalized()
        }
    }
}

data class CustomerMovement(
    val id: String,
    val customerId: String,
    val date: String,
    val type: String, // "versement" | "dette"
    val montant: Double,
    val ancienSolde: Double,
    val nouveauSolde: Double,
    val motif: String = "",
    val auteur: String = ""
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("id", id)
        put("customerId", customerId)
        put("date", date)
        put("type", type)
        put("montant", montant)
        put("ancienSolde", ancienSolde)
        put("nouveauSolde", nouveauSolde)
        put("motif", motif)
        put("auteur", auteur)
    }

    companion object {
        fun listToJson(list: List<CustomerMovement>): String {
            val arr = JSONArray()
            list.forEach { arr.put(it.toJsonObject()) }
            return arr.toString()
        }

        fun listFromJson(raw: String?): List<CustomerMovement> {
            if (raw.isNullOrBlank()) return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        add(
                            CustomerMovement(
                                id = o.optString("id"),
                                customerId = o.optString("customerId"),
                                date = o.optString("date"),
                                type = o.optString("type", "versement"),
                                montant = o.optDouble("montant", 0.0),
                                ancienSolde = o.optDouble("ancienSolde", 0.0),
                                nouveauSolde = o.optDouble("nouveauSolde", 0.0),
                                motif = o.optString("motif", ""),
                                auteur = o.optString("auteur", "")
                            )
                        )
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}

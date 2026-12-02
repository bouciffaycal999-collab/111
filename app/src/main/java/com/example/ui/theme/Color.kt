package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// CASACERAM 1.1 — Luminous Lavender, Electric Violet & Royal Cobalt Gradient Edition
// Inspired by the signature 4-Gradient Palette:
// • #F2E6EE (Soft Lavender Porcelain Surface)
// • #FFCCF2 (Luminous Pastel Lilac-Pink Highlight)
// • #977DFF (Electric Periwinkle Violet)
// • #0033FF (Vivid Royal Cobalt Blue)
// • #0600AB (Deep Electric Indigo)
// • #00033D (Midnight Royal Navy Typography)

// Signature Brand Gradient Anchors
val BrandLavenderLight = Color(0xFFF2E6EE)
val BrandPinkLilac = Color(0xFFFFCCF2)
val BrandElectricViolet = Color(0xFF977DFF)
val BrandRoyalCobalt = Color(0xFF0033FF)
val BrandDeepIndigo = Color(0xFF0600AB)
val BrandMidnightNavy = Color(0xFF00033D)

val CasaceramHeaderGradient: Brush = Brush.horizontalGradient(
    colors = listOf(Color(0xFF00033D), Color(0xFF0600AB), Color(0xFF0033FF))
)

val CasaceramPrimaryGradient: Brush = Brush.horizontalGradient(
    colors = listOf(Color(0xFF977DFF), Color(0xFF0033FF), Color(0xFF0600AB))
)

val CasaceramSoftGradient: Brush = Brush.horizontalGradient(
    colors = listOf(Color(0xFFF2E6EE), Color(0xFFFFCCF2), Color(0xFFE5DBFF))
)

// Anchor Header, Navigation & Elevated Surfaces
val Navy950 = Color(0xFF0600AB)      // Top/Bottom Bar Anchor: Deep Electric Indigo
val Navy900 = Color(0xFFEDE5F7)      // Elevated Light-Lavender Surface / Pill Container
val Navy800 = Color(0xFFE1D6FA)      // Active Soft Violet Pill Container
val OnDark = Color(0xFFFFFFFF)       // Pure Crisp White Ink on Indigo Headers & Saturated CTAs
val OnGold = Color(0xFFFFFFFF)       // Pure Crisp White Ink on Primary Cobalt-Violet CTAs

// Signature Showroom Highlights (on Indigo Header Bars)
val BannerGold = Color(0xFFFFCCF2)   // Luminous Pastel Lilac-Pink Accent on Header
val BannerCyan = Color(0xFFC9BCFF)   // Luminous Electric Lavender Accent on Header
val BannerEmerald = Color(0xFF6EE7B7)// Crisp Mint-Emerald Highlight on Header
val BannerRose = Color(0xFFFDA4AF)   // Soft Rose Highlight on Header

// Bright Luminous Light-Lavender Neutrals (Airy, Crisp, High-Contrast Showroom Surfaces)
val Slate950 = Color(0xFFF6F1FA)     // Main Canvas: Luminous Soft Lavender-Porcelain
val Slate900 = Color(0xFFFFFFFF)     // Cards, Cart & Panels: Pure Bright Porcelain White
val Slate850 = Color(0xFFF2E6EE)     // Recessed Inputs / Keypad Wells / Tracks (#F2E6EE)
val Slate800 = Color(0xFFDCD0EB)     // Borders & Dividers: Crisp Lavender Hairline
val Slate700 = Color(0xFFC1AFE0)     // Defined Interactive Outline
val Slate500 = Color(0xFF6E6899)     // Muted Hint Ink
val Slate400 = Color(0xFF4C477A)     // Secondary Text: Clean Deep Slate-Violet
val Slate200 = Color(0xFF1A1652)     // Body Copy: Rich Royal Navy Ink
val Slate100 = Color(0xFF00033D)     // Primary Text: Midnight Royal Navy (#00033D)

// Primary Brand Accent — Vivid Royal Cobalt-Violet (#243BFF)
val Amber500 = Color(0xFF243BFF)     // Primary Cobalt CTA & Active Selection
val Amber400 = Color(0xFF0600AB)     // Deep Electric Indigo Ink/Icon on Light Cards
val Amber300 = Color(0xFF19158A)     // Crisp Indigo Text on Pastel Container
val Amber950 = Color(0xFFEBE7FF)     // Soft Luminous Periwinkle Container

// Highlight Accent — Electric Violet-Lilac (#7C5CFF / #FFCCF2)
val Yellow500 = Color(0xFF7C5CFF)    // Electric Violet Badge / Jeton Accent
val Yellow400 = Color(0xFF5B35E5)    // Deep Violet Readout on Light Surface
val Yellow300 = Color(0xFF3E1EB8)    // Crisp Violet Text on Pastel Container
val Yellow950 = Color(0xFFF7E4F9)    // Soft Pink-Lilac Container (#FFCCF2 mist)

// Secondary Metric Accent — Vivid Royal Cobalt Sky (#0055FF)
val Cyan500 = Color(0xFF0055FF)      // Royal Sky Blue (Format, m²/Carton, Devis, Libre)
val Cyan400 = Color(0xFF0038CC)      // Crisp Cobalt Readout on Light Surface
val Cyan300 = Color(0xFF062A8A)      // Deep Cobalt Text on Pastel Container
val Cyan950 = Color(0xFFE4EEFF)      // Soft Airy Sky-Blue Container

// Validation & Checkout Accent — Crisp POS Emerald (#059669)
val Emerald500 = Color(0xFF059669)   // Vivid Emerald CTA (Valider, Encaisser, Ajouter)
val Emerald400 = Color(0xFF047857)   // Crisp Emerald Readout on Light Surface
val Emerald300 = Color(0xFF065F46)   // Deep Jade Text on Mint Container
val Emerald950 = Color(0xFFDCFCE7)   // Luminous Soft Mint Container

// Alert, Delete & Deduction Accent — Crisp Ruby Rose (#E11D48)
val Rose500 = Color(0xFFE11D48)      // Crisp Ruby-Rose CTA (Supprimer, Retour, Crédit, Zéro)
val Rose400 = Color(0xFFBE123C)      // Deep Ruby Ink on Light Surface
val Rose300 = Color(0xFF9F1239)      // Rich Crimson Ink on Pastel Container
val Rose950 = Color(0xFFFFE4EC)      // Soft Blush-Rose Container

// Luminous Electric Violet Accent (Accessoires, Finitions, Pièces, Fournisseurs)
val Purple500 = Color(0xFF8360FF)    // Electric Periwinkle Violet (#977DFF deepened for crisp contrast)
val Purple400 = Color(0xFF5D34D9)    // Deep Royal Violet Ink
val Purple300 = Color(0xFF421FA8)    // Crisp Violet Ink on Container
val Purple950 = Color(0xFFF6E6FC)    // Soft Lilac-Pink Container

// Royal Indigo Accent (Quick Delta Chips & Settings)
val Indigo500 = Color(0xFF0033FF)    // Exact Vivid Royal Cobalt (#0033FF)
val Indigo400 = Color(0xFF0600AB)    // Exact Deep Electric Indigo (#0600AB)
val Indigo950 = Color(0xFFE5EAFF)    // Luminous Soft Cobalt Container

/**
 * Bright, crisp pastel badge & chip color styling per dimension for light luminous theme.
 */
data class DimensionVisualTheme(
    val containerColor: Color,
    val borderColor: Color,
    val textColor: Color
)

fun dimensionBadgeTheme(dimension: String): DimensionVisualTheme {
    val norm = com.example.data.model.normalizeDimensionKey(dimension)
    return when {
        norm == "60/60" -> DimensionVisualTheme(
            containerColor = Color(0xFFD1FAE5), // Crisp Emerald Pastel
            borderColor = Color(0xFF059669),
            textColor = Color(0xFF065F46)
        )
        norm == "45/45" -> DimensionVisualTheme(
            containerColor = Color(0xFFFEF3C7), // Warm Amber Pastel
            borderColor = Color(0xFFD97706),
            textColor = Color(0xFF92400E)
        )
        norm == "30/60" -> DimensionVisualTheme(
            containerColor = Color(0xFFE0F2FE), // Sky Cobalt Pastel
            borderColor = Color(0xFF0284C7),
            textColor = Color(0xFF075985)
        )
        norm == "30/65" -> DimensionVisualTheme(
            containerColor = Color(0xFFCCFBF1), // Teal Pastel
            borderColor = Color(0xFF0D9488),
            textColor = Color(0xFF115E59)
        )
        norm == "25/60" -> DimensionVisualTheme(
            containerColor = Color(0xFFE8E4FF), // Luminous Indigo-Violet Pastel
            borderColor = Color(0xFF4F46E5),
            textColor = Color(0xFF281F9E)
        )
        norm in setOf("25/70", "25/75") -> DimensionVisualTheme(
            containerColor = Color(0xFFF7E2FF), // Electric Lilac Pastel
            borderColor = Color(0xFF9333EA),
            textColor = Color(0xFF581C87)
        )
        norm in setOf("120/60", "60/120") -> DimensionVisualTheme(
            containerColor = Color(0xFFFFE4E6), // Vivid Rose Pastel
            borderColor = Color(0xFFE11D48),
            textColor = Color(0xFF9F1239)
        )
        norm == "80/80" -> DimensionVisualTheme(
            containerColor = Color(0xFFFAE8FF), // Fuchsia Pastel
            borderColor = Color(0xFFC026D3),
            textColor = Color(0xFF701A75)
        )
        norm in setOf("45/90", "90/45") -> DimensionVisualTheme(
            containerColor = Color(0xFFFFEDD5), // Coral-Orange Pastel
            borderColor = Color(0xFFEA580C),
            textColor = Color(0xFF9A3412)
        )
        norm in setOf("15/60", "60/15") -> DimensionVisualTheme(
            containerColor = Color(0xFFECFCCB), // Lime Parquet Pastel
            borderColor = Color(0xFF65A30D),
            textColor = Color(0xFF3F6212)
        )
        norm in setOf("30/30", "33/33") -> DimensionVisualTheme(
            containerColor = Color(0xFFE2E8F0), // Cool Slate Pastel
            borderColor = Color(0xFF64748B),
            textColor = Color(0xFF1E293B)
        )
        norm in setOf("8/45", "9/45") -> DimensionVisualTheme(
            containerColor = Color(0xFFFEF0D6), // Warm Sand Pastel
            borderColor = Color(0xFFB45309),
            textColor = Color(0xFF78350F)
        )
        norm in setOf("8/60", "7/60", "10/60") -> DimensionVisualTheme(
            containerColor = Color(0xFFF3E8FF), // Soft Plinthe Violet Pastel
            borderColor = Color(0xFF7C3AED),
            textColor = Color(0xFF4C1D95)
        )
        else -> DimensionVisualTheme(
            containerColor = Color(0xFFEDE6F7),
            borderColor = Color(0xFF8B7AC9),
            textColor = Color(0xFF1E1B5E)
        )
    }
}

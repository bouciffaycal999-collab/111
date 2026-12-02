package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// CASACERAM 1.1 — Luminous Royal Indigo, Electric Violet & Cobalt Gradient Edition
// Directly faithful to the 4-Gradient Palette (NO harsh white glare, NO gloomy pitch black):
// • #00033D (Deep Midnight Royal Anchor)
// • #0600AB (Electric Royal Indigo)
// • #0033FF (Vivid Cobalt Blue)
// • #977DFF (Electric Periwinkle Violet)
// • #FFCCF2 (Luminous Pastel Lilac-Pink Accent)
// • #F2E6EE (Crisp Soft Lavender Ice Highlight)

// Signature Brand Gradient Anchors
val BrandLavenderLight = Color(0xFFF2E6EE)
val BrandPinkLilac = Color(0xFFFFCCF2)
val BrandElectricViolet = Color(0xFF977DFF)
val BrandRoyalCobalt = Color(0xFF0033FF)
val BrandDeepIndigo = Color(0xFF0600AB)
val BrandMidnightNavy = Color(0xFF00033D)

val CasaceramHeaderGradient: Brush = Brush.horizontalGradient(
    colors = listOf(Color(0xFF00033D), Color(0xFF0600AB), Color(0xFF0033FF), Color(0xFF6B53FF))
)

val CasaceramPrimaryGradient: Brush = Brush.horizontalGradient(
    colors = listOf(Color(0xFF977DFF), Color(0xFF0033FF), Color(0xFF0600AB))
)

val CasaceramSoftGradient: Brush = Brush.horizontalGradient(
    colors = listOf(Color(0xFF1A2478), Color(0xFF282E96), Color(0xFF17206B))
)

val CasaceramCanvasGradient: Brush = Brush.verticalGradient(
    colors = listOf(Color(0xFF0E144D), Color(0xFF151E6E), Color(0xFF0C1245))
)

// Anchor Header, Navigation & Elevated Luminous Royal-Indigo Surfaces
val Navy950 = Color(0xFF080D3E)      // Top/Bottom Bar & Cart Header/Total Anchor: Deep Midnight Indigo
val Navy900 = Color(0xFF1F2B85)      // Elevated Cart Cards & Prominent Panels: Bright Royal Indigo
val Navy800 = Color(0xFF2D3AA6)      // Focused Pill / Active Elevated Container: Vibrant Periwinkle-Indigo
val OnDark = Color(0xFFFFFFFF)       // Pure Crisp White Ink on Indigo Surfaces & Saturated CTAs
val OnGold = Color(0xFF080C38)       // Deep Midnight Navy Ink on Luminous Lavender/Lilac/Cyan/Light CTAs

// Signature Showroom Highlights (on Indigo Header & Cart Surfaces)
val BannerGold = Color(0xFFFFCCF2)   // Luminous Pastel Lilac-Pink Accent (#FFCCF2)
val BannerCyan = Color(0xFFC8BEFF)   // Luminous Electric Periwinkle Accent
val BannerEmerald = Color(0xFF6EE7B7)// Crisp Mint-Emerald Highlight
val BannerRose = Color(0xFFFDA4AF)   // Soft Rose Highlight

// Luminous Royal-Indigo Neutrals (Vibrant, Colorful, Zero White Glare, Ultra High-Contrast)
val Slate950 = Color(0xFF0E144D)     // Main Canvas: Luminous Royal Midnight Indigo
val Slate900 = Color(0xFF17206B)     // Cards, Dialogs & Panels: Elevated Royal Indigo
val Slate850 = Color(0xFF111857)     // Recessed Inputs / Keypad Wells / Tracks
val Slate800 = Color(0xFF3947B5)     // Borders & Dividers: Crisp Periwinkle-Indigo Edge
val Slate700 = Color(0xFF5D6CE0)     // Defined Interactive Outline: Bright Electric Periwinkle
val Slate500 = Color(0xFFA5A3E8)     // Muted Hint Ink (5.7:1+ contrast on dark indigo)
val Slate400 = Color(0xFFCBC5FA)     // Secondary Text & Unselected Nav Icons (9.5:1+ contrast!)
val Slate200 = Color(0xFFEDE9FF)     // Body Copy: Crisp Ice-Lavender White (13:1+ contrast!)
val Slate100 = Color(0xFFFFFFFF)     // Primary Text: Pure Luminous White (15:1+ contrast!)

// Primary Brand Accent — Luminous Electric Periwinkle-Violet (#A890FF)
val Amber500 = Color(0xFFA890FF)     // Primary Electric Violet CTA (pairs crisply with OnGold #080C38)
val Amber400 = Color(0xFFC8BAFF)     // Bright Periwinkle Ink/Icon on Dark Royal Indigo
val Amber300 = Color(0xFFFFCCF2)     // Glowing Lilac-Pink Ink on Deep Violet Container
val Amber950 = Color(0xFF2B227C)     // Deep Electric Violet Container

// Highlight Accent — Warm Luminous Gold (Jetons, Special Badges)
val Yellow500 = Color(0xFFF5B82E)    // Vivid Showroom Gold
val Yellow400 = Color(0xFFFCD34D)    // Bright Champagne Gold Readout
val Yellow300 = Color(0xFFFEF08A)    // Soft Glowing Gold Ink on Dark Container
val Yellow950 = Color(0xFF392966)    // Deep Royal-Gold Container

// Secondary Metric Accent — Vivid Electric Sky-Cyan (#38BDF8)
val Cyan500 = Color(0xFF38BDF8)      // Electric Sky-Cyan (Format, m²/Carton, Accessoire, Devis)
val Cyan400 = Color(0xFF7DD3FC)      // Bright Sky-Cyan Readout on Royal Indigo
val Cyan300 = Color(0xFFBAE6FD)      // Ultra-Crisp Ice-Cyan Ink on Dispo & Dark Cobalt Containers
val Cyan950 = Color(0xFF0E2F78)      // Deep Ocean-Cobalt Container

// Validation & Checkout Accent — Crisp POS Emerald (#10B981)
val Emerald500 = Color(0xFF10B981)   // Vivid Emerald CTA (Valider, Encaisser, Ajouter)
val Emerald400 = Color(0xFF34D399)   // Bright Mint-Emerald Readout (Totals & Prices)
val Emerald300 = Color(0xFF6EE7B7)   // Luminous Mint Ink on Deep Teal Container
val Emerald950 = Color(0xFF0B3B52)   // Rich Deep Teal-Emerald Container

// Alert, Delete & Deduction Accent — Crisp Coral-Rose (#F43F5E)
val Rose500 = Color(0xFFF43F5E)      // Vivid Ruby-Rose CTA (Supprimer, Retour, Crédit, Zéro)
val Rose400 = Color(0xFFFB7185)      // Bright Coral-Rose Ink on Royal Indigo
val Rose300 = Color(0xFFFECDD3)      // Soft Blush-Rose Ink on Deep Magenta Container
val Rose950 = Color(0xFF521445)      // Deep Magenta-Rose Container

// Luminous Electric Violet Accent (Accessoires, Finitions, Pièces, Fournisseurs)
val Purple500 = Color(0xFF977DFF)    // Exact Attitude Electric Periwinkle Violet (#977DFF)
val Purple400 = Color(0xFFC4B5FD)    // Bright Soft Lavender Ink
val Purple300 = Color(0xFFFFCCF2)    // Exact Attitude Pink-Lilac Ink on Container
val Purple950 = Color(0xFF2D1D78)    // Rich Electric Purple Container

// Royal Cobalt Accent (Quick Delta Chips & Settings)
val Indigo500 = Color(0xFF3360FF)    // Vivid Royal Cobalt (#0033FF lifted slightly for dark UI pop)
val Indigo400 = Color(0xFFA0B6FF)    // Crisp Light Periwinkle-Cobalt Ink
val Indigo950 = Color(0xFF1B2985)    // Rich Cobalt Container

/**
 * High-contrast jewel-toned dimension badges designed to pop cleanly on both
 * dark Royal-Indigo cards and light color-coded ceramic tile cards (Blanc, Beige, Gold).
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
            containerColor = Color(0xFF064E3B),
            borderColor = Color(0xFF34D399),
            textColor = Color(0xFFA7F3D0)
        )
        norm == "45/45" -> DimensionVisualTheme(
            containerColor = Color(0xFF5A320A),
            borderColor = Color(0xFFFBBF24),
            textColor = Color(0xFFFEF3C7)
        )
        norm == "30/60" -> DimensionVisualTheme(
            containerColor = Color(0xFF0C3B6E),
            borderColor = Color(0xFF38BDF8),
            textColor = Color(0xFFBAE6FD)
        )
        norm == "30/65" -> DimensionVisualTheme(
            containerColor = Color(0xFF0F4C54),
            borderColor = Color(0xFF2DD4BF),
            textColor = Color(0xFFCCFBF1)
        )
        norm == "25/60" -> DimensionVisualTheme(
            containerColor = Color(0xFF2B227C),
            borderColor = Color(0xFF977DFF),
            textColor = Color(0xFFE9E2FF)
        )
        norm in setOf("25/70", "25/75") -> DimensionVisualTheme(
            containerColor = Color(0xFF4A1D78),
            borderColor = Color(0xFFC084FC),
            textColor = Color(0xFFF5D0FE)
        )
        norm in setOf("120/60", "60/120") -> DimensionVisualTheme(
            containerColor = Color(0xFF6B1033),
            borderColor = Color(0xFFFB7185),
            textColor = Color(0xFFFFE4E6)
        )
        norm == "80/80" -> DimensionVisualTheme(
            containerColor = Color(0xFF5D166E),
            borderColor = Color(0xFFE879F9),
            textColor = Color(0xFFFAE8FF)
        )
        norm in setOf("45/90", "90/45") -> DimensionVisualTheme(
            containerColor = Color(0xFF66240D),
            borderColor = Color(0xFFFB923C),
            textColor = Color(0xFFFFEDD5)
        )
        norm in setOf("15/60", "60/15") -> DimensionVisualTheme(
            containerColor = Color(0xFF2B4A10),
            borderColor = Color(0xFFA3E635),
            textColor = Color(0xFFECFCCB)
        )
        norm in setOf("30/30", "33/33") -> DimensionVisualTheme(
            containerColor = Color(0xFF1E295E),
            borderColor = Color(0xFF94A3B8),
            textColor = Color(0xFFE2E8F0)
        )
        norm in setOf("8/45", "9/45") -> DimensionVisualTheme(
            containerColor = Color(0xFF592B0C),
            borderColor = Color(0xFFF59E0B),
            textColor = Color(0xFFFEF0D6)
        )
        norm in setOf("8/60", "7/60", "10/60") -> DimensionVisualTheme(
            containerColor = Color(0xFF3E1C7A),
            borderColor = Color(0xFFA78BFA),
            textColor = Color(0xFFF3E8FF)
        )
        else -> DimensionVisualTheme(
            containerColor = Color(0xFF1F2B85),
            borderColor = Color(0xFF977DFF),
            textColor = Color(0xFFF2E6EE)
        )
    }
}

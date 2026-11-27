package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// CASACERAM Ceramic Showroom POS — Mediterranean Sapphire-Slate & Warm Terracotta-Copper Palette
// Complete palette tokens (Navy, Slate, Amber, Yellow, Cyan, Emerald, Rose, Purple, Indigo) & dimensionBadgeTheme.
// • Deep Midnight Slate surfaces (low glare under bright showroom lighting)
// • Warm Terracotta-Copper / Amber primary brand & active filter selection
// • Vivid Cerulean Sky for m²/Carton metrics, search, and Devis/Proforma
// • Crisp Emerald Green strictly for Add / Validate / Checkout / Paid actions
// • Clean Coral Red for Delete, Credits, and Customer Returns

// Anchor Header, Navigation & Elevated Surfaces
val Navy950 = Color(0xFF0E1420)      // Top/Bottom Bar Anchor: Deep Aegean Midnight
val Navy900 = Color(0xFF151E2E)      // Elevated Panel Header
val Navy800 = Color(0xFF212E45)      // Active Pill / Subtle Elevated Container
val OnDark = Color(0xFFFFFFFF)       // Pure Crisp White Text on Dark Surfaces & Saturated CTAs
val OnGold = Color(0xFF12100E)       // Deep Espresso-Obsidian Ink on Warm Copper/Gold Accents

// Signature Showroom Highlights
val BannerGold = Color(0xFFF5A623)   // Warm Burnished Copper-Amber Highlight on Totals & Brand
val BannerCyan = Color(0xFF38BDF8)   // Vivid Cerulean Sky for m²/Carton & Subtitles
val BannerEmerald = Color(0xFF34D399)// Crisp Emerald Highlight on Live Totals
val BannerRose = Color(0xFFFB7185)   // Soft Coral-Rose Highlight

// Clean Midnight-Slate Neutrals (Crisp hierarchy between canvas, cards, and inputs)
val Slate950 = Color(0xFF0B101B)     // Main Canvas: Deep Showroom Midnight
val Slate900 = Color(0xFF141C2B)     // Cards & Panels: Elevated Aegean Slate
val Slate850 = Color(0xFF1D273B)     // Recessed Inputs / Keypad Wells / Tracks
val Slate800 = Color(0xFF2B3952)     // Borders & Dividers: Defined Slate Line
val Slate700 = Color(0xFF3F5170)     // Defined Interactive Outline
val Slate500 = Color(0xFF6E82A0)     // Muted Hint Ink
val Slate400 = Color(0xFF9FB0C9)     // Secondary Text: Clean Silver-Blue Stone
val Slate200 = Color(0xFFDDE6F2)     // Body Copy: Bright Porcelain Mist
val Slate100 = Color(0xFFF8FAFC)     // Primary Text: Crisp Ceramic White

// Primary Brand Accent — Warm Terracotta-Copper (#F59E0B / #EA7C2E)
val Amber500 = Color(0xFFF59E0B)     // Warm Copper-Gold Primary CTA & Active Filter
val Amber400 = Color(0xFFFBBF24)     // Luminous Warm Gold Ink/Icon
val Amber300 = Color(0xFFFDE68A)     // Soft Sand-Gold Text on Container
val Amber950 = Color(0xFF2E1E0B)     // Deep Terracotta-Bronze Container

// Highlight Accent — Burnished Terracotta (#F97316)
val Yellow500 = Color(0xFFF97316)    // Warm Terracotta-Orange Badge / Jeton Accent
val Yellow400 = Color(0xFFFB923C)    // Vivid Terracotta Readout
val Yellow300 = Color(0xFFFED7AA)    // Soft Warm Apricot Text on Container
val Yellow950 = Color(0xFF33180A)    // Deep Clay Container

// Secondary Metric Accent — Vivid Cerulean Sky (#0EA5E9)
val Cyan500 = Color(0xFF0EA5E9)      // Cerulean Blue (Format, m²/Carton, Devis, Libre)
val Cyan400 = Color(0xFF38BDF8)      // Crisp Sky-Blue Readout
val Cyan300 = Color(0xFFBAE6FD)      // Soft Glacier-Blue Text on Container
val Cyan950 = Color(0xFF0B253A)      // Deep Aegean-Blue Container

// Validation & Checkout Accent — Crisp POS Emerald (#10B981)
val Emerald500 = Color(0xFF10B981)   // Vivid Emerald CTA (Valider, Encaisser, Ajouter)
val Emerald400 = Color(0xFF34D399)   // Luminous Emerald Readout
val Emerald300 = Color(0xFFA7F3D0)   // Soft Mint-Emerald Text on Container
val Emerald950 = Color(0xFF072A20)   // Deep Jade Container

// Alert, Delete & Deduction Accent — Clean Coral Red (#EF4444)
val Rose500 = Color(0xFFEF4444)      // Crisp Coral-Red CTA (Supprimer, Retour, Crédit)
val Rose400 = Color(0xFFF87171)      // Soft Coral Ink
val Rose300 = Color(0xFFFECACA)      // Light Rose Ink on Container
val Rose950 = Color(0xFF361216)      // Deep Crimson Container

// Refined Violet Accent (Accessoires, Finitions, Pièces, Fournisseurs)
val Purple500 = Color(0xFF8B5CF6)    // Clean Violet CTA
val Purple400 = Color(0xFFA78BFA)    // Soft Lavender Ink
val Purple300 = Color(0xFFDDD6FE)    // Pale Lavender Ink on Container
val Purple950 = Color(0xFF21173D)    // Deep Violet Container

// Royal Cobalt Accent (Quick Delta Chips & Settings)
val Indigo500 = Color(0xFF3B82F6)    // Clean Royal Blue
val Indigo400 = Color(0xFF60A5FA)    // Soft Blue Label
val Indigo950 = Color(0xFF142346)    // Deep Royal Container

/**
 * Visual badge & chip color styling per dimension.
 * Allows showroom sellers to instantly spot dimensions by color memory:
 * - 60/60: Emerald Green
 * - 45/45: Warm Amber / Gold
 * - 30/60: Sky / Cyan Blue
 * - 30/65: Teal
 * - 25/60: Deep Indigo
 * - 25/70 & 25/75: Royal Purple
 * - 120/60: Vivid Crimson / Rose
 * - 80/80: Magenta / Fuchsia
 * - 45/90: Coral / Orange
 * - 15/60: Lime Parquet
 * - 30/30 & 33/33: Cool Steel Slate
 * - Plinthes 8/45 & 9/45: Warm Brown
 * - Plinthes 8/60, 7/60, 10/60: Ochre Stone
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
            containerColor = Color(0xFF064E3B), // Emerald 900
            borderColor = Color(0xFF10B981),    // Emerald 500
            textColor = Color(0xFF6EE7B7)       // Emerald 300
        )
        norm == "45/45" -> DimensionVisualTheme(
            containerColor = Color(0xFF451A03), // Amber 950
            borderColor = Color(0xFFF59E0B),    // Amber 500
            textColor = Color(0xFFFCD34D)       // Amber 300
        )
        norm == "30/60" -> DimensionVisualTheme(
            containerColor = Color(0xFF0C4A6E), // Sky/Cyan 950
            borderColor = Color(0xFF0284C7),    // Sky 600
            textColor = Color(0xFF7DD3FC)       // Sky 300
        )
        norm == "30/65" -> DimensionVisualTheme(
            containerColor = Color(0xFF134E4A), // Teal 900
            borderColor = Color(0xFF14B8A6),    // Teal 500
            textColor = Color(0xFF5EEAD4)       // Teal 300
        )
        norm == "25/60" -> DimensionVisualTheme(
            containerColor = Color(0xFF1E1B4B), // Indigo 950
            borderColor = Color(0xFF6366F1),    // Indigo 500
            textColor = Color(0xFFA5B4FC)       // Indigo 300
        )
        norm in setOf("25/70", "25/75") -> DimensionVisualTheme(
            containerColor = Color(0xFF3B0764), // Purple 950
            borderColor = Color(0xFFA855F7),    // Purple 500
            textColor = Color(0xFFE9D5FF)       // Purple 300
        )
        norm in setOf("120/60", "60/120") -> DimensionVisualTheme(
            containerColor = Color(0xFF4C0519), // Rose 950
            borderColor = Color(0xFFF43F5E),    // Rose 500
            textColor = Color(0xFFFDA4AF)       // Rose 300
        )
        norm == "80/80" -> DimensionVisualTheme(
            containerColor = Color(0xFF701A75), // Fuchsia 900
            borderColor = Color(0xFFD946EF),    // Fuchsia 500
            textColor = Color(0xFFF0ABFC)       // Fuchsia 300
        )
        norm in setOf("45/90", "90/45") -> DimensionVisualTheme(
            containerColor = Color(0xFF7C2D12), // Orange 900
            borderColor = Color(0xFFEA580C),    // Orange 600
            textColor = Color(0xFFFDBA74)       // Orange 300
        )
        norm in setOf("15/60", "60/15") -> DimensionVisualTheme(
            containerColor = Color(0xFF1A2E05), // Lime 950
            borderColor = Color(0xFF84CC16),    // Lime 500
            textColor = Color(0xFFBEF264)       // Lime 300
        )
        norm in setOf("30/30", "33/33") -> DimensionVisualTheme(
            containerColor = Color(0xFF1E293B), // Slate 800
            borderColor = Color(0xFF94A3B8),    // Slate 400
            textColor = Color(0xFFE2E8F0)       // Slate 200
        )
        norm in setOf("8/45", "9/45") -> DimensionVisualTheme(
            containerColor = Color(0xFF3B1D0E), // Warm Brown
            borderColor = Color(0xFFB45309),    // Ochre 700
            textColor = Color(0xFFFDE68A)       // Warm Sand
        )
        norm in setOf("8/60", "7/60", "10/60") -> DimensionVisualTheme(
            containerColor = Color(0xFF292524), // Stone 800
            borderColor = Color(0xFFD97706),    // Amber 600
            textColor = Color(0xFFFBBF24)       // Amber 400
        )
        else -> DimensionVisualTheme(
            containerColor = Color(0xFF0F172A), // Slate 900
            borderColor = Color(0xFF475569),    // Slate 600
            textColor = Color(0xFFCBD5E1)       // Slate 300
        )
    }
}

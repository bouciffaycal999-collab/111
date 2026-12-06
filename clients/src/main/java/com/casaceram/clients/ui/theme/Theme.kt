package com.casaceram.clients.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Deep Emerald-Teal & Gold Luxury Ledger Theme (distinct from Fournisseurs Royal Indigo)
val TealDeep950 = Color(0xFF061E1B)
val TealDeep900 = Color(0xFF0A2E2A)
val TealCard = Color(0xFF0F3B36)
val TealElevated = Color(0xFF154A44)
val TealBorder = Color(0xFF23665E)
val TealBright = Color(0xFF14B8A6)

val Mint300 = Color(0xFF6EE7B7)
val Mint400 = Color(0xFF34D399)
val Emerald500 = Color(0xFF059669)
val Emerald950 = Color(0xFF052E24)

val GoldBanner = Color(0xFFFBBF24)
val Amber500 = Color(0xFFD97706)
val Amber300 = Color(0xFFFCD34D)
val Amber950 = Color(0xFF422006)
val OnGold = Color(0xFF0F172A)

val Coral400 = Color(0xFFFB7185)
val Coral500 = Color(0xFFE11D48)
val Coral300 = Color(0xFFFDA4AF)
val Coral950 = Color(0xFF4C0519)

val Sky300 = Color(0xFF7DD3FC)
val Sky400 = Color(0xFF38BDF8)
val Sky500 = Color(0xFF0284C7)

val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFFE2E8F0)
val TextMuted = Color(0xFF94B5B0)
val OnDark = Color(0xFFFFFFFF)

val HeaderGradient = Brush.horizontalGradient(
    colors = listOf(Color(0xFF06211E), Color(0xFF0F4C45), Color(0xFF0A3631))
)

val CanvasGradient = Brush.verticalGradient(
    colors = listOf(Color(0xFF051816), Color(0xFF082420), Color(0xFF041412))
)

val NumericTextStyle = TextStyle(
    fontFamily = FontFamily.SansSerif,
    fontWeight = FontWeight.Black,
    fontFeatureSettings = "tnum"
)

private val ClientsColorScheme = darkColorScheme(
    primary = TealBright,
    onPrimary = OnGold,
    primaryContainer = TealElevated,
    onPrimaryContainer = TextPrimary,
    secondary = GoldBanner,
    onSecondary = OnGold,
    secondaryContainer = Amber950,
    onSecondaryContainer = Amber300,
    tertiary = Mint400,
    onTertiary = OnGold,
    background = TealDeep950,
    onBackground = TextPrimary,
    surface = TealDeep900,
    onSurface = TextPrimary,
    surfaceVariant = TealCard,
    onSurfaceVariant = TextMuted,
    outline = TealBorder,
    error = Coral400,
    onError = OnDark
)

private val ClientsTypography = Typography(
    titleLarge = TextStyle(fontWeight = FontWeight.Black, fontSize = 20.sp, lineHeight = 26.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 12.5.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp)
)

@Composable
fun ClientsCreditTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ClientsColorScheme,
        typography = ClientsTypography,
        content = content
    )
}

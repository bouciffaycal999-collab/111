package com.casaceram.depot.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val DepotCanvas = Color(0xFF14100D)
val DepotSurface = Color(0xFF201A15)
val DepotSurfaceHigh = Color(0xFF2D251E)
val DepotBorder = Color(0xFF42362C)

val DepotAmber = Color(0xFFF59E0B)
val DepotAmberSoft = Color(0xFF452E09)
val DepotAmberText = Color(0xFFFDE68A)

val DepotSky = Color(0xFF38BDF8)
val DepotSkySoft = Color(0xFF0C2E42)

val DepotEmerald = Color(0xFF10B981)
val DepotEmeraldSoft = Color(0xFF0A3224)

val DepotCoral = Color(0xFFEF4444)
val DepotCoralSoft = Color(0xFF3E1416)

val DepotDeferredBg = Color(0xFF2B2110)
val DepotDeferredBorder = Color(0xFFD97706)

val DepotTextPrimary = Color(0xFFFFFBEB)
val DepotTextMuted = Color(0xFFB5A89A)

val STORE_PRESET_COLORS = listOf(
    "#F59E0B" to "Ambre",
    "#38BDF8" to "Bleu Ciel",
    "#10B981" to "Émeraude",
    "#A855F7" to "Violet",
    "#F43F5E" to "Corail",
    "#14B8A6" to "Turquoise"
)

fun parseStoreColor(hex: String): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (_: Exception) {
    DepotAmber
}

private val DepotDarkColors = darkColorScheme(
    primary = DepotAmber,
    onPrimary = Color(0xFF1B1510),
    primaryContainer = DepotAmberSoft,
    onPrimaryContainer = DepotAmberText,
    secondary = DepotSky,
    onSecondary = Color(0xFF082032),
    secondaryContainer = DepotSkySoft,
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = DepotEmerald,
    onTertiary = Color(0xFF052E16),
    background = DepotCanvas,
    onBackground = DepotTextPrimary,
    surface = DepotSurface,
    onSurface = DepotTextPrimary,
    surfaceVariant = DepotSurfaceHigh,
    onSurfaceVariant = DepotTextMuted,
    outline = DepotBorder,
    error = DepotCoral,
    onError = Color.White
)

private val DepotTypography = Typography(
    headlineMedium = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.3).sp),
    headlineSmall = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold),
    labelMedium = TextStyle(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
    labelSmall = TextStyle(fontSize = 10.5.sp, fontWeight = FontWeight.Medium)
)

@Composable
fun DepotCaisseTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DepotDarkColors,
        typography = DepotTypography,
        content = content
    )
}

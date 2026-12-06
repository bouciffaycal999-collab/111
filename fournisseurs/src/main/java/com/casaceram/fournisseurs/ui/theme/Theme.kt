package com.casaceram.fournisseurs.ui.theme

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

// Luminous Royal Indigo & Electric Violet-Cobalt Palette (Zero White Glare, WCAG AAA Contrast)
val BrandPinkLilac = Color(0xFFFFCCF2)
val BrandElectricViolet = Color(0xFF977DFF)
val BrandRoyalCobalt = Color(0xFF0033FF)
val BrandDeepIndigo = Color(0xFF0600AB)
val BrandMidnightNavy = Color(0xFF00033D)

val HeaderGradient: Brush = Brush.horizontalGradient(
    colors = listOf(Color(0xFF00033D), Color(0xFF0600AB), Color(0xFF0033FF), Color(0xFF6B53FF))
)

val CanvasGradient: Brush = Brush.verticalGradient(
    colors = listOf(Color(0xFF0E144D), Color(0xFF151E6E), Color(0xFF0C1245))
)

val Navy950 = Color(0xFF080D3E)
val Navy900 = Color(0xFF1F2B85)
val Navy800 = Color(0xFF2D3AA6)
val OnDark = Color(0xFFFFFFFF)
val OnGold = Color(0xFF080C38)

val BannerGold = Color(0xFFFFCCF2)
val Slate950 = Color(0xFF0E144D)
val Slate900 = Color(0xFF17206B)
val Slate850 = Color(0xFF111857)
val Slate800 = Color(0xFF3947B5)
val Slate700 = Color(0xFF5D6CE0)
val Slate500 = Color(0xFFA5A3E8)
val Slate400 = Color(0xFFCBC5FA)
val Slate200 = Color(0xFFEDE9FF)
val Slate100 = Color(0xFFFFFFFF)

val Amber500 = Color(0xFFA890FF)
val Amber400 = Color(0xFFC8BAFF)
val Amber300 = Color(0xFFFFCCF2)
val Amber950 = Color(0xFF2B227C)

val Cyan500 = Color(0xFF38BDF8)
val Cyan400 = Color(0xFF7DD3FC)
val Cyan300 = Color(0xFFBAE6FD)
val Cyan950 = Color(0xFF0E2F78)

val Emerald500 = Color(0xFF10B981)
val Emerald400 = Color(0xFF34D399)
val Emerald300 = Color(0xFF6EE7B7)
val Emerald950 = Color(0xFF0B3B52)

val Rose500 = Color(0xFFF43F5E)
val Rose400 = Color(0xFFFB7185)
val Rose300 = Color(0xFFFECDD3)
val Rose950 = Color(0xFF521445)

val Purple500 = Color(0xFF977DFF)
val Purple300 = Color(0xFFFFCCF2)
val Purple950 = Color(0xFF2D1D78)

val NumericTextStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.Black,
    fontSize = 15.sp,
    letterSpacing = (-0.2).sp
)

private val FournisseursColorScheme = darkColorScheme(
    primary = Amber500,
    onPrimary = OnGold,
    primaryContainer = Amber950,
    onPrimaryContainer = BannerGold,
    secondary = Cyan500,
    onSecondary = OnGold,
    secondaryContainer = Cyan950,
    onSecondaryContainer = Cyan300,
    tertiary = Purple500,
    onTertiary = OnDark,
    background = Slate950,
    onBackground = Slate100,
    surface = Slate900,
    onSurface = Slate100,
    surfaceVariant = Slate850,
    onSurfaceVariant = Slate400,
    outline = Slate700,
    outlineVariant = Slate800,
    error = Rose500,
    onError = OnDark
)

@Composable
fun FournisseursTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FournisseursColorScheme,
        typography = Typography(),
        content = content
    )
}

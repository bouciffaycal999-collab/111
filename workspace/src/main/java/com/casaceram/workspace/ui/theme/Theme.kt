package com.casaceram.workspace.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Warm Architectural Travertine-Stone & Coastal Slate-Teal palette.
 * Deliberately contains ZERO pure white (#FFFFFF) and ZERO pitch dark/black (#000000).
 */
object WorkspaceColors {
  // Core Stone Surfaces
  val Canvas = Color(0xFFDFDBD2)        // Warm Travertine Stone-Sand
  val Card = Color(0xFFEAE6DE)          // Warm Linen-Clay Card
  val SurfaceAlt = Color(0xFFD3CEC3)    // Pebble Recessed Input / Chip
  val SurfaceElevated = Color(0xFFE4DFD5)
  val Border = Color(0xFFBCB5A7)        // Warm Mortar Divider

  // Coastal Slate-Teal Chrome (Top bars, Bottom bar, Headers — NOT black)
  val Chrome = Color(0xFF2E4A52)
  val ChromeSoft = Color(0xFF3C5C65)
  val OnChrome = Color(0xFFECE8DF)      // Warm Ivory-Sand text (NOT pure white)
  val OnChromeMuted = Color(0xFFC2CBC8)

  // Warm Slate Ink (NOT pure black)
  val Ink = Color(0xFF252A2C)
  val InkMuted = Color(0xFF5A6164)

  // Primary & Domain Accents
  val PrimaryTeal = Color(0xFF1F6E75)
  val PrimaryTealSoft = Color(0xFFCEDFE0)
  val GoldAccent = Color(0xFFB78A3E)
  val GoldSoft = Color(0xFFEDE2CC)

  // Domain 1: Caisse (Terracotta Ochre)
  val CaisseAccent = Color(0xFFB5651D)
  val CaisseSoft = Color(0xFFE8D9C5)

  // Domain 2: Clients (Ceramic Sage)
  val ClientAccent = Color(0xFF2E7D5B)
  val ClientSoft = Color(0xFFD2E4DA)

  // Domain 3: Fournisseurs (Indigo Slate)
  val SupplierAccent = Color(0xFF3C5A82)
  val SupplierSoft = Color(0xFFD3DFEC)

  // Semantic Status (Muted earthy tones)
  val Positive = Color(0xFF236B4C)
  val PositiveBg = Color(0xFFCFE3D8)
  val Negative = Color(0xFFB33F34)
  val NegativeBg = Color(0xFFECD3CE)
  val Warning = Color(0xFF9E5B13)
  val WarningBg = Color(0xFFEFE0C4)

  // Store Color Chips
  fun storeAccent(tag: String): Color = when (tag.lowercase()) {
    "teal" -> PrimaryTeal
    "sage" -> ClientAccent
    "indigo" -> SupplierAccent
    "gold" -> GoldAccent
    else -> CaisseAccent
  }

  fun storeSoft(tag: String): Color = when (tag.lowercase()) {
    "teal" -> PrimaryTealSoft
    "sage" -> ClientSoft
    "indigo" -> SupplierSoft
    "gold" -> GoldSoft
    else -> CaisseSoft
  }
}

private val WorkspaceColorScheme = lightColorScheme(
  primary = WorkspaceColors.PrimaryTeal,
  onPrimary = WorkspaceColors.OnChrome,
  primaryContainer = WorkspaceColors.PrimaryTealSoft,
  onPrimaryContainer = WorkspaceColors.Ink,
  secondary = WorkspaceColors.CaisseAccent,
  onSecondary = WorkspaceColors.OnChrome,
  secondaryContainer = WorkspaceColors.CaisseSoft,
  onSecondaryContainer = WorkspaceColors.Ink,
  tertiary = WorkspaceColors.ClientAccent,
  onTertiary = WorkspaceColors.OnChrome,
  tertiaryContainer = WorkspaceColors.ClientSoft,
  onTertiaryContainer = WorkspaceColors.Ink,
  background = WorkspaceColors.Canvas,
  onBackground = WorkspaceColors.Ink,
  surface = WorkspaceColors.Card,
  onSurface = WorkspaceColors.Ink,
  surfaceVariant = WorkspaceColors.SurfaceAlt,
  onSurfaceVariant = WorkspaceColors.InkMuted,
  surfaceContainerLowest = WorkspaceColors.Card,
  surfaceContainerLow = WorkspaceColors.SurfaceElevated,
  surfaceContainer = WorkspaceColors.Card,
  surfaceContainerHigh = WorkspaceColors.SurfaceAlt,
  surfaceContainerHighest = WorkspaceColors.SurfaceAlt,
  outline = WorkspaceColors.Border,
  outlineVariant = WorkspaceColors.Border,
  error = WorkspaceColors.Negative,
  onError = WorkspaceColors.OnChrome,
  errorContainer = WorkspaceColors.NegativeBg,
  onErrorContainer = WorkspaceColors.Negative
)

private val WorkspaceTypography = Typography(
  headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp, color = WorkspaceColors.Ink),
  headlineSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 26.sp, color = WorkspaceColors.Ink),
  titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 24.sp, color = WorkspaceColors.Ink),
  titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 21.sp, color = WorkspaceColors.Ink),
  titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp, color = WorkspaceColors.Ink),
  bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 21.sp, color = WorkspaceColors.Ink),
  bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 19.sp, color = WorkspaceColors.Ink),
  bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp, color = WorkspaceColors.InkMuted),
  labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 18.sp),
  labelMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp),
  labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp)
)

private val WorkspaceShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(14.dp),
  large = RoundedCornerShape(18.dp),
  extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun workspaceFieldColors() = OutlinedTextFieldDefaults.colors(
  focusedContainerColor = WorkspaceColors.SurfaceElevated,
  unfocusedContainerColor = WorkspaceColors.SurfaceAlt,
  focusedBorderColor = WorkspaceColors.PrimaryTeal,
  unfocusedBorderColor = WorkspaceColors.Border,
  focusedLabelColor = WorkspaceColors.PrimaryTeal,
  unfocusedLabelColor = WorkspaceColors.InkMuted,
  focusedTextColor = WorkspaceColors.Ink,
  unfocusedTextColor = WorkspaceColors.Ink,
  cursorColor = WorkspaceColors.PrimaryTeal
)

@Composable
fun WorkspaceTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = WorkspaceColorScheme,
    typography = WorkspaceTypography,
    shapes = WorkspaceShapes,
    content = content
  )
}

package com.casaceram.workspace.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Per-section distinct visual identity — ZERO white, ZERO black, ZERO beige!
 */
data class SectionPalette(
  val chrome: Color,
  val chromeSoft: Color,
  val canvas: Color,
  val card: Color,
  val surfaceAlt: Color,
  val border: Color,
  val accent: Color,
  val softBadge: Color,
  val indicatorPill: Color
)

object WorkspaceColors {
  // Base Cool Mineral Surfaces (Nordic Blue-Slate — NO white, NO black, NO beige)
  val Canvas = Color(0xFFCBD6E2)
  val Card = Color(0xFFDCE5EF)
  val SurfaceAlt = Color(0xFFB9C7D8)
  val SurfaceElevated = Color(0xFFD2DDEA)
  val Border = Color(0xFF96AAC0)

  // Default Cool Steel Chrome
  val Chrome = Color(0xFF1F3E5E)
  val ChromeSoft = Color(0xFF2D5278)
  val OnChrome = Color(0xFFE6EFF7)      // Cool Ice-Mist text (not pure white)
  val OnChromeMuted = Color(0xFFB7CBE0)

  // Deep Navy Ink (crisp contrast, not pure black)
  val Ink = Color(0xFF172738)
  val InkMuted = Color(0xFF475C72)

  // Primary & Accents
  val PrimaryTeal = Color(0xFF156D82)
  val PrimaryTealSoft = Color(0xFFB8DCE4)
  val GoldAccent = Color(0xFF2FA4B8)     // Cool Cyan-Aqua highlight (no beige/gold)
  val GoldSoft = Color(0xFFBEE3EC)

  // Section 1: CAISSE — Cobalt Ocean Blue + Copper
  val CaissePalette = SectionPalette(
    chrome = Color(0xFF18426E),
    chromeSoft = Color(0xFF23568C),
    canvas = Color(0xFFC8D7E8),
    card = Color(0xFFD9E4F2),
    surfaceAlt = Color(0xFFB7C9E0),
    border = Color(0xFF93B0CF),
    accent = Color(0xFF1A5FA8),
    softBadge = Color(0xFFB5CFF0),
    indicatorPill = Color(0xFFAED0F5)
  )
  val CaisseAccent = Color(0xFF1A5FA8)
  val CaisseSoft = Color(0xFFB5CFF0)
  val CaisseCopper = Color(0xFFC85A17)

  // Section 2: CLIENTS — Emerald Jade + Sea-Glass Mint
  val ClientPalette = SectionPalette(
    chrome = Color(0xFF135140),
    chromeSoft = Color(0xFF1D6B56),
    canvas = Color(0xFFC4DDD5),
    card = Color(0xFFD5EAE3),
    surfaceAlt = Color(0xFFB0D1C6),
    border = Color(0xFF8AB8A8),
    accent = Color(0xFF127A5A),
    softBadge = Color(0xFFADE0CE),
    indicatorPill = Color(0xFFA7DFCA)
  )
  val ClientAccent = Color(0xFF127A5A)
  val ClientSoft = Color(0xFFADE0CE)

  // Section 3: FOURNISSEURS — Royal Indigo-Plum + Lavender Mist
  val SupplierPalette = SectionPalette(
    chrome = Color(0xFF3A2B6B),
    chromeSoft = Color(0xFF4E3D88),
    canvas = Color(0xFFCFCBE2),
    card = Color(0xFFDFDCF0),
    surfaceAlt = Color(0xFFBEB8DA),
    border = Color(0xFF9B93C4),
    accent = Color(0xFF5741A6),
    softBadge = Color(0xFFC2B9EA),
    indicatorPill = Color(0xFFC4B9EE)
  )
  val SupplierAccent = Color(0xFF5741A6)
  val SupplierSoft = Color(0xFFC2B9EA)

  // Section 4: RESTE À LIVRER — Caribbean Teal + Aqua Mist
  val DeliveryPalette = SectionPalette(
    chrome = Color(0xFF0E5259),
    chromeSoft = Color(0xFF176C75),
    canvas = Color(0xFFC1DBE0),
    card = Color(0xFFD3E8EC),
    surfaceAlt = Color(0xFFACCED4),
    border = Color(0xFF82B3BC),
    accent = Color(0xFF0E7C86),
    softBadge = Color(0xFFA6D9E0),
    indicatorPill = Color(0xFFA1DAE2)
  )

  // Section 5: RÉGLAGES — Cool Steel-Slate
  val SettingsPalette = SectionPalette(
    chrome = Color(0xFF243F5C),
    chromeSoft = Color(0xFF335578),
    canvas = Color(0xFFCBD6E2),
    card = Color(0xFFDCE5EF),
    surfaceAlt = Color(0xFFB9C7D8),
    border = Color(0xFF96AAC0),
    accent = Color(0xFF1E6091),
    softBadge = Color(0xFFBAD2E8),
    indicatorPill = Color(0xFFB4D0EB)
  )

  // Vibrant Red & Green Voyant Status Colors
  val VoyantGreenCore = Color(0xFF0E9F58)
  val VoyantGreenHalo = Color(0xFF9CE2BE)
  val VoyantRedCore = Color(0xFFE02424)
  val VoyantRedHalo = Color(0xFFF3B3B3)

  val Positive = Color(0xFF0F7A46)
  val PositiveBg = Color(0xFFB8E3CC)
  val Negative = Color(0xFFC82828)
  val NegativeBg = Color(0xFFF0C4C4)
  val Warning = Color(0xFFB54D10)
  val WarningBg = Color(0xFFF0CEB4)

  // Store Color Chips (cool/vivid non-beige tags)
  fun storeAccent(tag: String): Color = when (tag.lowercase()) {
    "teal" -> DeliveryPalette.accent
    "sage" -> ClientAccent
    "indigo" -> SupplierAccent
    "gold" -> CaisseCopper
    else -> CaisseAccent
  }

  fun storeSoft(tag: String): Color = when (tag.lowercase()) {
    "teal" -> DeliveryPalette.softBadge
    "sage" -> ClientSoft
    "indigo" -> SupplierSoft
    "gold" -> WarningBg
    else -> CaisseSoft
  }
}

val LocalSectionPalette = staticCompositionLocalOf { WorkspaceColors.CaissePalette }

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
  focusedContainerColor = LocalSectionPalette.current.card,
  unfocusedContainerColor = LocalSectionPalette.current.surfaceAlt,
  focusedBorderColor = LocalSectionPalette.current.accent,
  unfocusedBorderColor = LocalSectionPalette.current.border,
  focusedLabelColor = LocalSectionPalette.current.accent,
  unfocusedLabelColor = WorkspaceColors.InkMuted,
  focusedTextColor = WorkspaceColors.Ink,
  unfocusedTextColor = WorkspaceColors.Ink,
  cursorColor = LocalSectionPalette.current.accent
)

@Composable
fun WorkspaceTheme(
  palette: SectionPalette = WorkspaceColors.CaissePalette,
  content: @Composable () -> Unit
) {
  val scheme = lightColorScheme(
    primary = palette.accent,
    onPrimary = WorkspaceColors.OnChrome,
    primaryContainer = palette.softBadge,
    onPrimaryContainer = WorkspaceColors.Ink,
    secondary = palette.chrome,
    onSecondary = WorkspaceColors.OnChrome,
    secondaryContainer = palette.surfaceAlt,
    onSecondaryContainer = WorkspaceColors.Ink,
    tertiary = WorkspaceColors.ClientAccent,
    onTertiary = WorkspaceColors.OnChrome,
    background = palette.canvas,
    onBackground = WorkspaceColors.Ink,
    surface = palette.card,
    onSurface = WorkspaceColors.Ink,
    surfaceVariant = palette.surfaceAlt,
    onSurfaceVariant = WorkspaceColors.InkMuted,
    surfaceContainerLowest = palette.card,
    surfaceContainerLow = palette.card,
    surfaceContainer = palette.card,
    surfaceContainerHigh = palette.surfaceAlt,
    surfaceContainerHighest = palette.surfaceAlt,
    outline = palette.border,
    outlineVariant = palette.border,
    error = WorkspaceColors.Negative,
    onError = WorkspaceColors.OnChrome,
    errorContainer = WorkspaceColors.NegativeBg,
    onErrorContainer = WorkspaceColors.Negative
  )

  CompositionLocalProvider(LocalSectionPalette provides palette) {
    MaterialTheme(
      colorScheme = scheme,
      typography = WorkspaceTypography,
      shapes = WorkspaceShapes,
      content = content
    )
  }
}

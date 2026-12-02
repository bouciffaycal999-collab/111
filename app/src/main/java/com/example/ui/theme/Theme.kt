package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CasaceramLuminousLightColorScheme = lightColorScheme(
    primary = Amber500,
    onPrimary = OnGold,
    primaryContainer = Amber950,
    onPrimaryContainer = Amber300,
    secondary = Purple500,
    onSecondary = OnDark,
    secondaryContainer = Purple950,
    onSecondaryContainer = Purple300,
    tertiary = Emerald500,
    onTertiary = OnDark,
    tertiaryContainer = Emerald950,
    onTertiaryContainer = Emerald300,
    background = Slate950,
    onBackground = Slate100,
    surface = Slate900,
    onSurface = Slate100,
    surfaceVariant = Slate850,
    onSurfaceVariant = Slate400,
    surfaceContainerLowest = Slate900,
    surfaceContainerLow = Slate950,
    surfaceContainer = Slate850,
    surfaceContainerHigh = Navy900,
    surfaceContainerHighest = Navy800,
    outline = Slate700,
    outlineVariant = Slate800,
    error = Rose500,
    onError = OnDark,
    errorContainer = Rose950,
    onErrorContainer = Rose300
)

private val KaderPosShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun KaderPosTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = CasaceramLuminousLightColorScheme,
        typography = CasaceramTypography,
        shapes = KaderPosShapes,
        content = content
    )
}

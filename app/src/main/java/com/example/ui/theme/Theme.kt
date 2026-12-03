package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LimitItDarkColorScheme =
    darkColorScheme(
        primary = LimeAccent,
        onPrimary = OnLime,
        primaryContainer = LimeContainer,
        onPrimaryContainer = OnLimeContainer,
        secondary = MintSecondary,
        onSecondary = OnMintSecondary,
        secondaryContainer = MintContainer,
        onSecondaryContainer = OnMintContainer,
        tertiary = AmberWarning,
        onTertiary = OnAmberWarning,
        tertiaryContainer = AmberContainer,
        onTertiaryContainer = AmberWarning,
        error = CoralAlert,
        onError = OnCoralAlert,
        errorContainer = CoralContainer,
        onErrorContainer = CoralAlert,
        background = ObsidianBg,
        onBackground = TextPrimary,
        surface = ObsidianSurface,
        onSurface = TextPrimary,
        surfaceVariant = ObsidianCardHigh,
        onSurfaceVariant = TextMuted,
        surfaceContainerLowest = ObsidianBg,
        surfaceContainerLow = ObsidianSurface,
        surfaceContainer = ObsidianCard,
        surfaceContainerHigh = ObsidianCardHigh,
        outline = BorderSubtle,
    )

val LimitItShapes =
    Shapes(
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(20.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(28.dp),
    )

@Composable
fun LimitItTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LimitItDarkColorScheme,
        typography = LimitItTypography,
        shapes = LimitItShapes,
        content = content,
    )
}

package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val HtmlAAppColorScheme = darkColorScheme(
    primary = OrangePrimary,
    onPrimary = TextPrimary,
    primaryContainer = OrangeContainer,
    onPrimaryContainer = OrangePrimaryBright,
    secondary = EmeraldSuccess,
    onSecondary = CharcoalBackground,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = EmeraldSuccess,
    tertiary = SyntaxAttribute,
    background = CharcoalBackground,
    onBackground = TextPrimary,
    surface = CharcoalSurface,
    onSurface = TextPrimary,
    surfaceVariant = CharcoalSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = CharcoalBackground,
    surfaceContainerLow = CharcoalSurface,
    surfaceContainer = CharcoalSurfaceElevated,
    surfaceContainerHigh = CharcoalSurfaceHighest,
    outline = CharcoalBorder,
    outlineVariant = CharcoalBorder,
    error = ErrorRed,
    onError = TextPrimary,
    errorContainer = ErrorContainer,
    onErrorContainer = ErrorRed
)

private val HtmlAAppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun HtmlAAppTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = HtmlAAppColorScheme,
        typography = AppTypography,
        shapes = HtmlAAppShapes,
        content = content
    )
}

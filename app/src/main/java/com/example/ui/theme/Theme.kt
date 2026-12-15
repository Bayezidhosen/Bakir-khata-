package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = GreenPrimary,
    onPrimary = GreenOnPrimary,
    primaryContainer = GreenPrimaryContainer,
    onPrimaryContainer = GreenOnPrimaryContainer,
    secondary = GreenSecondary,
    onSecondary = GreenOnSecondary,
    secondaryContainer = GreenSecondaryContainer,
    onSecondaryContainer = GreenOnSecondaryContainer,
    tertiary = WarmAmber,
    onTertiary = PureWhite,
    tertiaryContainer = WarmAmberContainer,
    onTertiaryContainer = WarmOnAmberContainer,
    error = CreditRed,
    onError = PureWhite,
    errorContainer = CreditRedContainer,
    onErrorContainer = CreditOnRedContainer,
    background = CanvasWhite,
    onBackground = TextInk,
    surface = PureWhite,
    onSurface = TextInk,
    surfaceVariant = SurfaceSoft,
    onSurfaceVariant = TextMuted,
    outline = BorderSoft,
    outlineVariant = BorderSoft,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkGreenPrimary,
    onPrimary = DarkGreenOnPrimary,
    primaryContainer = DarkGreenPrimaryContainer,
    onPrimaryContainer = DarkGreenOnPrimaryContainer,
    secondary = DarkGreenSecondary,
    onSecondary = DarkGreenOnSecondary,
    secondaryContainer = DarkGreenSecondaryContainer,
    onSecondaryContainer = DarkGreenOnSecondaryContainer,
    tertiary = DarkWarmAmber,
    onTertiary = DarkGreenOnPrimary,
    tertiaryContainer = DarkWarmAmberContainer,
    onTertiaryContainer = DarkWarmOnAmberContainer,
    error = DarkCreditRed,
    onError = DarkCreditRedContainer,
    errorContainer = DarkCreditRedContainer,
    onErrorContainer = DarkCreditOnRedContainer,
    background = DarkCanvas,
    onBackground = DarkTextInk,
    surface = DarkSurface,
    onSurface = DarkTextInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextMuted,
    outline = DarkBorder,
    outlineVariant = DarkBorder,
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun BakirKhataTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content,
    )
}

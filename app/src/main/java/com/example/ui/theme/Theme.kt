package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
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

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun BakirKhataTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content,
    )
}

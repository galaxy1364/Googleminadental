package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val MinaLightColorScheme = lightColorScheme(
    primary = MinaPrimary,
    onPrimary = Color.White,
    primaryContainer = MinaPrimaryLight,
    onPrimaryContainer = Color(0xFF281270),
    secondary = MinaSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDDF5FA),
    onSecondaryContainer = Color(0xFF003642),
    tertiary = MinaTertiary,
    onTertiary = Color.White,
    background = MinaSurface,
    onBackground = MinaInk,
    surface = MinaCardSurface,
    onSurface = MinaInk,
    surfaceVariant = Color(0xFFF0F1F8),
    onSurfaceVariant = MinaInkSecondary,
    outline = MinaBorder,
    error = Color(0xFFD32F2F),
    onError = Color.White
)

private val MinaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MinaDentalTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = MinaLightColorScheme,
            typography = MinaTypography,
            shapes = MinaShapes,
            content = content
        )
    }
}

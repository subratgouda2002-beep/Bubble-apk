package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val BubblozaLightColorScheme = lightColorScheme(
    primary = SkyBlue,
    onPrimary = Color.White,
    primaryContainer = SkyBluePale,
    onPrimaryContainer = DeepNavyText,
    secondary = BubblozaPurple,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = DeepNavyText,
    tertiary = BubblozaPink,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFCE7F3),
    onTertiaryContainer = DeepNavyText,
    background = CloudWhite,
    onBackground = DeepNavyText,
    surface = CardWhite,
    onSurface = DeepNavyText,
    surfaceVariant = SoftSurface,
    onSurfaceVariant = MutedSlateText,
    outline = Color(0xFFCBD5E1),
    error = DangerRed,
    onError = Color.White
)

val BubblozaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun BubblozaTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BubblozaLightColorScheme,
        typography = BubblozaTypography,
        shapes = BubblozaShapes,
        content = content
    )
}

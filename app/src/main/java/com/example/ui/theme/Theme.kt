package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val DarkColorScheme = darkColorScheme(
    primary = EsmeraldaDarkPrimary,
    onPrimary = Color(0xFF00382C),
    primaryContainer = EsmeraldaDarkContainer,
    onPrimaryContainer = EsmeraldaDarkOnContainer,
    secondary = EsmeraldaDarkPrimaryLight,
    onSecondary = Color(0xFF00382C),
    secondaryContainer = EsmeraldaDarkContainer,
    onSecondaryContainer = Color(0xFFA7F3D0),
    tertiary = IslamicGoldLight,
    background = DarkCanvasBg,
    onBackground = DarkTextPrimary,
    surface = DarkSurfaceCard,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorderOutline
)

val LightColorScheme = lightColorScheme(
    primary = EsmeraldaPrimary,
    onPrimary = Color.White,
    primaryContainer = EsmeraldaContainer,
    onPrimaryContainer = EsmeraldaOnContainer,
    secondary = EsmeraldaPrimaryDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1FAE5),
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = EsmeraldaPrimaryLight,
    background = LightCanvasBg,
    onBackground = LightTextPrimary,
    surface = LightSurfaceCard,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorderOutline,
    outlineVariant = LightBorderOutline
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content
    )
}

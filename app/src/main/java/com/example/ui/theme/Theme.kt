package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Strictly bright, luxury light color scheme matching website & mobile prototypes
private val BrightLightColorScheme = lightColorScheme(
    primary = WebsiteCoralPink,
    onPrimary = Color.White,
    primaryContainer = RoseContainer,
    onPrimaryContainer = OnRoseContainer,
    secondary = RoseGoldSecondary,
    onSecondary = Color.White,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = OnGoldContainer,
    background = WebsiteCreamBg,
    onBackground = CharcoalTextPrimary,
    surface = Color.White,
    onSurface = CharcoalTextPrimary,
    surfaceVariant = Color(0xFFFFF0F3),
    onSurfaceVariant = MutedTextSecondary,
    outline = Color(0xFFE5D5DA),
    outlineVariant = Color(0xFFF3E2E6)
)

@Composable
fun KhushiBeautyTheme(
    darkTheme: Boolean = false, // Enforce bright luxury light mode as requested by user
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BrightLightColorScheme,
        typography = Typography,
        content = content
    )
}


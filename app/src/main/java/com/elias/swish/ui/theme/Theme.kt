package com.elias.swish.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

// O app é sempre escuro, como no protótipo, independente do tema do sistema.
private val SwishColors = darkColorScheme(
    primary = Orange,
    onPrimary = Background,
    secondary = OrangeLight,
    background = Background,
    onBackground = TextPrimary,
    surface = Background,
    onSurface = TextPrimary,
    surfaceVariant = Surface,
    onSurfaceVariant = TextSecondary,
    surfaceContainer = Surface,
    surfaceContainerHigh = SurfaceHigh,
    outline = Outline,
    outlineVariant = Track,
    error = RecRed,
)

@Composable
fun SwishTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SwishColors,
        typography = SwishTypography,
        content = content,
    )
}

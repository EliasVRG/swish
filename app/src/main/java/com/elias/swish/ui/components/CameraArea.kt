package com.elias.swish.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val CameraBackground = Color(0xFF1B1712)
private val OverlayBackground = Color(0xB30E0F11) // fundo escuro 70% opaco

/**
 * Área onde a imagem da câmera vai aparecer. Por enquanto é só um retângulo escuro;
 * na parte da câmera o fundo vira o preview do CameraX e o [content] continua por cima.
 */
@Composable
fun CameraArea(height: Dp, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit = {}) {
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .background(CameraBackground),
    ) {
        Text(
            "Câmera",
            modifier = Modifier.align(Alignment.Center),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        content()
    }
}

/** Etiqueta escura semitransparente por cima da câmera ("1080p · 60 fps", cronômetro). */
@Composable
fun OverlayChip(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier
            .background(OverlayBackground, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        content()
    }
}

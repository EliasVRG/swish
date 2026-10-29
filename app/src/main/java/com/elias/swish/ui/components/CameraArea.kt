package com.elias.swish.ui.components

import androidx.camera.core.ImageAnalysis
import androidx.camera.video.Recorder
import androidx.camera.video.VideoCapture
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.elias.swish.ui.camera.CameraPreview

private val CameraBackground = Color(0xFF1B1712)
private val OverlayBackground = Color(0xB30E0F11) // fundo escuro 70% opaco

/**
 * Área da câmera com os elementos por cima ([content]).
 * Com [cameraOn] falso (sem permissão, ou no @Preview) fica só o fundo escuro.
 * [analyzer], [videoCapture] e [onBound] vão direto para o [CameraPreview].
 */
@Composable
fun CameraArea(
    height: Dp,
    cameraOn: Boolean,
    modifier: Modifier = Modifier,
    analyzer: ImageAnalysis.Analyzer? = null,
    videoCapture: VideoCapture<Recorder>? = null,
    onBound: () -> Unit = {},
    content: @Composable BoxScope.() -> Unit = {},
) {
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clipToBounds()
            .background(CameraBackground),
    ) {
        if (cameraOn) CameraPreview(Modifier.fillMaxSize(), analyzer, videoCapture, onBound)
        content()
    }
}

/** Etiqueta escura semitransparente por cima da câmera (cronômetro, status da detecção). */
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

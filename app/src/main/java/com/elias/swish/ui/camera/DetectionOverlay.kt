package com.elias.swish.ui.camera

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elias.swish.detection.Box
import com.elias.swish.detection.DetectedClass
import com.elias.swish.detection.FrameResult
import com.elias.swish.ui.theme.Orange
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

private val RimColor = Color(0xFFFDE68A)

/**
 * Desenha por cima da câmera o que a detecção está vendo: a região analisada (contorno
 * branco fraco), o aro (amarelo tracejado) e a bola (círculo laranja).
 *
 * Com [onRimMarked], arrastar o dedo desenha um retângulo e marca o aro.
 * Fica num composable separado porque redesenha a cada quadro analisado.
 */
@Composable
fun DetectionOverlay(
    frames: StateFlow<FrameResult?>,
    rim: Box?,
    modifier: Modifier = Modifier,
    onRimMarked: ((Box) -> Unit)? = null,
) {
    val frame by frames.collectAsStateWithLifecycle()
    // Proporção da imagem analisada. Antes do primeiro quadro, assume 16:9 em pé.
    val imageW = frame?.imageWidth ?: 720
    val imageH = frame?.imageHeight ?: 1280
    val onMarked by rememberUpdatedState(onRimMarked)

    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragEnd by remember { mutableStateOf<Offset?>(null) }

    val gestures = if (onRimMarked == null) Modifier else Modifier.pointerInput(imageW, imageH) {
        detectDragGestures(
            onDragStart = { dragStart = it; dragEnd = it },
            onDrag = { change, _ -> dragEnd = change.position },
            onDragEnd = {
                val s = dragStart
                val e = dragEnd
                // Ignora toques acidentais: o retângulo precisa de um tamanho mínimo.
                if (s != null && e != null && abs(e.x - s.x) > 12f && abs(e.y - s.y) > 6f) {
                    val m = FillCenterMapping(imageW, imageH, size.width.toFloat(), size.height.toFloat())
                    onMarked?.invoke(Box.fromCorners(m.toImageX(s.x), m.toImageY(s.y), m.toImageX(e.x), m.toImageY(e.y)))
                }
                dragStart = null
                dragEnd = null
            },
            onDragCancel = { dragStart = null; dragEnd = null },
        )
    }

    Canvas(modifier.fillMaxSize().then(gestures)) {
        val m = FillCenterMapping(imageW, imageH, size.width, size.height)
        val thin = Stroke(width = 1.dp.toPx())
        val normal = Stroke(width = 2.dp.toPx())

        frame?.roi?.let { drawBox(m, it, Color.White.copy(alpha = 0.35f), thin) }

        (rim ?: frame?.best(DetectedClass.HOOP)?.box)?.let {
            drawBox(m, it, RimColor, Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))))
        }

        frame?.detections?.forEach { d ->
            when (d.cls) {
                DetectedClass.BALL -> {
                    val w = (m.toViewX(d.box.right) - m.toViewX(d.box.left))
                    val h = (m.toViewY(d.box.bottom) - m.toViewY(d.box.top))
                    drawCircle(
                        Orange,
                        radius = max(w, h) / 2f + 4.dp.toPx(),
                        center = Offset(m.toViewX(d.box.centerX), m.toViewY(d.box.centerY)),
                        style = normal,
                    )
                }
                DetectedClass.BACKBOARD -> drawBox(m, d.box, Orange.copy(alpha = 0.8f), normal)
                DetectedClass.HOOP -> Unit // já desenhado acima
            }
        }

        val s = dragStart
        val e = dragEnd
        if (s != null && e != null) {
            drawRect(
                RimColor,
                topLeft = Offset(min(s.x, e.x), min(s.y, e.y)),
                size = Size(abs(e.x - s.x), abs(e.y - s.y)),
                style = normal,
            )
        }
    }
}

private fun DrawScope.drawBox(m: FillCenterMapping, b: Box, color: Color, stroke: Stroke) {
    drawRect(
        color,
        topLeft = Offset(m.toViewX(b.left), m.toViewY(b.top)),
        size = Size(m.toViewX(b.right) - m.toViewX(b.left), m.toViewY(b.bottom) - m.toViewY(b.top)),
        style = stroke,
    )
}

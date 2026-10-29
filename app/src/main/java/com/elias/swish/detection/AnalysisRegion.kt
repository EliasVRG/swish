package com.elias.swish.detection

import kotlin.math.max
import kotlin.math.min

/**
 * Região em volta do aro que vai para o modelo, em vez da imagem inteira.
 *
 * O modelo enxerga só 320×320 pixels. Do meio da quadra a bola ocupa poucos pixels na imagem
 * inteira; recortando perto da cesta ela chega ao modelo bem maior. É um quadrado em pixels,
 * com o aro um pouco abaixo do centro, porque a bola chega por cima.
 *
 * @param rimWidths lado do quadrado em larguras de aro.
 * @param minFraction lado mínimo, em fração do menor lado da imagem (para aro marcado bem pequeno).
 */
fun analysisRegion(
    rim: Box,
    imageWidth: Int,
    imageHeight: Int,
    rimWidths: Float = 5f,
    minFraction: Float = 0.25f,
): Box {
    val shortSide = min(imageWidth, imageHeight).toFloat()
    val sidePx = max(rim.width * imageWidth * rimWidths, shortSide * minFraction).coerceAtMost(shortSide)
    val w = sidePx / imageWidth
    val h = sidePx / imageHeight
    val cx = rim.centerX
    val cy = rim.centerY - h * 0.15f
    // Desliza para dentro da imagem sem encolher.
    val left = (cx - w / 2f).coerceIn(0f, 1f - w)
    val top = (cy - h / 2f).coerceIn(0f, 1f - h)
    return Box(left, top, left + w, top + h)
}

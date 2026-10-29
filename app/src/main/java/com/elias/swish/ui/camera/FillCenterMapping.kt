package com.elias.swish.ui.camera

import kotlin.math.max

/**
 * Converte entre coordenadas normalizadas da imagem analisada e pixels da tela.
 *
 * O PreviewView usa FILL_CENTER: amplia a imagem até cobrir a área toda e corta o que sobra
 * nas bordas. Esta conta faz o mesmo, para a caixa desenhada cair em cima da bola de verdade.
 * Funciona porque a prévia e a análise usam a mesma proporção (16:9).
 */
class FillCenterMapping(imageWidth: Int, imageHeight: Int, viewWidth: Float, viewHeight: Float) {
    private val scale = max(viewWidth / imageWidth, viewHeight / imageHeight)
    private val shownWidth = imageWidth * scale
    private val shownHeight = imageHeight * scale
    private val offsetX = (viewWidth - shownWidth) / 2f
    private val offsetY = (viewHeight - shownHeight) / 2f

    fun toViewX(x: Float): Float = offsetX + x * shownWidth
    fun toViewY(y: Float): Float = offsetY + y * shownHeight

    fun toImageX(viewX: Float): Float = ((viewX - offsetX) / shownWidth).coerceIn(0f, 1f)
    fun toImageY(viewY: Float): Float = ((viewY - offsetY) / shownHeight).coerceIn(0f, 1f)
}

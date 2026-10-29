package com.elias.swish.detection

import kotlin.math.max
import kotlin.math.min

/**
 * Retângulo em coordenadas normalizadas da imagem "em pé" (já girada para a orientação da tela):
 * 0..1 nos dois eixos, com y crescendo para baixo, como em qualquer imagem.
 */
data class Box(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f

    /** Interseção sobre união: 0 = não se tocam, 1 = mesmo retângulo. */
    fun iou(other: Box): Float {
        val w = min(right, other.right) - max(left, other.left)
        val h = min(bottom, other.bottom) - max(top, other.top)
        if (w <= 0f || h <= 0f) return 0f
        val inter = w * h
        return inter / (width * height + other.width * other.height - inter)
    }

    companion object {
        /** Monta o retângulo a partir de dois cantos quaisquer (ex.: início e fim de um arrasto). */
        fun fromCorners(x1: Float, y1: Float, x2: Float, y2: Float) =
            Box(min(x1, x2), min(y1, y2), max(x1, x2), max(y1, y2))
    }
}

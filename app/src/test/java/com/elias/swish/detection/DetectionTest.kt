package com.elias.swish.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DetectionTest {

    @Test
    fun iouDeCaixasIguaisE1EDeSeparadasE0() {
        val a = Box(0f, 0f, 1f, 1f)
        assertEquals(1f, a.iou(a), 1e-6f)
        assertEquals(0f, a.iou(Box(2f, 2f, 3f, 3f)), 1e-6f)
    }

    @Test
    fun nmsFicaComAMelhorDeCadaObjeto() {
        val ball = Box(0.1f, 0.1f, 0.2f, 0.2f)
        val sameBall = Box(0.11f, 0.1f, 0.21f, 0.2f)
        val other = Box(0.6f, 0.6f, 0.7f, 0.7f)
        val result = nonMaxSuppression(
            listOf(
                Detection(sameBall, DetectedClass.BALL, 0.6f),
                Detection(ball, DetectedClass.BALL, 0.9f),
                Detection(other, DetectedClass.BALL, 0.5f),
            ),
            iouThreshold = 0.5f,
        )
        assertEquals(listOf(0.9f, 0.5f), result.map { it.score })
    }

    @Test
    fun regiaoDeAnaliseEQuadradaEmPixelsEFicaDentroDaImagem() {
        val rim = Box(0.9f, 0.05f, 0.98f, 0.07f) // aro perto do canto
        val r = analysisRegion(rim, imageWidth = 720, imageHeight = 1280)
        assertEquals(r.width * 720, r.height * 1280, 0.5f)
        assertTrue(r.left >= 0f && r.top >= 0f && r.right <= 1f + 1e-6f && r.bottom <= 1f + 1e-6f)
        assertTrue(rim.centerX in r.left..r.right)
    }
}

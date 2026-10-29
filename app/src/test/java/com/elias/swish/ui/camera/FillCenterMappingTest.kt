package com.elias.swish.ui.camera

import org.junit.Assert.assertEquals
import org.junit.Test

class FillCenterMappingTest {

    // Imagem 9:16 em pé numa área mais "deitada": sobra imagem em cima e embaixo, que é cortada.
    private val m = FillCenterMapping(imageWidth = 720, imageHeight = 1280, viewWidth = 390f, viewHeight = 400f)

    @Test
    fun centroDaImagemCaiNoCentroDaTela() {
        assertEquals(195f, m.toViewX(0.5f), 0.01f)
        assertEquals(200f, m.toViewY(0.5f), 0.01f)
    }

    @Test
    fun idaEVoltaDevolveOMesmoPonto() {
        assertEquals(0.3f, m.toImageX(m.toViewX(0.3f)), 1e-4f)
        assertEquals(0.45f, m.toImageY(m.toViewY(0.45f)), 1e-4f)
    }

    @Test
    fun larguraOcupaATelaToda() {
        assertEquals(0f, m.toViewX(0f), 0.01f)
        assertEquals(390f, m.toViewX(1f), 0.01f)
    }
}

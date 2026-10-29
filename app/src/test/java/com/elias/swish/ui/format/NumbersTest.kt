package com.elias.swish.ui.format

import org.junit.Assert.assertEquals
import org.junit.Test

class NumbersTest {
    @Test
    fun kgSemCasaQuandoInteiro() {
        assertEquals("40", formatKg(40.0))
        assertEquals("22,5", formatKg(22.5))
    }

    @Test
    fun volumeComPontoDeMilhar() {
        assertEquals("4.320", formatVolume(4320.0))
        assertEquals("700", formatVolume(699.6))
    }
}

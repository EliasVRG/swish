package com.elias.swish.training

import org.junit.Assert.assertEquals
import org.junit.Test

class ShotCounterTest {

    @Test
    fun contaAcertosPorcentagemESequencia() {
        val c = listOf(true, true, false, true, true, true, false).fold(ShotCounter()) { acc, made -> acc.record(made) }
        assertEquals(7, c.attempts)
        assertEquals(5, c.made)
        assertEquals(71, c.pct)
        assertEquals(3, c.bestStreak)
    }

    @Test
    fun desfazerTiraSoOUltimo() {
        val c = ShotCounter().record(true).record(false).undo()
        assertEquals(listOf(true), c.shots)
        assertEquals(ShotCounter(), ShotCounter().undo())
    }
}

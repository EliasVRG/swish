package com.elias.swish.lifting

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek

class WorkoutDaysTest {
    private fun json(dias: String) = """{"nome":"X","dias":$dias,"exercicios":[{"nome":"S","series":[{"reps":5}]}]}"""

    @Test
    fun leOsDiasDoJson() {
        val w = (WorkoutJson.parse(json("""["qui", "Segunda", "sábado"]""")) as WorkoutParseResult.Ok).workout
        assertEquals(setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY, DayOfWeek.SATURDAY), w.days)
        // Sai na ordem da semana, sem acento.
        assertTrue(WorkoutJson.encode(w).contains("\"dias\": [\n    \"seg\",\n    \"qui\",\n    \"sab\"\n  ]"))
        assertEquals(w, (WorkoutJson.parse(WorkoutJson.encode(w)) as WorkoutParseResult.Ok).workout)
    }

    @Test
    fun aceitaUmDiaSoESemDias() {
        val one = (WorkoutJson.parse(json("\"qua\"")) as WorkoutParseResult.Ok).workout
        assertEquals(setOf(DayOfWeek.WEDNESDAY), one.days)
        val none = (WorkoutJson.parse("""{"nome":"X","exercicios":[{"nome":"S","series":[{"reps":5}]}]}""") as WorkoutParseResult.Ok).workout
        assertTrue(none.days.isEmpty())
        assertTrue(!WorkoutJson.encode(none).contains("dias"))
    }

    @Test
    fun explicaDiaErrado() {
        val error = WorkoutJson.parse(json("""["seg", "monday"]""")) as WorkoutParseResult.Error
        assertEquals("O dia \"monday\" não existe. Use seg, ter, qua, qui, sex, sab ou dom.", error.message)
    }

    @Test
    fun ligaEDesligaDiaNaEdicao() {
        val w = (WorkoutJson.parse(json("[\"seg\"]")) as WorkoutParseResult.Ok).workout
        assertEquals(setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), w.toggleDay(DayOfWeek.FRIDAY).days)
        assertTrue(w.toggleDay(DayOfWeek.MONDAY).days.isEmpty())
    }
}

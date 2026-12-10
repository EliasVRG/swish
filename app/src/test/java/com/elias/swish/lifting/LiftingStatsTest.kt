package com.elias.swish.lifting

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime

class LiftingStatsTest {

    private fun day(d: Int) = LocalDateTime.of(2026, 11, d, 18, 0)

    private fun reps(reps: Int, kg: Double?) = WorkoutSet(SetValues(reps, kg), done = SetValues(reps, kg))

    private fun done(d: Int, vararg exercises: Exercise) =
        Workout(name = "Treino $d", exercises = exercises.toList(), performedAt = day(d), durationMinutes = 40)

    // Fora de ordem de propósito: a lista do app vem do mais recente para o mais antigo.
    private val logs = listOf(
        done(
            12,
            Exercise("Supino reto", ExerciseType.Reps, listOf(reps(10, 42.5), reps(8, 45.0))),
            Exercise("Barra fixa", ExerciseType.Reps, listOf(reps(9, null))),
        ),
        done(
            5,
            Exercise("supino  RETO", ExerciseType.Reps, listOf(reps(10, 40.0), WorkoutSet(SetValues(8, 50.0)))),
            Exercise("Prancha", ExerciseType.Time, listOf(WorkoutSet(SetValues(seconds = 45), done = SetValues(seconds = 50)))),
            Exercise("Barra fixa", ExerciseType.Reps, listOf(reps(6, null), reps(7, null))),
        ),
        done(8, Exercise("Agachamento", ExerciseType.Reps, listOf(WorkoutSet(SetValues(10, 60.0))))),
    )

    @Test
    fun ordenaDoMaisAntigoAoMaisRecente() {
        assertEquals(listOf(day(5), day(8), day(12)), LiftingStats.chronological(logs).map { it.performedAt })
        assertEquals(listOf(day(8), day(12)), LiftingStats.chronological(logs, limit = 2).map { it.performedAt })
    }

    @Test
    fun listaSoExerciciosFeitosOMaisRecentePrimeiroSemRepetir() {
        // Agachamento não teve série feita; "supino  RETO" é o mesmo Supino reto.
        assertEquals(listOf("Supino reto", "Barra fixa", "Prancha"), LiftingStats.exerciseNames(logs))
    }

    @Test
    fun comPesoMedeAMaiorCargaFeita() {
        val p = LiftingStats.progress(logs, "SUPINO RETO")!!
        assertEquals("Supino reto", p.name)
        assertEquals(ProgressMetric.WeightKg, p.metric)
        // Os 50 kg do dia 5 eram só o plano: não contam.
        assertEquals(listOf(40.0, 45.0), p.points.map { it.value })
        assertEquals(45.0, p.best, 0.0)
        assertEquals(5.0, p.change, 0.0)
    }

    @Test
    fun pesoDoCorpoMedeReps() {
        val p = LiftingStats.progress(logs, "Barra fixa")!!
        assertEquals(ProgressMetric.Reps, p.metric)
        assertEquals(listOf(7.0, 9.0), p.points.map { it.value })
    }

    @Test
    fun isometriaMedeSegundos() {
        val p = LiftingStats.progress(logs, "Prancha")!!
        assertEquals(ProgressMetric.Seconds, p.metric)
        assertEquals(listOf(50.0), p.points.map { it.value })
        assertEquals(0.0, p.change, 0.0)
    }

    @Test
    fun exercicioNuncaFeitoNaoTemGrafico() {
        assertNull(LiftingStats.progress(logs, "Agachamento"))
        assertNull(LiftingStats.progress(logs, "Remada"))
    }
}

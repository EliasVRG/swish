package com.elias.swish.lifting

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class RirAndHistoryTest {

    private val plan = Workout(
        name = "Treino A",
        exercises = listOf(
            Exercise("Supino", ExerciseType.Reps, List(2) { WorkoutSet(SetValues(10, 40.0)) }),
            Exercise("Prancha", ExerciseType.Time, listOf(WorkoutSet(SetValues(seconds = 45)))),
        ),
    )

    // ---------- RIR no treino em andamento ----------

    @Test
    fun rirSoValeEmSerieFeita() {
        val run = WorkoutRun.start(plan, LocalDateTime.of(2026, 12, 10, 18, 0))
        assertEquals(run, run.setRir(0, 0, 2)) // ainda não feita: nada muda
        val done = run.toggleDone(0).setRir(0, 0, 2)
        assertEquals(2, done.workout.exercises[0].sets[0].done?.rir)
        assertNull(done.setRir(0, 0, null).workout.exercises[0].sets[0].done?.rir)
        assertEquals(RIR_MAX, done.setRir(0, 0, 9).workout.exercises[0].sets[0].done?.rir)
    }

    @Test
    fun desmarcarSerieApagaORir() {
        val run = WorkoutRun.start(plan, LocalDateTime.now()).toggleDone(0).setRir(0, 0, 1).toggleDone(0)
        assertNull(run.workout.exercises[0].sets[0].done)
        assertNull(run.toggleDone(0).workout.exercises[0].sets[0].done?.rir)
    }

    // ---------- RIR no JSON ----------

    private fun performed(rir: Int?) = plan.copy(
        performedAt = LocalDateTime.of(2026, 12, 10, 18, 0),
        durationMinutes = 40,
        program = "Hipertrofia ABC",
        exercises = listOf(
            plan.exercises[0].copy(
                sets = listOf(
                    WorkoutSet(SetValues(10, 40.0), done = SetValues(10, 40.0, rir = rir)),
                    WorkoutSet(SetValues(10, 40.0), done = SetValues(8, 40.0)),
                ),
            ),
            plan.exercises[1].copy(sets = listOf(WorkoutSet(SetValues(seconds = 45), done = SetValues(seconds = 40)))),
        ),
    )

    @Test
    fun rirEProgramaVaoEVoltamNoJson() {
        val workout = performed(rir = 2)
        val json = WorkoutJson.encode(workout)
        assertTrue(json.contains("\"rir\": 2"))
        assertTrue(json.contains("\"programa\": \"Hipertrofia ABC\""))
        assertEquals(workout, WorkoutJson.decodeStored(json))
    }

    @Test
    fun semRirOCampoNaoAparece() {
        val json = WorkoutJson.encode(performed(rir = null))
        assertTrue(!json.contains("rir"))
    }

    @Test
    fun rirQuatroMaisComoTextoTambemVale() {
        val json = WorkoutJson.encode(performed(rir = 3)).replace("\"rir\": 3", "\"rir\": \"4+\"")
        assertEquals(RIR_MAX, WorkoutJson.decodeStored(json).exercises[0].sets[0].done?.rir)
    }

    @Test
    fun rirInvalidoDaErro() {
        val json = WorkoutJson.encode(performed(rir = 3)).replace("\"rir\": 3", "\"rir\": \"muito\"")
        val result = WorkoutJson.parse(json, keepDone = true)
        assertEquals(
            WorkoutParseResult.Error("Exercício 1 (\"Supino\"), série 1, feito: \"rir\" precisa ser um número de 0 a 4 (4 = 4 ou mais)."),
            result,
        )
    }

    @Test
    fun importarDeVoltaDescartaRirEPrograma() {
        val plan = (WorkoutJson.parse(WorkoutJson.encode(performed(rir = 2))) as WorkoutParseResult.Ok).workout
        assertNull(plan.program)
        assertNull(plan.exercises[0].sets[0].done)
    }

    // ---------- Histórico por exercício ----------

    private fun log(day: Int, kg: Double, reps: List<Int>, rir: List<Int?>) = Workout(
        name = "Treino A",
        program = "ABC",
        exercises = listOf(
            Exercise(
                "Supino",
                ExerciseType.Reps,
                reps.mapIndexed { i, r -> WorkoutSet(SetValues(10, kg), done = SetValues(r, kg, rir = rir[i])) },
            ),
        ),
        performedAt = LocalDateTime.of(2026, 11, day, 18, 0),
    )

    private val logs = listOf(
        log(10, 45.0, listOf(8, 7), listOf(1, 0)),
        log(3, 40.0, listOf(10, 10), listOf(null, null)),
    )

    @Test
    fun historicoTemCargaRepsVolumeERirPorTreino() {
        val history = LiftingStats.history(logs, " supino ")
        assertEquals(2, history.size)
        val (first, last) = history
        assertEquals(40.0, first.topWeightKg!!, 0.0)
        assertEquals(800.0, first.volumeKg, 0.0)
        assertNull(first.averageRir)
        assertEquals(675.0, last.volumeKg, 0.0)
        assertEquals(8, last.bestReps)
        assertEquals(15, last.totalReps)
        assertEquals(0.5, last.averageRir!!, 0.0)
        assertEquals("ABC", last.program)
    }

    @Test
    fun medidasDisponiveis() {
        val history = LiftingStats.history(logs, "Supino")
        assertEquals(
            listOf(ProgressMetric.WeightKg, ProgressMetric.Reps, ProgressMetric.VolumeKg, ProgressMetric.Rir),
            LiftingStats.metrics(history),
        )
        // Sem RIR anotado, a medida RIR não aparece.
        assertEquals(
            listOf(ProgressMetric.WeightKg, ProgressMetric.Reps, ProgressMetric.VolumeKg),
            LiftingStats.metrics(history.take(1)),
        )
    }

    @Test
    fun graficoDeVolumeEDeRir() {
        val volume = LiftingStats.progress(logs, "Supino", ProgressMetric.VolumeKg)!!
        assertEquals(listOf(800.0, 675.0), volume.points.map { it.value })
        val rir = LiftingStats.progress(logs, "Supino", ProgressMetric.Rir)!!
        assertEquals(listOf(0.5), rir.points.map { it.value }) // o treino sem RIR fica de fora
        assertNull(LiftingStats.progress(logs, "Supino", ProgressMetric.Seconds))
    }
}

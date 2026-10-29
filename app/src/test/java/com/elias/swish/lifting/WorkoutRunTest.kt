package com.elias.swish.lifting

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class WorkoutRunTest {

    private val start = LocalDateTime.of(2026, 10, 29, 18, 0)

    private val plan = Workout(
        name = "Treino A",
        exercises = listOf(
            Exercise("Supino", ExerciseType.Reps, List(2) { WorkoutSet(SetValues(10, 40.0)) }),
            Exercise("Barra fixa", ExerciseType.Reps, listOf(WorkoutSet(SetValues(8)))),
            Exercise("Prancha", ExerciseType.Time, List(2) { WorkoutSet(SetValues(seconds = 45)) }),
        ),
    )

    @Test
    fun marcaComOsNumerosAjustadosSemMudarOPlano() {
        val run = WorkoutRun.start(plan, start)
            .stepReps(0, -2)
            .stepWeight(0, 2.5)
            .toggleDone(0)

        val set = run.exercise.sets[0]
        assertEquals(SetValues(10, 40.0), set.target)
        assertEquals(SetValues(8, 42.5), set.done)
        assertEquals(1, run.nextSet)
        assertEquals(0, run.exerciseIndex) // o avanço é manual
    }

    @Test
    fun desmarcarVoltaASerieParaFazer() {
        val run = WorkoutRun.start(plan, start).toggleDone(0).toggleDone(0)
        assertNull(run.exercise.sets[0].done)
        assertEquals(0, run.nextSet)
    }

    @Test
    fun ultimaSerieFeitaNaoTemProxima() {
        val run = WorkoutRun.start(plan, start).toggleDone(0).toggleDone(1)
        assertNull(run.nextSet)
        assertTrue(run.exercise.isDone)
    }

    @Test
    fun limitesDosAjustes() {
        val run = WorkoutRun.start(plan, start)
            .stepReps(0, -20)
            .stepWeight(0, -100.0)
            .goTo(1)
            .stepWeight(0, 2.5) // peso do corpo continua peso do corpo
            .goTo(2)
            .stepSeconds(0, -60)
        assertEquals(SetValues(1, 0.0), run.drafts[0][0])
        assertNull(run.drafts[1][0].weightKg)
        assertEquals(WorkoutRun.MIN_SECONDS, run.drafts[2][0].seconds)
    }

    @Test
    fun pesoArredondadoEmDecimos() {
        val run = WorkoutRun.start(plan, start).stepWeight(0, 0.1).stepWeight(0, 0.2)
        assertEquals(40.3, run.draft(0).weightKg!!, 0.0)
        assertEquals(22.5, run.setWeight(0, 22.54).draft(0).weightKg!!, 0.0)
    }

    @Test
    fun navegacaoFicaDentroDaLista() {
        val run = WorkoutRun.start(plan, start)
        assertEquals(0, run.goTo(-1).exerciseIndex)
        assertEquals(2, run.goTo(9).exerciseIndex)
        assertTrue(run.goTo(2).isLastExercise)
        assertNull(run.goTo(2).nextExercise)
    }

    @Test
    fun serieComTempoGuardaOQueSegurou() {
        val run = WorkoutRun.start(plan, start).completeTimed(exercise = 2, set = 0, heldSeconds = 38)
        assertEquals(SetValues(seconds = 38), run.workout.exercises[2].sets[0].done)
    }

    @Test
    fun finalizarGuardaInicioEDuracao() {
        val done = WorkoutRun.start(plan, start).toggleDone(0).finish(start.plusMinutes(47).plusSeconds(30))
        assertEquals(start, done.performedAt)
        assertEquals(47, done.durationMinutes)
        assertEquals(1, done.doneSets)
        assertEquals(1, WorkoutRun.start(plan, start).finish(start.plusSeconds(20)).durationMinutes)
    }

    @Test
    fun descansoMaisEMenos15() {
        val rest = Countdown.Rest(endsAt = 90_000, totalSeconds = 90)
        assertEquals(Countdown.Rest(105_000, 105), rest.adjust(15, now = 0))
        assertEquals(Countdown.Rest(75_000, 75), rest.adjust(-15, now = 0))
        // Faltando 10 s, −15 s deixa 1 s, não termina no passado.
        assertEquals(81_000, rest.adjust(-15, now = 80_000).endsAt)
        assertEquals(10_000, rest.remainingMillis(80_000))
        assertEquals(0, rest.remainingMillis(95_000))
    }

    @Test
    fun pareiAquiContaOsSegundosSegurados() {
        val hold = Countdown.Hold(startedAt = 1_000, endsAt = 46_000, exercise = 2, set = 0, totalSeconds = 45)
        assertEquals(30, hold.heldSeconds(31_400))
        assertEquals(1, hold.heldSeconds(1_100))
        assertEquals(45, hold.heldSeconds(60_000))
    }
}

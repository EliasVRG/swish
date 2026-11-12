package com.elias.swish.lifting

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutEditsTest {

    private val plan = Workout(
        name = "Treino A",
        exercises = listOf(
            Exercise("Supino", ExerciseType.Reps, List(2) { WorkoutSet(SetValues(10, 40.0)) }, search = "bench press"),
            Exercise("Barra fixa", ExerciseType.Reps, listOf(WorkoutSet(SetValues(8)))),
            Exercise("Prancha", ExerciseType.Time, listOf(WorkoutSet(SetValues(seconds = 45)))),
        ),
    )

    @Test
    fun mudaOrdemDosExercicios() {
        val moved = plan.moveExercise(2, -1)
        assertEquals(listOf("Supino", "Prancha", "Barra fixa"), moved.exercises.map { it.name })
        assertEquals(plan, plan.moveExercise(0, -1)) // o primeiro não sobe
        assertEquals(plan, plan.moveExercise(2, 1)) // o último não desce
    }

    @Test
    fun adicionaERemoveExercicio() {
        val added = plan.addExercise()
        assertEquals(4, added.exercises.size)
        assertEquals(3, added.exercises.last().sets.size)
        assertEquals("Exercício 4: falta o nome.", added.problem())
        assertEquals(listOf("Supino", "Prancha"), plan.removeExercise(1).exercises.map { it.name })
    }

    @Test
    fun serieNovaRepeteAUltima() {
        val supino = plan.exercises[0].updateSet(1) { it.copy(reps = 8, weightKg = 45.0) }.addSet()
        assertEquals(3, supino.sets.size)
        assertEquals(SetValues(8, 45.0), supino.sets[2].target)
        assertEquals(2, supino.removeSet(0).sets.size)
    }

    @Test
    fun limitesDasSeries() {
        val supino = plan.exercises[0].updateSet(0) { it.copy(reps = 0, weightKg = -5.0) }
        assertEquals(SetValues(1, 0.0), supino.sets[0].target)
        val prancha = plan.exercises[2].updateSet(0) { it.copy(seconds = 2) }
        assertEquals(WorkoutRun.MIN_SECONDS, prancha.sets[0].target.seconds)
    }

    @Test
    fun trocaTipoEPesoDoCorpo() {
        val porTempo = plan.exercises[0].withType(ExerciseType.Time)
        assertEquals(listOf(30, 30), porTempo.sets.map { it.target.seconds })
        assertEquals(plan.exercises[0], plan.exercises[0].withType(ExerciseType.Reps))

        val corpo = plan.exercises[0].withBodyweight(true)
        assertTrue(corpo.isBodyweight)
        assertEquals(0.0, corpo.withBodyweight(false).sets[0].target.weightKg!!, 0.0)
        assertFalse(plan.exercises[0].isBodyweight)
    }

    @Test
    fun problemasQueImpedemSalvar() {
        assertNull(plan.problem())
        assertEquals("Falta o nome do treino.", plan.renamed("  ").problem())
        assertEquals("O treino precisa de pelo menos um exercício.", plan.copy(exercises = emptyList()).problem())
        val semSerie = plan.updateExercise(1) { it.copy(sets = emptyList()) }
        assertEquals("Exercício 2 (\"Barra fixa\"): precisa de pelo menos uma série.", semSerie.problem())
    }

    @Test
    fun editadoContinuaExportavel() {
        val edited = plan
            .renamed(" Treino A2 ")
            .updateExercise(0) { it.copy(search = " ", notes = "  Desça devagar ") }
            .tidied()
        assertEquals("Treino A2", edited.name)
        assertNull(edited.exercises[0].search)
        assertEquals("Desça devagar", edited.exercises[0].notes)
        val back = (WorkoutJson.parse(WorkoutJson.encode(edited)) as WorkoutParseResult.Ok).workout
        assertEquals(edited, back)
    }
}

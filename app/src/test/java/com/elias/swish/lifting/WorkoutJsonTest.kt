package com.elias.swish.lifting

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class WorkoutJsonTest {

    private val example = """
        {
          "formato": "swish-treino/1",
          "nome": "Treino C – Pernas",
          "descanso_padrao_s": 120,
          "exercicios": [
            {
              "nome": "Agachamento livre",
              "busca": "squat",
              "tipo": "reps",
              "series": [ { "reps": 10, "peso_kg": 60 }, { "reps": 8, "peso_kg": 70 } ]
            },
            {
              "nome": "Barra fixa",
              "tipo": "reps",
              "descanso_s": 90,
              "series": [ { "reps": 6, "peso_kg": null } ]
            },
            {
              "nome": "Cadeirinha na parede",
              "busca": "wall sit",
              "tipo": "tempo",
              "descanso_s": 60,
              "series": [ { "tempo_s": 40 }, { "tempo_s": 40 } ],
              "obs": "Joelhos a 90°."
            }
          ]
        }
    """.trimIndent()

    private fun ok(text: String, keepDone: Boolean = false): Workout {
        val result = WorkoutJson.parse(text, keepDone)
        assertTrue("esperava Ok, veio $result", result is WorkoutParseResult.Ok)
        return (result as WorkoutParseResult.Ok).workout
    }

    private fun error(text: String): String {
        val result = WorkoutJson.parse(text)
        assertTrue("esperava Error, veio $result", result is WorkoutParseResult.Error)
        return (result as WorkoutParseResult.Error).message
    }

    @Test
    fun readsTheExample() {
        val w = ok(example)
        assertEquals("Treino C – Pernas", w.name)
        assertEquals(120, w.defaultRestSeconds)
        assertEquals(3, w.exercises.size)
        assertEquals(5, w.totalSets)

        val squat = w.exercises[0]
        assertEquals(ExerciseType.Reps, squat.type)
        assertEquals("squat", squat.search)
        assertEquals(SetValues(reps = 8, weightKg = 70.0), squat.sets[1].target)
        assertEquals(120, w.restFor(squat)) // sem descanso_s, usa o padrão do treino

        assertNull(w.exercises[1].sets[0].target.weightKg) // peso do corpo
        assertEquals(90, w.restFor(w.exercises[1]))

        val wallSit = w.exercises[2]
        assertEquals(ExerciseType.Time, wallSit.type)
        assertEquals(40, wallSit.sets[0].target.seconds)
        assertEquals("Joelhos a 90°.", wallSit.notes)
    }

    @Test
    fun ignoresTextAroundTheJson() {
        val w = ok("Aqui está o seu treino:\n```json\n$example\n```\nBom treino!")
        assertEquals(3, w.exercises.size)
    }

    @Test
    fun defaultRestIs90() {
        val w = ok("""{"nome":"X","exercicios":[{"nome":"Supino","series":[{"reps":10,"peso_kg":40}]}]}""")
        assertEquals(90, w.defaultRestSeconds)
    }

    @Test
    fun infersTypeFromTheFirstSet() {
        val w = ok("""{"nome":"X","exercicios":[{"nome":"Prancha","series":[{"tempo_s":45}]},{"nome":"Supino","series":[{"reps":10}]}]}""")
        assertEquals(ExerciseType.Time, w.exercises[0].type)
        assertEquals(ExerciseType.Reps, w.exercises[1].type)
        assertNull(w.exercises[1].sets[0].target.weightKg) // sem peso_kg = peso do corpo
    }

    @Test
    fun acceptsNumbersWrittenAsText() {
        val w = ok("""{"nome":"X","exercicios":[{"nome":"Rosca","series":[{"reps":"12","peso_kg":"12,5"}]}]}""")
        assertEquals(SetValues(reps = 12, weightKg = 12.5), w.exercises[0].sets[0].target)
    }

    @Test
    fun explainsWhatIsWrong() {
        assertEquals(
            "O texto não é um JSON válido. Confira se copiou tudo, do primeiro { até o último }.",
            error("sem json aqui"),
        )
        assertEquals(
            "O texto não é um JSON válido. Confira se copiou tudo, do primeiro { até o último }.",
            error("""{"nome": "X", "exercicios": [ """),
        )
        assertEquals(
            "Mande um treino por vez, ou vários dentro de um programa (formato \"swish-programa/1\", com a lista \"treinos\").",
            error("""[{"nome":"A"},{"nome":"B"}]"""),
        )
        assertEquals("Falta o campo \"nome\" do treino.", error("""{"exercicios":[]}"""))
        assertEquals(
            "Falta a lista \"exercicios\" (precisa de pelo menos um).",
            error("""{"nome":"X","exercicios":[]}"""),
        )
        assertEquals(
            "Exercício 1 (\"Supino\"): falta a lista \"series\".",
            error("""{"nome":"X","exercicios":[{"nome":"Supino"}]}"""),
        )
        assertEquals(
            "Exercício 2: falta o \"nome\".",
            error("""{"nome":"X","exercicios":[{"nome":"Supino","series":[{"reps":8}]},{"series":[]}]}"""),
        )
        assertEquals(
            "Exercício 1 (\"Supino\"), série 2: falta \"reps\".",
            error("""{"nome":"X","exercicios":[{"nome":"Supino","tipo":"reps","series":[{"reps":8},{"peso_kg":40}]}]}"""),
        )
        assertEquals(
            "Exercício 1 (\"Prancha\"), série 1: falta \"tempo_s\".",
            error("""{"nome":"X","exercicios":[{"nome":"Prancha","tipo":"tempo","series":[{"reps":8}]}]}"""),
        )
        assertEquals(
            "Exercício 1 (\"Supino\"): \"tipo\" precisa ser \"reps\" ou \"tempo\".",
            error("""{"nome":"X","exercicios":[{"nome":"Supino","tipo":"carga","series":[{"reps":8}]}]}"""),
        )
        assertEquals(
            "Exercício 1 (\"Supino\"), série 1: \"peso_kg\" precisa ser um número, ou null para peso do corpo.",
            error("""{"nome":"X","exercicios":[{"nome":"Supino","series":[{"reps":8,"peso_kg":"pesado"}]}]}"""),
        )
    }

    @Test
    fun planRoundTrips() {
        val w = ok(example)
        val json = WorkoutJson.encode(w)
        assertFalse("um plano não leva \"feito\"", json.contains("feito"))
        assertTrue(json.contains("\"peso_kg\": 60")) // 60.0 sai como 60
        assertFalse(json.contains("60.0"))
        assertEquals(w, ok(json))
    }

    @Test
    fun doneWorkoutRoundTripsAndImportsBackAsPlan() {
        val plan = ok(example)
        val done = plan.copy(
            performedAt = LocalDateTime.of(2026, 10, 29, 18, 30),
            durationMinutes = 52,
            exercises = plan.exercises.mapIndexed { i, e ->
                when (i) {
                    0 -> e.copy(sets = e.sets.map { it.copy(done = it.target.copy(weightKg = 62.5)) })
                    1 -> e // pulado
                    else -> e.copy(sets = listOf(e.sets[0].copy(done = SetValues(seconds = 35)), e.sets[1]))
                }
            },
        )
        val json = WorkoutJson.encode(done)
        assertTrue(json.contains("\"executado_em\": \"2026-10-29T18:30\""))
        assertTrue(json.contains("\"feito\": null"))

        assertEquals(done, ok(json, keepDone = true))
        // Importado de novo como plano, perde o que foi feito.
        assertEquals(plan, ok(json))
        assertEquals(plan, done.asPlan())
    }

    @Test
    fun volumeCountsOnlyDoneSetsWithWeight() {
        val w = Workout(
            name = "X",
            exercises = listOf(
                Exercise(
                    "Supino",
                    ExerciseType.Reps,
                    listOf(
                        WorkoutSet(SetValues(10, 40.0), done = SetValues(10, 40.0)),
                        WorkoutSet(SetValues(8, 50.0), done = SetValues(6, 50.0)),
                        WorkoutSet(SetValues(8, 50.0)), // não feita
                    ),
                ),
                Exercise("Barra", ExerciseType.Reps, listOf(WorkoutSet(SetValues(8), done = SetValues(8)))),
                Exercise("Prancha", ExerciseType.Time, listOf(WorkoutSet(SetValues(seconds = 45), done = SetValues(seconds = 45)))),
            ),
        )
        assertEquals(700.0, w.volumeKg, 0.001) // 10×40 + 6×50
        assertEquals(4, w.doneSets)
        assertEquals(5, w.totalSets)
    }
}

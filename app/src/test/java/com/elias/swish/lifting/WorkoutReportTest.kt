package com.elias.swish.lifting

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

class WorkoutReportTest {

    private val plan = Workout(
        name = "Treino A; peito",
        order = "A",
        days = setOf(DayOfWeek.THURSDAY, DayOfWeek.MONDAY),
        exercises = listOf(
            Exercise("Supino \"reto\"", ExerciseType.Reps, listOf(WorkoutSet(SetValues(10, 42.5)))),
            Exercise("Flexão", ExerciseType.Reps, listOf(WorkoutSet(SetValues(15)))),
            Exercise("Prancha", ExerciseType.Time, listOf(WorkoutSet(SetValues(seconds = 45)))),
        ),
    )

    private fun performed(at: LocalDateTime) = plan.copy(
        performedAt = at,
        durationMinutes = 50,
        exercises = listOf(
            plan.exercises[0].copy(sets = listOf(WorkoutSet(SetValues(10, 42.5), done = SetValues(8, 45.0)))),
            plan.exercises[1], // pulado
            plan.exercises[2].copy(sets = listOf(WorkoutSet(SetValues(seconds = 45), done = SetValues(seconds = 40)))),
        ),
    )

    private fun lines(csv: String) = csv.removePrefix("﻿").removeSuffix("\r\n").split("\r\n")

    @Test
    fun comecaComBomECabecalho() {
        val csv = WorkoutReport.csv(emptyList(), emptyList())
        assertTrue(csv.startsWith("﻿"))
        assertEquals(listOf(WorkoutReport.HEADER.joinToString(";")), lines(csv))
    }

    @Test
    fun umaLinhaPorSerieComPlanoEFeito() {
        val older = performed(LocalDateTime.of(2026, 11, 3, 7, 5))
        val newer = performed(LocalDateTime.of(2026, 11, 20, 18, 30))
        val rows = lines(WorkoutReport.csv(listOf(plan), listOf(newer, older)))

        assertEquals(1 + 3 + 3 + 3, rows.size)
        assertEquals(
            "Cadastrado;\"Treino A; peito\";A;seg · qui;;;;\"Supino \"\"reto\"\"\";reps e peso;1;10;42,5;;;;;",
            rows[1],
        )
        assertEquals("Cadastrado;\"Treino A; peito\";A;seg · qui;;;;Flexão;reps (peso do corpo);1;15;;;;;;", rows[2])
        assertEquals("Cadastrado;\"Treino A; peito\";A;seg · qui;;;;Prancha;tempo;1;;;45;;;;", rows[3])

        // Feitos do mais antigo ao mais recente.
        assertEquals(
            "Feito;\"Treino A; peito\";A;seg · qui;03/11/2026;07:05;50;\"Supino \"\"reto\"\"\";reps e peso;1;10;42,5;;8;45;;360",
            rows[4],
        )
        assertEquals("Feito;\"Treino A; peito\";A;seg · qui;03/11/2026;07:05;50;Flexão;reps (peso do corpo);1;15;;;;;;", rows[5])
        assertEquals("Feito;\"Treino A; peito\";A;seg · qui;03/11/2026;07:05;50;Prancha;tempo;1;;;45;;;40;", rows[6])
        assertTrue(rows[7].startsWith("Feito;\"Treino A; peito\";A;seg · qui;20/11/2026;18:30;"))
    }

    @Test
    fun nomeDoArquivoTemAData() {
        assertEquals("swish-musculacao-2026-12-10.csv", WorkoutReport.fileName(LocalDate.of(2026, 12, 10)))
    }
}

package com.elias.swish.lifting

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.THURSDAY
import java.time.DayOfWeek.TUESDAY
import java.time.DayOfWeek.WEDNESDAY

class ProgramJsonTest {

    private fun treino(nome: String, extra: String = "") = """
        { "nome": "$nome", $extra "exercicios": [ { "nome": "Supino", "series": [ { "reps": 10, "peso_kg": 40 } ] } ] }
    """.trimIndent()

    private fun program(result: ImportParseResult): ProgramPlan {
        assertTrue("esperava programa, veio $result", result is ImportParseResult.Program)
        return (result as ImportParseResult.Program).plan
    }

    @Test
    fun leProgramaComTreinosEDiasDeCadaUm() {
        val plan = program(
            ProgramJson.parse(
                """
                Aqui está:
                {
                  "formato": "swish-programa/1",
                  "nome": "Hipertrofia ABC",
                  "objetivo": "hipertrofia",
                  "treinos": [
                    ${treino("Treino A", "\"ordem\": \"A\", \"dias\": [\"seg\", \"qui\"],")},
                    ${treino("Treino B", "\"ordem\": \"B\", \"dias\": [\"ter\", \"sex\"],")}
                  ]
                }
                """.trimIndent(),
            ),
        )
        assertEquals("Hipertrofia ABC", plan.name)
        assertEquals("hipertrofia", plan.goal)
        assertEquals(listOf("Treino A", "Treino B"), plan.workouts.map { it.name })
        assertEquals(setOf(MONDAY, THURSDAY), plan.workouts[0].days)
        assertEquals(setOf(TUESDAY, FRIDAY), plan.workouts[1].days)
    }

    @Test
    fun semOrdemNemDiasDistribuiPelosDiasDisponiveis() {
        val plan = program(
            ProgramJson.parse(
                """
                { "formato": "swish-programa/1", "nome": "ABC", "dias_disponiveis": ["seg", "ter", "qua", "qui", "sex"],
                  "treinos": [ ${treino("A")}, ${treino("B")}, ${treino("C")} ] }
                """.trimIndent(),
            ),
        )
        assertEquals(listOf("A", "B", "C"), plan.workouts.map { it.order })
        // seg A, ter B, qua C, qui A, sex B
        assertEquals(setOf(MONDAY, THURSDAY), plan.workouts[0].days)
        assertEquals(setOf(TUESDAY, FRIDAY), plan.workouts[1].days)
        assertEquals(setOf(WEDNESDAY), plan.workouts[2].days)
    }

    @Test
    fun diasDoTreinoGanhamDosDiasDisponiveis() {
        val plan = program(
            ProgramJson.parse(
                """
                { "nome": "AB", "dias_disponiveis": ["seg", "ter", "qua"],
                  "treinos": [ ${treino("A", "\"dias\": [\"sex\"],")}, ${treino("B")} ] }
                """.trimIndent(),
            ),
        )
        assertEquals(setOf(FRIDAY), plan.workouts[0].days)
        assertEquals(emptySet<Any>(), plan.workouts[1].days)
    }

    @Test
    fun maisTreinosQueDiasDeixaOsUltimosSemDia() {
        val workouts = listOf("A", "B", "C").map { Workout(it, emptyList(), order = it) }
        val spread = ProgramJson.distribute(workouts, setOf(MONDAY, THURSDAY))
        assertEquals(listOf(setOf(MONDAY), setOf(THURSDAY), emptySet()), spread.map { it.days })
    }

    @Test
    fun distribuiNaOrdemDaDivisaoMesmoForaDeOrdemNaLista() {
        val workouts = listOf("B", "A").map { Workout(it, emptyList(), order = it) }
        val spread = ProgramJson.distribute(workouts, setOf(MONDAY, TUESDAY))
        assertEquals(setOf(TUESDAY), spread[0].days) // B
        assertEquals(setOf(MONDAY), spread[1].days) // A
    }

    @Test
    fun treinoAvulsoContinuaValendo() {
        val result = ProgramJson.parse("{ \"formato\": \"swish-treino/1\", " + treino("Treino X").removePrefix("{"))
        assertTrue(result is ImportParseResult.Single)
        assertEquals("Treino X", (result as ImportParseResult.Single).workout.name)
    }

    @Test
    fun erroApontaOTreinoEOExercicio() {
        val result = ProgramJson.parse(
            """
            { "formato": "swish-programa/1", "nome": "P", "treinos": [
              ${treino("Treino A")},
              { "nome": "Treino B", "exercicios": [ { "nome": "Remada", "series": [ { "peso_kg": 30 } ] } ] }
            ] }
            """.trimIndent(),
        )
        assertEquals(
            ImportParseResult.Error("Treino 2 (\"Treino B\"): Exercício 1 (\"Remada\"), série 1: falta \"reps\"."),
            result,
        )
    }

    @Test
    fun programaSemTreinosOuSemNomeDaErro() {
        assertEquals(
            ImportParseResult.Error("Falta a lista \"treinos\" do programa (precisa de pelo menos um)."),
            ProgramJson.parse("{ \"formato\": \"swish-programa/1\", \"nome\": \"P\", \"treinos\": [] }"),
        )
        assertEquals(
            ImportParseResult.Error("Falta o campo \"nome\" do programa."),
            ProgramJson.parse("{ \"treinos\": [ ${treino("A")} ] }"),
        )
    }

    @Test
    fun duracaoEmSemanasETreinoComFormatoDentro() {
        val plan = program(
            ProgramJson.parse(
                "{ \"formato\": \"swish-programa/1\", \"nome\": \"Ciclo 02\", \"duracao_semanas\": 4, " +
                    "\"treinos\": [ { \"formato\": \"swish-treino/1\", " + treino("Treino A").removePrefix("{") + " ] }",
            ),
        )
        assertEquals(4, plan.weeks)
        assertEquals(plan, program(ProgramJson.parse(ProgramJson.encode(plan))))
        assertEquals(
            ImportParseResult.Error("\"duracao_semanas\" precisa ser um número de semanas, como 4."),
            ProgramJson.parse("{ \"nome\": \"P\", \"duracao_semanas\": \"um mês\", \"treinos\": [ ${treino("A")} ] }"),
        )
    }

    @Test
    fun diaDisponivelInvalidoDaErro() {
        val result = ProgramJson.parse("{ \"nome\": \"P\", \"dias_disponiveis\": [\"segunda\", \"feriado\"], \"treinos\": [ ${treino("A")} ] }")
        assertEquals(ImportParseResult.Error("O dia \"feriado\" não existe. Use seg, ter, qua, qui, sex, sab ou dom."), result)
    }

    @Test
    fun idaEVoltaDoPrograma() {
        val plan = program(
            ProgramJson.parse(
                "{ \"nome\": \"ABC\", \"objetivo\": \"força\", \"dias_disponiveis\": [\"seg\", \"qua\"], \"treinos\": [ ${treino("A")}, ${treino("B")} ] }",
            ),
        )
        val again = program(ProgramJson.parse(ProgramJson.encode(plan)))
        assertEquals(plan, again)
        assertTrue(ProgramJson.encode(plan).contains("\"formato\": \"swish-programa/1\""))
    }

    @Test
    fun exportarProgramaNaoLevaOFeito() {
        val done = Workout(
            "A",
            listOf(Exercise("Supino", ExerciseType.Reps, listOf(WorkoutSet(SetValues(10, 40.0), done = SetValues(9, 40.0, rir = 1))))),
        )
        val json = ProgramJson.encode(ProgramPlan("P", listOf(done)))
        assertTrue(!json.contains("feito"))
        assertNull(program(ProgramJson.parse(json)).goal)
    }
}

package com.elias.swish.lifting

import com.elias.swish.schedule.Weekdays
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.round

/**
 * O relatório da musculação em CSV: os treinos cadastrados (os planos) e os treinos feitos,
 * uma linha por série, numa tabela só. A coluna "Tipo" separa os dois; filtrando por ela
 * na planilha dá para ver só um.
 *
 * Feito para abrir no Excel e no Google Planilhas em português: separador ";", vírgula
 * decimal e o BOM do UTF-8 no começo (sem ele o Excel embaralha os acentos).
 */
object WorkoutReport {

    const val MIME = "text/csv"

    private const val BOM = "﻿"
    private const val SEP = ";"
    private const val PLANNED = "Cadastrado"
    private const val DONE = "Feito"

    val HEADER = listOf(
        "Tipo", "Programa", "Treino", "Ordem", "Dias", "Data", "Hora", "Duração (min)",
        "Exercício", "Medida", "Série",
        "Reps (plano)", "Peso kg (plano)", "Tempo s (plano)",
        "Reps (feito)", "Peso kg (feito)", "Tempo s (feito)", "Volume kg (feito)", "RIR (feito)",
    )

    /**
     * [plans] na ordem da lista do app, com [Workout.program] preenchido com o programa de cada um; [logs] em qualquer ordem (saem do mais antigo ao
     * mais recente, a ordem natural de uma planilha).
     */
    fun csv(plans: List<Workout>, logs: List<Workout>): String {
        val rows = buildList {
            add(HEADER)
            plans.forEach { addAll(rows(PLANNED, it)) }
            logs.sortedBy { it.performedAt }.forEach { addAll(rows(DONE, it)) }
        }
        return BOM + rows.joinToString("\r\n", postfix = "\r\n") { row -> row.joinToString(SEP, transform = ::cell) }
    }

    /** "swish-musculacao-2026-12-10.csv" */
    fun fileName(today: LocalDate): String = "swish-musculacao-$today.csv"

    private fun rows(kind: String, workout: Workout): List<List<String>> {
        val at: LocalDateTime? = workout.performedAt
        val head = listOf(
            kind,
            workout.program.orEmpty(),
            workout.name,
            workout.order.orEmpty(),
            Weekdays.summary(workout.days),
            at?.toLocalDate()?.let { "%02d/%02d/%04d".format(it.dayOfMonth, it.monthValue, it.year) }.orEmpty(),
            at?.let { "%02d:%02d".format(it.hour, it.minute) }.orEmpty(),
            workout.durationMinutes?.toString().orEmpty(),
        )
        return workout.exercises.flatMap { e ->
            e.sets.mapIndexed { i, set ->
                head + listOf(e.name, measure(e, set), "${i + 1}") + values(e.type, set.target) +
                    values(e.type, set.done) + volume(e.type, set.done) + rir(e.type, set.done)
            }
        }
    }

    private fun measure(exercise: Exercise, set: WorkoutSet): String = when {
        exercise.type == ExerciseType.Time -> "tempo"
        set.target.weightKg == null && set.done?.weightKg == null -> "reps (peso do corpo)"
        else -> "reps e peso"
    }

    /** Reps, peso e tempo de uma série; vazios onde não se aplicam ou se a série não foi feita. */
    private fun values(type: ExerciseType, v: SetValues?): List<String> = when {
        v == null -> listOf("", "", "")
        type == ExerciseType.Time -> listOf("", "", "${v.seconds}")
        else -> listOf("${v.reps}", v.weightKg?.let(::number).orEmpty(), "")
    }

    private fun volume(type: ExerciseType, done: SetValues?): String =
        if (type != ExerciseType.Reps || done?.weightKg == null) "" else number(done.reps * done.weightKg)

    /** O RIR anotado ("0" a "4+"), só nas séries de reps feitas. */
    private fun rir(type: ExerciseType, done: SetValues?): String =
        done?.rir?.takeIf { type == ExerciseType.Reps }?.let(::rirLabel).orEmpty()

    /** 40.0 → "40"; 42.5 → "42,5" (vírgula decimal, como a planilha em português espera). */
    private fun number(value: Double): String {
        val rounded = round(value * 100) / 100
        return if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString().replace('.', ',')
    }

    /** Aspas em volta só quando o texto tem ";", aspas ou quebra de linha (aspas internas dobram). */
    private fun cell(text: String): String =
        if (text.any { it == ';' || it == '"' || it == '\n' || it == '\r' }) "\"" + text.replace("\"", "\"\"") + "\"" else text
}

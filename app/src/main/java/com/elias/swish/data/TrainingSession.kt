package com.elias.swish.data

import java.time.LocalDate
import kotlin.math.roundToInt

/** Um treino salvo. Na parte do banco de dados isto vira uma tabela do Room. */
data class TrainingSession(
    val id: Long,
    val date: LocalDate,
    val made: Int,
    val attempts: Int,
    val durationMinutes: Int,
) {
    val pct: Int get() = pctOf(made, attempts)
}

fun pctOf(made: Int, attempts: Int): Int =
    if (attempts == 0) 0 else (made * 100f / attempts).roundToInt()

package com.elias.swish.data

import java.time.LocalDate

/** Números agregados que o Início e o Histórico mostram. */
data class Overview(
    val weekSessions: Int,
    val weekShots: Int,
    val avgPct: Int,
    val totalShots: Int,
    val bestPct: Int,
)

/** "Semana" = os últimos 7 dias, contando hoje. */
fun List<TrainingSession>.overview(today: LocalDate = LocalDate.now()): Overview {
    val weekStart = today.minusDays(6)
    val week = filter { !it.date.isBefore(weekStart) }
    return Overview(
        weekSessions = week.size,
        weekShots = week.sumOf { it.attempts },
        avgPct = pctOf(sumOf { it.made }, sumOf { it.attempts }),
        totalShots = sumOf { it.attempts },
        bestPct = maxOfOrNull { it.pct } ?: 0,
    )
}

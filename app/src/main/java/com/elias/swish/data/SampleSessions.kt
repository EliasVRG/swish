package com.elias.swish.data

import java.time.LocalDate

/**
 * Treinos de exemplo, os mesmos números do protótipo, com datas relativas a hoje
 * para os totais da semana fazerem sentido. Some quando o banco de dados entrar.
 */
fun sampleSessions(today: LocalDate = LocalDate.now()): List<TrainingSession> = listOf(
    TrainingSession(6, today.minusDays(1), made = 38, attempts = 60, durationMinutes = 24),
    TrainingSession(5, today.minusDays(3), made = 31, attempts = 55, durationMinutes = 22),
    TrainingSession(4, today.minusDays(5), made = 40, attempts = 70, durationMinutes = 30),
    TrainingSession(3, today.minusDays(7), made = 27, attempts = 50, durationMinutes = 20),
    TrainingSession(2, today.minusDays(9), made = 33, attempts = 62, durationMinutes = 26),
    TrainingSession(1, today.minusDays(11), made = 25, attempts = 52, durationMinutes = 21),
)

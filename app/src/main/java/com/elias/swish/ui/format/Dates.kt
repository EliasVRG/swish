package com.elias.swish.ui.format

import java.time.LocalDate

// Nomes fixos em vez de DateTimeFormatter: o formatador do Java põe ponto
// nas abreviações ("qui.", "out.") e o protótipo usa sem ponto.
private val weekdaysShort = listOf("Seg", "Ter", "Qua", "Qui", "Sex", "Sáb", "Dom")
private val weekdaysLong = listOf("Segunda", "Terça", "Quarta", "Quinta", "Sexta", "Sábado", "Domingo")
private val months = listOf("jan", "fev", "mar", "abr", "mai", "jun", "jul", "ago", "set", "out", "nov", "dez")

/** "Qui, 23 out" */
fun LocalDate.shortLabel(): String =
    "${weekdaysShort[dayOfWeek.value - 1]}, $dayOfMonth ${months[monthValue - 1]}"

/** "Sábado, 24 out" */
fun LocalDate.longLabel(): String =
    "${weekdaysLong[dayOfWeek.value - 1]}, $dayOfMonth ${months[monthValue - 1]}"

/** "23/10" */
fun LocalDate.dayMonth(): String = "%02d/%02d".format(dayOfMonth, monthValue)

package com.elias.swish.schedule

import java.text.Normalizer
import java.time.DayOfWeek

/**
 * Os dias da semana como aparecem no JSON e na tela: "seg", "ter", "qua", "qui", "sex",
 * "sab", "dom". Usado pelos dias de cada treino de musculação e pelos dias do arremesso.
 */
object Weekdays {
    /** Na ordem da semana brasileira de academia: segunda primeiro. */
    val ORDER: List<DayOfWeek> = DayOfWeek.entries.toList()

    private val codes = mapOf(
        DayOfWeek.MONDAY to "seg",
        DayOfWeek.TUESDAY to "ter",
        DayOfWeek.WEDNESDAY to "qua",
        DayOfWeek.THURSDAY to "qui",
        DayOfWeek.FRIDAY to "sex",
        DayOfWeek.SATURDAY to "sab",
        DayOfWeek.SUNDAY to "dom",
    )
    private val byCode = codes.entries.associate { (day, code) -> code to day }

    /** "seg" (sem acento, para o JSON e as preferências). */
    fun code(day: DayOfWeek): String = codes.getValue(day)

    /** "Seg", "Sáb" (para a tela). */
    fun label(day: DayOfWeek): String = when (day) {
        DayOfWeek.SATURDAY -> "Sáb"
        else -> code(day).replaceFirstChar { it.uppercase() }
    }

    /** Uma letra para os botões pequenos: S T Q Q S S D. */
    fun initial(day: DayOfWeek): String = label(day).take(1)

    /**
     * Lê um dia escrito de vários jeitos: "seg", "Segunda", "segunda-feira", "SÁB", "sábado".
     * Vale pelas 3 primeiras letras, sem acento. Devolve null se não for um dia.
     */
    fun parse(text: String): DayOfWeek? {
        val plain = Normalizer.normalize(text.trim().lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}"), "")
        return byCode[plain.take(3)]
    }

    /** Os dias em ordem da semana, como "seg · qui" (vazio se não houver nenhum). */
    fun summary(days: Set<DayOfWeek>): String = ORDER.filter { it in days }.joinToString(" · ") { code(it) }
}

package com.elias.swish.schedule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek

class WeekdaysTest {
    @Test
    fun leDiasDeVariosJeitos() {
        assertEquals(DayOfWeek.MONDAY, Weekdays.parse("seg"))
        assertEquals(DayOfWeek.MONDAY, Weekdays.parse("Segunda-feira"))
        assertEquals(DayOfWeek.SATURDAY, Weekdays.parse("SÁB"))
        assertEquals(DayOfWeek.SATURDAY, Weekdays.parse("sábado"))
        assertEquals(DayOfWeek.WEDNESDAY, Weekdays.parse(" quarta "))
        assertNull(Weekdays.parse("mon"))
        assertNull(Weekdays.parse(""))
    }

    @Test
    fun escreveNaOrdemDaSemana() {
        assertEquals("seg · qui · dom", Weekdays.summary(setOf(DayOfWeek.SUNDAY, DayOfWeek.THURSDAY, DayOfWeek.MONDAY)))
        assertEquals("Sáb", Weekdays.label(DayOfWeek.SATURDAY))
        assertEquals("Q", Weekdays.initial(DayOfWeek.THURSDAY))
    }
}

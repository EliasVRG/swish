package com.elias.swish.schedule

import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SATURDAY
import java.time.DayOfWeek.THURSDAY
import java.time.DayOfWeek.TUESDAY
import java.time.DayOfWeek.WEDNESDAY
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleTest {
    // Semana de 9 a 15 de novembro de 2026: segunda é dia 9.
    private val mon = LocalDate.of(2026, 11, 9)
    private val tue = mon.plusDays(1)
    private val wed = mon.plusDays(2)
    private val thu = mon.plusDays(3)
    private val sat = mon.plusDays(5)

    // A na segunda, B na quarta, arremesso na terça e no sábado: 4 dias na semana.
    private val schedule = Schedule(
        workouts = listOf(
            ScheduledWorkout("Treino A", "A", setOf(MONDAY)),
            ScheduledWorkout("Treino B", "B", setOf(WEDNESDAY)),
            ScheduledWorkout("Sem dia", null, emptySet()),
        ),
        shotDays = setOf(TUESDAY, SATURDAY),
    )

    private fun lifting(date: LocalDate, order: String?, name: String = "Treino $order") =
        Activity(Kind.Lifting, date, name, order)

    private fun shots(date: LocalDate) = Activity(Kind.Shots, date)

    @Test
    fun plannedDaysAndCount() {
        assertEquals(listOf(Planned(Kind.Lifting, "Treino A", "A")), schedule.plannedOn(MONDAY))
        assertEquals(listOf(Planned(Kind.Shots, "Arremesso")), schedule.plannedOn(SATURDAY))
        assertTrue(schedule.plannedOn(THURSDAY).isEmpty())
        assertEquals(4, schedule.daysPerWeek)
    }

    @Test
    fun weekStatuses() {
        val week = schedule.week(today = wed, activities = listOf(lifting(mon, "A")))
        assertEquals(7, week.size)
        assertEquals(mon, week.first().date)
        assertEquals(
            listOf(DayStatus.Done, DayStatus.Missed, DayStatus.Today, DayStatus.Rest, DayStatus.Rest, DayStatus.Upcoming, DayStatus.Rest),
            week.map { it.status },
        )
    }

    @Test
    fun otherWorkoutStillCompletesTheDay() {
        val day = schedule.day(mon, today = thu, activities = listOf(lifting(mon, "B")))
        assertEquals(DayStatus.Done, day.status)
        assertTrue(day.items.single().done)
        assertTrue(day.extras.isEmpty())
    }

    @Test
    fun matchesBySameOrderFirst() {
        // Dois treinos no mesmo dia; fez o B primeiro e depois o A, os dois casam certo.
        val two = Schedule(
            listOf(ScheduledWorkout("Treino A", "A", setOf(MONDAY)), ScheduledWorkout("Treino B", "B", setOf(MONDAY))),
            emptySet(),
        )
        val day = two.day(mon, today = mon, activities = listOf(lifting(mon, "B")))
        assertEquals(listOf(false, true), day.items.map { it.done })
        assertEquals(DayStatus.Today, day.status)
    }

    @Test
    fun matchesByNameWhenThereIsNoOrder() {
        val noOrder = Schedule(
            listOf(ScheduledWorkout("Pernas", null, setOf(MONDAY)), ScheduledWorkout("Braços", null, setOf(MONDAY))),
            emptySet(),
        )
        val day = noOrder.day(mon, today = mon, activities = listOf(lifting(mon, null, "braços ")))
        assertEquals(listOf(false, true), day.items.map { it.done })
    }

    @Test
    fun workoutOnRestDayIsAnExtra() {
        val day = schedule.day(thu, today = thu, activities = listOf(shots(thu), shots(wed)))
        assertEquals(DayStatus.Rest, day.status)
        assertEquals(listOf(shots(thu)), day.extras)
    }

    @Test
    fun streakCountsOnlyPlannedDays() {
        // Semana anterior toda cumprida (seg A, ter arremesso, qua B, sáb arremesso) e esta até quarta.
        val prev = mon.minusDays(7)
        val done = listOf(
            lifting(prev, "A"), shots(prev.plusDays(1)), lifting(prev.plusDays(2), "B"), shots(prev.plusDays(5)),
            lifting(mon, "A"), shots(tue), lifting(wed, "B"),
            shots(thu), // dia de descanso: não soma
        )
        assertEquals(Streak(7, 7), schedule.streak(today = thu, activities = done))
    }

    @Test
    fun todayDoesNotBreakUntilItEnds() {
        val done = listOf(lifting(mon, "A"), shots(tue))
        assertEquals(Streak(2, 2), schedule.streak(today = wed, activities = done))
    }

    @Test
    fun missedDayBreaksTheStreakButKeepsTheRecord() {
        val prev = mon.minusDays(7)
        val done = listOf(
            lifting(prev, "A"), shots(prev.plusDays(1)), lifting(prev.plusDays(2), "B"), // 3 seguidos
            // faltou o sábado anterior
            lifting(mon, "A"), shots(tue),
        )
        assertEquals(Streak(2, 3), schedule.streak(today = wed, activities = done))
    }

    @Test
    fun emptyScheduleOrNothingDone() {
        assertEquals(Streak(0, 0), Schedule(listOf(ScheduledWorkout("A", "A", emptySet())), emptySet()).streak(thu, listOf(shots(thu))))
        assertEquals(Streak(0, 0), schedule.streak(thu, emptyList()))
        assertTrue(Schedule(emptyList(), emptySet()).isEmpty)
    }
}

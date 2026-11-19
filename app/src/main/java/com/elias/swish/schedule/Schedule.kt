package com.elias.swish.schedule

import java.time.DayOfWeek
import java.time.LocalDate

/** Os dois tipos de treino do app. */
enum class Kind { Shots, Lifting }

/** Um treino de musculação com os dias fixos dele ("Treino A", seg e qui). */
data class ScheduledWorkout(val name: String, val order: String?, val days: Set<DayOfWeek>)

/** Algo marcado para um dia da semana: o Arremesso ou um treino de musculação. */
data class Planned(val kind: Kind, val name: String, val order: String? = null)

/** Algo feito num dia: uma sessão de arremesso salva ou um treino de musculação em Feitos. */
data class Activity(val kind: Kind, val date: LocalDate, val name: String = "", val order: String? = null)

/** Um item planejado do dia e se já foi feito. */
data class PlanItem(val planned: Planned, val done: Boolean)

enum class DayStatus {
    /** Nada planejado. Não conta para a ofensiva, nem a quebra. */
    Rest,
    /** Tudo o que estava planejado foi feito. */
    Done,
    /** Já passou e faltou algo. Quebra a ofensiva. */
    Missed,
    /** É hoje e ainda falta algo. Só vira falta quando o dia acabar. */
    Today,
    /** Ainda vai chegar. */
    Upcoming,
}

/**
 * Um dia da agenda: o que estava planejado (com o feito de cada item), o que foi feito
 * fora do plano ([extras]) e como o dia ficou.
 */
data class DayPlan(
    val date: LocalDate,
    val items: List<PlanItem>,
    val extras: List<Activity>,
    val status: DayStatus,
)

/** [current]: dias planejados cumpridos seguidos até hoje. [best]: o maior que já houve. */
data class Streak(val current: Int, val best: Int)

/**
 * A agenda da semana: os dias fixos de cada treino de musculação e os dias do Arremesso.
 * É a mesma toda semana. Tudo aqui é cálculo puro, sem Android, para dar para testar.
 *
 * Regras da ofensiva:
 * - Só contam os dias com algo planejado. Dia sem nada é descanso e não quebra.
 * - Um dia conta quando tudo o que estava planejado nele foi feito.
 * - Na musculação vale qualquer treino: se era o A e você fez o B, o dia está cumprido.
 *   Na tela, o treino feito marca primeiro o planejado de mesma ordem ou nome.
 * - Hoje só quebra a ofensiva depois que acabar.
 * - Treino feito em dia de descanso aparece na agenda, mas não soma na ofensiva.
 * - A agenda atual vale também para o passado: mudar os dias muda a conta.
 */
class Schedule(
    val workouts: List<ScheduledWorkout>,
    val shotDays: Set<DayOfWeek>,
) {
    /** Sem nenhum dia marcado em lugar nenhum: não há agenda nem ofensiva. */
    val isEmpty: Boolean get() = shotDays.isEmpty() && workouts.all { it.days.isEmpty() }

    /** Quantos dias da semana têm algo planejado. */
    val daysPerWeek: Int get() = Weekdays.ORDER.count { plannedOn(it).isNotEmpty() }

    /** O que está marcado para esse dia da semana: Arremesso primeiro, depois os treinos na ordem. */
    fun plannedOn(day: DayOfWeek): List<Planned> {
        val shots = if (day in shotDays) listOf(Planned(Kind.Shots, "Arremesso")) else emptyList()
        val lifting = workouts.filter { day in it.days }.map { Planned(Kind.Lifting, it.name, it.order) }
        return shots + lifting
    }

    /** Um dia, cruzando o planejado com o que foi feito em [activities] (pode ter outros dias). */
    fun day(date: LocalDate, today: LocalDate, activities: List<Activity>): DayPlan =
        dayFrom(date, today, activities.filter { it.date == date })

    /** Segunda a domingo da semana de [today]. */
    fun week(today: LocalDate, activities: List<Activity>): List<DayPlan> {
        val monday = today.with(DayOfWeek.MONDAY)
        val byDate = activities.groupBy { it.date }
        return (0L until 7L).map { monday.plusDays(it) }.map { dayFrom(it, today, byDate[it].orEmpty()) }
    }

    fun streak(today: LocalDate, activities: List<Activity>): Streak {
        if (isEmpty) return Streak(0, 0)
        val byDate = activities.groupBy { it.date }
        fun status(date: LocalDate) = dayFrom(date, today, byDate[date].orEmpty()).status

        // Atual: de hoje para trás, até o primeiro dia planejado que faltou.
        var current = 0
        val first = activities.minOfOrNull { it.date } ?: today
        var date = today
        while (!date.isBefore(first)) {
            when (status(date)) {
                DayStatus.Done -> current++
                DayStatus.Missed -> break
                else -> Unit
            }
            date = date.minusDays(1)
        }

        // Recorde: do primeiro treino feito até hoje.
        var best = 0
        var run = 0
        date = first
        while (!date.isAfter(today)) {
            when (status(date)) {
                DayStatus.Done -> {
                    run++
                    best = maxOf(best, run)
                }
                DayStatus.Missed -> run = 0
                else -> Unit
            }
            date = date.plusDays(1)
        }
        return Streak(current, maxOf(best, current))
    }

    private fun dayFrom(date: LocalDate, today: LocalDate, done: List<Activity>): DayPlan {
        val planned = plannedOn(date.dayOfWeek)
        val left = done.toMutableList()
        val doneFlags = BooleanArray(planned.size)

        // Arremesso: qualquer sessão no dia cumpre; as outras sessões do dia também ficam com ele.
        planned.forEachIndexed { i, p ->
            if (p.kind == Kind.Shots && left.any { it.kind == Kind.Shots }) {
                doneFlags[i] = true
                left.removeAll { it.kind == Kind.Shots }
            }
        }
        // Musculação: primeiro quem tem a mesma ordem ou o mesmo nome, depois qualquer treino que sobrou.
        for (sameOnly in listOf(true, false)) {
            planned.forEachIndexed { i, p ->
                if (p.kind != Kind.Lifting || doneFlags[i]) return@forEachIndexed
                val match = left.firstOrNull { it.kind == Kind.Lifting && (!sameOnly || same(p, it)) }
                if (match != null) {
                    doneFlags[i] = true
                    left.remove(match)
                }
            }
        }

        val items = planned.mapIndexed { i, p -> PlanItem(p, doneFlags[i]) }
        val status = when {
            planned.isEmpty() -> DayStatus.Rest
            items.all { it.done } -> DayStatus.Done
            date.isBefore(today) -> DayStatus.Missed
            date == today -> DayStatus.Today
            else -> DayStatus.Upcoming
        }
        return DayPlan(date, items, left, status)
    }

    private fun same(planned: Planned, done: Activity): Boolean =
        if (planned.order != null && done.order != null) planned.order.equals(done.order, ignoreCase = true)
        else planned.name.trim().equals(done.name.trim(), ignoreCase = true)
}

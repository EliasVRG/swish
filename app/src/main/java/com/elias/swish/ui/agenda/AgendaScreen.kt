package com.elias.swish.ui.agenda

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.elias.swish.R
import com.elias.swish.schedule.Activity
import com.elias.swish.schedule.DayPlan
import com.elias.swish.schedule.DayStatus
import com.elias.swish.schedule.Kind
import com.elias.swish.schedule.PlanItem
import com.elias.swish.schedule.Planned
import com.elias.swish.schedule.Schedule
import com.elias.swish.schedule.ScheduledWorkout
import com.elias.swish.schedule.Streak
import com.elias.swish.schedule.Weekdays
import com.elias.swish.ui.components.SectionLabel
import com.elias.swish.ui.components.SwishCard
import com.elias.swish.ui.format.shortLabel
import com.elias.swish.ui.lifting.OrderBadge
import com.elias.swish.ui.theme.RecRed
import com.elias.swish.ui.theme.SwishTheme
import com.elias.swish.ui.theme.TextBody
import java.time.DayOfWeek
import java.time.LocalDate

/**
 * A aba Agenda: a ofensiva, a semana em bolinhas e o que tem em cada dia.
 * Hoje, tocar num item que falta começa esse treino.
 */
@Composable
fun AgendaScreen(
    schedule: Schedule,
    activities: List<Activity>,
    today: LocalDate,
    onStart: (Planned) -> Unit,
    modifier: Modifier = Modifier,
) {
    val week = schedule.week(today, activities)
    val streak = schedule.streak(today, activities)

    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SectionLabel(if (schedule.isEmpty) "Sem dias marcados" else "${schedule.daysPerWeek}x por semana")
            Text("Agenda", style = MaterialTheme.typography.headlineLarge)
        }

        if (schedule.isEmpty) {
            EmptySchedule()
            return@Column
        }

        StreakCard(streak, schedule.daysPerWeek)
        WeekStrip(week, today)
        week.forEach { day ->
            if (day.status == DayStatus.Rest && day.extras.isEmpty()) {
                RestLine(day, isToday = day.date == today)
            } else {
                DayCard(day, isToday = day.date == today, onStart = onStart)
            }
        }
        Text(
            "A ofensiva conta só os dias com treino marcado. Um dia vale quando tudo dele foi feito; " +
                "na musculação vale qualquer treino. Hoje só quebra quando o dia acabar.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun EmptySchedule() {
    SwishCard(Modifier.fillMaxWidth(), radius = 16.dp, contentPadding = PaddingValues(16.dp), spacing = 8.dp) {
        Text("Escolha os dias para montar a agenda", style = MaterialTheme.typography.titleMedium)
        Text(
            "Musculação: no ⋮ do treino, Editar, e marque os dias. Ou mande \"dias\" no JSON.\n" +
                "Arremesso: no cartão Dias de arremesso, na tela inicial.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextBody,
        )
    }
}

@Composable
private fun StreakCard(streak: Streak, daysPerWeek: Int) {
    SwishCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                Modifier
                    .size(52.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.ic_flame),
                    contentDescription = null,
                    tint = if (streak.current > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(30.dp),
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    "${streak.current}",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    if (streak.current == 1) "dia de ofensiva" else "dias de ofensiva",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextBody,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("${streak.best}", style = MaterialTheme.typography.titleLarge)
                Text("recorde", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "meta: $daysPerWeek/sem",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }
    }
}

/** S T Q Q S S D com o dia do mês e uma bolinha do jeito que o dia ficou. */
@Composable
private fun WeekStrip(week: List<DayPlan>, today: LocalDate) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        week.forEach { day ->
            val isToday = day.date == today
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isToday) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent)
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    Weekdays.initial(day.date.dayOfWeek),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "${day.date.dayOfMonth}",
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
                StatusDot(day.status)
            }
        }
    }
}

@Composable
private fun StatusDot(status: DayStatus) {
    val primary = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.outline
    val modifier = Modifier.size(10.dp)
    when (status) {
        DayStatus.Done -> Box(modifier.background(primary, CircleShape))
        DayStatus.Missed -> Box(modifier.background(RecRed, CircleShape))
        DayStatus.Today -> Box(modifier.border(2.dp, primary, CircleShape))
        DayStatus.Upcoming -> Box(modifier.border(1.5.dp, outline, CircleShape))
        DayStatus.Rest -> Spacer(modifier)
    }
}

@Composable
private fun RestLine(day: DayPlan, isToday: Boolean) {
    Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            day.date.shortLabel(),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text("descanso", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DayCard(day: DayPlan, isToday: Boolean, onStart: (Planned) -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    SwishCard(
        Modifier
            .fillMaxWidth()
            .then(if (isToday) Modifier.border(1.dp, MaterialTheme.colorScheme.primary, shape) else Modifier),
        radius = 16.dp,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 14.dp),
        spacing = 10.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (isToday) "Hoje · ${day.date.shortLabel()}" else day.date.shortLabel(),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
            StatusLabel(day.status)
        }
        day.items.forEach { item ->
            ItemRow(item, canStart = isToday && !item.done, onStart = { onStart(item.planned) })
        }
        if (day.extras.isNotEmpty()) {
            Text(
                "Feito fora do plano: " + day.extras.joinToString(" · ") { if (it.kind == Kind.Shots) "Arremesso" else it.name },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatusLabel(status: DayStatus) {
    val (text, color) = when (status) {
        DayStatus.Done -> "feito" to MaterialTheme.colorScheme.primary
        DayStatus.Missed -> "faltou" to RecRed
        DayStatus.Today -> "falta" to MaterialTheme.colorScheme.onSurfaceVariant
        DayStatus.Upcoming -> "" to MaterialTheme.colorScheme.onSurfaceVariant
        DayStatus.Rest -> "descanso" to MaterialTheme.colorScheme.onSurfaceVariant
    }
    if (text.isNotEmpty()) Text(text, style = MaterialTheme.typography.labelMedium, color = color)
}

@Composable
private fun ItemRow(item: PlanItem, canStart: Boolean, onStart: () -> Unit) {
    val p = item.planned
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .then(if (canStart) Modifier.clickable(onClick = onStart) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when {
            p.kind == Kind.Lifting && p.order != null -> OrderBadge(p.order)
            else -> Box(
                Modifier
                    .size(32.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(if (p.kind == Kind.Shots) R.drawable.ic_ball else R.drawable.ic_dumbbell),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Text(
            p.name,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
            color = if (item.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        when {
            item.done -> Icon(
                painterResource(R.drawable.ic_check),
                contentDescription = "Feito",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            canStart -> Text(
                "Começar",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.End,
            )
        }
    }
}

@Preview(widthDp = 390, heightDp = 1200, showBackground = true, backgroundColor = 0xFF0E0F11)
@Composable
private fun AgendaPreview() {
    val today = LocalDate.of(2026, 11, 12) // quinta
    val schedule = Schedule(
        workouts = listOf(
            ScheduledWorkout("Treino A – Peito e tríceps", "A", setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)),
            ScheduledWorkout("Treino B – Costas e bíceps", "B", setOf(DayOfWeek.TUESDAY, DayOfWeek.FRIDAY)),
        ),
        shotDays = setOf(DayOfWeek.WEDNESDAY, DayOfWeek.SATURDAY),
    )
    val activities = listOf(
        Activity(Kind.Lifting, today.minusDays(3), "Treino A – Peito e tríceps", "A"),
        Activity(Kind.Lifting, today.minusDays(2), "Treino B – Costas e bíceps", "B"),
        Activity(Kind.Shots, today.minusDays(4)),
    )
    SwishTheme { AgendaScreen(schedule, activities, today, onStart = {}) }
}

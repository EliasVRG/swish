package com.elias.swish.ui.lifting

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.elias.swish.lifting.Exercise
import com.elias.swish.lifting.ExerciseProgress
import com.elias.swish.lifting.ExerciseType
import com.elias.swish.lifting.LiftingStats
import com.elias.swish.lifting.ProgressMetric
import com.elias.swish.lifting.SetValues
import com.elias.swish.lifting.Workout
import com.elias.swish.lifting.WorkoutSet
import com.elias.swish.ui.components.SectionLabel
import com.elias.swish.ui.components.StatTile
import com.elias.swish.ui.components.SwishCard
import com.elias.swish.ui.format.dayMonth
import com.elias.swish.ui.format.formatKg
import com.elias.swish.ui.format.formatVolume
import com.elias.swish.ui.theme.BarMuted
import com.elias.swish.ui.theme.SwishTheme
import com.elias.swish.ui.theme.TextBody
import java.time.LocalDateTime
import java.util.Locale

/** Quantos treinos cabem lado a lado nos gráficos (o mesmo do histórico do arremesso). */
private const val CHART_SESSIONS = 7

/**
 * O topo de Feitos: totais, o volume dos últimos treinos e a evolução de um exercício
 * escolhido nos chips. Mesmo estilo do gráfico de aproveitamento do arremesso.
 */
@Composable
fun LiftingProgress(logs: List<Workout>, modifier: Modifier = Modifier) {
    val chronological = LiftingStats.chronological(logs)
    if (chronological.isEmpty()) return
    val recent = chronological.takeLast(CHART_SESSIONS)

    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile("${chronological.size}", "treinos feitos", Modifier.weight(1f))
            StatTile(
                formatVolume(chronological.sumOf { it.volumeKg }),
                "kg de volume no total",
                Modifier.weight(1f),
                valueColor = MaterialTheme.colorScheme.primary,
            )
        }
        BarChart(
            title = "Volume (kg)",
            caption = "últimos ${recent.size} treinos",
            values = recent.map { it.volumeKg },
            topLabels = recent.map { compactKg(it.volumeKg) },
            bottomLabels = recent.map { it.performedAt!!.toLocalDate().dayMonth() },
        )
        ExerciseChart(logs)
    }
}

/** A evolução de um exercício: chips para escolher e as barras do melhor número de cada treino. */
@Composable
private fun ExerciseChart(logs: List<Workout>) {
    val names = LiftingStats.exerciseNames(logs)
    if (names.isEmpty()) return
    var chosen by rememberSaveable { mutableStateOf(names.first()) }
    val progress = LiftingStats.progress(logs, chosen, CHART_SESSIONS)
        ?: LiftingStats.progress(logs, names.first(), CHART_SESSIONS)
        ?: return

    SwishCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
        SectionLabel("Evolução por exercício")
        Row(
            Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            names.forEach { name -> Chip(name, selected = name.equals(progress.name, ignoreCase = true)) { chosen = name } }
        }
        Text(
            progressSummary(progress),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Bars(
            values = progress.points.map { it.value },
            topLabels = progress.points.map { metricValue(progress.metric, it.value) },
            bottomLabels = progress.points.map { it.performedAt.toLocalDate().dayMonth() },
        )
    }
}

/** "Maior carga por treino · recorde 45 kg · +5 kg desde 05/11" */
private fun progressSummary(p: ExerciseProgress): String {
    val (what, unit) = when (p.metric) {
        ProgressMetric.WeightKg -> "Maior carga por treino" to "kg"
        ProgressMetric.Reps -> "Reps na melhor série" to "reps"
        ProgressMetric.Seconds -> "Tempo na melhor série" to "s"
    }
    val parts = mutableListOf(what, "recorde ${metricValue(p.metric, p.best)} $unit")
    if (p.points.size > 1) {
        val sign = if (p.change > 0) "+" else if (p.change < 0) "−" else "±"
        parts += "$sign${metricValue(p.metric, kotlin.math.abs(p.change))} $unit desde ${p.points.first().performedAt.toLocalDate().dayMonth()}"
    }
    return parts.joinToString(" · ")
}

private fun metricValue(metric: ProgressMetric, value: Double): String =
    if (metric == ProgressMetric.WeightKg) formatKg(value) else "${value.toInt()}"

/** 850 → "850"; 4320 → "4,3k"; 12000 → "12k" (cabe em cima de uma barra estreita). */
private fun compactKg(value: Double): String =
    if (value < 1000) "${Math.round(value)}"
    else "%.1f".format(Locale.forLanguageTag("pt-BR"), value / 1000).removeSuffix(",0") + "k"

@Composable
private fun BarChart(
    title: String,
    caption: String,
    values: List<Double>,
    topLabels: List<String>,
    bottomLabels: List<String>,
) {
    SwishCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel(title, Modifier.weight(1f))
            Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Bars(values, topLabels, bottomLabels)
    }
}

/** Barras do mais antigo (esquerda) ao mais recente (laranja), com o número em cima e a data embaixo. */
@Composable
private fun Bars(values: List<Double>, topLabels: List<String>, bottomLabels: List<String>) {
    val max = (values.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                values.forEachIndexed { i, v ->
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.Bottom),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(topLabels[i], style = MaterialTheme.typography.labelSmall, color = TextBody, maxLines = 1)
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height((v * 110 / max).toFloat().coerceAtLeast(6f).dp)
                                .background(
                                    if (i == values.lastIndex) MaterialTheme.colorScheme.primary else BarMuted,
                                    RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp),
                                ),
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            bottomLabels.forEach {
                Text(
                    it,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Text(
        text,
        modifier = Modifier
            .clip(shape)
            .background(if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.background, shape)
            .border(
                1.dp,
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        style = MaterialTheme.typography.labelMedium,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@Preview(widthDp = 390, heightDp = 844, showBackground = true, backgroundColor = 0xFF0E0F11)
@Composable
private fun LiftingProgressPreview() {
    val logs = listOf(40.0, 42.5, 42.5, 45.0, 47.5).mapIndexed { i, kg ->
        Workout(
            name = "Treino A",
            exercises = listOf(
                Exercise("Supino reto", ExerciseType.Reps, List(4) { WorkoutSet(SetValues(10, kg), done = SetValues(10, kg)) }),
                Exercise("Prancha", ExerciseType.Time, listOf(WorkoutSet(SetValues(seconds = 45), done = SetValues(seconds = 40 + i * 5)))),
            ),
            performedAt = LocalDateTime.of(2026, 11, 3 + i * 3, 18, 0),
            durationMinutes = 45,
        )
    }
    SwishTheme { LiftingProgress(logs, Modifier.padding(20.dp)) }
}

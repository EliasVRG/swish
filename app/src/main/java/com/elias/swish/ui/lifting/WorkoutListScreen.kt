package com.elias.swish.ui.lifting

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.elias.swish.lifting.Exercise
import com.elias.swish.lifting.ExerciseType
import com.elias.swish.lifting.SetValues
import com.elias.swish.lifting.Workout
import com.elias.swish.lifting.WorkoutParseResult
import com.elias.swish.lifting.WorkoutSet
import com.elias.swish.ui.components.SecondaryButton
import com.elias.swish.ui.components.SwishCard
import com.elias.swish.ui.format.formatVolume
import com.elias.swish.ui.format.shortLabel
import com.elias.swish.ui.theme.SwishTheme
import com.elias.swish.ui.theme.TextBody
import java.time.LocalDateTime

/**
 * Início da aba Musculação. "Treinos" lista os planos importados (tocar abre o treino,
 * segurar apaga); "Feitos" lista os treinos já feitos (tocar abre o resumo).
 */
@Composable
fun WorkoutListScreen(
    workouts: List<StoredWorkout>,
    logs: List<StoredWorkout>,
    showingDone: Boolean,
    onShowingDoneChange: (Boolean) -> Unit,
    onStart: (StoredWorkout) -> Unit,
    onOpenDone: (Workout) -> Unit,
    onImport: (String) -> WorkoutParseResult,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var importing by rememberSaveable { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<StoredWorkout?>(null) }

    Column(modifier.fillMaxSize()) {
        Column(
            Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Musculação", style = MaterialTheme.typography.headlineLarge)
            Segmented(
                options = listOf("Treinos", "Feitos"),
                selected = if (showingDone) 1 else 0,
                onSelect = { onShowingDoneChange(it == 1) },
            )
        }

        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (showingDone) {
                if (logs.isEmpty()) item { EmptyNote("Os treinos que você terminar aparecem aqui.") }
                items(logs, key = { it.id }) { DoneCard(it.workout, onClick = { onOpenDone(it.workout) }) }
            } else {
                if (workouts.isEmpty()) {
                    item {
                        EmptyNote(
                            "Nenhum treino ainda. Toque em Importar JSON, copie o pedido para o GPT " +
                                "e cole aqui o JSON que ele devolver.",
                        )
                    }
                }
                items(workouts, key = { it.id }) {
                    PlanCard(it.workout, onClick = { onStart(it) }, onLongClick = { deleting = it })
                }
            }
        }

        if (!showingDone) {
            SecondaryButton(
                "Importar JSON",
                onClick = { importing = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
            )
        }
    }

    if (importing) {
        ImportSheet(onImport = onImport, onDismiss = { importing = false })
    }

    deleting?.let { target ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Apagar treino?") },
            text = { Text("\"${target.workout.name}\" sai da lista. Os treinos já feitos com ele continuam em Feitos.") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(target.id)
                    deleting = null
                }) { Text("Apagar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancelar") } },
        )
    }
}

/** Duas ou mais opções lado a lado; a escolhida fica laranja. */
@Composable
private fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(12.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        options.forEachIndexed { i, label ->
            val isSelected = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .clickable { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun EmptyNote(text: String) {
    SwishCard(Modifier.fillMaxWidth(), radius = 16.dp, contentPadding = PaddingValues(16.dp)) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = TextBody)
    }
}

/** Cartão de um plano: nome, números, até 3 exercícios e a etiqueta "isometria" se tiver exercício por tempo. */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
private fun PlanCard(workout: Workout, onClick: () -> Unit, onLongClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    SwishCard(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        radius = 18.dp,
        contentPadding = PaddingValues(16.dp),
        spacing = 6.dp,
    ) {
        Text(workout.name, style = MaterialTheme.typography.titleLarge)
        Text(
            "${workout.exercises.size} exercícios · ${workout.totalSets} séries · descanso ${workout.defaultRestSeconds} s",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
            Modifier.padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            workout.exercises.take(3).forEach { Tag(it.name) }
            if (workout.exercises.size > 3) Tag("+${workout.exercises.size - 3}")
            if (workout.exercises.any { it.type == ExerciseType.Time }) Tag("isometria", accent = true)
        }
    }
}

@Composable
private fun Tag(text: String, accent: Boolean = false) {
    val color = if (accent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Text(
        text,
        modifier = Modifier
            .background(
                if (accent) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.background,
                RoundedCornerShape(50),
            )
            .border(
                1.dp,
                if (accent) MaterialTheme.colorScheme.primary.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(50),
            )
            .padding(horizontal = 8.dp, vertical = 3.dp),
        style = MaterialTheme.typography.labelSmall,
        color = color,
    )
}

/** Cartão de um treino feito: quando, quanto durou, séries e volume. */
@Composable
private fun DoneCard(workout: Workout, onClick: () -> Unit) {
    SwishCard(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        radius = 18.dp,
        contentPadding = PaddingValues(16.dp),
        spacing = 6.dp,
    ) {
        Text(workout.name, style = MaterialTheme.typography.titleLarge)
        Text(
            listOfNotNull(
                workout.performedAt?.let(::performedLabel),
                workout.durationMinutes?.let { "$it min" },
                "${workout.doneSets} séries",
                "${formatVolume(workout.volumeKg)} kg de volume",
            ).joinToString(" · "),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** "Qui, 29 out · 18:30" */
fun performedLabel(at: LocalDateTime): String =
    "${at.toLocalDate().shortLabel()} · %02d:%02d".format(at.hour, at.minute)

private fun previewWorkout(name: String, performedAt: LocalDateTime? = null) = Workout(
    name = name,
    exercises = listOf(
        Exercise("Supino reto", ExerciseType.Reps, List(4) { WorkoutSet(SetValues(10, 40.0), done = SetValues(10, 40.0)) }),
        Exercise("Desenvolvimento", ExerciseType.Reps, List(3) { WorkoutSet(SetValues(10, 14.0)) }),
        Exercise("Tríceps corda", ExerciseType.Reps, List(3) { WorkoutSet(SetValues(12, 25.0)) }),
        Exercise("Prancha", ExerciseType.Time, List(3) { WorkoutSet(SetValues(seconds = 45)) }),
    ),
    performedAt = performedAt,
    durationMinutes = performedAt?.let { 48 },
)

@Preview(widthDp = 390, heightDp = 844, showBackground = true, backgroundColor = 0xFF0E0F11)
@Composable
private fun WorkoutListPreview() {
    SwishTheme {
        WorkoutListScreen(
            workouts = listOf(
                StoredWorkout(1, previewWorkout("Treino A – Peito, ombro e tríceps")),
                StoredWorkout(2, previewWorkout("Treino B – Costas e bíceps")),
            ),
            logs = emptyList(),
            showingDone = false,
            onShowingDoneChange = {},
            onStart = {},
            onOpenDone = {},
            onImport = { WorkoutParseResult.Error("") },
            onDelete = {},
        )
    }
}

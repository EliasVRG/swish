package com.elias.swish.ui.lifting

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.elias.swish.R
import com.elias.swish.lifting.Exercise
import com.elias.swish.lifting.ExerciseType
import com.elias.swish.lifting.SetValues
import com.elias.swish.lifting.Workout
import com.elias.swish.lifting.WorkoutSet
import com.elias.swish.lifting.addExercise
import com.elias.swish.lifting.addSet
import com.elias.swish.lifting.isBodyweight
import com.elias.swish.lifting.moveExercise
import com.elias.swish.lifting.removeExercise
import com.elias.swish.lifting.removeSet
import com.elias.swish.lifting.toggleDay
import com.elias.swish.lifting.renamed
import com.elias.swish.lifting.updateExercise
import com.elias.swish.lifting.updateSet
import com.elias.swish.lifting.withBodyweight
import com.elias.swish.lifting.withDefaultRest
import com.elias.swish.lifting.withOrder
import com.elias.swish.lifting.withType
import com.elias.swish.ui.components.PrimaryButton
import com.elias.swish.ui.components.SecondaryButton
import com.elias.swish.ui.components.SectionLabel
import com.elias.swish.ui.components.SwishCard
import com.elias.swish.ui.components.WeekdayPicker
import com.elias.swish.ui.format.formatKg
import com.elias.swish.ui.theme.SwishTheme

/**
 * Edição de um plano: nome, descanso, exercícios (ordem, tipo, peso do corpo, descanso próprio,
 * observação) e séries. Nada é gravado até tocar em Salvar; voltar com mudanças pergunta antes.
 */
@Composable
fun WorkoutEditScreen(
    edit: WorkoutEdit,
    onChange: ((Workout) -> Workout) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val draft = edit.draft
    var confirmDiscard by remember { mutableStateOf(false) }
    var typing by remember { mutableStateOf<Typing?>(null) }
    val leave: () -> Unit = {
        if (edit.changed) {
            confirmDiscard = true
        } else {
            onCancel()
        }
    }
    BackHandler(onBack = leave)

    Column(modifier.fillMaxSize()) {
        Row(
            Modifier.padding(start = 8.dp, end = 20.dp, top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(onClick = leave, modifier = Modifier.size(44.dp)) {
                Icon(painterResource(R.drawable.ic_back), contentDescription = "Voltar")
            }
            Text("Editar treino", style = MaterialTheme.typography.headlineMedium)
        }

        Column(
            Modifier
                .weight(1f)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SwishCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp), spacing = 12.dp) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = draft.order.orEmpty(),
                        onValueChange = { order -> onChange { it.withOrder(order) } },
                        label = { Text("Ordem") },
                        placeholder = { Text("A") },
                        singleLine = true,
                        modifier = Modifier.width(88.dp),
                    )
                    OutlinedTextField(
                        value = draft.name,
                        onValueChange = { name -> onChange { it.renamed(name) } },
                        label = { Text("Nome do treino") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Stepper(
                    label = "Descanso padrão entre séries (s)",
                    value = "${draft.defaultRestSeconds}",
                    enabled = true,
                    onMinus = { onChange { it.withDefaultRest(it.defaultRestSeconds - REST_STEP) } },
                    onPlus = { onChange { it.withDefaultRest(it.defaultRestSeconds + REST_STEP) } },
                    onTapValue = {
                        typing = Typing("Descanso padrão (s)", "${draft.defaultRestSeconds}", decimal = false) { v ->
                            onChange { it.withDefaultRest(v.toInt()) }
                        }
                    },
                    modifier = Modifier.width(200.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (draft.days.isEmpty()) "Dias deste treino (nenhum: fica fora da agenda)" else "Dias deste treino",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    WeekdayPicker(draft.days, onToggle = { day -> onChange { it.toggleDay(day) } })
                }
            }

            draft.exercises.forEachIndexed { i, exercise ->
                ExerciseEditor(
                    index = i,
                    count = draft.exercises.size,
                    exercise = exercise,
                    defaultRest = draft.defaultRestSeconds,
                    onChange = { change -> onChange { it.updateExercise(i, change) } },
                    onMove = { delta -> onChange { it.moveExercise(i, delta) } },
                    onRemove = { onChange { it.removeExercise(i) } },
                    onType = { typing = it },
                )
            }

            SecondaryButton("+ Exercício", onClick = { onChange { it.addExercise() } }, modifier = Modifier.fillMaxWidth())
        }

        Column(
            Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            edit.error?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            }
            PrimaryButton("Salvar", onClick = onSave)
        }
    }

    typing?.let { t ->
        NumberDialog(
            title = t.title,
            initial = t.initial,
            decimal = t.decimal,
            onConfirm = { value ->
                t.apply(value)
                typing = null
            },
            onDismiss = { typing = null },
        )
    }

    if (confirmDiscard) {
        AlertDialog(
            onDismissRequest = { confirmDiscard = false },
            title = { Text("Descartar as mudanças?") },
            text = { Text("O treino continua como estava antes de editar.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDiscard = false
                    onCancel()
                }) { Text("Descartar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmDiscard = false }) { Text("Continuar editando") } },
        )
    }
}

/** Um número sendo digitado: título da caixa, valor atual e o que fazer com o novo. */
private class Typing(val title: String, val initial: String, val decimal: Boolean, val apply: (Double) -> Unit)

@Composable
private fun ExerciseEditor(
    index: Int,
    count: Int,
    exercise: Exercise,
    defaultRest: Int,
    onChange: ((Exercise) -> Exercise) -> Unit,
    onMove: (Int) -> Unit,
    onRemove: () -> Unit,
    onType: (Typing) -> Unit,
) {
    SwishCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp), spacing = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel("Exercício ${index + 1}", Modifier.weight(1f))
            // A seta de voltar girada serve de seta para cima e para baixo.
            IconButton(onClick = { onMove(-1) }, enabled = index > 0) {
                Icon(painterResource(R.drawable.ic_back), contentDescription = "Subir", modifier = Modifier.rotate(90f))
            }
            IconButton(onClick = { onMove(1) }, enabled = index < count - 1) {
                Icon(painterResource(R.drawable.ic_back), contentDescription = "Descer", modifier = Modifier.rotate(-90f))
            }
            IconButton(onClick = onRemove) {
                Icon(painterResource(R.drawable.ic_delete), contentDescription = "Remover exercício", tint = MaterialTheme.colorScheme.error)
            }
        }

        OutlinedTextField(
            value = exercise.name,
            onValueChange = { name -> onChange { it.copy(name = name) } },
            label = { Text("Nome") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = exercise.search.orEmpty(),
            onValueChange = { search -> onChange { it.copy(search = search) } },
            label = { Text("Nome em inglês (para o Como fazer)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Segmented(
            options = listOf("Reps e peso", "Por tempo"),
            selected = if (exercise.type == ExerciseType.Time) 1 else 0,
            onSelect = { i -> onChange { it.withType(if (i == 1) ExerciseType.Time else ExerciseType.Reps) } },
        )

        if (exercise.type == ExerciseType.Reps) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Peso do corpo", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Switch(
                    checked = exercise.isBodyweight,
                    onCheckedChange = { on -> onChange { it.withBodyweight(on) } },
                    colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary),
                )
            }
        }

        // Descanso próprio: sem ele vale o padrão do treino.
        val rest = exercise.restSeconds
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Stepper(
                label = if (rest == null) "Descanso (s) · padrão do treino" else "Descanso (s) · só deste exercício",
                value = "${rest ?: defaultRest}",
                enabled = true,
                onMinus = { onChange { it.copy(restSeconds = ((it.restSeconds ?: defaultRest) - REST_STEP).coerceAtLeast(0)) } },
                onPlus = { onChange { it.copy(restSeconds = (it.restSeconds ?: defaultRest) + REST_STEP) } },
                onTapValue = {
                    onType(Typing("Descanso de ${exercise.name.ifBlank { "exercício" }} (s)", "${rest ?: defaultRest}", decimal = false) { v ->
                        onChange { it.copy(restSeconds = v.toInt()) }
                    })
                },
                modifier = Modifier.weight(1f),
            )
            if (rest != null) {
                TextButton(onClick = { onChange { it.copy(restSeconds = null) } }) { Text("Usar padrão") }
            }
        }

        SectionLabel("Séries")
        exercise.sets.forEachIndexed { j, set ->
            SetEditor(
                number = j + 1,
                type = exercise.type,
                values = set.target,
                canRemove = exercise.sets.size > 1,
                onChange = { change -> onChange { it.updateSet(j, change) } },
                onRemove = { onChange { it.removeSet(j) } },
                onType = onType,
            )
        }
        TextButton(onClick = { onChange { it.addSet() } }) { Text("+ Série") }

        OutlinedTextField(
            value = exercise.notes.orEmpty(),
            onValueChange = { notes -> onChange { it.copy(notes = notes) } },
            label = { Text("Observação (opcional)") },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SetEditor(
    number: Int,
    type: ExerciseType,
    values: SetValues,
    canRemove: Boolean,
    onChange: ((SetValues) -> SetValues) -> Unit,
    onRemove: () -> Unit,
    onType: (Typing) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("$number", modifier = Modifier.width(18.dp), style = MaterialTheme.typography.titleLarge)
        when (type) {
            ExerciseType.Reps -> {
                Stepper(
                    label = "Reps",
                    value = "${values.reps}",
                    enabled = true,
                    onMinus = { onChange { it.copy(reps = it.reps - 1) } },
                    onPlus = { onChange { it.copy(reps = it.reps + 1) } },
                    onTapValue = {
                        onType(Typing("Reps da série $number", "${values.reps}", decimal = false) { v ->
                            onChange { it.copy(reps = v.toInt()) }
                        })
                    },
                    modifier = Modifier.weight(1f),
                )
                val kg = values.weightKg
                if (kg == null) {
                    Column(Modifier.weight(1f)) {
                        Text("Peso", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("corpo", style = MaterialTheme.typography.titleLarge)
                    }
                } else {
                    Stepper(
                        label = "Peso (kg)",
                        value = formatKg(kg),
                        enabled = true,
                        onMinus = { onChange { it.copy(weightKg = (it.weightKg ?: 0.0) - WEIGHT_STEP) } },
                        onPlus = { onChange { it.copy(weightKg = (it.weightKg ?: 0.0) + WEIGHT_STEP) } },
                        onTapValue = {
                            onType(Typing("Peso da série $number (kg)", formatKg(kg), decimal = true) { v ->
                                onChange { it.copy(weightKg = v) }
                            })
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            ExerciseType.Time -> Stepper(
                label = "Tempo (s)",
                value = "${values.seconds}",
                enabled = true,
                onMinus = { onChange { it.copy(seconds = it.seconds - SECONDS_STEP) } },
                onPlus = { onChange { it.copy(seconds = it.seconds + SECONDS_STEP) } },
                onTapValue = {
                    onType(Typing("Tempo da série $number (s)", "${values.seconds}", decimal = false) { v ->
                        onChange { it.copy(seconds = v.toInt()) }
                    })
                },
                modifier = Modifier.weight(1f),
            )
        }
        IconButton(onClick = onRemove, enabled = canRemove, modifier = Modifier.size(40.dp)) {
            Icon(
                painterResource(R.drawable.ic_delete),
                contentDescription = "Remover série $number",
                tint = if (canRemove) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

private const val REST_STEP = 15
private const val WEIGHT_STEP = 2.5
private const val SECONDS_STEP = 5

@Preview(widthDp = 390, heightDp = 1400, showBackground = true, backgroundColor = 0xFF0E0F11)
@Composable
private fun WorkoutEditPreview() {
    val plan = Workout(
        name = "Treino A – Peito, ombro e tríceps",
        exercises = listOf(
            Exercise(
                "Supino reto com barra",
                ExerciseType.Reps,
                listOf(SetValues(12, 30.0), SetValues(10, 40.0), SetValues(8, 45.0)).map { WorkoutSet(it) },
                search = "bench press",
                restSeconds = 120,
            ),
            Exercise("Prancha", ExerciseType.Time, List(3) { WorkoutSet(SetValues(seconds = 45)) }, search = "plank"),
        ),
    )
    SwishTheme {
        WorkoutEditScreen(
            edit = WorkoutEdit(1, plan, plan),
            onChange = {},
            onSave = {},
            onCancel = {},
        )
    }
}

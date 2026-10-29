package com.elias.swish.ui.lifting

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.elias.swish.R
import com.elias.swish.lifting.Countdown
import com.elias.swish.lifting.Exercise
import com.elias.swish.lifting.ExerciseType
import com.elias.swish.lifting.SetValues
import com.elias.swish.lifting.Workout
import com.elias.swish.lifting.WorkoutRun
import com.elias.swish.lifting.WorkoutSet
import com.elias.swish.ui.components.PctBar
import com.elias.swish.ui.components.PrimaryButton
import com.elias.swish.ui.components.SecondaryButton
import com.elias.swish.ui.components.SectionLabel
import com.elias.swish.ui.components.SwishCard
import com.elias.swish.ui.format.formatKg
import com.elias.swish.ui.theme.DoneGreen
import com.elias.swish.ui.theme.SwishTheme
import com.elias.swish.ui.theme.TextBody
import java.time.LocalDateTime

/**
 * O treino em andamento: um exercício por vez, com as séries para ajustar e marcar.
 * Marcar uma série começa o descanso; uma série por tempo começa com 3 s de preparação.
 * Avançar e pular exercício é sempre com os botões de baixo ou com os chips de cima.
 */
@Composable
fun WorkoutRunScreen(
    run: WorkoutRun,
    countdown: Countdown?,
    now: Long,
    onEdit: ((WorkoutRun) -> WorkoutRun) -> Unit,
    onToggleSet: (Int) -> Unit,
    onStartTimedSet: (Int) -> Unit,
    onAdjustRest: (Int) -> Unit,
    onDismissCountdown: () -> Unit,
    onStopHold: () -> Unit,
    howTo: HowToState?,
    onOpenHowTo: (Exercise) -> Unit,
    onCloseHowTo: () -> Unit,
    onFinish: () -> Unit,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Tela não apaga sozinha durante o treino: o descanso fica à vista.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    var confirmLeave by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<ValueEdit?>(null) }
    // Com o cronômetro na tela, o voltar é dele (pula ou cancela).
    BackHandler(enabled = countdown == null) { confirmLeave = true }

    val exercise = run.exercise
    val nextSet = run.nextSet
    val sets = rememberLazyListState()
    LaunchedEffect(run.exerciseIndex) { sets.scrollToItem(0) }

    Box(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopBar(run.workout, onBack = { confirmLeave = true })
            ExerciseChips(run, onSelect = { i -> onEdit { it.goTo(i) } })

            LazyColumn(
                Modifier.weight(1f),
                state = sets,
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item { ExerciseHeader(run, onHowTo = { onOpenHowTo(exercise) }) }
                itemsIndexed(exercise.sets, key = { j, _ -> "${run.exerciseIndex}-$j" }) { j, set ->
                    SetRow(
                        number = j + 1,
                        type = exercise.type,
                        set = set,
                        values = set.done ?: run.draft(j),
                        isNext = j == nextSet,
                        onStepReps = { d -> onEdit { it.stepReps(j, d) } },
                        onStepWeight = { d -> onEdit { it.stepWeight(j, d) } },
                        onStepSeconds = { d -> onEdit { it.stepSeconds(j, d) } },
                        onTapValue = { kind -> editing = ValueEdit(j, kind) },
                        onCheck = { onToggleSet(j) },
                        onPlay = { onStartTimedSet(j) },
                    )
                }
            }

            Footer(
                run = run,
                onToggleSet = onToggleSet,
                onStartTimedSet = onStartTimedSet,
                onPrevious = { onEdit { it.goTo(it.exerciseIndex - 1) } },
                onNext = { onEdit { it.goTo(it.exerciseIndex + 1) } },
                onFinish = onFinish,
            )
        }

        if (countdown != null) {
            CountdownOverlay(
                countdown = countdown,
                now = now,
                run = run,
                onAdjustRest = onAdjustRest,
                onDismiss = onDismissCountdown,
                onStopHold = onStopHold,
            )
        }
    }

    howTo?.let { HowToSheet(it, onDismiss = onCloseHowTo) }

    editing?.let { edit ->
        val current = run.draft(edit.set)
        NumberDialog(
            title = when (edit.kind) {
                ValueKind.Reps -> "Reps da série ${edit.set + 1}"
                ValueKind.Weight -> "Peso da série ${edit.set + 1} (kg)"
                ValueKind.Seconds -> "Tempo da série ${edit.set + 1} (s)"
            },
            initial = when (edit.kind) {
                ValueKind.Reps -> current.reps.toString()
                ValueKind.Weight -> current.weightKg?.let(::formatKg).orEmpty()
                ValueKind.Seconds -> current.seconds.toString()
            },
            decimal = edit.kind == ValueKind.Weight,
            onConfirm = { value ->
                onEdit {
                    when (edit.kind) {
                        ValueKind.Reps -> it.setReps(edit.set, value.toInt())
                        ValueKind.Weight -> it.setWeight(edit.set, value)
                        ValueKind.Seconds -> it.setSeconds(edit.set, value.toInt())
                    }
                }
                editing = null
            },
            onDismiss = { editing = null },
        )
    }

    if (confirmLeave) {
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text("Sair do treino?") },
            text = { Text("As séries marcadas não serão guardadas. Para guardar, use Finalizar no último exercício.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmLeave = false
                    onLeave()
                }) { Text("Sair", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { confirmLeave = false }) { Text("Continuar treino") } },
        )
    }
}

private enum class ValueKind { Reps, Weight, Seconds }

/** Qual número está sendo digitado: o toque no número abre o teclado, para não precisar de 10 toques no +. */
private data class ValueEdit(val set: Int, val kind: ValueKind)

@Composable
private fun TopBar(workout: Workout, onBack: () -> Unit) {
    val pct = if (workout.totalSets == 0) 0 else workout.doneSets * 100 / workout.totalSets
    Row(
        Modifier.padding(start = 8.dp, end = 20.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
            Icon(painterResource(R.drawable.ic_back), contentDescription = "Sair do treino")
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SectionLabel(workout.name)
            PctBar(pct, Modifier.fillMaxWidth(), height = 6.dp)
        }
    }
}

/** Um chip por exercício, para pular direto para qualquer um. Os feitos ganham o check verde. */
@Composable
private fun ExerciseChips(run: WorkoutRun, onSelect: (Int) -> Unit) {
    val state = rememberLazyListState()
    LaunchedEffect(run.exerciseIndex) { state.animateScrollToItem(run.exerciseIndex) }
    LazyRow(
        state = state,
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        itemsIndexed(run.workout.exercises) { i, e ->
            val current = i == run.exerciseIndex
            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (current) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                        else MaterialTheme.colorScheme.surfaceContainer,
                    )
                    .border(
                        1.dp,
                        if (current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(50),
                    )
                    .clickable { onSelect(i) }
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    "${i + 1}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (e.isDone) {
                    Icon(
                        painterResource(R.drawable.ic_check),
                        contentDescription = "feito",
                        tint = DoneGreen,
                        modifier = Modifier.size(14.dp),
                    )
                }
                Text(
                    e.name.split(' ').take(2).joinToString(" "),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (current) MaterialTheme.colorScheme.onSurface else TextBody,
                )
            }
        }
    }
}

@Composable
private fun ExerciseHeader(run: WorkoutRun, onHowTo: () -> Unit) {
    val e = run.exercise
    Column(Modifier.padding(top = 8.dp, bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(
            "Exercício ${run.exerciseIndex + 1} de ${run.workout.exercises.size} · " +
                if (e.type == ExerciseType.Time) "por tempo" else "reps e peso",
        )
        Text(e.name, style = MaterialTheme.typography.headlineLarge)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Descanso de ${run.workout.restFor(e)} s",
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onHowTo) {
                Icon(painterResource(R.drawable.ic_tip), contentDescription = null, modifier = Modifier.size(18.dp))
                Text("Como fazer", modifier = Modifier.padding(start = 6.dp))
            }
        }
        e.notes?.let {
            SwishCard(Modifier.fillMaxWidth(), radius = 14.dp, contentPadding = PaddingValues(14.dp)) {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = TextBody)
            }
        }
    }
}

/**
 * Uma série: número, os ajustes (reps e peso, ou tempo) e o botão da direita.
 * A próxima a fazer tem borda laranja; as feitas ficam apagadas, com o check verde (tocar desfaz).
 */
@Composable
private fun SetRow(
    number: Int,
    type: ExerciseType,
    set: WorkoutSet,
    values: SetValues,
    isNext: Boolean,
    onStepReps: (Int) -> Unit,
    onStepWeight: (Double) -> Unit,
    onStepSeconds: (Int) -> Unit,
    onTapValue: (ValueKind) -> Unit,
    onCheck: () -> Unit,
    onPlay: () -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    val editable = !set.isDone
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, if (isNext) MaterialTheme.colorScheme.primary else Color.Transparent, shape)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            "$number",
            modifier = Modifier.width(22.dp),
            style = MaterialTheme.typography.titleLarge,
            color = if (isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            Modifier
                .weight(1f)
                .alpha(if (set.isDone) 0.55f else 1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (type) {
                ExerciseType.Reps -> {
                    Stepper(
                        label = "Reps",
                        value = "${values.reps}",
                        enabled = editable,
                        onMinus = { onStepReps(-1) },
                        onPlus = { onStepReps(1) },
                        onTapValue = { onTapValue(ValueKind.Reps) },
                        modifier = Modifier.weight(1f),
                    )
                    if (set.target.weightKg == null) {
                        StaticField("Peso", "corpo", Modifier.weight(1f))
                    } else {
                        Stepper(
                            label = "Peso (kg)",
                            value = values.weightKg?.let(::formatKg) ?: "corpo",
                            enabled = editable,
                            onMinus = { onStepWeight(-WEIGHT_STEP) },
                            onPlus = { onStepWeight(WEIGHT_STEP) },
                            onTapValue = { onTapValue(ValueKind.Weight) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                ExerciseType.Time -> Stepper(
                    label = "Tempo (s)",
                    value = "${values.seconds}",
                    enabled = editable,
                    onMinus = { onStepSeconds(-SECONDS_STEP) },
                    onPlus = { onStepSeconds(SECONDS_STEP) },
                    onTapValue = { onTapValue(ValueKind.Seconds) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        // Reps: o check marca e desmarca. Tempo: o play começa a série; depois de feita, o check desfaz.
        val timedToStart = type == ExerciseType.Time && !set.isDone
        RoundAction(
            icon = if (timedToStart) R.drawable.ic_play else R.drawable.ic_check,
            description = when {
                set.isDone -> "Desfazer série $number"
                timedToStart -> "Iniciar série $number"
                else -> "Concluir série $number"
            },
            done = set.isDone,
            highlighted = isNext,
            onClick = if (timedToStart) onPlay else onCheck,
        )
    }
}

@Composable
private fun Stepper(
    label: String,
    value: String,
    enabled: Boolean,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    onTapValue: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            StepButton("−", "Menos", enabled, onMinus)
            Text(
                value,
                modifier = Modifier
                    .weight(1f)
                    .clickable(enabled = enabled, onClick = onTapValue),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Clip,
            )
            StepButton("+", "Mais", enabled, onPlus)
        }
    }
}

@Composable
private fun StepButton(symbol: String, description: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(enabled = enabled, onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(symbol, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun StaticField(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box(Modifier.size(width = 80.dp, height = 34.dp), contentAlignment = Alignment.CenterStart) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = TextBody)
        }
    }
}

@Composable
private fun RoundAction(icon: Int, description: String, done: Boolean, highlighted: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(if (done) DoneGreen else MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(2.dp, if (highlighted) MaterialTheme.colorScheme.primary else Color.Transparent, CircleShape)
            .clickable(onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(icon),
            contentDescription = description,
            tint = if (done) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(22.dp),
        )
    }
}

/** Embaixo: a ação da próxima série (ou o aviso de exercício concluído) e Anterior / Pular / Próximo / Finalizar. */
@Composable
private fun Footer(
    run: WorkoutRun,
    onToggleSet: (Int) -> Unit,
    onStartTimedSet: (Int) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onFinish: () -> Unit,
) {
    val exercise = run.exercise
    val nextSet = run.nextSet
    val next = run.nextExercise
    Column(
        Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        when {
            nextSet == null -> DoneBanner(next)
            exercise.type == ExerciseType.Time -> PrimaryButton(
                "Iniciar série ${nextSet + 1} · ${run.draft(nextSet).seconds} s",
                onClick = { onStartTimedSet(nextSet) },
            )
            else -> PrimaryButton("Concluir série ${nextSet + 1}", onClick = { onToggleSet(nextSet) })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondaryButton("Anterior", onClick = onPrevious, modifier = Modifier.weight(1f), enabled = !run.isFirstExercise)
            val label = if (next == null) "Finalizar" else if (nextSet == null) "Próximo" else "Pular"
            val action = if (next == null) onFinish else onNext
            // Com o exercício concluído, o botão da direita vira o principal.
            if (nextSet == null) {
                PrimaryButton(label, onClick = action, modifier = Modifier.weight(1f))
            } else {
                SecondaryButton(label, onClick = action, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DoneBanner(next: Exercise?) {
    SwishCard(Modifier.fillMaxWidth(), radius = 16.dp, contentPadding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = DoneGreen, modifier = Modifier.size(22.dp))
            Column {
                Text("Exercício concluído", style = MaterialTheme.typography.titleMedium)
                Text(
                    next?.let { "Quando quiser, avance para ${it.name}." } ?: "Era o último. Finalize o treino.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private const val WEIGHT_STEP = 2.5
private const val SECONDS_STEP = 5

@Preview(widthDp = 390, heightDp = 844, showBackground = true, backgroundColor = 0xFF0E0F11)
@Composable
private fun WorkoutRunPreview() {
    val plan = Workout(
        name = "Treino A – Peito, ombro e tríceps",
        exercises = listOf(
            Exercise(
                "Supino reto com barra",
                ExerciseType.Reps,
                listOf(SetValues(12, 30.0), SetValues(10, 40.0), SetValues(8, 45.0)).map { WorkoutSet(it) },
                notes = "Pirâmide: aumente o peso a cada série.",
            ),
            Exercise("Flexão de braço", ExerciseType.Reps, List(2) { WorkoutSet(SetValues(15)) }),
            Exercise("Prancha", ExerciseType.Time, List(3) { WorkoutSet(SetValues(seconds = 45)) }),
        ),
    )
    SwishTheme {
        WorkoutRunScreen(
            run = WorkoutRun.start(plan, LocalDateTime.now()).toggleDone(0),
            countdown = null,
            now = 0,
            onEdit = {},
            onToggleSet = {},
            onStartTimedSet = {},
            onAdjustRest = {},
            onDismissCountdown = {},
            onStopHold = {},
            howTo = null,
            onOpenHowTo = {},
            onCloseHowTo = {},
            onFinish = {},
            onLeave = {},
        )
    }
}

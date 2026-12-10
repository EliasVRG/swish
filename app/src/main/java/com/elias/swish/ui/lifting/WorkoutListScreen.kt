package com.elias.swish.ui.lifting

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.elias.swish.R
import com.elias.swish.lifting.Exercise
import com.elias.swish.lifting.ExerciseType
import com.elias.swish.lifting.SetValues
import com.elias.swish.lifting.Workout
import com.elias.swish.lifting.ImportParseResult
import com.elias.swish.lifting.WorkoutReport
import com.elias.swish.lifting.WorkoutSet
import com.elias.swish.schedule.Weekdays
import com.elias.swish.ui.components.SecondaryButton
import com.elias.swish.ui.components.SectionLabel
import com.elias.swish.ui.components.SwishCard
import com.elias.swish.ui.format.formatVolume
import com.elias.swish.ui.format.shortLabel
import com.elias.swish.ui.theme.SwishTheme
import com.elias.swish.ui.theme.TextBody
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Início da aba Musculação. "Treinos" mostra o programa ativo e os treinos dele (tocar abre o
 * treino); o botão Programas troca, arquiva e apaga programas.
 * "Feitos" mostra os gráficos de evolução e lista os treinos já feitos (tocar abre o resumo).
 * O ⋮ de cada cartão edita ou apaga. "Relatório", no topo, exporta tudo num CSV.
 */
@Composable
fun WorkoutListScreen(
    workouts: List<StoredWorkout>,
    programs: List<StoredProgram>,
    activeProgram: StoredProgram?,
    programActions: ProgramActions,
    logs: List<StoredWorkout>,
    showingDone: Boolean,
    onShowingDoneChange: (Boolean) -> Unit,
    onStart: (StoredWorkout) -> Unit,
    onOpenDone: (Workout) -> Unit,
    onImport: (String) -> ImportParseResult,
    onEdit: (StoredWorkout) -> Unit,
    onDelete: (Long) -> Unit,
    onDeleteDone: (Long) -> Unit,
    onShareReport: ((Uri?) -> Unit) -> Unit,
    onSaveReport: (Uri, (Boolean) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    var importing by rememberSaveable { mutableStateOf(false) }
    var showingPrograms by rememberSaveable { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<StoredWorkout?>(null) }
    var deletingDone by remember { mutableStateOf<StoredWorkout?>(null) }

    Column(modifier.fillMaxSize()) {
        Column(
            Modifier.padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Musculação", modifier = Modifier.weight(1f), style = MaterialTheme.typography.headlineLarge)
                if (workouts.isNotEmpty() || logs.isNotEmpty()) {
                    ReportMenu(onShareReport, onSaveReport)
                }
            }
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
                if (logs.isNotEmpty()) {
                    item { LiftingProgress(logs.map { it.workout }) }
                    item { SectionLabel("Treinos feitos", Modifier.padding(top = 6.dp)) }
                }
                items(logs, key = { it.id }) {
                    DoneCard(it.workout, onClick = { onOpenDone(it.workout) }, onDelete = { deletingDone = it })
                }
            } else {
                if (programs.isNotEmpty()) {
                    item { ProgramHeader(activeProgram, onOpenPrograms = { showingPrograms = true }) }
                }
                if (workouts.isEmpty()) {
                    item {
                        EmptyNote(
                            when {
                                programs.isEmpty() ->
                                    "Nenhum programa ainda. Toque em Importar JSON, copie o pedido para o GPT " +
                                        "e cole aqui o JSON que ele devolver."
                                activeProgram == null ->
                                    "Nenhum programa ativo. Toque em Programas para ativar um, ou importe um novo."
                                else -> "Este programa ainda não tem treinos. Importe um treino para ele."
                            },
                        )
                    }
                }
                items(workouts, key = { it.id }) {
                    PlanCard(
                        it.workout,
                        onClick = { onStart(it) },
                        onEdit = { onEdit(it) },
                        onDelete = { deleting = it },
                    )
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
        ImportSheet(onImport = onImport, activeProgram = activeProgram?.name, onDismiss = { importing = false })
    }

    if (showingPrograms) {
        ProgramsSheet(
            programs = programs,
            actions = programActions,
            onImport = {
                showingPrograms = false
                importing = true
            },
            onDismiss = { showingPrograms = false },
        )
    }

    deleting?.let { target ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Apagar treino?") },
            text = { Text("\"${target.workout.name}\" sai do programa. Os treinos já feitos com ele continuam em Feitos.") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete(target.id)
                    deleting = null
                }) { Text("Apagar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancelar") } },
        )
    }

    deletingDone?.let { target ->
        val at = target.workout.performedAt?.let { " de ${performedLabel(it)}" }.orEmpty()
        AlertDialog(
            onDismissRequest = { deletingDone = null },
            title = { Text("Apagar treino feito?") },
            text = { Text("O registro de \"${target.workout.name}\"$at sai de Feitos. Não dá para desfazer.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteDone(target.id)
                    deletingDone = null
                }) { Text("Apagar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deletingDone = null }) { Text("Cancelar") } },
        )
    }
}

/**
 * O botão "Relatório": exporta os treinos cadastrados e os feitos num CSV (abre no Excel e
 * no Google Planilhas). "Compartilhar" manda o arquivo pelo compartilhar do Android
 * (WhatsApp, Drive, e-mail...); "Salvar arquivo" grava onde você escolher.
 */
@Composable
private fun ReportMenu(onShare: ((Uri?) -> Unit) -> Unit, onSave: (Uri, (Boolean) -> Unit) -> Unit) {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    val createFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(WorkoutReport.MIME)) { uri ->
        if (uri != null) {
            onSave(uri) { ok ->
                Toast.makeText(context, if (ok) "Relatório salvo" else "Não consegui salvar o relatório", Toast.LENGTH_SHORT).show()
            }
        }
    }
    Box {
        TextButton(onClick = { open = true }) { Text("Relatório", color = MaterialTheme.colorScheme.primary) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text("Compartilhar") },
                onClick = {
                    open = false
                    onShare { uri ->
                        if (uri == null) {
                            Toast.makeText(context, "Não consegui gerar o relatório", Toast.LENGTH_SHORT).show()
                        } else {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = WorkoutReport.MIME
                                putExtra(Intent.EXTRA_STREAM, uri)
                                putExtra(Intent.EXTRA_SUBJECT, "Relatório de musculação")
                                clipData = ClipData.newRawUri(null, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(send, "Exportar relatório"))
                        }
                    }
                },
            )
            DropdownMenuItem(
                text = { Text("Salvar arquivo") },
                onClick = {
                    open = false
                    createFile.launch(WorkoutReport.fileName(LocalDate.now()))
                },
            )
        }
    }
}

/** O ⋮ no canto do cartão, com as opções em um menu. */
@Composable
internal fun CardMenu(options: List<Pair<String, () -> Unit>>) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }, modifier = Modifier.size(40.dp)) {
            Icon(
                painterResource(R.drawable.ic_more),
                contentDescription = "Opções",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { (label, action) ->
                DropdownMenuItem(
                    text = {
                        Text(label, color = if (label == "Apagar") MaterialTheme.colorScheme.error else Color.Unspecified)
                    },
                    onClick = {
                        open = false
                        action()
                    },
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
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlanCard(workout: Workout, onClick: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    SwishCard(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick),
        radius = 18.dp,
        contentPadding = PaddingValues(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 16.dp),
        spacing = 6.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            workout.order?.let { OrderBadge(it, Modifier.padding(top = 8.dp)) }
            Text(workout.name, modifier = Modifier.weight(1f).padding(top = 8.dp), style = MaterialTheme.typography.titleLarge)
            CardMenu(listOf("Editar" to onEdit, "Apagar" to onDelete))
        }
        Text(
            "${workout.exercises.size} exercícios · ${workout.totalSets} séries · descanso ${workout.defaultRestSeconds} s",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (workout.days.isNotEmpty()) {
            Text(
                Weekdays.summary(workout.days),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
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

/** A letra do treino ("A") num quadradinho laranja. */
@Composable
fun OrderBadge(order: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(32.dp)
            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Text(order, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onPrimary, maxLines = 1)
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
private fun DoneCard(workout: Workout, onClick: () -> Unit, onDelete: () -> Unit) {
    SwishCard(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        radius = 18.dp,
        contentPadding = PaddingValues(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 16.dp),
        spacing = 6.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(workout.name, modifier = Modifier.weight(1f).padding(top = 8.dp), style = MaterialTheme.typography.titleLarge)
            CardMenu(listOf("Apagar" to onDelete))
        }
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
                StoredWorkout(
                    1,
                    previewWorkout("Treino A – Peito, ombro e tríceps").copy(order = "A", days = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)),
                ),
                StoredWorkout(2, previewWorkout("Treino B – Costas e bíceps").copy(order = "B")),
            ),
            programs = emptyList(),
            activeProgram = null,
            programActions = ProgramActions({}, {}, {}, { _, _ -> }, {}),
            logs = emptyList(),
            showingDone = false,
            onShowingDoneChange = {},
            onStart = {},
            onOpenDone = {},
            onImport = { ImportParseResult.Error("") },
            onEdit = {},
            onDelete = {},
            onDeleteDone = {},
            onShareReport = {},
            onSaveReport = { _, _ -> },
        )
    }
}

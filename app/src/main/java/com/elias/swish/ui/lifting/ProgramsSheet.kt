package com.elias.swish.ui.lifting

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.elias.swish.data.ProgramStatus
import com.elias.swish.schedule.Weekdays
import com.elias.swish.ui.components.SecondaryButton
import com.elias.swish.ui.components.SectionLabel
import com.elias.swish.ui.components.SwishCard

/** O que dá para fazer com um programa na folha de Programas. */
data class ProgramActions(
    val onActivate: (Long) -> Unit,
    val onArchive: (Long) -> Unit,
    val onUnarchive: (Long) -> Unit,
    val onRename: (Long, String) -> Unit,
    val onDelete: (Long) -> Unit,
)

private val months = listOf("jan.", "fev.", "mar.", "abr.", "mai.", "jun.", "jul.", "ago.", "set.", "out.", "nov.", "dez.")

private fun dayMonth(date: java.time.LocalDate) = "${date.dayOfMonth} ${months[date.monthValue - 1]}"

/**
 * O período do programa. Ativo com duração: "10 dez. – 7 jan. · 4 semanas". Os outros:
 * "30 out. – 10 dez. · 11 sessões" (até o último treino feito nele).
 */
fun programPeriod(program: StoredProgram): String {
    val start = program.createdAt.toLocalDate()
    val sessions = "${program.sessions} ${if (program.sessions == 1) "sessão" else "sessões"}"
    return when {
        program.isActive && program.weeks != null ->
            "${dayMonth(start)} – ${dayMonth(start.plusWeeks(program.weeks.toLong()))} · ${program.weeks} " +
                (if (program.weeks == 1) "semana" else "semanas") + " · $sessions"
        program.lastSession != null -> "${dayMonth(start)} – ${dayMonth(program.lastSession.toLocalDate())} · $sessions"
        else -> "desde ${dayMonth(start)} · $sessions"
    }
}

/** "3 treinos · seg · ter · qui · sex" */
fun programSummary(program: StoredProgram): String {
    val n = program.workouts.size
    val days = program.workouts.flatMap { it.workout.days }.toSet()
    return listOfNotNull(
        "$n ${if (n == 1) "treino" else "treinos"}",
        days.takeIf { it.isNotEmpty() }?.let(Weekdays::summary),
    ).joinToString(" · ")
}

/**
 * O cartão no topo de Treinos: o programa ativo e o botão para ver todos os programas.
 * Sem programa ativo, diz isso e leva para a lista.
 */
@Composable
fun ProgramHeader(active: StoredProgram?, onOpenPrograms: () -> Unit, modifier: Modifier = Modifier) {
    SwishCard(
        modifier.fillMaxWidth(),
        radius = 18.dp,
        contentPadding = PaddingValues(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        spacing = 4.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SectionLabel(if (active == null) "Sem programa ativo" else "Programa ativo")
                Text(
                    active?.name ?: "Escolha um programa",
                    style = MaterialTheme.typography.titleLarge,
                )
                active?.goal?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                active?.let {
                    Text(programPeriod(it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(programSummary(it), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
            TextButton(onClick = onOpenPrograms) { Text("Programas") }
        }
    }
}

/**
 * Todos os programas: o ativo, os outros guardados e os arquivados. Cada um tem o ⋮ com
 * Ativar, Renomear, Exportar JSON, Arquivar (ou Desarquivar) e Excluir.
 * Excluir apaga os planos do programa, nunca os treinos já feitos.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgramsSheet(programs: List<StoredProgram>, actions: ProgramActions, onImport: () -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var renaming by remember { mutableStateOf<StoredProgram?>(null) }
    var deleting by remember { mutableStateOf<StoredProgram?>(null) }

    fun share(program: StoredProgram) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, program.name)
            putExtra(Intent.EXTRA_TEXT, program.toJson())
        }
        context.startActivity(Intent.createChooser(send, "Exportar programa"))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SectionLabel("Programas")
            Text("Seus programas", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Só um programa fica ativo: é ele que aparece em Treinos e monta a Agenda. Os outros ficam " +
                    "guardados. Excluir um programa apaga os treinos dele, mas os treinos já feitos continuam em Feitos.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (programs.isEmpty()) {
                Text("Nenhum programa ainda.", style = MaterialTheme.typography.bodyMedium)
            }
            val groups = listOf(
                "Ativo" to programs.filter { it.status == ProgramStatus.Active },
                "Guardados" to programs.filter { it.status == ProgramStatus.Inactive },
                "Arquivados" to programs.filter { it.status == ProgramStatus.Archived },
            )
            groups.filter { it.second.isNotEmpty() }.forEach { (label, items) ->
                SectionLabel(label, Modifier.padding(top = 6.dp))
                items.forEach { program ->
                    ProgramRow(
                        program,
                        options = buildList {
                            if (!program.isActive) add("Ativar" to { actions.onActivate(program.id) })
                            add("Renomear" to { renaming = program })
                            add("Exportar JSON" to { share(program) })
                            if (program.status == ProgramStatus.Archived) {
                                add("Desarquivar" to { actions.onUnarchive(program.id) })
                            } else {
                                add("Arquivar" to { actions.onArchive(program.id) })
                            }
                            add("Apagar" to { deleting = program })
                        },
                    )
                }
            }

            SecondaryButton(
                "Importar programa",
                onClick = onImport,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            )
        }
    }

    renaming?.let { target ->
        var name by remember(target.id) { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("Renomear programa") },
            text = {
                OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        actions.onRename(target.id, name)
                        renaming = null
                    },
                    enabled = name.isNotBlank(),
                ) { Text("Salvar") }
            },
            dismissButton = { TextButton(onClick = { renaming = null }) { Text("Cancelar") } },
        )
    }

    deleting?.let { target ->
        val n = target.workouts.size
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Apagar programa?") },
            text = {
                Text(
                    "\"${target.name}\" e ${if (n == 1) "o treino dele" else "os $n treinos dele"} saem do app. " +
                        "Os treinos já feitos continuam em Feitos, com os gráficos e o relatório. Não dá para desfazer.",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    actions.onDelete(target.id)
                    deleting = null
                }) { Text("Apagar", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancelar") } },
        )
    }
}

@Composable
private fun ProgramRow(program: StoredProgram, options: List<Pair<String, () -> Unit>>) {
    SwishCard(
        Modifier.fillMaxWidth(),
        radius = 16.dp,
        contentPadding = PaddingValues(start = 16.dp, end = 4.dp, top = 8.dp, bottom = 12.dp),
        spacing = 4.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                program.name,
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 4.dp),
                style = MaterialTheme.typography.titleMedium,
                color = if (program.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )
            CardMenu(options)
        }
        program.goal?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(
            programPeriod(program) + " · " + programSummary(program),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

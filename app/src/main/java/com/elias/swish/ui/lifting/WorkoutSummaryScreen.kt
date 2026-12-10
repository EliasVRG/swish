package com.elias.swish.ui.lifting

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.elias.swish.lifting.Exercise
import com.elias.swish.lifting.ExerciseType
import com.elias.swish.lifting.SetValues
import com.elias.swish.lifting.Workout
import com.elias.swish.lifting.WorkoutJson
import com.elias.swish.lifting.WorkoutSet
import com.elias.swish.lifting.rirLabel
import com.elias.swish.ui.components.PrimaryButton
import com.elias.swish.ui.components.SecondaryButton
import com.elias.swish.ui.components.SectionLabel
import com.elias.swish.ui.components.StatTile
import com.elias.swish.ui.components.SwishCard
import com.elias.swish.ui.format.formatKg
import com.elias.swish.ui.format.formatVolume
import com.elias.swish.ui.theme.SwishTheme
import com.elias.swish.ui.theme.TextBody
import java.text.Normalizer
import java.time.LocalDateTime

/**
 * Resumo de um treino feito: minutos, séries, volume e o que foi feito em cada exercício.
 * Exporta o JSON no mesmo formato da importação, com o "feito" de cada série:
 * "Compartilhar" abre o compartilhar do Android (WhatsApp, Drive, colar no GPT...) e
 * "Salvar arquivo" grava um .json onde você escolher.
 */
@Composable
fun WorkoutSummaryScreen(
    workout: Workout,
    onSaveJson: (Uri, (Boolean) -> Unit) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val createFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            onSaveJson(uri) { ok ->
                Toast.makeText(context, if (ok) "Arquivo salvo" else "Não consegui salvar o arquivo", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(modifier.fillMaxSize()) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SectionLabel(workout.performedAt?.let(::performedLabel) ?: "Treino feito")
                Text(workout.name, style = MaterialTheme.typography.headlineLarge)
                workout.program?.let {
                    Text("Programa: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("${workout.durationMinutes ?: 0}", "minutos", Modifier.weight(1f))
                StatTile("${workout.doneSets}", "séries", Modifier.weight(1f))
                StatTile(
                    formatVolume(workout.volumeKg),
                    "kg de volume",
                    Modifier.weight(1f),
                    valueColor = MaterialTheme.colorScheme.primary,
                )
            }
            if (workout.doneSets == 0) {
                Text(
                    "Nenhuma série marcada, então este treino não foi guardado em Feitos.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            SwishCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), spacing = 0.dp) {
                workout.exercises.forEachIndexed { i, e ->
                    if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    ExerciseLine(e)
                }
            }
            Text(
                "O volume soma reps × peso das séries feitas. Peso do corpo e exercícios por tempo não entram.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Column(
            Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton(
                    "Compartilhar",
                    onClick = {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, workout.name)
                            putExtra(Intent.EXTRA_TEXT, WorkoutJson.encode(workout))
                        }
                        context.startActivity(Intent.createChooser(send, "Exportar treino"))
                    },
                    modifier = Modifier.weight(1f),
                )
                SecondaryButton(
                    "Salvar arquivo",
                    onClick = { createFile.launch(fileName(workout)) },
                    modifier = Modifier.weight(1f),
                )
            }
            PrimaryButton("Voltar aos treinos", onClick = onBack)
        }
    }
}

/** "Supino reto ........ 10×40 · 8×42,5", ou "pulado" se nenhuma série foi feita. */
@Composable
private fun ExerciseLine(exercise: Exercise) {
    val done = exercise.sets.mapNotNull { it.done }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(exercise.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(
            if (done.isEmpty()) "pulado" else done.joinToString(" · ") { setLabel(exercise.type, it) },
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = if (done.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else TextBody,
            textAlign = TextAlign.End,
        )
    }
}

/** "10×40", "12×corpo", "45 s"; com RIR anotado, "10×40 (RIR 2)". */
private fun setLabel(type: ExerciseType, v: SetValues): String {
    val base = when {
        type == ExerciseType.Time -> "${v.seconds} s"
        v.weightKg == null -> "${v.reps}×corpo"
        else -> "${v.reps}×${formatKg(v.weightKg)}"
    }
    val rir = v.rir?.takeIf { type == ExerciseType.Reps }?.let { " (RIR ${rirLabel(it)})" }.orEmpty()
    return base + rir
}

/** "swish-2026-10-29-treino-a-peito-ombro-e-triceps.json" */
private fun fileName(workout: Workout): String {
    val date = workout.performedAt?.toLocalDate()?.toString() ?: "treino"
    val slug = Normalizer.normalize(workout.name.lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}"), "") // tira os acentos
        .replace(Regex("[^a-z0-9]+"), "-")
        .trim('-')
        .take(40)
    return "swish-$date-$slug.json"
}

@Preview(widthDp = 390, heightDp = 844, showBackground = true, backgroundColor = 0xFF0E0F11)
@Composable
private fun WorkoutSummaryPreview() {
    val done = Workout(
        name = "Treino A – Peito, ombro e tríceps",
        exercises = listOf(
            Exercise(
                "Supino reto com barra",
                ExerciseType.Reps,
                listOf(SetValues(12, 30.0), SetValues(10, 40.0), SetValues(8, 45.0)).map { WorkoutSet(it, done = it) },
            ),
            Exercise("Flexão de braço", ExerciseType.Reps, List(2) { WorkoutSet(SetValues(15), done = SetValues(12)) }),
            Exercise("Tríceps corda", ExerciseType.Reps, List(3) { WorkoutSet(SetValues(12, 25.0)) }),
            Exercise("Prancha", ExerciseType.Time, List(2) { WorkoutSet(SetValues(seconds = 45), done = SetValues(seconds = 40)) }),
        ),
        performedAt = LocalDateTime.of(2026, 10, 29, 18, 30),
        durationMinutes = 52,
    )
    SwishTheme { WorkoutSummaryScreen(done, onSaveJson = { _, _ -> }, onBack = {}) }
}

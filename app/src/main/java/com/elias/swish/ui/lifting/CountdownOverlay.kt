package com.elias.swish.ui.lifting

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.elias.swish.lifting.Countdown
import com.elias.swish.lifting.Exercise
import com.elias.swish.lifting.ExerciseType
import com.elias.swish.lifting.SetValues
import com.elias.swish.lifting.Workout
import com.elias.swish.lifting.WorkoutRun
import com.elias.swish.lifting.WorkoutSet
import com.elias.swish.ui.components.PrimaryButton
import com.elias.swish.ui.components.SecondaryButton
import com.elias.swish.ui.format.formatClock
import com.elias.swish.ui.format.formatKg
import com.elias.swish.ui.theme.SwishTheme
import com.elias.swish.ui.theme.TextBody
import java.time.LocalDateTime
import kotlin.math.ceil

/**
 * O cronômetro em tela cheia por cima do treino: o anel laranja vai esvaziando até zero.
 * - Descanso: −15 s, +15 s e Pular descanso. Depois de uma série de reps, pergunta o RIR dela.
 * - Prepare-se: 3, 2, 1 antes da série por tempo; dá para cancelar.
 * - Segura!: a série por tempo; Cancelar não marca nada, Parei aqui marca o tempo segurado.
 * O voltar do Android pula o descanso ou cancela a série.
 */
@Composable
fun CountdownOverlay(
    countdown: Countdown,
    now: Long,
    run: WorkoutRun,
    onAdjustRest: (Int) -> Unit,
    onDismiss: () -> Unit,
    onStopHold: () -> Unit,
    onRir: (exercise: Int, set: Int, rir: Int?) -> Unit = { _, _, _ -> },
) {
    BackHandler(onBack = onDismiss)

    val remainingMillis = countdown.remainingMillis(now)
    val remaining = ceil(remainingMillis / 1000.0).toInt()
    val fraction = remainingMillis / (countdown.totalSeconds * 1000f)

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.97f))
            // Segura os toques para não mexer no treino por baixo.
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text(
                when (countdown) {
                    is Countdown.Rest -> "Descanso"
                    is Countdown.Prep -> "Prepare-se"
                    is Countdown.Hold -> "Segura!"
                },
                style = MaterialTheme.typography.headlineMedium,
                color = if (countdown is Countdown.Hold) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            )

            Box(Modifier.size(240.dp), contentAlignment = Alignment.Center) {
                Ring(fraction)
                if (countdown is Countdown.Prep) {
                    Text("${remaining.coerceAtLeast(1)}", style = MaterialTheme.typography.displayLarge)
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(formatClock(remaining), style = MaterialTheme.typography.displaySmall)
                        Text(
                            "de ${formatClock(countdown.totalSeconds)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Text(
                caption(countdown, run),
                style = MaterialTheme.typography.bodyMedium,
                color = TextBody,
                textAlign = TextAlign.Center,
            )

            when (countdown) {
                is Countdown.Rest -> {
                    val rirExercise = countdown.rirExercise
                    val rirSet = countdown.rirSet
                    val doneSet = if (rirExercise != null && rirSet != null) {
                        run.workout.exercises.getOrNull(rirExercise)?.sets?.getOrNull(rirSet)?.done
                    } else {
                        null
                    }
                    if (doneSet != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                "$RIR_QUESTION (série ${rirSet!! + 1})",
                                modifier = Modifier.fillMaxWidth(),
                                style = MaterialTheme.typography.titleSmall,
                                textAlign = TextAlign.Center,
                            )
                            RirPicker(doneSet.rir, onSelect = { onRir(rirExercise!!, rirSet, it) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SecondaryButton("−15 s", onClick = { onAdjustRest(-15) }, modifier = Modifier.weight(1f))
                        SecondaryButton("+15 s", onClick = { onAdjustRest(15) }, modifier = Modifier.weight(1f))
                    }
                    PrimaryButton("Pular descanso", onClick = onDismiss)
                }
                is Countdown.Prep -> SecondaryButton("Cancelar", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
                is Countdown.Hold -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SecondaryButton("Cancelar", onClick = onDismiss, modifier = Modifier.weight(1f))
                    PrimaryButton("Parei aqui", onClick = onStopHold, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/** O anel: trilho escuro e o arco laranja do tempo que falta, começando no topo. */
@Composable
private fun Ring(fraction: Float) {
    val track = MaterialTheme.colorScheme.surfaceContainerHigh
    val progress = MaterialTheme.colorScheme.primary
    Canvas(Modifier.fillMaxSize()) {
        val stroke = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
        val inset = stroke.width / 2
        val arcSize = Size(size.width - stroke.width, size.height - stroke.width)
        val topLeft = Offset(inset, inset)
        drawArc(track, startAngle = 0f, sweepAngle = 360f, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
        drawArc(
            progress,
            startAngle = -90f,
            sweepAngle = 360f * fraction.coerceIn(0f, 1f),
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke,
        )
    }
}

/** O texto embaixo do anel: o que vem depois do descanso, ou qual série está rodando. */
private fun caption(countdown: Countdown, run: WorkoutRun): String = when (countdown) {
    is Countdown.Rest -> {
        val e = run.exercise
        val next = run.nextSet
        val after = run.nextExercise
        when {
            next != null -> {
                val v = run.draft(next)
                val numbers = when {
                    e.type == ExerciseType.Time -> "${v.seconds} s"
                    v.weightKg == null -> "${v.reps} reps, peso do corpo"
                    else -> "${v.reps} × ${formatKg(v.weightKg)} kg"
                }
                "Próxima: série ${next + 1} de ${e.name} · $numbers"
            }
            after != null -> "Exercício concluído. Depois vem ${after.name}, quando você quiser avançar."
            else -> "Último exercício concluído."
        }
    }
    is Countdown.Prep -> "${run.workout.exercises[countdown.exercise].name} · série ${countdown.set + 1} · ${countdown.holdSeconds} s"
    is Countdown.Hold -> "${run.workout.exercises[countdown.exercise].name} · série ${countdown.set + 1}"
}

@Preview(widthDp = 390, heightDp = 844, showBackground = true, backgroundColor = 0xFF0E0F11)
@Composable
private fun RestPreview() {
    val plan = Workout(
        name = "Treino A",
        exercises = listOf(Exercise("Supino reto", ExerciseType.Reps, List(3) { WorkoutSet(SetValues(10, 40.0)) })),
    )
    SwishTheme {
        CountdownOverlay(
            countdown = Countdown.Rest(endsAt = 62_000, totalSeconds = 90),
            now = 0,
            run = WorkoutRun.start(plan, LocalDateTime.now()).toggleDone(0),
            onAdjustRest = {},
            onDismiss = {},
            onStopHold = {},
        )
    }
}

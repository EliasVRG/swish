package com.elias.swish.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.elias.swish.data.TrainingSession
import com.elias.swish.data.sampleSessions
import com.elias.swish.training.ShotCounter
import com.elias.swish.ui.components.PrimaryButton
import com.elias.swish.ui.components.SecondaryButton
import com.elias.swish.ui.components.SectionLabel
import com.elias.swish.ui.components.StatTile
import com.elias.swish.ui.components.SwishCard
import com.elias.swish.ui.format.formatElapsed
import com.elias.swish.ui.theme.SwishTheme
import kotlin.math.abs

@Composable
fun SummaryScreen(
    counter: ShotCounter,
    elapsedSeconds: Int,
    previous: TrainingSession?,
    videoSaved: Boolean,
    onDiscard: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Column {
                Text(
                    "Treino de hoje · ${formatElapsed(elapsedSeconds)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text("Resumo", style = MaterialTheme.typography.headlineLarge)
            }

            SwishCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(22.dp), spacing = 6.dp) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${counter.pct}%", style = MaterialTheme.typography.displayLarge, color = MaterialTheme.colorScheme.primary)
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("${counter.made}") }
                            append(" acertos de ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("${counter.attempts}") }
                            append(" arremessos")
                        },
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Text(
                        compareText(counter, previous),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("${counter.bestStreak}", "maior sequência", Modifier.weight(1f))
                StatTile("${counter.misses}", "erros", Modifier.weight(1f))
                StatTile(shotsPerMinute(counter, elapsedSeconds), "arremessos/min", Modifier.weight(1f))
            }

            ShotByShot(counter)
            if (videoSaved) VideoSavedCard()
        }
        Row(
            Modifier.padding(start = 20.dp, end = 20.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SecondaryButton("Descartar", onClick = onDiscard)
            PrimaryButton("Salvar treino", onClick = onSave, modifier = Modifier.weight(1f))
        }
    }
}

private fun compareText(counter: ShotCounter, previous: TrainingSession?): String {
    if (counter.attempts == 0) return "Nenhum arremesso registrado"
    if (previous == null) return "Primeiro treino registrado"
    val diff = counter.pct - previous.pct
    return if (diff >= 0) "$diff pontos acima do último treino" else "${abs(diff)} pontos abaixo do último treino"
}

/** Só calcula a média por minuto depois do primeiro minuto; antes mostra o total. */
private fun shotsPerMinute(counter: ShotCounter, elapsedSeconds: Int): String =
    if (elapsedSeconds >= 60) "%.1f".format(counter.attempts / (elapsedSeconds / 60f))
    else "${counter.attempts}"

/** Uma bolinha por arremesso, na ordem: cheia = cesta, vazada = erro. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShotByShot(counter: ShotCounter) {
    SwishCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp), spacing = 12.dp) {
        SectionLabel("Arremesso a arremesso")
        if (counter.attempts == 0) {
            Text(
                "Nenhum arremesso registrado neste treino.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                counter.shots.forEach { made -> ShotDot(made) }
            }
        }
    }
}

@Composable
private fun VideoSavedCard() {
    SwishCard(Modifier.fillMaxWidth(), radius = 16.dp, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp), spacing = 2.dp) {
        Text("Vídeo salvo", style = MaterialTheme.typography.titleMedium)
        Text(
            "Na galeria, em Filmes/Swish. Serve de referência para conferir a contagem.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ShotDot(made: Boolean) {
    Box(
        Modifier
            .size(18.dp)
            .then(
                if (made) Modifier.background(MaterialTheme.colorScheme.primary, CircleShape)
                else Modifier.border(1.5.dp, MaterialTheme.colorScheme.onSurfaceVariant, CircleShape),
            ),
    )
}

@Preview(widthDp = 390, heightDp = 844, showBackground = true, backgroundColor = 0xFF0E0F11)
@Composable
private fun SummaryPreview() {
    SwishTheme {
        SummaryScreen(
            counter = ShotCounter(List(24) { it % 3 != 0 }),
            elapsedSeconds = 410,
            previous = sampleSessions().first(),
            videoSaved = true,
            onDiscard = {},
            onSave = {},
        )
    }
}

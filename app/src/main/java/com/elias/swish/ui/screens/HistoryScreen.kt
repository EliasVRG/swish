package com.elias.swish.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.elias.swish.R
import com.elias.swish.data.TrainingSession
import com.elias.swish.data.overview
import com.elias.swish.data.sampleSessions
import com.elias.swish.ui.components.PctBar
import com.elias.swish.ui.components.SectionLabel
import com.elias.swish.ui.components.StatTile
import com.elias.swish.ui.components.SwishCard
import com.elias.swish.ui.format.dayMonth
import com.elias.swish.ui.format.shortLabel
import com.elias.swish.ui.theme.BarMuted
import com.elias.swish.ui.theme.SwishTheme
import com.elias.swish.ui.theme.TextBody

private const val CHART_SESSIONS = 7

@Composable
fun HistoryScreen(sessions: List<TrainingSession>, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val overview = sessions.overview()

    // LazyColumn só desenha o que aparece na tela, então a lista pode crescer à vontade.
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                    Icon(painterResource(R.drawable.ic_back), contentDescription = "Voltar")
                }
                Text("Histórico", style = MaterialTheme.typography.headlineLarge)
            }
        }
        if (sessions.isEmpty()) {
            item {
                Text(
                    "Os treinos que você salvar aparecem aqui.",
                    modifier = Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@LazyColumn
        }
        item { PctChart(sessions.take(CHART_SESSIONS).reversed(), Modifier.padding(top = 10.dp)) }
        item {
            Row(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("${overview.totalShots}", "arremessos no total", Modifier.weight(1f))
                StatTile(
                    "${overview.bestPct}%",
                    "melhor treino",
                    Modifier.weight(1f),
                    valueColor = MaterialTheme.colorScheme.primary,
                )
            }
        }
        item { SectionLabel("Treinos") }
        items(sessions, key = { it.id }) { SessionRow(it) }
    }
}

/** Gráfico de barras do aproveitamento, do treino mais antigo (esquerda) ao mais recente (laranja). */
@Composable
private fun PctChart(chronological: List<TrainingSession>, modifier: Modifier = Modifier) {
    val maxPct = (chronological.maxOfOrNull { it.pct } ?: 0).coerceAtLeast(1)

    SwishCard(modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel("Aproveitamento", Modifier.weight(1f))
            Text(
                "últimos ${chronological.size} treinos",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(140.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                chronological.forEachIndexed { i, s ->
                    Column(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.Bottom),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("${s.pct}", style = MaterialTheme.typography.labelSmall, color = TextBody)
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height((s.pct * 110f / maxPct).coerceAtLeast(6f).dp)
                                .background(
                                    if (i == chronological.lastIndex) MaterialTheme.colorScheme.primary else BarMuted,
                                    RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp),
                                ),
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            chronological.forEach {
                Text(
                    it.date.dayMonth(),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun SessionRow(session: TrainingSession) {
    SwishCard(
        Modifier.fillMaxWidth(),
        radius = 14.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(session.date.shortLabel(), style = MaterialTheme.typography.titleMedium)
                Text(
                    "${session.made}/${session.attempts} · ${session.durationMinutes} min",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            PctBar(session.pct, Modifier.width(72.dp), height = 6.dp)
            Text(
                "${session.pct}%",
                modifier = Modifier.width(48.dp),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.End,
            )
        }
    }
}

@Preview(widthDp = 390, heightDp = 844, showBackground = true, backgroundColor = 0xFF0E0F11)
@Composable
private fun HistoryPreview() {
    SwishTheme { HistoryScreen(sessions = sampleSessions(), onBack = {}) }
}

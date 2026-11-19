package com.elias.swish.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.elias.swish.R
import com.elias.swish.data.TrainingSession
import com.elias.swish.data.overview
import com.elias.swish.data.sampleSessions
import com.elias.swish.ui.components.PctBar
import com.elias.swish.ui.components.PrimaryButton
import com.elias.swish.ui.components.SectionLabel
import com.elias.swish.ui.components.StatTile
import com.elias.swish.ui.components.SwishCard
import com.elias.swish.ui.components.WeekdayPicker
import com.elias.swish.ui.format.longLabel
import com.elias.swish.ui.format.shortLabel
import com.elias.swish.ui.theme.SwishTheme
import com.elias.swish.ui.theme.TextBody
import java.time.DayOfWeek
import java.time.LocalDate

@Composable
fun HomeScreen(
    sessions: List<TrainingSession>,
    onStartTraining: () -> Unit,
    onOpenHistory: () -> Unit,
    shotDays: Set<DayOfWeek>,
    onToggleShotDay: (DayOfWeek) -> Unit,
    modifier: Modifier = Modifier,
) {
    val overview = sessions.overview()
    val last = sessions.firstOrNull()

    Column(modifier.fillMaxSize()) {
        // Conteúdo rolável; o botão fica fixo embaixo, fora da rolagem.
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Header()
            if (last != null) LastSessionCard(last) else FirstTrainingCard()
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("${overview.weekSessions}", "treinos na semana", Modifier.weight(1f))
                StatTile("${overview.weekShots}", "arremessos na semana", Modifier.weight(1f))
                StatTile("${overview.avgPct}%", "média geral", Modifier.weight(1f))
            }
            HistoryLink(sessions.size, onOpenHistory)
            ShotDaysCard(shotDays, onToggleShotDay)
            TripodTip()
        }
        PrimaryButton(
            "Iniciar treino",
            onClick = onStartTraining,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
        )
    }
}

@Composable
private fun Header() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(
                LocalDate.now().longLabel(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text("SWISH", style = MaterialTheme.typography.headlineLarge)
        }
        // Avatar com a inicial. Não há contas: o app é só seu.
        Box(
            Modifier
                .size(44.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text("E", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun LastSessionCard(session: TrainingSession) {
    SwishCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel("Último treino", Modifier.weight(1f))
            Text(
                session.date.shortLabel(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                "${session.pct}%",
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Column(Modifier.padding(bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("${session.made}") }
                        append(" acertos")
                    },
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    "de ${session.attempts} arremessos · ${session.durationMinutes} min",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        PctBar(session.pct, Modifier.fillMaxWidth())
    }
}

@Composable
private fun FirstTrainingCard() {
    SwishCard(Modifier.fillMaxWidth()) {
        SectionLabel("Último treino")
        Text(
            "Nenhum treino ainda. Toque em Iniciar treino para gravar o primeiro.",
            style = MaterialTheme.typography.bodyMedium,
            color = TextBody,
        )
    }
}

/** Entrada para o Histórico, que antes era uma aba e agora fica dentro de Arremesso. */
@Composable
private fun HistoryLink(savedCount: Int, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    SwishCard(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick),
        radius = 16.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(
                painterResource(R.drawable.ic_history),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Column(Modifier.weight(1f)) {
                Text("Histórico", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (savedCount == 1) "1 treino salvo" else "$savedCount treinos salvos",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            // A seta de voltar girada serve de "abrir".
            Icon(
                painterResource(R.drawable.ic_back),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(180f),
            )
        }
    }
}

/** Em que dias da semana você quer arremessar. Entra na agenda e na ofensiva. */
@Composable
private fun ShotDaysCard(days: Set<DayOfWeek>, onToggle: (DayOfWeek) -> Unit) {
    SwishCard(Modifier.fillMaxWidth(), radius = 16.dp, contentPadding = PaddingValues(16.dp), spacing = 12.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SectionLabel("Dias de arremesso", Modifier.weight(1f))
            Text(
                if (days.isEmpty()) "nenhum" else "${days.size}x na semana",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        WeekdayPicker(days, onToggle)
    }
}

@Composable
private fun TripodTip() {
    SwishCard(
        Modifier.fillMaxWidth(),
        radius = 16.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(
                painterResource(R.drawable.ic_tip),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Text(
                "Coloque o tripé no meio da quadra, virado para a cesta, com a tabela inteira no quadro.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextBody,
            )
        }
    }
}

@Preview(widthDp = 390, heightDp = 844, showBackground = true, backgroundColor = 0xFF0E0F11)
@Composable
private fun HomePreview() {
    SwishTheme {
        HomeScreen(
            sessions = sampleSessions(),
            onStartTraining = {},
            onOpenHistory = {},
            shotDays = setOf(DayOfWeek.TUESDAY, DayOfWeek.SATURDAY),
            onToggleShotDay = {},
        )
    }
}

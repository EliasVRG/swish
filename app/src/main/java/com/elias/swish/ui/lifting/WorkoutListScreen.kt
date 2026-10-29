package com.elias.swish.ui.lifting

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.elias.swish.ui.components.SectionLabel
import com.elias.swish.ui.components.SwishCard
import com.elias.swish.ui.theme.SwishTheme
import com.elias.swish.ui.theme.TextBody

/**
 * Início da aba Musculação: a lista de treinos importados.
 * Por enquanto só o estado vazio; a lista e a importação do JSON entram na parte 3.
 */
@Composable
fun WorkoutListScreen(modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxSize()
            .padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Text("Musculação", style = MaterialTheme.typography.headlineLarge)
        SwishCard(Modifier.fillMaxWidth()) {
            SectionLabel("Treinos")
            Text(
                "Nenhum treino ainda. Os treinos entram por um JSON que você gera no GPT e cola aqui.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextBody,
            )
        }
    }
}

@Preview(widthDp = 390, heightDp = 844, showBackground = true, backgroundColor = 0xFF0E0F11)
@Composable
private fun WorkoutListPreview() {
    SwishTheme { WorkoutListScreen() }
}

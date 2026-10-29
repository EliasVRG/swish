package com.elias.swish.ui.lifting

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.elias.swish.data.HowToResult
import com.elias.swish.ui.components.SecondaryButton
import com.elias.swish.ui.components.SectionLabel
import com.elias.swish.ui.theme.TextBody

/**
 * "Como fazer": imagem, músculos, equipamento e passo a passo do exercício, vindos da wger.
 * A wger tem textos em inglês para quase tudo; quando existe em português, aparece em português.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HowToSheet(state: HowToState, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionLabel("Como fazer")
            Text(state.exerciseName, style = MaterialTheme.typography.headlineMedium)

            when (val result = state.result) {
                null -> Row(
                    Modifier.padding(vertical = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    Text("Buscando \"${state.term}\" na wger…", style = MaterialTheme.typography.bodyMedium, color = TextBody)
                }
                is HowToResult.Found -> {
                    val howTo = result.howTo
                    result.image?.let { bitmap ->
                        val image = remember(bitmap) { bitmap.asImageBitmap() }
                        // As imagens da wger são desenhos em fundo claro ou transparente.
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color.White)
                                .padding(8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                image,
                                contentDescription = howTo.name,
                                modifier = Modifier.heightIn(max = 220.dp),
                                contentScale = ContentScale.Fit,
                            )
                        }
                    }
                    if (howTo.name != state.exerciseName) {
                        Text("Na wger: ${howTo.name}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (howTo.muscles.isNotEmpty()) Labeled("Músculos", howTo.muscles.joinToString(", "))
                    if (howTo.equipment.isNotEmpty()) Labeled("Equipamento", howTo.equipment.joinToString(", "))
                    Text(
                        howTo.description.ifBlank { "A wger não tem o passo a passo deste exercício." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextBody,
                    )
                    Text(
                        "Fonte: wger.de, licença CC BY-SA 4.0",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                HowToResult.NotFound -> Text(
                    "Não achei \"${state.term}\" na wger. Confira o campo \"busca\" deste exercício no JSON do " +
                        "treino: ele precisa ser o nome em inglês, como \"bench press\".",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextBody,
                )
                HowToResult.Offline -> Text(
                    "Sem conexão com a wger. Na primeira vez que abre um exercício precisa de internet; " +
                        "depois ele fica guardado no celular.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextBody,
                )
            }

            SecondaryButton("Fechar", onClick = onDismiss, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun Labeled(label: String, value: String) {
    Text(
        buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("$label: ") }
            append(value)
        },
        style = MaterialTheme.typography.bodyMedium,
        color = TextBody,
    )
}

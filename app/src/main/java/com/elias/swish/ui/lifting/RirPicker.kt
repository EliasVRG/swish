package com.elias.swish.ui.lifting

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.elias.swish.lifting.RIR_MAX
import com.elias.swish.lifting.rirLabel

/** A pergunta do RIR, igual no descanso e no diálogo da série. */
const val RIR_QUESTION = "Quantas reps ainda sobravam?"

/** O que cada número quer dizer, embaixo dos botões (sem nada escolhido). */
const val RIR_HINT = "RIR: 0 = falha, não saía mais nenhuma · 4+ = estava fácil"

/** A frase de cada RIR, mostrada quando ele é escolhido. */
fun rirMeaning(rir: Int): String = when (rir) {
    0 -> "0: nenhuma, cheguei à falha"
    1 -> "1: muito difícil"
    2 -> "2: difícil, mas controlado"
    3 -> "3: esforço moderado"
    else -> "4+: estava fácil"
}

/**
 * Os botões 0, 1, 2, 3 e 4+ do RIR. Tocar no que já está escolhido apaga a anotação
 * (o RIR é opcional).
 */
@Composable
fun RirPicker(selected: Int?, onSelect: (Int?) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (0..RIR_MAX).forEach { value ->
                val chosen = value == selected
                val shape = RoundedCornerShape(12.dp)
                Box(
                    Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(shape)
                        .background(
                            if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            shape,
                        )
                        .border(1.dp, if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, shape)
                        .clickable(role = Role.RadioButton, onClickLabel = "RIR ${rirLabel(value)}") {
                            onSelect(if (chosen) null else value)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        rirLabel(value),
                        style = MaterialTheme.typography.titleLarge,
                        color = if (chosen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
        Text(
            selected?.let(::rirMeaning) ?: RIR_HINT,
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** O RIR de uma série já feita, para anotar ou corrigir depois do descanso. */
@Composable
fun RirDialog(title: String, selected: Int?, onSelect: (Int?) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(RIR_QUESTION, style = MaterialTheme.typography.bodyMedium)
                RirPicker(selected, onSelect = {
                    onSelect(it)
                    onDismiss()
                })
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fechar") } },
    )
}

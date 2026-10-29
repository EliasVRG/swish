package com.elias.swish.ui.lifting

import android.content.ClipData
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.elias.swish.lifting.GPT_PROMPT
import com.elias.swish.lifting.WorkoutParseResult
import com.elias.swish.ui.components.PrimaryButton
import com.elias.swish.ui.components.SecondaryButton
import com.elias.swish.ui.components.SectionLabel
import kotlinx.coroutines.launch

/**
 * Folha que sobe de baixo para importar um treino: copiar o pedido para o GPT, colar o JSON
 * que ele devolver e importar. Se o JSON tiver erro, a mensagem aparece embaixo do campo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportSheet(onImport: (String) -> WorkoutParseResult, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboard.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var text by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var promptCopied by rememberSaveable { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            Modifier
                .imePadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionLabel("Importar")
            Text("Colar treino do GPT", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Copie o pedido, mande no GPT junto com o que você quer treinar e cole aqui o JSON " +
                    "que ele devolver. Se vier texto antes ou depois, tudo bem: o app pega só o JSON.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(
                onClick = {
                    scope.launch {
                        clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Pedido para o GPT", GPT_PROMPT)))
                        promptCopied = true
                    }
                },
            ) {
                Text(if (promptCopied) "Pedido copiado" else "Copiar pedido para o GPT")
            }
            OutlinedTextField(
                value = text,
                onValueChange = {
                    text = it
                    error = null
                },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("{ \"formato\": \"swish-treino/1\", \"nome\": \"...\", \"exercicios\": [ ... ] }") },
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                minLines = 6,
                maxLines = 12,
                isError = error != null,
                supportingText = error?.let { { Text(it) } },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton(
                    "Colar",
                    onClick = {
                        scope.launch {
                            val pasted = clipboard.getClipEntry()?.clipData
                                ?.takeIf { it.itemCount > 0 }
                                ?.getItemAt(0)
                                ?.coerceToText(context)
                                ?.toString()
                            if (!pasted.isNullOrBlank()) {
                                text = pasted
                                error = null
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
                PrimaryButton(
                    "Importar",
                    onClick = {
                        when (val result = onImport(text)) {
                            is WorkoutParseResult.Ok -> onDismiss()
                            is WorkoutParseResult.Error -> error = result.message
                        }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = text.isNotBlank(),
                )
            }
        }
    }
}

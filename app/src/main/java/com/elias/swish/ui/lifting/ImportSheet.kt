package com.elias.swish.ui.lifting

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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import com.elias.swish.lifting.GPT_PROMPT
import com.elias.swish.lifting.ImportParseResult
import com.elias.swish.ui.components.PrimaryButton
import com.elias.swish.ui.components.SecondaryButton
import com.elias.swish.ui.components.SectionLabel

/**
 * Folha que sobe de baixo para importar: copiar o pedido para o GPT, colar o JSON que ele
 * devolver e importar. Aceita um programa inteiro ("swish-programa/1", vira o programa ativo)
 * ou um treino só ("swish-treino/1", entra no programa ativo). Se o JSON tiver erro, a
 * mensagem aparece embaixo do campo.
 */
// LocalClipboardManager é a API de área de transferência desta versão do Compose.
// Nas versões mais novas ela vira LocalClipboard; se o Android Studio avisar, é só isso.
@Suppress("DEPRECATION")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportSheet(onImport: (String) -> ImportParseResult, activeProgram: String?, onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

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
            Text("Colar programa do GPT", style = MaterialTheme.typography.headlineMedium)
            Text(
                "Copie o pedido, mande no GPT junto com o que você quer treinar e os dias que pode ir, " +
                    "e cole aqui o JSON que ele devolver. Se vier texto antes ou depois, tudo bem: o app pega só o JSON. " +
                    "Um programa novo vira o programa ativo; um treino avulso entra no programa " +
                    (activeProgram?.let { "\"$it\"." } ?: "ativo."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(
                onClick = {
                    clipboard.setText(AnnotatedString(GPT_PROMPT))
                    promptCopied = true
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
                placeholder = { Text("{ \"formato\": \"swish-programa/1\", \"nome\": \"...\", \"treinos\": [ ... ] }") },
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
                        val pasted = clipboard.getText()?.text
                        if (!pasted.isNullOrBlank()) {
                            text = pasted
                            error = null
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
                PrimaryButton(
                    "Importar",
                    onClick = {
                        when (val result = onImport(text)) {
                            is ImportParseResult.Program -> {
                                val n = result.plan.workouts.size
                                Toast.makeText(
                                    context,
                                    "Programa \"${result.plan.name}\" importado e ativo: $n ${if (n == 1) "treino" else "treinos"}",
                                    Toast.LENGTH_LONG,
                                ).show()
                                onDismiss()
                            }
                            is ImportParseResult.Single -> {
                                Toast.makeText(context, "\"${result.workout.name}\" importado", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }
                            is ImportParseResult.Error -> error = result.message
                        }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = text.isNotBlank(),
                )
            }
        }
    }
}

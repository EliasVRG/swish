package com.elias.swish.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun SummaryScreen(onDiscard: () -> Unit, onSave: () -> Unit, modifier: Modifier = Modifier) {
    PlaceholderScreen(
        title = "Resumo",
        description = "Aqui vão a porcentagem do treino, a maior sequência e cada arremesso marcado como cesta ou erro.",
        modifier = modifier,
    ) {
        PrimaryButton("Salvar treino", onClick = onSave)
        SecondaryButton("Descartar", onClick = onDiscard)
    }
}

package com.elias.swish.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun SetupScreen(onBack: () -> Unit, onStartRecording: () -> Unit, modifier: Modifier = Modifier) {
    PlaceholderScreen(
        title = "Preparar câmera",
        description = "Aqui vão a imagem da câmera, a tabela e o aro detectados e a lista de checagem.",
        modifier = modifier,
    ) {
        PrimaryButton("Começar a gravar", onClick = onStartRecording)
        SecondaryButton("Voltar", onClick = onBack)
    }
}

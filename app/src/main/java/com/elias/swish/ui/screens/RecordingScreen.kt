package com.elias.swish.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun RecordingScreen(onFinish: () -> Unit, modifier: Modifier = Modifier) {
    PlaceholderScreen(
        title = "Gravando",
        description = "Aqui vão a câmera ao vivo, o cronômetro e os contadores de arremessos, acertos e aproveitamento.",
        modifier = modifier,
    ) {
        PrimaryButton("Encerrar treino", onClick = onFinish)
    }
}

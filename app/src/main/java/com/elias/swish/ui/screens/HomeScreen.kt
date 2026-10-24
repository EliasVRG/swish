package com.elias.swish.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun HomeScreen(onStartTraining: () -> Unit, modifier: Modifier = Modifier) {
    PlaceholderScreen(
        title = "SWISH",
        description = "Aqui vão o último treino, os números da semana e a dica do tripé.",
        modifier = modifier,
    ) {
        PrimaryButton("Iniciar treino", onClick = onStartTraining)
    }
}

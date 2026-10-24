package com.elias.swish.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.elias.swish.R
import com.elias.swish.ui.components.CameraArea
import com.elias.swish.ui.components.OverlayChip
import com.elias.swish.ui.components.PrimaryButton
import com.elias.swish.ui.theme.SwishTheme

/**
 * Itens que precisam estar ok antes de gravar. Hoje aparecem todos marcados;
 * com a detecção, cada um passa a refletir o que o modelo está vendo.
 */
private val checks = listOf("Tabela detectada", "Aro detectado", "Celular estável no tripé")

@Composable
fun SetupScreen(
    cameraGranted: Boolean,
    onRequestCamera: () -> Unit,
    onBack: () -> Unit,
    onStartRecording: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Pede a permissão assim que a tela abre, se ainda não tiver.
    LaunchedEffect(Unit) {
        if (!cameraGranted) onRequestCamera()
    }

    Column(modifier.fillMaxSize()) {
        CameraArea(height = 440.dp, cameraOn = cameraGranted) {
            if (!cameraGranted) {
                Column(
                    Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        "O Swish precisa da câmera para contar os arremessos.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                    )
                    OutlinedButton(onClick = onRequestCamera) { Text("Permitir câmera") }
                }
            }
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .padding(16.dp)
                    .size(44.dp),
                colors = IconButtonDefaults.iconButtonColors(containerColor = Color(0xB30E0F11)),
            ) {
                Icon(painterResource(R.drawable.ic_back), contentDescription = "Voltar")
            }
            OverlayChip(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp),
            ) {
                Text("1080p · 60 fps", style = MaterialTheme.typography.labelSmall)
            }
        }

        Column(
            Modifier
                .weight(1f)
                .padding(start = 20.dp, end = 20.dp, top = 22.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Preparar câmera", style = MaterialTheme.typography.headlineMedium)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                checks.forEach { CheckItem(it) }
            }
            Spacer(Modifier.weight(1f))
            PrimaryButton("Começar a gravar", onClick = onStartRecording, enabled = cameraGranted)
        }
    }
}

@Composable
private fun CheckItem(label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier
                .size(26.dp)
                .background(MaterialTheme.colorScheme.primary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.background,
                modifier = Modifier.size(15.dp),
            )
        }
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Preview(widthDp = 390, heightDp = 844, showBackground = true, backgroundColor = 0xFF0E0F11)
@Composable
private fun SetupPreview() {
    SwishTheme { SetupScreen(cameraGranted = false, onRequestCamera = {}, onBack = {}, onStartRecording = {}) }
}

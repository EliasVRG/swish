package com.elias.swish.ui.screens

import androidx.camera.core.ImageAnalysis
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elias.swish.R
import com.elias.swish.detection.Box as RimBox
import com.elias.swish.detection.DetectedClass
import com.elias.swish.detection.FrameResult
import com.elias.swish.detection.ModelStatus
import com.elias.swish.ui.camera.DetectionOverlay
import com.elias.swish.ui.components.CameraArea
import com.elias.swish.ui.components.DetectionStatusChip
import com.elias.swish.ui.components.PrimaryButton
import com.elias.swish.ui.theme.SwishTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@Composable
fun SetupScreen(
    cameraGranted: Boolean,
    onRequestCamera: () -> Unit,
    analyzer: ImageAnalysis.Analyzer?,
    frames: StateFlow<FrameResult?>,
    modelStatus: ModelStatus,
    rim: RimBox?,
    onRimMarked: (RimBox) -> Unit,
    onClearRim: () -> Unit,
    recordVideo: Boolean,
    onRecordVideoChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onStartRecording: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Pede a permissão assim que a tela abre, se ainda não tiver.
    LaunchedEffect(Unit) {
        if (!cameraGranted) onRequestCamera()
    }

    Column(modifier.fillMaxSize()) {
        CameraArea(height = 380.dp, cameraOn = cameraGranted, analyzer = analyzer) {
            if (cameraGranted) {
                DetectionOverlay(frames, rim, onRimMarked = onRimMarked)
            } else {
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
            DetectionStatusChip(
                modelStatus,
                frames,
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp),
            )
        }

        Column(
            Modifier
                .weight(1f)
                .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Preparar câmera", style = MaterialTheme.typography.headlineMedium)
            SetupChecks(frames, modelStatus, rim, onClearRim)
            VideoToggle(recordVideo, onRecordVideoChange)
            Spacer(Modifier.weight(1f))
            PrimaryButton("Começar a gravar", onClick = onStartRecording, enabled = cameraGranted)
        }
    }
}

/**
 * Lista de checagem. Lê os quadros por conta própria para só ela redesenhar
 * quando a bola aparece ou some, e não a tela inteira.
 */
@Composable
private fun SetupChecks(
    frames: StateFlow<FrameResult?>,
    modelStatus: ModelStatus,
    rim: RimBox?,
    onClearRim: () -> Unit,
) {
    val frame = frames.collectAsStateWithLifecycle()
    val ballVisible by remember { derivedStateOf { frame.value?.best(DetectedClass.BALL) != null } }
    val hoopDetected by remember { derivedStateOf { frame.value?.best(DetectedClass.HOOP) != null } }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        CheckItem(
            when (modelStatus) {
                ModelStatus.READY -> "Modelo de detecção carregado"
                ModelStatus.LOADING -> "Carregando modelo de detecção"
                ModelStatus.MISSING -> "Sem modelo: só contagem manual"
            },
            ok = modelStatus == ModelStatus.READY,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            CheckItem(
                when {
                    rim != null -> "Aro marcado"
                    hoopDetected -> "Aro detectado"
                    else -> "Arraste um retângulo em volta do aro"
                },
                ok = rim != null || hoopDetected,
                modifier = Modifier.weight(1f),
            )
            if (rim != null) TextButton(onClick = onClearRim) { Text("Limpar") }
        }
        CheckItem(if (ballVisible) "Bola visível" else "Bola não encontrada", ok = ballVisible)
    }
}

@Composable
private fun CheckItem(label: String, ok: Boolean, modifier: Modifier = Modifier) {
    Row(
        modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val circle = Modifier.size(26.dp)
        if (ok) {
            Box(
                circle.background(MaterialTheme.colorScheme.primary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(R.drawable.ic_check),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.background,
                    modifier = Modifier.size(15.dp),
                )
            }
        } else {
            Box(circle.border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape))
        }
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (ok) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun VideoToggle(checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("Gravar vídeo do treino", style = MaterialTheme.typography.titleMedium)
            Text(
                "Salva em Filmes/Swish, para usar como vídeo de referência",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = MaterialTheme.colorScheme.primary),
        )
    }
}

@Preview(widthDp = 390, heightDp = 844, showBackground = true, backgroundColor = 0xFF0E0F11)
@Composable
private fun SetupPreview() {
    SwishTheme {
        SetupScreen(
            cameraGranted = false,
            onRequestCamera = {},
            analyzer = null,
            frames = MutableStateFlow(null),
            modelStatus = ModelStatus.READY,
            rim = RimBox(0.45f, 0.3f, 0.55f, 0.32f),
            onRimMarked = {},
            onClearRim = {},
            recordVideo = true,
            onRecordVideoChange = {},
            onBack = {},
            onStartRecording = {},
        )
    }
}

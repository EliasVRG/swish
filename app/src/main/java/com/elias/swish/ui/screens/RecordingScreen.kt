package com.elias.swish.ui.screens

import androidx.camera.core.ImageAnalysis
import androidx.camera.video.Recorder
import androidx.camera.video.VideoCapture
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.elias.swish.R
import com.elias.swish.detection.Box as RimBox
import com.elias.swish.detection.FrameResult
import com.elias.swish.detection.ModelStatus
import com.elias.swish.remote.ShotCommand
import com.elias.swish.remote.ShotRemote
import com.elias.swish.training.ShotCounter
import com.elias.swish.ui.camera.DetectionOverlay
import com.elias.swish.ui.components.CameraArea
import com.elias.swish.ui.components.DetectionStatusChip
import com.elias.swish.ui.components.OverlayChip
import com.elias.swish.ui.components.PrimaryButton
import com.elias.swish.ui.format.formatElapsed
import com.elias.swish.ui.theme.SwishTheme
import com.elias.swish.ui.theme.TextPrimary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

@Composable
fun RecordingScreen(
    counter: ShotCounter,
    elapsedSeconds: Int,
    paused: Boolean,
    analyzer: ImageAnalysis.Analyzer?,
    videoCapture: VideoCapture<Recorder>?,
    onCameraReady: () -> Unit,
    frames: StateFlow<FrameResult?>,
    modelStatus: ModelStatus,
    rim: RimBox?,
    onShot: (made: Boolean) -> Unit,
    onUndo: () -> Unit,
    onTogglePause: () -> Unit,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier,
    cameraOn: Boolean = true,
) {
    // Tela não apaga sozinha durante o treino.
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    // Marcar sem tocar na tela: botões de volume, controle Bluetooth de selfie ou fone.
    val context = LocalContext.current
    val currentPaused by rememberUpdatedState(paused)
    val currentAttempts by rememberUpdatedState(counter.attempts)
    val currentOnShot by rememberUpdatedState(onShot)
    val currentOnUndo by rememberUpdatedState(onUndo)
    DisposableEffect(context) {
        ShotRemote.attach(context) { command ->
            when (command) {
                ShotCommand.UNDO -> (currentAttempts > 0).also { if (it) currentOnUndo() }
                // Pausado não conta (igual aos botões da tela); sem bipe para não enganar.
                else -> (!currentPaused).also { if (it) currentOnShot(command == ShotCommand.MADE) }
            }
        }
        onDispose { ShotRemote.detach() }
    }

    Column(modifier.fillMaxSize()) {
        CameraArea(
            height = 400.dp,
            cameraOn = cameraOn,
            analyzer = analyzer,
            videoCapture = videoCapture,
            onBound = onCameraReady,
        ) {
            if (cameraOn) DetectionOverlay(frames, rim)
            // Cronômetro com a bolinha vermelha (cinza quando pausado).
            OverlayChip(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        Modifier
                            .size(10.dp)
                            .background(
                                if (paused) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.error,
                                CircleShape,
                            ),
                    )
                    Text(formatElapsed(elapsedSeconds), style = MaterialTheme.typography.titleMedium)
                }
            }
            counter.last?.let { made ->
                LastShotBadge(made, Modifier.align(Alignment.TopEnd).padding(16.dp))
            }
            DetectionStatusChip(
                modelStatus,
                frames,
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp),
            )
            if (paused) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(Color(0x990E0F11)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("PAUSADO", style = MaterialTheme.typography.headlineLarge.copy(letterSpacing = 2.sp))
                }
            }
        }

        Column(
            Modifier
                .weight(1f)
                .padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row {
                BigCounter("${counter.attempts}", "Arremessos", Modifier.weight(1f))
                BigCounter("${counter.made}", "Acertos", Modifier.weight(1f), MaterialTheme.colorScheme.primary)
                BigCounter("${counter.pct}%", "Aproveit.", Modifier.weight(1f))
            }
            ManualPanel(onShot, onUndo, canUndo = counter.attempts > 0)
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledIconButton(
                    onClick = onTogglePause,
                    modifier = Modifier.size(60.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                ) {
                    Icon(
                        painterResource(if (paused) R.drawable.ic_play else R.drawable.ic_pause),
                        contentDescription = if (paused) "Continuar" else "Pausar",
                    )
                }
                PrimaryButton(
                    "Encerrar treino",
                    onClick = onFinish,
                    modifier = Modifier.weight(1f),
                    containerColor = TextPrimary,
                )
            }
        }
    }
}

@Composable
private fun LastShotBadge(made: Boolean, modifier: Modifier = Modifier) {
    Text(
        if (made) "CESTA!" else "ERROU",
        modifier = modifier
            .background(
                if (made) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                RoundedCornerShape(14.dp),
            )
            .padding(horizontal = 14.dp, vertical = 8.dp),
        style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, letterSpacing = 1.sp),
        color = if (made) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun BigCounter(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.displaySmall, color = color)
        Text(
            label.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Correção manual: soma um arremesso que a detecção perdeu ou desfaz um contado errado.
 * Sem modelo, é a única forma de contar.
 */
@Composable
private fun ManualPanel(onShot: (made: Boolean) -> Unit, onUndo: () -> Unit, canUndo: Boolean) {
    Column(
        Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            "Correção manual",
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Text(
            "Controle/Volume +: 1 clique cesta · 2 cliques errou · segurar desfaz",
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ManualButton("+ Cesta", MaterialTheme.colorScheme.primary, Modifier.weight(1f)) { onShot(true) }
            ManualButton("+ Errou", MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f)) { onShot(false) }
            ManualButton("Desfazer", MaterialTheme.colorScheme.onSurfaceVariant, Modifier.weight(1f), enabled = canUndo, onClick = onUndo)
        }
    }
}

@Composable
private fun ManualButton(text: String, color: Color, modifier: Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(44.dp),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, color),
    ) {
        Text(text, color = color, fontWeight = FontWeight.SemiBold)
    }
}

@Preview(widthDp = 390, heightDp = 844, showBackground = true, backgroundColor = 0xFF0E0F11)
@Composable
private fun RecordingPreview() {
    SwishTheme {
        RecordingScreen(
            counter = ShotCounter(listOf(true, false, true, true)),
            elapsedSeconds = 125,
            paused = false,
            analyzer = null,
            videoCapture = null,
            onCameraReady = {},
            frames = MutableStateFlow(null),
            modelStatus = ModelStatus.MISSING,
            rim = null,
            onShot = {},
            onUndo = {},
            onTogglePause = {},
            onFinish = {},
            cameraOn = false,
        )
    }
}

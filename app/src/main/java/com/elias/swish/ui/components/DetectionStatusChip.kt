package com.elias.swish.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.elias.swish.detection.FrameResult
import com.elias.swish.detection.ModelStatus
import kotlinx.coroutines.flow.StateFlow
import kotlin.math.roundToInt

/** "Detecção · 21 fps", "Carregando modelo" ou "Sem modelo · contagem manual". */
@Composable
fun DetectionStatusChip(status: ModelStatus, frames: StateFlow<FrameResult?>, modifier: Modifier = Modifier) {
    val frame = frames.collectAsStateWithLifecycle()
    // Só redesenha quando o número inteiro muda, não a cada quadro.
    val fps by remember { derivedStateOf { frame.value?.fps?.roundToInt() ?: 0 } }
    val text = when (status) {
        ModelStatus.LOADING -> "Carregando modelo"
        ModelStatus.MISSING -> "Sem modelo · contagem manual"
        ModelStatus.READY -> "Detecção · $fps fps"
    }
    OverlayChip(modifier) {
        Text(text, style = MaterialTheme.typography.labelSmall)
    }
}

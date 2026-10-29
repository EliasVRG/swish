package com.elias.swish.detection

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class ModelStatus { LOADING, READY, MISSING }

/**
 * Junta o modelo e o analisador de quadros e publica o último resultado para as telas.
 *
 * O modelo carrega em segundo plano ao criar. [analyzer] vai para o CameraX;
 * [onFrame] é chamado na thread de análise a cada quadro (é onde a contagem roda).
 */
class DetectionEngine(
    context: Context,
    config: DetectorConfig,
    scope: CoroutineScope,
    roi: (imageWidth: Int, imageHeight: Int) -> Box?,
) {
    @Volatile
    private var detector: ObjectDetector? = null

    private val _status = MutableStateFlow(ModelStatus.LOADING)
    val status: StateFlow<ModelStatus> = _status.asStateFlow()

    private val _frames = MutableStateFlow<FrameResult?>(null)
    /** Último quadro analisado. Muda muitas vezes por segundo: colete só onde precisa. */
    val frames: StateFlow<FrameResult?> = _frames.asStateFlow()

    @Volatile
    var onFrame: ((FrameResult) -> Unit)? = null

    private var lastTimestamp = 0L
    private var fps = 0f

    init {
        val appContext = context.applicationContext
        scope.launch(Dispatchers.Default) {
            val loaded = YoloDetector.create(appContext, config)
            detector = loaded
            _status.value = if (loaded != null) ModelStatus.READY else ModelStatus.MISSING
        }
    }

    val analyzer = FrameAnalyzer({ detector }, roi) { frame ->
        val dt = frame.timestampMs - lastTimestamp
        lastTimestamp = frame.timestampMs
        if (dt in 1..2_000) {
            val instant = 1_000f / dt
            fps = if (fps == 0f) instant else fps * 0.9f + instant * 0.1f
        }
        val result = frame.copy(fps = fps)
        _frames.value = result
        onFrame?.invoke(result)
    }

    fun close() {
        detector?.close()
        detector = null
    }
}

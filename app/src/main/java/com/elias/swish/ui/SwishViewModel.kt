package com.elias.swish.ui

import android.app.Application
import android.content.ContentValues
import android.content.Context
import android.provider.MediaStore
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.elias.swish.data.TrainingSession
import com.elias.swish.data.db.SwishDatabase
import com.elias.swish.detection.Box
import com.elias.swish.detection.DetectedClass
import com.elias.swish.detection.DetectionEngine
import com.elias.swish.detection.DetectorConfig
import com.elias.swish.detection.FrameResult
import com.elias.swish.detection.analysisRegion
import com.elias.swish.schedule.Weekdays
import com.elias.swish.training.ShotCounter
import com.elias.swish.training.ShotResult
import com.elias.swish.training.ShotTracker
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Guarda o estado do app fora das telas: os treinos salvos, o treino em andamento,
 * a detecção, o aro marcado e a gravação de vídeo.
 * Um ViewModel sobrevive quando o celular gira, então o cronômetro e a contagem não zeram.
 * É um AndroidViewModel para ter o Context (banco, modelo, vídeo e preferências).
 */
class SwishViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = SwishDatabase.get(application).trainingDao()
    private val prefs = application.getSharedPreferences("swish", Context.MODE_PRIVATE)

    /** Treinos salvos, mais recente primeiro. Atualiza sozinho quando um treino é salvo. */
    val sessions: StateFlow<List<TrainingSession>> = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // ---------- Treino em andamento ----------

    var counter by mutableStateOf(ShotCounter())
        private set
    var elapsedSeconds by mutableIntStateOf(0)
        private set
    var paused by mutableStateOf(false)
        private set

    private var timer: Job? = null

    // ---------- Aro e detecção ----------

    /** Aro marcado à mão na tela de preparo. Fica salvo para o próximo treino. */
    var rim by mutableStateOf(loadRim())
        private set

    // Cópia do aro para a thread de análise, que não deve ler o estado do Compose.
    @Volatile
    private var rimForAnalysis: Box? = rim

    val detection = DetectionEngine(
        context = application,
        config = DetectorConfig.COCO_PRETRAINED,
        scope = viewModelScope,
        roi = { w, h -> rimForAnalysis?.let { analysisRegion(it, w, h) } },
    )

    /** Só existe durante a gravação; fora dela os quadros não contam arremessos. */
    @Volatile
    private var tracker: ShotTracker? = null

    // ---------- Vídeo de referência ----------

    /** Gravar o treino em vídeo (Filmes/Swish). Escolha lembrada entre treinos. */
    var recordVideo by mutableStateOf(prefs.getBoolean(KEY_RECORD_VIDEO, false))
        private set

    /** O vídeo do último treino foi salvo. */
    var videoSaved by mutableStateOf(false)
        private set

    private val recorder = Recorder.Builder()
        .setQualitySelector(QualitySelector.from(Quality.FHD, FallbackStrategy.lowerQualityOrHigherThan(Quality.FHD)))
        .build()
    val videoCapture: VideoCapture<Recorder> = VideoCapture.withOutput(recorder)
    private var activeRecording: Recording? = null

    init {
        detection.onFrame = ::onFrame
    }

    fun startTraining() {
        counter = ShotCounter()
        elapsedSeconds = 0
        paused = false
        videoSaved = false
        tracker = ShotTracker()
        timer?.cancel()
        timer = viewModelScope.launch {
            while (isActive) {
                delay(1_000)
                if (!paused) elapsedSeconds++
            }
        }
    }

    /** Chamado quando a câmera da tela de gravação fica pronta: só aí o vídeo pode começar. */
    fun onRecordingCameraReady() {
        if (recordVideo && timer != null && activeRecording == null) startVideo()
    }

    fun recordShot(made: Boolean) {
        if (!paused) counter = counter.record(made)
    }

    fun undoShot() {
        counter = counter.undo()
    }

    fun togglePause() {
        paused = !paused
        // Ao pausar, esquece um arremesso que estava no meio do caminho.
        tracker?.reset()
        if (paused) activeRecording?.pause() else activeRecording?.resume()
    }

    /** Para o cronômetro, a contagem automática e o vídeo; mantém a contagem para o Resumo. */
    fun finishTraining() {
        timer?.cancel()
        timer = null
        tracker = null
        activeRecording?.stop()
        activeRecording = null
    }

    /** Grava o treino no banco. Treino sem nenhum arremesso não é salvo. */
    fun saveTraining() {
        finishTraining()
        val finished = counter
        if (finished.attempts > 0) {
            val session = TrainingSession(
                date = LocalDate.now(),
                made = finished.made,
                attempts = finished.attempts,
                durationMinutes = maxOf(1, (elapsedSeconds + 30) / 60),
            )
            // Escrever no banco é lento para a thread da tela; o Room roda isso em segundo plano.
            viewModelScope.launch { dao.insert(session) }
        }
        counter = ShotCounter()
    }

    /** Descarta a contagem. Um vídeo que já estava gravando fica salvo mesmo assim. */
    fun discardTraining() {
        finishTraining()
        counter = ShotCounter()
        elapsedSeconds = 0
    }

    fun markRim(box: Box) {
        rim = box
        rimForAnalysis = box
        prefs.edit {
            putFloat(KEY_RIM_LEFT, box.left)
            putFloat(KEY_RIM_TOP, box.top)
            putFloat(KEY_RIM_RIGHT, box.right)
            putFloat(KEY_RIM_BOTTOM, box.bottom)
        }
    }

    fun clearRim() {
        rim = null
        rimForAnalysis = null
        prefs.edit { remove(KEY_RIM_LEFT).remove(KEY_RIM_TOP).remove(KEY_RIM_RIGHT).remove(KEY_RIM_BOTTOM) }
    }

    fun updateRecordVideo(enabled: Boolean) {
        recordVideo = enabled
        prefs.edit { putBoolean(KEY_RECORD_VIDEO, enabled) }
    }

    // ---------- Dias de arremesso ----------

    /** Os dias da semana em que você planeja arremessar. Guardados como "seg", "qui"... */
    var shotDays by mutableStateOf(
        prefs.getStringSet(KEY_SHOT_DAYS, emptySet()).orEmpty().mapNotNull(Weekdays::parse).toSet(),
    )
        private set

    fun toggleShotDay(day: DayOfWeek) {
        shotDays = if (day in shotDays) shotDays - day else shotDays + day
        prefs.edit { putStringSet(KEY_SHOT_DAYS, shotDays.map(Weekdays::code).toSet()) }
    }

    /** Roda na thread de análise, uma vez por quadro. */
    private fun onFrame(frame: FrameResult) {
        val t = tracker ?: return
        // Sem aro marcado, usa o detectado pelo modelo (quando o modelo souber achar aro).
        val rimBox = rimForAnalysis ?: frame.best(DetectedClass.HOOP)?.box ?: return
        val ball = frame.best(DetectedClass.BALL)?.box
        val aspect = frame.imageWidth.toFloat() / frame.imageHeight
        val result = t.update(frame.timestampMs, ball, rimBox, aspect) ?: return
        // O contador é estado da tela: atualiza na thread principal.
        viewModelScope.launch { recordShot(result == ShotResult.MADE) }
    }

    private fun startVideo() {
        val app = getApplication<Application>()
        val name = "swish_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"))
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
            put(MediaStore.MediaColumns.RELATIVE_PATH, "Movies/Swish")
        }
        val output = MediaStoreOutputOptions.Builder(app.contentResolver, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
            .setContentValues(values)
            .build()
        // Sem áudio: não precisa de permissão de microfone e o arquivo fica menor.
        activeRecording = recorder.prepareRecording(app, output)
            .start(ContextCompat.getMainExecutor(app)) { event ->
                if (event is VideoRecordEvent.Finalize) {
                    // SOURCE_INACTIVE = a câmera fechou antes do stop; o arquivo fica salvo assim mesmo.
                    videoSaved = !event.hasError() || event.error == VideoRecordEvent.Finalize.ERROR_SOURCE_INACTIVE
                }
            }
    }

    private fun loadRim(): Box? {
        if (!prefs.contains(KEY_RIM_LEFT)) return null
        return Box(
            prefs.getFloat(KEY_RIM_LEFT, 0f),
            prefs.getFloat(KEY_RIM_TOP, 0f),
            prefs.getFloat(KEY_RIM_RIGHT, 0f),
            prefs.getFloat(KEY_RIM_BOTTOM, 0f),
        )
    }

    override fun onCleared() {
        finishTraining()
        detection.close()
    }

    private companion object {
        const val KEY_RECORD_VIDEO = "record_video"
        const val KEY_SHOT_DAYS = "shot_days"
        const val KEY_RIM_LEFT = "rim_left"
        const val KEY_RIM_TOP = "rim_top"
        const val KEY_RIM_RIGHT = "rim_right"
        const val KEY_RIM_BOTTOM = "rim_bottom"
    }
}

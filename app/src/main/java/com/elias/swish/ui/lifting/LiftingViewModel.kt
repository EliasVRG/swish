package com.elias.swish.ui.lifting

import android.app.Application
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.elias.swish.data.HowToResult
import com.elias.swish.data.SavedWorkout
import com.elias.swish.data.WgerRepository
import com.elias.swish.data.WorkoutLog
import com.elias.swish.data.db.SwishDatabase
import com.elias.swish.lifting.Countdown
import com.elias.swish.lifting.Exercise
import com.elias.swish.lifting.Workout
import com.elias.swish.lifting.WorkoutJson
import com.elias.swish.lifting.WorkoutParseResult
import com.elias.swish.lifting.WorkoutReport
import com.elias.swish.lifting.WorkoutRun
import com.elias.swish.lifting.problem
import com.elias.swish.lifting.tidied
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime

/** Um treino guardado no banco, já lido do JSON. [id] é a linha no banco. */
data class StoredWorkout(val id: Long, val workout: Workout)

/** Um plano sendo editado: como estava ([original]), como está ([draft]) e o erro que impede salvar. */
data class WorkoutEdit(val id: Long, val original: Workout, val draft: Workout, val error: String? = null) {
    val changed: Boolean get() = draft != original
}

/** O "Como fazer" aberto: o exercício, o termo buscado e o resultado (null enquanto busca). */
data class HowToState(val exerciseName: String, val term: String, val result: HowToResult? = null)

/**
 * O estado da aba Musculação: os planos importados, os treinos feitos e o treino em andamento
 * com os cronômetros. Fica separado do SwishViewModel, que cuida do arremesso.
 * Como o ViewModel sobrevive quando o celular gira, o descanso não zera.
 */
class LiftingViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = SwishDatabase.get(application).workoutDao()
    private val wger = WgerRepository(application)

    /** Se a lista abre em Feitos (depois de terminar um treino) ou em Treinos. Fica aqui para sobreviver à troca de tela. */
    var listShowsDone by mutableStateOf(false)

    /** Planos na ordem da divisão (A, B, C...); os sem "ordem" vêm depois, o mais novo primeiro. */
    val workouts: StateFlow<List<StoredWorkout>> = dao.observeWorkouts()
        .map { rows ->
            rows.map { StoredWorkout(it.id, WorkoutJson.decodeStored(it.json)) }
                .sortedWith(compareBy(Workout.BY_ORDER) { it.workout })
        }
        .flowOn(Dispatchers.Default) // ler o JSON fora da thread da tela
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Treinos feitos, o mais recente primeiro. */
    val logs: StateFlow<List<StoredWorkout>> = dao.observeLogs()
        .map { rows -> rows.map { StoredWorkout(it.id, WorkoutJson.decodeStored(it.json)) } }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /**
     * Lê o texto colado e, se estiver certo, guarda o treino. Devolve o resultado para a tela
     * fechar a folha ou mostrar o erro. O banco guarda o JSON reescrito pelo app (sem o texto
     * em volta, já validado), não o texto colado.
     */
    fun importWorkout(text: String): WorkoutParseResult {
        val result = WorkoutJson.parse(text)
        if (result is WorkoutParseResult.Ok) {
            val workout = result.workout
            viewModelScope.launch {
                dao.insertWorkout(
                    SavedWorkout(name = workout.name, json = WorkoutJson.encode(workout), importedAt = LocalDateTime.now()),
                )
            }
        }
        return result
    }

    fun deleteWorkout(id: Long) {
        viewModelScope.launch { dao.deleteWorkout(id) }
    }

    fun deleteLog(id: Long) {
        viewModelScope.launch { dao.deleteLog(id) }
    }

    // ---------- Edição de um plano ----------

    var edit by mutableStateOf<WorkoutEdit?>(null)
        private set

    fun startEdit(stored: StoredWorkout) {
        edit = WorkoutEdit(stored.id, stored.workout, stored.workout)
    }

    /** Cada mexida na tela de edição passa por aqui; o erro some até a próxima tentativa de salvar. */
    fun changeDraft(change: (Workout) -> Workout) {
        edit = edit?.let { it.copy(draft = change(it.draft), error = null) }
    }

    /** Salva se estiver tudo certo e devolve true; senão mostra o problema na tela e devolve false. */
    fun saveEdit(): Boolean {
        val current = edit ?: return false
        val workout = current.draft.tidied()
        workout.problem()?.let {
            edit = current.copy(error = it)
            return false
        }
        viewModelScope.launch { dao.updateWorkout(current.id, workout.name, WorkoutJson.encode(workout)) }
        edit = null
        return true
    }

    fun cancelEdit() {
        edit = null
    }

    // ---------- Treino em andamento ----------

    /** O treino aberto, ou null fora dele. */
    var run by mutableStateOf<WorkoutRun?>(null)
        private set

    /** O cronômetro que cobre a tela (descanso, preparação, isometria), ou null. */
    var countdown by mutableStateOf<Countdown?>(null)
        private set

    /** O relógio que a tela usa para o tempo restante; atualiza 5 vezes por segundo durante um cronômetro. */
    var now by mutableLongStateOf(clock())
        private set

    private var ticker: Job? = null

    // Bipes pelo volume de mídia, o mesmo da música: se você treina de fone, o bipe vai para o fone.
    // Alguns aparelhos recusam criar o ToneGenerator; aí o treino só fica sem som.
    private val tones: ToneGenerator? = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 90) }.getOrNull()

    fun startWorkout(stored: StoredWorkout) {
        run = WorkoutRun.start(stored.workout.asPlan(), LocalDateTime.now())
        show(null)
    }

    /** Ajustes e navegação, que não disparam cronômetro: reps, peso, tempo, trocar de exercício. */
    fun edit(change: (WorkoutRun) -> WorkoutRun) {
        run = run?.let(change)
    }

    /** Marca ou desmarca uma série de reps. Marcar começa o descanso. */
    fun toggleSet(set: Int) {
        val current = run ?: return
        val marking = !current.exercise.sets[set].isDone
        run = current.toggleDone(set)
        if (marking) {
            beep(ToneGenerator.TONE_PROP_BEEP)
            startRest()
        }
    }

    /** Série por tempo: 3 s de preparação e depois o "Segura!". */
    fun startTimedSet(set: Int) {
        val current = run ?: return
        if (current.exercise.sets[set].isDone) return
        beep(ToneGenerator.TONE_PROP_BEEP)
        show(
            Countdown.Prep(
                endsAt = clock() + Countdown.PREP_SECONDS * 1_000L,
                exercise = current.exerciseIndex,
                set = set,
                holdSeconds = current.draft(set).seconds,
            ),
        )
    }

    fun adjustRest(deltaSeconds: Int) {
        (countdown as? Countdown.Rest)?.let { show(it.adjust(deltaSeconds, clock())) }
    }

    /** Pular o descanso, ou cancelar a preparação ou a isometria (a série continua por fazer). */
    fun dismissCountdown() = show(null)

    /** "Parei aqui": fecha a isometria com o tempo que você segurou. */
    fun stopHold() {
        val hold = countdown as? Countdown.Hold ?: return
        completeHold(hold, hold.heldSeconds(clock()))
    }

    /** Termina o treino, guarda em Feitos (se pelo menos uma série foi feita) e abre o resumo. */
    fun finishWorkout() {
        val current = run ?: return
        val done = current.finish(LocalDateTime.now())
        if (done.doneSets > 0) {
            viewModelScope.launch {
                dao.insertLog(WorkoutLog(name = done.name, performedAt = done.performedAt!!, json = WorkoutJson.encode(done)))
            }
            listShowsDone = true
        }
        leaveWorkout()
        summary = done
    }

    /** Sai sem guardar. */
    fun leaveWorkout() {
        show(null)
        run = null
    }

    // ---------- Resumo e exportação ----------

    /** O treino feito mostrado no resumo: o que acabou de terminar ou um aberto em Feitos. */
    var summary by mutableStateOf<Workout?>(null)
        private set

    fun openSummary(done: Workout) {
        summary = done
    }

    fun closeSummary() {
        summary = null
    }

    /** Grava o JSON do treino feito no arquivo que você escolheu no seletor do Android. */
    fun saveJson(uri: Uri, workout: Workout, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openOutputStream(uri)!!.use {
                        it.write(WorkoutJson.encode(workout).toByteArray())
                    }
                }.isSuccess
            }
            onDone(ok)
        }
    }

    // ---------- Relatório ----------

    /** O CSV com todos os planos (na ordem da lista) e todos os treinos feitos, lido direto do banco. */
    private suspend fun reportCsv(): String = withContext(Dispatchers.Default) {
        val plans = dao.observeWorkouts().first()
            .map { WorkoutJson.decodeStored(it.json) }
            .sortedWith(Workout.BY_ORDER)
        val done = dao.observeLogs().first().map { WorkoutJson.decodeStored(it.json) }
        WorkoutReport.csv(plans, done)
    }

    /** Grava o relatório no arquivo que você escolheu no seletor do Android. */
    fun saveReport(uri: Uri, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = runCatching {
                val csv = reportCsv()
                withContext(Dispatchers.IO) {
                    getApplication<Application>().contentResolver.openOutputStream(uri)!!.use { it.write(csv.toByteArray()) }
                }
            }.isSuccess
            onDone(ok)
        }
    }

    /**
     * Gera o relatório num arquivo temporário (cache/relatorios) e devolve o endereço dele
     * para o compartilhar do Android, ou null se deu erro. O FileProvider deixa só o app que
     * você escolher ler esse arquivo. O Android apaga o cache sozinho quando precisa de espaço.
     */
    fun shareReport(onReady: (Uri?) -> Unit) {
        viewModelScope.launch {
            val uri = runCatching {
                val csv = reportCsv()
                val app = getApplication<Application>()
                withContext(Dispatchers.IO) {
                    val dir = File(app.cacheDir, "relatorios").apply { mkdirs() }
                    val file = File(dir, WorkoutReport.fileName(LocalDate.now())).apply { writeText(csv) }
                    FileProvider.getUriForFile(app, "${app.packageName}.files", file)
                }
            }.getOrNull()
            onReady(uri)
        }
    }

    // ---------- Como fazer (wger) ----------

    var howTo by mutableStateOf<HowToState?>(null)
        private set

    private var howToJob: Job? = null

    /** Busca pelo campo "busca" (nome em inglês); sem ele, tenta o nome do exercício. */
    fun openHowTo(exercise: Exercise) {
        val term = exercise.search ?: exercise.name
        howTo = HowToState(exercise.name, term)
        howToJob?.cancel()
        howToJob = viewModelScope.launch {
            val result = wger.howTo(term)
            howTo = howTo?.takeIf { it.term == term }?.copy(result = result)
        }
    }

    fun closeHowTo() {
        howToJob?.cancel()
        howTo = null
    }

    private fun startRest() {
        val current = run ?: return
        val seconds = current.workout.restFor(current.exercise)
        show(Countdown.Rest(endsAt = clock() + seconds * 1_000L, totalSeconds = seconds))
    }

    private fun completeHold(hold: Countdown.Hold, seconds: Int) {
        run = run?.completeTimed(hold.exercise, hold.set, seconds)
        beep(ToneGenerator.TONE_PROP_BEEP2)
        startRest()
    }

    private fun show(next: Countdown?) {
        now = clock()
        countdown = next
        if (next != null && ticker?.isActive != true) {
            ticker = viewModelScope.launch {
                while (true) {
                    val c = countdown ?: break
                    now = clock()
                    if (now >= c.endsAt) onCountdownEnd(c)
                    delay(200)
                }
            }
        }
    }

    private fun onCountdownEnd(ended: Countdown) {
        when (ended) {
            is Countdown.Rest -> {
                beep(ToneGenerator.TONE_PROP_BEEP2)
                show(null)
            }
            is Countdown.Prep -> {
                beep(ToneGenerator.TONE_PROP_ACK)
                show(
                    Countdown.Hold(
                        startedAt = now,
                        endsAt = now + ended.holdSeconds * 1_000L,
                        exercise = ended.exercise,
                        set = ended.set,
                        totalSeconds = ended.holdSeconds,
                    ),
                )
            }
            is Countdown.Hold -> completeHold(ended, ended.totalSeconds)
        }
    }

    private fun beep(tone: Int) {
        tones?.startTone(tone, 200)
    }

    override fun onCleared() {
        tones?.release()
    }

    private companion object {
        fun clock(): Long = SystemClock.elapsedRealtime()
    }
}

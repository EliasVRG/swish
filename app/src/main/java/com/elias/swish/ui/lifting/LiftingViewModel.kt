package com.elias.swish.ui.lifting

import android.app.Application
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.elias.swish.data.SavedWorkout
import com.elias.swish.data.WorkoutLog
import com.elias.swish.data.db.SwishDatabase
import com.elias.swish.lifting.Countdown
import com.elias.swish.lifting.Workout
import com.elias.swish.lifting.WorkoutJson
import com.elias.swish.lifting.WorkoutParseResult
import com.elias.swish.lifting.WorkoutRun
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDateTime

/** Um treino guardado no banco, já lido do JSON. [id] é a linha no banco. */
data class StoredWorkout(val id: Long, val workout: Workout)

/**
 * O estado da aba Musculação: os planos importados, os treinos feitos e o treino em andamento
 * com os cronômetros. Fica separado do SwishViewModel, que cuida do arremesso.
 * Como o ViewModel sobrevive quando o celular gira, o descanso não zera.
 */
class LiftingViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = SwishDatabase.get(application).workoutDao()

    /** Planos importados, o mais novo primeiro. */
    val workouts: StateFlow<List<StoredWorkout>> = dao.observeWorkouts()
        .map { rows -> rows.map { StoredWorkout(it.id, WorkoutJson.decodeStored(it.json)) } }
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

    /**
     * Termina o treino e guarda em Feitos, se pelo menos uma série foi feita.
     * Devolve o treino feito (a tela de resumo usa na parte 5).
     */
    fun finishWorkout(): Workout? {
        val current = run ?: return null
        val done = current.finish(LocalDateTime.now())
        if (done.doneSets > 0) {
            viewModelScope.launch {
                dao.insertLog(WorkoutLog(name = done.name, performedAt = done.performedAt!!, json = WorkoutJson.encode(done)))
            }
        }
        leaveWorkout()
        return done
    }

    /** Sai sem guardar. */
    fun leaveWorkout() {
        show(null)
        run = null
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

package com.elias.swish.ui.lifting

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.elias.swish.data.SavedWorkout
import com.elias.swish.data.db.SwishDatabase
import com.elias.swish.lifting.Workout
import com.elias.swish.lifting.WorkoutJson
import com.elias.swish.lifting.WorkoutParseResult
import kotlinx.coroutines.Dispatchers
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
 * O estado da aba Musculação: os planos importados e os treinos feitos.
 * Fica separado do SwishViewModel, que cuida do arremesso (câmera, detecção, vídeo).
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
}

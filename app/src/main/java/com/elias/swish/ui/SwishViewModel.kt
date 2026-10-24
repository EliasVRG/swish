package com.elias.swish.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.elias.swish.data.TrainingSession
import com.elias.swish.data.sampleSessions
import com.elias.swish.training.ShotCounter
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Guarda o estado do app fora das telas: a lista de treinos e o treino em andamento.
 * Um ViewModel sobrevive quando o celular gira, então o cronômetro e a contagem não zeram.
 */
class SwishViewModel : ViewModel() {

    /** Mais recente primeiro. Dados de exemplo até o banco de dados entrar. */
    val sessions = mutableStateListOf<TrainingSession>().apply { addAll(sampleSessions()) }

    var counter by mutableStateOf(ShotCounter())
        private set
    var elapsedSeconds by mutableIntStateOf(0)
        private set
    var paused by mutableStateOf(false)
        private set

    private var timer: Job? = null

    fun startTraining() {
        counter = ShotCounter()
        elapsedSeconds = 0
        paused = false
        timer?.cancel()
        timer = viewModelScope.launch {
            while (isActive) {
                delay(1_000)
                if (!paused) elapsedSeconds++
            }
        }
    }

    fun recordShot(made: Boolean) {
        if (!paused) counter = counter.record(made)
    }

    fun togglePause() {
        paused = !paused
    }

    /** Para o cronômetro e mantém a contagem para o Resumo. */
    fun finishTraining() {
        timer?.cancel()
        timer = null
    }

    /** Salva o treino no topo da lista. Treino sem nenhum arremesso não é salvo. */
    fun saveTraining() {
        finishTraining()
        if (counter.attempts > 0) {
            sessions.add(
                0,
                TrainingSession(
                    id = (sessions.maxOfOrNull { it.id } ?: 0) + 1,
                    date = LocalDate.now(),
                    made = counter.made,
                    attempts = counter.attempts,
                    durationMinutes = maxOf(1, (elapsedSeconds + 30) / 60),
                ),
            )
        }
        counter = ShotCounter()
    }

    fun discardTraining() {
        finishTraining()
        counter = ShotCounter()
        elapsedSeconds = 0
    }
}

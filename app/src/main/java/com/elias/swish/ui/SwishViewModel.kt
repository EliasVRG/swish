package com.elias.swish.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.elias.swish.data.TrainingSession
import com.elias.swish.data.db.SwishDatabase
import com.elias.swish.training.ShotCounter
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Guarda o estado do app fora das telas: os treinos salvos e o treino em andamento.
 * Um ViewModel sobrevive quando o celular gira, então o cronômetro e a contagem não zeram.
 * É um AndroidViewModel só para ter o Context que abre o banco.
 */
class SwishViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = SwishDatabase.get(application).trainingDao()

    /** Treinos salvos, mais recente primeiro. Atualiza sozinho quando um treino é salvo. */
    val sessions: StateFlow<List<TrainingSession>> = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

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

    fun discardTraining() {
        finishTraining()
        counter = ShotCounter()
        elapsedSeconds = 0
    }
}

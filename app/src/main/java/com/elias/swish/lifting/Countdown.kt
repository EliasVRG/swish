package com.elias.swish.lifting

import kotlin.math.max
import kotlin.math.roundToInt

/**
 * O cronômetro que cobre a tela durante o treino: descanso, preparação ou isometria.
 * Os tempos são em milissegundos do relógio do aparelho desde que ligou (elapsedRealtime),
 * que não pula se a hora do celular mudar.
 */
sealed interface Countdown {
    val endsAt: Long
    val totalSeconds: Int

    fun remainingMillis(now: Long): Long = (endsAt - now).coerceAtLeast(0)

    /**
     * Descanso entre séries. Começa sozinho ao marcar uma série. Quando a série marcada é de
     * reps, [rirExercise] e [rirSet] dizem qual é, para o descanso perguntar o RIR dela.
     */
    data class Rest(
        override val endsAt: Long,
        override val totalSeconds: Int,
        val rirExercise: Int? = null,
        val rirSet: Int? = null,
    ) : Countdown {
        /** +15 s ou −15 s. Nunca termina em menos de 1 s a partir de agora. */
        fun adjust(deltaSeconds: Int, now: Long): Rest = copy(
            endsAt = max(now + 1_000, endsAt + deltaSeconds * 1_000L),
            totalSeconds = max(1, totalSeconds + deltaSeconds),
        )
    }

    /** Os 3 s de "Prepare-se" antes de uma série por tempo. */
    data class Prep(override val endsAt: Long, val exercise: Int, val set: Int, val holdSeconds: Int) : Countdown {
        override val totalSeconds: Int get() = PREP_SECONDS
    }

    /** "Segura!": a série por tempo rodando. */
    data class Hold(
        val startedAt: Long,
        override val endsAt: Long,
        val exercise: Int,
        val set: Int,
        override val totalSeconds: Int,
    ) : Countdown {
        /** Quanto você segurou até [now], para o "Parei aqui". */
        fun heldSeconds(now: Long): Int = ((now - startedAt) / 1000.0).roundToInt().coerceIn(1, totalSeconds)
    }

    companion object {
        const val PREP_SECONDS = 3
    }
}

package com.elias.swish.training

import com.elias.swish.data.pctOf

/**
 * A contagem de um treino: a lista de arremessos em ordem, true = cesta.
 *
 * É imutável: registrar um arremesso devolve um novo ShotCounter. Assim o Compose
 * percebe a mudança sozinho. Hoje quem chama record() são os botões de simulação;
 * depois vai ser o detector de bola, sem mudar nada aqui.
 */
data class ShotCounter(val shots: List<Boolean> = emptyList()) {
    val attempts: Int get() = shots.size
    val made: Int get() = shots.count { it }
    val misses: Int get() = attempts - made
    val pct: Int get() = pctOf(made, attempts)

    /** Resultado do último arremesso, ou null se ainda não houve nenhum. */
    val last: Boolean? get() = shots.lastOrNull()

    /** Maior número de cestas seguidas. */
    val bestStreak: Int
        get() {
            var best = 0
            var run = 0
            for (made in shots) {
                run = if (made) run + 1 else 0
                if (run > best) best = run
            }
            return best
        }

    fun record(made: Boolean): ShotCounter = copy(shots = shots + made)
}

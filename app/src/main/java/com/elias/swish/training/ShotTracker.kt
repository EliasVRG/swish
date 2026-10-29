package com.elias.swish.training

import com.elias.swish.detection.Box
import kotlin.math.abs

enum class ShotResult { MADE, MISS }

/**
 * Regra de contagem: recebe a posição da bola quadro a quadro e diz quando houve
 * um arremesso e se foi cesta.
 *
 * 1. Esperando: a bola entra na zona acima do aro → começa um arremesso.
 * 2. Acima do aro: guarda a última posição acima da linha do aro (o centro dele).
 *    Quando a bola aparece abaixo do aro, liga a última posição de cima com a de baixo
 *    e vê em que x ela cruzou a linha. Cruzou entre as laterais do aro → cesta; fora → erro.
 *    Se a bola some (a rede costuma escondê-la), decide pelo último lugar visto: descendo
 *    logo acima do aro, por dentro → cesta; senão → erro.
 * 3. Pausa curta para não contar o rebote como outro arremesso.
 *
 * As coordenadas são as normalizadas da imagem (0..1, y para baixo). Não depende de nada
 * do Android, então roda nos testes automáticos com trajetórias simuladas.
 *
 * Os métodos são sincronizados porque a análise chama update() numa thread própria
 * e a tela pode chamar reset() ao pausar.
 */
class ShotTracker(private val config: TrackerConfig = TrackerConfig()) {

    private enum class Phase { WAITING, ABOVE_RIM, COOLDOWN }

    private class Sample(val timeMs: Long, val x: Float, val y: Float)

    private var phase = Phase.WAITING
    private var cooldownUntil = 0L
    private var lastAbove: Sample? = null
    private var beforeLastAbove: Sample? = null

    @Synchronized
    fun reset() {
        phase = Phase.WAITING
        lastAbove = null
        beforeLastAbove = null
    }

    /**
     * @param ball caixa da bola neste quadro, ou null se não foi vista.
     * @param rim caixa do aro.
     * @param aspect largura/altura da imagem, para converter "larguras de aro" na vertical.
     * @return o resultado quando um arremesso termina neste quadro; null no resto do tempo.
     */
    @Synchronized
    fun update(timeMs: Long, ball: Box?, rim: Box, aspect: Float = 1f): ShotResult? {
        val rimWidthY = rim.width * aspect // largura do aro medida no eixo y

        if (phase == Phase.COOLDOWN) {
            if (timeMs < cooldownUntil) return null
            phase = Phase.WAITING
        }
        if (phase == Phase.ABOVE_RIM) {
            val last = lastAbove!!
            if (timeMs - last.timeMs > config.lostTimeoutMs) {
                return finish(timeMs, if (wasDroppingIn(rim, rimWidthY)) ShotResult.MADE else ShotResult.MISS)
            }
        }

        if (ball == null || ball.width > rim.width * config.maxBallToRim) return null
        val x = ball.centerX
        val y = ball.centerY

        return when (phase) {
            Phase.WAITING -> {
                val inZone = y < rim.top &&
                    y >= rim.top - rimWidthY * config.zoneHeight &&
                    abs(x - rim.centerX) <= rim.width * config.zoneHalfWidth
                if (inZone) {
                    phase = Phase.ABOVE_RIM
                    remember(timeMs, x, y)
                }
                null
            }
            Phase.ABOVE_RIM -> when {
                y < rim.centerY -> {
                    remember(timeMs, x, y)
                    null
                }
                y > rim.bottom -> {
                    val crossX = crossingX(lastAbove!!, x, y, rim.centerY)
                    val margin = rim.width * config.rimMargin
                    val inside = crossX >= rim.left - margin && crossX <= rim.right + margin
                    finish(timeMs, if (inside) ShotResult.MADE else ShotResult.MISS)
                }
                else -> null // na altura do próprio aro: espera o próximo quadro
            }
            Phase.COOLDOWN -> null
        }
    }

    private fun remember(timeMs: Long, x: Float, y: Float) {
        beforeLastAbove = lastAbove
        lastAbove = Sample(timeMs, x, y)
    }

    /** Última vez vista: por dentro do aro, logo acima dele e descendo. */
    private fun wasDroppingIn(rim: Box, rimWidthY: Float): Boolean {
        val last = lastAbove ?: return false
        val prev = beforeLastAbove ?: return false
        return last.x in rim.left..rim.right &&
            last.y >= rim.top - rimWidthY &&
            last.y > prev.y
    }

    private fun finish(timeMs: Long, result: ShotResult): ShotResult {
        phase = Phase.COOLDOWN
        cooldownUntil = timeMs + config.cooldownMs
        lastAbove = null
        beforeLastAbove = null
        return result
    }

    /** x em que o segmento entre a posição de cima e a de baixo cruza a altura [lineY]. */
    private fun crossingX(above: Sample, x: Float, y: Float, lineY: Float): Float {
        val dy = y - above.y
        if (dy == 0f) return x
        val t = (lineY - above.y) / dy
        return above.x + (x - above.x) * t
    }
}

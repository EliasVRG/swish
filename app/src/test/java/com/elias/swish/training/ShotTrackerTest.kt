package com.elias.swish.training

import com.elias.swish.detection.Box
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Trajetórias simuladas, a 30 quadros por segundo, contra a regra de contagem.
 * Aro com 0,1 de largura, centrado em x = 0,5, na altura y = 0,31.
 */
class ShotTrackerTest {

    private val rim = Box(0.45f, 0.30f, 0.55f, 0.32f)
    private val frameMs = 33L

    /** Um quadro: posição da bola (centro), ou null quando ela não foi vista. */
    private class P(val x: Float, val y: Float, val size: Float = 0.05f)

    /** Liga os pontos com retas, [steps] quadros por trecho. */
    private fun path(vararg points: Pair<Float, Float>, steps: Int = 6): List<P?> {
        val out = ArrayList<P?>()
        for (i in 0 until points.size - 1) {
            val (x0, y0) = points[i]
            val (x1, y1) = points[i + 1]
            for (s in 0 until steps) {
                val t = s.toFloat() / steps
                out += P(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t)
            }
        }
        out += P(points.last().first, points.last().second)
        return out
    }

    private fun missing(frames: Int): List<P?> = List(frames) { null }

    private fun run(frames: List<P?>, tracker: ShotTracker = ShotTracker()): List<ShotResult> {
        val results = ArrayList<ShotResult>()
        frames.forEachIndexed { i, p ->
            val ball = p?.let { Box(it.x - it.size / 2, it.y - it.size / 2, it.x + it.size / 2, it.y + it.size / 2) }
            tracker.update(i * frameMs, ball, rim)?.let { results += it }
        }
        return results
    }

    @Test
    fun cestaLimpa() {
        val shot = path(0.2f to 0.7f, 0.42f to 0.1f, 0.5f to 0.25f, 0.5f to 0.31f, 0.51f to 0.45f)
        assertEquals(listOf(ShotResult.MADE), run(shot))
    }

    @Test
    fun erroPeloLado() {
        val shot = path(0.2f to 0.7f, 0.5f to 0.1f, 0.6f to 0.25f, 0.63f to 0.31f, 0.66f to 0.45f)
        assertEquals(listOf(ShotResult.MISS), run(shot))
    }

    @Test
    fun bolaSoEmbaixoDoAroNaoEArremesso() {
        val dribble = path(0.3f to 0.6f, 0.5f to 0.7f, 0.6f to 0.6f, 0.4f to 0.65f, steps = 10)
        assertEquals(emptyList<ShotResult>(), run(dribble))
    }

    @Test
    fun bolaSomeLongeDoAroContaErro() {
        val shot = path(0.3f to 0.7f, 0.55f to 0.1f, 0.62f to 0.15f) + missing(60)
        assertEquals(listOf(ShotResult.MISS), run(shot))
    }

    @Test
    fun bolaSomeEntrandoNoAroContaCesta() {
        // A rede esconde a bola logo depois que ela passa pelo aro.
        val shot = path(0.3f to 0.7f, 0.48f to 0.1f, 0.5f to 0.25f, 0.5f to 0.295f) + missing(60)
        assertEquals(listOf(ShotResult.MADE), run(shot))
    }

    @Test
    fun bateNoAroSobeECaiDentroContaUmaVez() {
        val shot = path(
            0.3f to 0.7f, 0.45f to 0.1f, 0.53f to 0.30f, // bate no aro
            0.5f to 0.2f, // sobe de novo
            0.5f to 0.35f, 0.5f to 0.45f, // cai por dentro
        )
        assertEquals(listOf(ShotResult.MADE), run(shot))
    }

    @Test
    fun doisArremessosSeguidos() {
        val made = path(0.2f to 0.7f, 0.42f to 0.1f, 0.5f to 0.25f, 0.51f to 0.45f)
        val pause = missing(40)
        val miss = path(0.2f to 0.7f, 0.5f to 0.1f, 0.62f to 0.25f, 0.66f to 0.45f)
        assertEquals(listOf(ShotResult.MADE, ShotResult.MISS), run(made + pause + miss))
    }

    @Test
    fun bolaGrandeEstaPertoDaCameraEEIgnorada() {
        // Bola na mão do arremessador, mais perto da câmera: parece maior que o aro.
        val near = path(0.45f to 0.6f, 0.5f to 0.2f, 0.5f to 0.6f).map { p -> p?.let { P(it.x, it.y, size = 0.12f) } }
        assertEquals(emptyList<ShotResult>(), run(near))
    }

    @Test
    fun resetDescartaArremessoEmAndamento() {
        val tracker = ShotTracker()
        run(path(0.3f to 0.7f, 0.5f to 0.1f), tracker)
        tracker.reset()
        // Sem o reset, a bola aparecendo embaixo contaria um arremesso.
        assertEquals(null, tracker.update(10_000, Box(0.48f, 0.43f, 0.53f, 0.48f), rim))
    }
}

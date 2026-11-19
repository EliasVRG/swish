package com.elias.swish.remote

import android.view.KeyEvent

/** O que um botão físico pede durante o treino. */
enum class ShotCommand { MADE, MISSED, UNDO }

/**
 * Traduz botões físicos em comandos de contagem, para marcar sem encostar na tela
 * (mão suja de quadra).
 *
 * - "Clique" (Volume + do celular ou o botão do controle de selfie):
 *   1 clique = cesta, 2 cliques rápidos = errou, 3 cliques rápidos = desfazer.
 *   Segurar também desfaz (só nos botões do celular: o controle de selfie não manda
 *   o aperto longo).
 * - Volume − do celular: errou na hora; segurar = desfazer.
 *
 * Como 1 clique pode virar 2 ou 3, o comando só sai quando a janela do próximo fecha:
 * quem usa a classe chama [onTimeout] em [pendingDeadline]. O comando curto só sai
 * quando a tecla é solta, para saber se era toque ou "segurar".
 * Não depende do Android: dá para testar na JVM.
 */
class RemoteKeyHandler(
    private val longPressMs: Long = LONG_PRESS_MS,
    private val doubleClickMs: Long = DOUBLE_CLICK_MS,
    private val dedupeMs: Long = DEDUPE_MS,
    private val mergeGapMs: Long = MERGE_GAP_MS,
) {
    private var heldKey: Int? = null
    private var longFired = false
    private var ignoringPress = false
    private var lastClickDown = Long.MIN_VALUE / 2
    private var lastClickUp = Long.MIN_VALUE / 2

    /** Cliques curtos seguidos, esperando a janela fechar. */
    private var clicks = 0

    /** Quando os cliques pendentes viram comando se não vier outro; null = nada pendente. */
    var pendingDeadline: Long? = null
        private set

    /** Se a tecla é uma das que o treino usa (e por isso não deve mudar o volume). */
    fun handles(keyCode: Int): Boolean = keyCode == CLICK || keyCode == MISS

    /**
     * Tecla apertada. O Android repete o evento enquanto a tecla segue apertada
     * (repeatCount > 0); é assim que o "segurar" aparece.
     */
    fun onDown(keyCode: Int, repeatCount: Int, eventTime: Long, downTime: Long): ShotCommand? {
        if (!handles(keyCode)) return null
        if (repeatCount == 0) {
            heldKey = keyCode
            longFired = false
            ignoringPress = false
            if (keyCode == CLICK) {
                // Mesmo aperto chegando duas vezes. Alguns controles mandam a tecla repetida;
                // o de selfie às vezes manda Volume − e, colado na soltura, Volume +.
                if (downTime - lastClickDown < dedupeMs || downTime - lastClickUp < mergeGapMs) {
                    ignoringPress = true
                    return null
                }
                lastClickDown = downTime
                return null
            }
            // Volume − com cliques pendentes: eles valem antes (1 = cesta, 2 = errou).
            return flushPending()
        }
        if (keyCode == heldKey && !ignoringPress && !longFired && eventTime - downTime >= longPressMs) {
            longFired = true
            clearPending() // segurar logo depois de um clique: só desfaz
            return ShotCommand.UNDO
        }
        return null
    }

    /** Tecla solta: se não virou "segurar", é o comando curto dela. */
    fun onUp(keyCode: Int, eventTime: Long, canceled: Boolean = false): ShotCommand? {
        if (keyCode != heldKey) return null
        heldKey = null
        if (keyCode == CLICK) lastClickUp = eventTime
        if (ignoringPress || longFired || canceled) return null
        if (keyCode == MISS) return ShotCommand.MISSED
        clicks++
        if (clicks >= 3) {
            clearPending()
            return ShotCommand.UNDO
        }
        pendingDeadline = eventTime + doubleClickMs
        return null
    }

    /** Hora de conferir o clique pendente: se ninguém clicou de novo, é cesta. */
    fun onTimeout(now: Long): ShotCommand? {
        val deadline = pendingDeadline ?: return null
        if (heldKey == CLICK && !ignoringPress) return null // 2º clique em andamento
        if (now < deadline) return null
        return flushPending()
    }

    /** Esquece o que estava pela metade (ao sair do treino). */
    fun reset() {
        heldKey = null
        longFired = false
        ignoringPress = false
        clearPending()
        lastClickDown = Long.MIN_VALUE / 2
        lastClickUp = Long.MIN_VALUE / 2
    }

    private fun flushPending(): ShotCommand? {
        val command = when (clicks) {
            0 -> null
            1 -> ShotCommand.MADE
            else -> ShotCommand.MISSED
        }
        clearPending()
        return command
    }

    private fun clearPending() {
        clicks = 0
        pendingDeadline = null
    }

    companion object {
        const val LONG_PRESS_MS = 600L
        const val DOUBLE_CLICK_MS = 500L
        const val DEDUPE_MS = 120L
        /** Uma tecla que começa até aqui depois da outra soltar é o mesmo aperto. */
        const val MERGE_GAP_MS = 40L

        const val CLICK = KeyEvent.KEYCODE_VOLUME_UP
        const val MISS = KeyEvent.KEYCODE_VOLUME_DOWN

        /**
         * Botões de mídia de fone Bluetooth: 1 toque = cesta, 2 toques (próxima) = errou,
         * 3 toques (anterior) = desfazer. Quantos toques viram o quê depende do fone.
         */
        fun mediaCommand(keyCode: Int): ShotCommand? = when (keyCode) {
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
            KeyEvent.KEYCODE_HEADSETHOOK,
            KeyEvent.KEYCODE_MEDIA_PLAY,
            KeyEvent.KEYCODE_MEDIA_PAUSE,
            -> ShotCommand.MADE
            KeyEvent.KEYCODE_MEDIA_NEXT -> ShotCommand.MISSED
            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> ShotCommand.UNDO
            else -> null
        }
    }
}

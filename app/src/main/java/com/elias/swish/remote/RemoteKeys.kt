package com.elias.swish.remote

import android.view.KeyEvent

/** O que um botão físico pede durante o treino. */
enum class ShotCommand { MADE, MISSED, UNDO }

/**
 * Traduz botões físicos em comandos de contagem, para marcar sem encostar na tela
 * (mão suja de quadra). Vale para os botões de volume do celular e para controles
 * Bluetooth de selfie, que mandam as mesmas teclas.
 *
 * - Volume + (toque) = cesta
 * - Volume − (toque) = errou
 * - Segurar qualquer um dos dois = desfazer
 *
 * O comando curto só sai quando a tecla é solta, para não marcar uma cesta antes de
 * saber se era um toque ou um "segurar". Não depende do Android: dá para testar na JVM.
 */
class RemoteKeyHandler(private val longPressMs: Long = LONG_PRESS_MS) {
    private var heldKey: Int? = null
    private var longFired = false

    /** Se a tecla é uma das que o treino usa (e por isso não deve mudar o volume). */
    fun handles(keyCode: Int): Boolean = keyCode in SHORT

    /**
     * Tecla apertada. O Android repete o evento enquanto a tecla segue apertada
     * (repeatCount > 0); é assim que o "segurar" aparece.
     */
    fun onDown(keyCode: Int, repeatCount: Int, eventTime: Long, downTime: Long): ShotCommand? {
        if (!handles(keyCode)) return null
        if (repeatCount == 0) {
            heldKey = keyCode
            longFired = false
            return null
        }
        if (keyCode == heldKey && !longFired && eventTime - downTime >= longPressMs) {
            longFired = true
            return ShotCommand.UNDO
        }
        return null
    }

    /** Tecla solta: se não virou "segurar", é o comando curto dela. */
    fun onUp(keyCode: Int, canceled: Boolean = false): ShotCommand? {
        if (keyCode != heldKey) return null
        heldKey = null
        if (longFired || canceled) return null
        return SHORT[keyCode]
    }

    companion object {
        const val LONG_PRESS_MS = 600L

        private val SHORT = mapOf(
            KeyEvent.KEYCODE_VOLUME_UP to ShotCommand.MADE,
            KeyEvent.KEYCODE_VOLUME_DOWN to ShotCommand.MISSED,
        )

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

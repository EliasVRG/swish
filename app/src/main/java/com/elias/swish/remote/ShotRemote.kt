package com.elias.swish.remote

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.view.KeyEvent

/**
 * Liga os botões físicos à tela de gravação enquanto ela está aberta.
 *
 * - Volume do celular e controle Bluetooth de selfie chegam pela Activity ([onKeyEvent]).
 * - Botões de fone Bluetooth chegam por uma MediaSession, ativa só durante o treino.
 *
 * Cada comando aceito toca um bipe diferente, porque o celular costuma estar longe
 * (no tripé) e você precisa saber que contou sem olhar a tela.
 */
object ShotRemote {
    private val keys = RemoteKeyHandler()
    private var onCommand: ((ShotCommand) -> Boolean)? = null
    private var tones: ToneGenerator? = null
    private var session: MediaSession? = null

    /**
     * Começa a ouvir. [handler] aplica o comando e devolve se ele valeu
     * (ex.: desfazer sem arremessos não vale, e aí não toca bipe).
     */
    fun attach(context: Context, handler: (ShotCommand) -> Boolean) {
        detach()
        onCommand = handler
        tones = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 100) }.getOrNull()
        session = MediaSession(context.applicationContext, "swish-treino").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onMediaButtonEvent(mediaButtonIntent: Intent): Boolean {
                    val event = mediaButtonIntent.keyEvent() ?: return false
                    val command = RemoteKeyHandler.mediaCommand(event.keyCode) ?: return false
                    if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) run(command)
                    return true
                }
            })
            // "Tocando" é o que faz o Android mandar os botões do fone para cá.
            setPlaybackState(
                PlaybackState.Builder()
                    .setActions(
                        PlaybackState.ACTION_PLAY_PAUSE or PlaybackState.ACTION_SKIP_TO_NEXT or
                            PlaybackState.ACTION_SKIP_TO_PREVIOUS,
                    )
                    .setState(PlaybackState.STATE_PLAYING, 0, 1f)
                    .build(),
            )
            isActive = true
        }
    }

    fun detach() {
        onCommand = null
        session?.run {
            isActive = false
            release()
        }
        session = null
        tones?.release()
        tones = null
    }

    /** Chamado pela Activity para toda tecla. Devolve true quando a tecla foi usada aqui. */
    fun onKeyEvent(event: KeyEvent): Boolean {
        if (onCommand == null || !keys.handles(event.keyCode)) return false
        val command = when (event.action) {
            KeyEvent.ACTION_DOWN -> keys.onDown(event.keyCode, event.repeatCount, event.eventTime, event.downTime)
            KeyEvent.ACTION_UP -> keys.onUp(event.keyCode, event.isCanceled)
            else -> null
        }
        command?.let(::run)
        // Consome a tecla mesmo sem comando: o volume não muda durante o treino.
        return true
    }

    private fun run(command: ShotCommand) {
        val accepted = onCommand?.invoke(command) ?: false
        if (!accepted) return
        val tone = when (command) {
            ShotCommand.MADE -> ToneGenerator.TONE_PROP_ACK // dois bipes agudos
            ShotCommand.MISSED -> ToneGenerator.TONE_PROP_NACK // um bipe grave
            ShotCommand.UNDO -> ToneGenerator.TONE_PROP_PROMPT // um bipe curto
        }
        tones?.startTone(tone, 400)
    }

    private fun Intent.keyEvent(): KeyEvent? =
        if (Build.VERSION.SDK_INT >= 33) {
            getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
        } else {
            @Suppress("DEPRECATION")
            getParcelableExtra(Intent.EXTRA_KEY_EVENT)
        }
}

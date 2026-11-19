package com.elias.swish.remote

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.KeyEvent

/**
 * Liga os botões físicos à tela de gravação enquanto ela está aberta.
 *
 * - Volume do celular e controle Bluetooth de selfie chegam pela Activity ([onKeyEvent]):
 *   1 clique = cesta, 2 cliques = errou, segurar = desfazer (ver [RemoteKeyHandler]).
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
    private val main = Handler(Looper.getMainLooper())
    private val timeout = Runnable {
        keys.onTimeout(SystemClock.uptimeMillis())?.let(::run)
        schedule()
    }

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
                    Log.d("ShotRemote", "botão do fone: $event")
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
        // Desde o Android 8, os botões do fone vão para o app que tocou áudio por último.
        // Sem isso, eles continuam indo para o app de música. Meio segundo de silêncio resolve.
        runCatching { playSilence() }
    }

    private fun playSilence() {
        val rate = 8000
        val samples = ShortArray(rate / 2)
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(rate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(samples.size * 2)
            .build()
        track.write(samples, 0, samples.size)
        track.notificationMarkerPosition = samples.size
        track.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
            override fun onMarkerReached(t: AudioTrack) = t.release()
            override fun onPeriodicNotification(t: AudioTrack) = Unit
        })
        track.play()
    }

    fun detach() {
        onCommand = null
        main.removeCallbacks(timeout)
        keys.reset()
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
        if (onCommand == null) return false
        // Botões de fone: com a tela ligada e o app na frente, o Android entrega a tecla
        // primeiro para a Activity. Se ela não usar, a tecla vai para o app de música que
        // tocou por último (não para a nossa MediaSession, que não toca som). Por isso
        // tratamos aqui mesmo.
        RemoteKeyHandler.mediaCommand(event.keyCode)?.let { command ->
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) run(command)
            return true
        }
        // Controle de selfie: o botão único alterna Volume + e Volume − a cada aperto (para
        // o volume não mudar). Então, vindo de aparelho externo, qualquer volume é "clique".
        val external = event.device?.isExternal == true
        val keyCode = if (external && keys.handles(event.keyCode)) RemoteKeyHandler.CLICK else event.keyCode
        if (!keys.handles(keyCode)) return false
        val command = when (event.action) {
            KeyEvent.ACTION_DOWN -> keys.onDown(keyCode, event.repeatCount, event.eventTime, event.downTime)
            KeyEvent.ACTION_UP -> keys.onUp(keyCode, event.eventTime, event.isCanceled)
            else -> null
        }
        if (event.repeatCount == 0) Log.d("ShotRemote", "tecla ${KeyEvent.keyCodeToString(event.keyCode)} externo=$external -> $command")
        command?.let(::run)
        schedule()
        // Consome a tecla mesmo sem comando: o volume não muda durante o treino.
        return true
    }

    /** Agenda a conferência do clique pendente (vira cesta se não vier o 2º). */
    private fun schedule() {
        main.removeCallbacks(timeout)
        keys.pendingDeadline?.let { main.postAtTime(timeout, it) }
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

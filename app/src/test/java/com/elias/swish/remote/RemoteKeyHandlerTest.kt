package com.elias.swish.remote

import android.view.KeyEvent.KEYCODE_HEADSETHOOK
import android.view.KeyEvent.KEYCODE_MEDIA_NEXT
import android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS
import android.view.KeyEvent.KEYCODE_VOLUME_DOWN
import android.view.KeyEvent.KEYCODE_VOLUME_UP
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteKeyHandlerTest {
    private val h = RemoteKeyHandler(longPressMs = 600, doubleClickMs = 500, dedupeMs = 120)

    /** Aperta e solta em [at] (dura 80 ms). Devolve o que saiu ao soltar. */
    private fun tap(key: Int, at: Long): ShotCommand? {
        assertNull(h.onDown(key, 0, at, at))
        return h.onUp(key, at + 80)
    }

    @Test
    fun singleClickIsMadeAfterWindow() {
        assertNull(tap(KEYCODE_VOLUME_UP, 1000))
        assertEquals(1580L, h.pendingDeadline)
        assertNull(h.onTimeout(1500)) // ainda dentro da janela
        assertEquals(ShotCommand.MADE, h.onTimeout(1580))
        assertNull(h.pendingDeadline)
        assertNull(h.onTimeout(2000)) // só uma vez
    }

    @Test
    fun doubleClickIsMissedAfterWindow() {
        assertNull(tap(KEYCODE_VOLUME_UP, 1000))
        assertNull(tap(KEYCODE_VOLUME_UP, 1300))
        assertNull(h.onTimeout(1700)) // ainda pode vir o 3º
        assertEquals(ShotCommand.MISSED, h.onTimeout(1880))
        assertNull(h.pendingDeadline)
        assertNull(h.onTimeout(5000))
    }

    @Test
    fun tripleClickUndoesRightAway() {
        assertNull(tap(KEYCODE_VOLUME_UP, 1000))
        assertNull(tap(KEYCODE_VOLUME_UP, 1300))
        assertEquals(ShotCommand.UNDO, tap(KEYCODE_VOLUME_UP, 1600))
        assertNull(h.pendingDeadline)
        assertNull(h.onTimeout(5000))
        // Depois disso, um clique volta a ser cesta.
        assertNull(tap(KEYCODE_VOLUME_UP, 6000))
        assertEquals(ShotCommand.MADE, h.onTimeout(6580))
    }

    @Test
    fun secondClickStillHeldWhenWindowEndsIsMissed() {
        assertNull(tap(KEYCODE_VOLUME_UP, 1000))
        assertNull(h.onDown(KEYCODE_VOLUME_UP, 0, 1550, 1550))
        assertNull(h.onTimeout(1580)) // 2º clique em andamento: não vira cesta
        assertNull(h.onUp(KEYCODE_VOLUME_UP, 1650))
        assertEquals(ShotCommand.MISSED, h.onTimeout(2150))
    }

    @Test
    fun recordedRemoteTripleClickWithGluedKeys() {
        // Controle de selfie: 3 apertos, o 2º chega como duas teclas coladas.
        assertNull(tap(KEYCODE_VOLUME_UP, 1000))
        assertNull(h.onDown(KEYCODE_VOLUME_UP, 0, 1250, 1250))
        assertNull(h.onUp(KEYCODE_VOLUME_UP, 1397))
        assertNull(h.onDown(KEYCODE_VOLUME_UP, 0, 1397, 1397)) // mesma soltura: mesmo aperto
        assertNull(h.onUp(KEYCODE_VOLUME_UP, 1510))
        assertEquals(ShotCommand.UNDO, tap(KEYCODE_VOLUME_UP, 1750))
    }

    @Test
    fun twoSlowClicksAreTwoBaskets() {
        assertNull(tap(KEYCODE_VOLUME_UP, 1000))
        assertEquals(ShotCommand.MADE, h.onTimeout(1580))
        assertNull(tap(KEYCODE_VOLUME_UP, 2500))
        assertEquals(ShotCommand.MADE, h.onTimeout(3080))
    }

    @Test
    fun holdingUndoesOnceAndReleaseAddsNothing() {
        assertNull(h.onDown(KEYCODE_VOLUME_UP, 0, 1000, 1000))
        assertNull(h.onDown(KEYCODE_VOLUME_UP, 1, 1400, 1000)) // ainda não deu o tempo
        assertEquals(ShotCommand.UNDO, h.onDown(KEYCODE_VOLUME_UP, 2, 1650, 1000))
        assertNull(h.onDown(KEYCODE_VOLUME_UP, 3, 1700, 1000)) // só um desfazer por aperto
        assertNull(h.onUp(KEYCODE_VOLUME_UP, 1800))
        assertNull(h.pendingDeadline)
        // Volume − segurado também desfaz.
        assertNull(h.onDown(KEYCODE_VOLUME_DOWN, 0, 3000, 3000))
        assertEquals(ShotCommand.UNDO, h.onDown(KEYCODE_VOLUME_DOWN, 5, 3700, 3000))
        assertNull(h.onUp(KEYCODE_VOLUME_DOWN, 3800))
    }

    @Test
    fun duplicateEventsFromOnePressCountOnce() {
        // Controle que manda a mesma tecla duas vezes no mesmo aperto.
        assertNull(tap(KEYCODE_VOLUME_UP, 1000))
        assertNull(tap(KEYCODE_VOLUME_UP, 1050)) // < 120 ms: mesmo aperto, ignorado
        assertEquals(ShotCommand.MADE, h.onTimeout(1580))
    }

    @Test
    fun keyStartingRightAtReleaseIsSamePress() {
        // Gravado do controle de selfie: Volume − e, colado na soltura, Volume + (um aperto só).
        assertNull(h.onDown(KEYCODE_VOLUME_UP, 0, 1000, 1000))
        assertNull(h.onUp(KEYCODE_VOLUME_UP, 1147))
        assertNull(h.onDown(KEYCODE_VOLUME_UP, 0, 1147, 1147))
        assertNull(h.onUp(KEYCODE_VOLUME_UP, 1260))
        assertEquals(ShotCommand.MADE, h.onTimeout(1647))
        // Um duplo clique de verdade (com intervalo humano) continua sendo errou.
        assertNull(tap(KEYCODE_VOLUME_UP, 3000))
        assertNull(tap(KEYCODE_VOLUME_UP, 3200))
        assertEquals(ShotCommand.MISSED, h.onTimeout(3780))
    }

    @Test
    fun phoneVolumeDownIsImmediateMissAndFlushesPendingClick() {
        assertEquals(ShotCommand.MISSED, tap(KEYCODE_VOLUME_DOWN, 1000))
        assertNull(tap(KEYCODE_VOLUME_UP, 2000))
        // Volume − antes da janela fechar: o clique pendente vira cesta e depois vem o errou.
        assertEquals(ShotCommand.MADE, h.onDown(KEYCODE_VOLUME_DOWN, 0, 2200, 2200))
        assertEquals(ShotCommand.MISSED, h.onUp(KEYCODE_VOLUME_DOWN, 2280))
        assertNull(h.onTimeout(3000))
        // Dois cliques pendentes + Volume −: o duplo clique vale como errou antes.
        assertNull(tap(KEYCODE_VOLUME_UP, 4000))
        assertNull(tap(KEYCODE_VOLUME_UP, 4200))
        assertEquals(ShotCommand.MISSED, h.onDown(KEYCODE_VOLUME_DOWN, 0, 4400, 4400))
        assertEquals(ShotCommand.MISSED, h.onUp(KEYCODE_VOLUME_DOWN, 4480))
    }

    @Test
    fun canceledOrUnknownKeysDoNothing() {
        h.onDown(KEYCODE_VOLUME_UP, 0, 0, 0)
        assertNull(h.onUp(KEYCODE_VOLUME_UP, 50, canceled = true))
        assertNull(h.pendingDeadline)
        assertNull(h.onUp(KEYCODE_VOLUME_UP, 60)) // solta sem ter apertado
        assertFalse(h.handles(KEYCODE_HEADSETHOOK))
        assertTrue(h.handles(KEYCODE_VOLUME_UP))
    }

    @Test
    fun resetDropsPendingClick() {
        assertNull(tap(KEYCODE_VOLUME_UP, 1000))
        h.reset()
        assertNull(h.onTimeout(5000))
    }

    @Test
    fun earbudButtons() {
        assertEquals(ShotCommand.MADE, RemoteKeyHandler.mediaCommand(KEYCODE_HEADSETHOOK))
        assertEquals(ShotCommand.MISSED, RemoteKeyHandler.mediaCommand(KEYCODE_MEDIA_NEXT))
        assertEquals(ShotCommand.UNDO, RemoteKeyHandler.mediaCommand(KEYCODE_MEDIA_PREVIOUS))
        assertNull(RemoteKeyHandler.mediaCommand(KEYCODE_VOLUME_UP))
    }
}

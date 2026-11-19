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
    private fun tap(h: RemoteKeyHandler, key: Int): ShotCommand? {
        assertNull(h.onDown(key, 0, 1000, 1000))
        return h.onUp(key)
    }

    @Test
    fun volumeUpIsMadeVolumeDownIsMissed() {
        val h = RemoteKeyHandler()
        assertEquals(ShotCommand.MADE, tap(h, KEYCODE_VOLUME_UP))
        assertEquals(ShotCommand.MISSED, tap(h, KEYCODE_VOLUME_DOWN))
    }

    @Test
    fun holdingUndoesOnceAndReleaseAddsNothing() {
        val h = RemoteKeyHandler(longPressMs = 600)
        assertNull(h.onDown(KEYCODE_VOLUME_DOWN, 0, 1000, 1000))
        assertNull(h.onDown(KEYCODE_VOLUME_DOWN, 1, 1400, 1000)) // ainda não deu o tempo
        assertEquals(ShotCommand.UNDO, h.onDown(KEYCODE_VOLUME_DOWN, 2, 1650, 1000))
        assertNull(h.onDown(KEYCODE_VOLUME_DOWN, 3, 1700, 1000)) // só um desfazer por aperto
        assertNull(h.onUp(KEYCODE_VOLUME_DOWN))
        // O próximo toque volta a valer normalmente.
        assertEquals(ShotCommand.MADE, tap(h, KEYCODE_VOLUME_UP))
    }

    @Test
    fun canceledOrUnknownKeysDoNothing() {
        val h = RemoteKeyHandler()
        h.onDown(KEYCODE_VOLUME_UP, 0, 0, 0)
        assertNull(h.onUp(KEYCODE_VOLUME_UP, canceled = true))
        assertNull(h.onUp(KEYCODE_VOLUME_UP)) // solta sem ter apertado
        assertFalse(h.handles(KEYCODE_HEADSETHOOK))
        assertTrue(h.handles(KEYCODE_VOLUME_UP))
    }

    @Test
    fun earbudButtons() {
        assertEquals(ShotCommand.MADE, RemoteKeyHandler.mediaCommand(KEYCODE_HEADSETHOOK))
        assertEquals(ShotCommand.MISSED, RemoteKeyHandler.mediaCommand(KEYCODE_MEDIA_NEXT))
        assertEquals(ShotCommand.UNDO, RemoteKeyHandler.mediaCommand(KEYCODE_MEDIA_PREVIOUS))
        assertNull(RemoteKeyHandler.mediaCommand(KEYCODE_VOLUME_UP))
    }
}

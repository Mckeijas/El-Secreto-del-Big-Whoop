package com.bigwhoop.launcher.datos

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConsolaTest {
    @Test
    fun laThorSeReconoceYLasDemasNo() {
        assertTrue(Consola.esThor("AYN", "AYN Thor", "thor", "thor"))
        assertTrue(Consola.esThor("AYN", null, "THOR"))
        assertFalse(Consola.esThor("AYN", "Odin2 Portal", "odin2", "odin2"))
        assertFalse(Consola.esThor("Retroid", "Retroid Pocket Classic", null, null))
    }

    @Test
    fun enLaThorXeYSeCruzanYLoDemasNoCambia() {
        assertEquals(KeyEvent.KEYCODE_BUTTON_X, Consola.segunLetra(KeyEvent.KEYCODE_BUTTON_Y, cruzados = true))
        assertEquals(KeyEvent.KEYCODE_BUTTON_Y, Consola.segunLetra(KeyEvent.KEYCODE_BUTTON_X, cruzados = true))
        assertEquals(KeyEvent.KEYCODE_BUTTON_A, Consola.segunLetra(KeyEvent.KEYCODE_BUTTON_A, cruzados = true))
        assertEquals(KeyEvent.KEYCODE_BUTTON_Y, Consola.segunLetra(KeyEvent.KEYCODE_BUTTON_Y, cruzados = false))
        assertEquals(KeyEvent.KEYCODE_BUTTON_X, Consola.segunLetra(KeyEvent.KEYCODE_BUTTON_X, cruzados = false))
    }
}

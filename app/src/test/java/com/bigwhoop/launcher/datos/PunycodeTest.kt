package com.bigwhoop.launcher.datos

import org.junit.Assert.assertEquals
import org.junit.Test

class PunycodeTest {

    @Test
    fun laRutaDeLaOdinSeDescodificaConSuTilde() {
        // Lo que guardó ScummVM en el ini de la Odin para Mortadelo y Filemón: Una Aventura de Cine.
        val ini = "/storage/4A21-0000/ROMS/Apk/Big Whoop/roms/scummvm/xn--MyF - Una Aventura de Cine - edicin especial-t5b94e"
        assertEquals(
            "/storage/4A21-0000/ROMS/Apk/Big Whoop/roms/scummvm/MyF - Una Aventura de Cine - edición especial",
            Punycode.ruta(ini),
        )
    }

    @Test
    fun loQueNoEstaCodificadoNoCambia() {
        val normal = "/sd/roms/Blade Runner (CD Spanish)"
        assertEquals(normal, Punycode.ruta(normal))
        assertEquals("xn--", Punycode.nombre("xn--"))
        // Mal formado (mayúsculas en las inserciones): se deja igual
        assertEquals("xn--abc-ZZ", Punycode.nombre("xn--abc-ZZ"))
    }

    @Test
    fun ejemploDelRfcYExtension() {
        // RFC 3492, ejemplo (A) con puntos de código > 255: no pasa por UTF-8
        assertEquals("ليهمابتكلموشعربي؟", Punycode.nombre("xn--egbpdaj6bu4bxfgehfvwxn"))
        assertEquals("ñ.txt", Punycode.nombre("xn--ida.txt"))
    }
}

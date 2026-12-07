package com.bigwhoop.launcher.pantallas

import com.bigwhoop.launcher.pantallas.Pantallas.Modo
import com.bigwhoop.launcher.pantallas.Pantallas.Pantalla
import com.bigwhoop.launcher.pantallas.Pantallas.Reparto
import org.junit.Assert.assertEquals
import org.junit.Test

class PantallasTest {

    private val abajo = Pantalla(2, "Pantalla inferior", 1240, 1080)
    private val monitor = Pantalla(5, "HDMI", 1920, 1080)

    @Test
    fun sinSegundaPantallaTodoVaALaPrincipal() {
        assertEquals(Reparto(null, null, null), Pantallas.repartir(Modo.JUEGO_SEGUNDA, emptyList(), null))
    }

    @Test
    fun cadaModoRepartePantallas() {
        val lista = listOf(abajo)
        assertEquals(Reparto(null, null, abajo), Pantallas.repartir(Modo.UNA, lista, null))
        assertEquals(Reparto(null, 2, abajo), Pantallas.repartir(Modo.JUEGO_PRINCIPAL, lista, null))
        assertEquals(Reparto(2, 2, abajo), Pantallas.repartir(Modo.JUEGO_SEGUNDA, lista, null))
    }

    @Test
    fun usaLaPantallaElegidaYSiNoEstaLaPrimera() {
        val lista = listOf(abajo, monitor)
        assertEquals(5, Pantallas.repartir(Modo.JUEGO_SEGUNDA, lista, "HDMI").juego)
        assertEquals(2, Pantallas.repartir(Modo.JUEGO_SEGUNDA, lista, "Desconectada").juego)
    }

    @Test
    fun relacionSiempreMayorQueUno() {
        assertEquals(1240.0 / 1080.0, abajo.relacion, 1e-9)
        assertEquals(1920.0 / 1080.0, Pantalla(1, "Vertical", 1080, 1920).relacion, 1e-9)
    }
}

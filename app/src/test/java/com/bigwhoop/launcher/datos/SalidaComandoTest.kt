package com.bigwhoop.launcher.datos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SalidaComandoTest {

    @Test
    fun leePartidasDeLaTabla() {
        val texto = """
            Save states for target 'monkey2' (gameid 'scumm:monkey2'):
              Slot Description
              ---- ------------------------------------------------------
              0    Autosave
              1    Antes del puente
              12   Isla Scabb
        """.trimIndent()
        assertEquals(
            listOf(
                SalidaComando.Partida(0, "Autosave"),
                SalidaComando.Partida(1, "Antes del puente"),
                SalidaComando.Partida(12, "Isla Scabb"),
            ),
            SalidaComando.partidas(texto, "monkey2"),
        )
    }

    @Test
    fun sinPartidasDevuelveListaVacia() {
        val texto = "There are no save states for target 'monkey2' (gameid 'scumm:monkey2')\n"
        assertEquals(emptyList<SalidaComando.Partida>(), SalidaComando.partidas(texto, "monkey2"))
    }

    @Test
    fun salidaDeOtroJuegoOVaciaDevuelveNull() {
        assertNull(SalidaComando.partidas("", "monkey2"))
        assertNull(SalidaComando.partidas("Save states for target 'atlantis' (gameid 'scumm:atlantis'):\n", "monkey2"))
    }

    @Test
    fun cuentaJuegosAnadidos() {
        assertEquals(12, SalidaComando.juegosAnadidos("Looking at …\nAdded 12 games\n"))
        assertNull(SalidaComando.juegosAnadidos(""))
    }
}

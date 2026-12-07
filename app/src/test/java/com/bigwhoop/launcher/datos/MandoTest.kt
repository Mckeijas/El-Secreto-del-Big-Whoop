package com.bigwhoop.launcher.datos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class MandoTest {

    @get:Rule val carpeta = TemporaryFolder()

    private val ini = """
        [scummvm]
        gfx_mode=opengl

        [monkey2]
        engineid=scumm
        gameid=monkey2

        [grim-win]
        engineid=grim
        gameid=grim

        [keymapper]
        keymap_global_MENU=JOY_START
    """.trimIndent() + "\n"

    private fun editor() = EditorIni(carpeta.root.resolve("scummvm.ini").apply { if (!isFile) writeText(ini) })

    @Test
    fun lasPlantillasSoloUsanBotonesYAccionesQueEntiendeElParche() {
        val botones = Mando.BOTONES.map { it.first }.toSet()
        for (p in Mando.PLANTILLAS) {
            assertTrue(p.id, botones.containsAll(p.botones.keys))
            assertTrue(p.id, Mando.ACCIONES.keys.containsAll(p.botones.values))
        }
        assertEquals("clic_der", Mando.CAMBIADO.botones["a"])
        assertEquals("clic_izq", Mando.CAMBIADO.botones["b"])
        assertEquals(Mando.CLASICO.botones["y"], Mando.CAMBIADO.botones["y"])
    }

    @Test
    fun ponerAlDiaPoneClasicoEnGlobalYOriginalEnLosMotoresSinRaton() {
        val e = editor()
        assertTrue(Mando.ponerAlDia(e))
        assertEquals("clasico", e.leer("scummvm", "bw_mando"))
        assertEquals("clic_izq", e.leer("scummvm", "bw_mando_a"))
        assertEquals("f5", e.leer("scummvm", "bw_mando_select"))
        // La cruceta mueve el ratón en todos los juegos (D-033), salvo en los motores sin ratón
        assertEquals("raton", e.leer("scummvm", "bw_mando_cruceta"))
        assertNull(e.leer("grim-win", "bw_mando_cruceta"))
        // El juego normal usa la global (sin claves propias)
        assertNull(e.leer("monkey2", "bw_mando"))
        // Grim: original y sin botones
        assertEquals("original", e.leer("grim-win", "bw_mando"))
        assertNull(e.leer("grim-win", "bw_mando_a"))
        // Secciones sin engineid no se tocan
        assertNull(e.leer("keymapper", "bw_mando"))
        // La segunda vez no hay nada que cambiar
        assertFalse(Mando.ponerAlDia(e))
    }

    @Test
    fun ponerAlDiaRespetaLaGlobalElegidaYRepasaSusBotones() {
        val e = editor()
        Mando.escribirGlobal(e, "cambiado")
        e.poner("scummvm", "bw_mando_a", "nada") // botón desfasado
        assertTrue(Mando.ponerAlDia(e))
        assertEquals("cambiado", Mando.leerGlobal(e))
        assertEquals("clic_der", e.leer("scummvm", "bw_mando_a"))
    }

    @Test
    fun unaPlantillaDesconocidaNoSeToca() {
        val e = editor()
        e.poner("scummvm", "bw_mando", "mia")
        e.poner("scummvm", "bw_mando_a", "esc")
        e.poner("monkey2", "bw_mando", "otra")
        Mando.ponerAlDia(e)
        assertEquals("mia", e.leer("scummvm", "bw_mando"))
        assertEquals("esc", e.leer("scummvm", "bw_mando_a"))
        assertEquals("otra", e.leer("monkey2", "bw_mando"))
        assertEquals(Mando.POR_DEFECTO.id, Mando.leerGlobal(e))
    }

    @Test
    fun porJuegoSeEscribeLaPlantillaYRecomendadoLaQuita() {
        val e = editor()
        Mando.escribirJuego(e, "monkey2", "cambiado")
        assertEquals("cambiado", e.leer("monkey2", "bw_mando"))
        assertEquals("clic_izq", e.leer("monkey2", "bw_mando_b"))
        Mando.escribirJuego(e, "monkey2", "original")
        assertEquals("original", e.leer("monkey2", "bw_mando"))
        assertNull(e.leer("monkey2", "bw_mando_b"))
        Mando.escribirJuego(e, "monkey2", null)
        Mando.CLAVES.forEach { assertNull(it, e.leer("monkey2", it)) }
    }

    @Test
    fun recomendadoEnUnMotorSinRatonEsLaOriginal() {
        val e = editor()
        Mando.escribirJuego(e, "grim-win", "clasico")
        assertEquals("clic_izq", e.leer("grim-win", "bw_mando_a"))
        Mando.escribirJuego(e, "grim-win", null)
        assertEquals("original", e.leer("grim-win", "bw_mando"))
        assertNull(e.leer("grim-win", "bw_mando_a"))
    }
}

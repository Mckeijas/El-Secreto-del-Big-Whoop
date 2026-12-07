package com.bigwhoop.launcher.datos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/** Copia del historial y los ajustes junto a las partidas, y su recuperación (D-027). */
class CopiaExtraTest {

    private fun carpeta(nombre: String): File = Files.createTempDirectory(nombre).toFile()

    @Test
    fun laSubcarpetaExtraNoSeMezclaConLasPartidas() {
        val files = carpeta("files"); val copia = carpeta("copia"); val app = carpeta("saves")
        File(files, "historial.tsv").writeText("# v2\ttarget\nmonkey2\t1\t3\t100\t60\n")
        File(files, "scummvm.ini").writeText("[monkey2]\ngameid=monkey2\n")

        assertEquals(2, CopiaPartidas.exportarExtra(files, copia).copiadas)
        assertEquals(0, CopiaPartidas.exportarExtra(files, copia).copiadas)
        // Solo hay historial y ajustes: eso no son partidas.
        assertFalse(CopiaPartidas.hayPartidas(copia))

        File(copia, "monkey2.s01").writeText("partida")
        assertTrue(CopiaPartidas.hayPartidas(copia))
        CopiaPartidas.importar(copia, app, carpeta("antes"))
        assertTrue(File(app, "monkey2.s01").isFile)
        assertFalse(File(app, CopiaPartidas.EXTRA).exists())
        assertTrue(CopiaPartidas.extra(copia, CopiaPartidas.HISTORIAL) != null)
        assertNull(CopiaPartidas.extra(copia, "no-existe"))
    }

    @Test
    fun losAjustesDeLaCopiaSoloRellenanLoQueFalta() {
        val dir = carpeta("ini")
        val actual = File(dir, "scummvm.ini").apply {
            writeText("[scummvm]\nfullscreen=true\n\n[monkey2]\ngameid=monkey2\npath=/nueva/ruta\nsubtitles=true\n")
        }
        val copia = File(dir, "copia.ini").apply {
            writeText(
                "[scummvm]\nfullscreen=false\nbw_mando=clasico\n\n" +
                    "[monkey2]\ngameid=monkey2\npath=/vieja/ruta\nsubtitles=false\nmusic_volume=128\nextrapath=/vieja\n\n" +
                    "[otrojuego]\ngameid=otro\npath=/x\n",
            )
        }
        val ini = EditorIni(actual)
        assertEquals(2, ini.fusionar(EditorIni(copia)))
        ini.guardar()

        val r = EditorIni(actual)
        assertEquals("true", r.leer("scummvm", "fullscreen"))
        assertEquals("clasico", r.leer("scummvm", "bw_mando"))
        assertEquals("/nueva/ruta", r.leer("monkey2", "path"))
        assertEquals("true", r.leer("monkey2", "subtitles"))
        assertEquals("128", r.leer("monkey2", "music_volume"))
        assertNull(r.leer("monkey2", "extrapath"))
        assertFalse("otrojuego" in r.secciones())
    }

    @Test
    fun elHistorialSeJuntaSinSumar() {
        val dir = carpeta("hist")
        val h = Historial(File(dir, "historial.tsv"))
        h.cambiarFavorito("indy3")
        h.anotarPartida("monkey4", 500)
        val copia = mapOf(
            "monkey4" to Historial.Entrada(favorito = false, vecesJugado = 3, ultimaVez = 400, segundosJugados = 900),
            "corvino" to Historial.Entrada(favorito = true, vecesJugado = 4, ultimaVez = 300, segundosJugados = 1800),
        )
        assertEquals(2, h.fusionar(copia))
        assertEquals(Historial.Entrada(false, 3, 500, 900), h["monkey4"])
        assertEquals(Historial.Entrada(true, 4, 300, 1800), h["corvino"])
        assertTrue(h["indy3"].favorito)
        // Se guarda en el fichero.
        assertEquals(Historial.Entrada(true, 4, 300, 1800), Historial(File(dir, "historial.tsv"))["corvino"])
        assertEquals(0, h.fusionar(copia))
    }
}

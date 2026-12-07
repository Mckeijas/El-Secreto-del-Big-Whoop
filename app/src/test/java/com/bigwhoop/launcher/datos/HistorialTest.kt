package com.bigwhoop.launcher.datos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class HistorialTest {

    private fun ficheroTemporal(): File = File(Files.createTempDirectory("historial").toFile(), "historial.tsv")

    @Test
    fun guardaYReleeFavoritosYUso() {
        val f = ficheroTemporal()
        Historial(f).apply {
            cambiarFavorito("monkey2")
            anotarPartida("monkey2", 1_700_000_000_000)
            anotarPartida("monkey2", 1_700_000_100_000)
            sumarTiempo("monkey2", 600)
        }
        val e = Historial(f)["monkey2"]
        assertTrue(e.favorito)
        assertEquals(2, e.vecesJugado)
        assertEquals(1_700_000_100_000, e.ultimaVez)
        assertEquals(600, e.segundosJugados)
    }

    @Test
    fun favoritoSeQuitaAlPulsarDosVeces() {
        val h = Historial(ficheroTemporal())
        h.cambiarFavorito("atlantis")
        assertFalse(h.cambiarFavorito("atlantis").favorito)
    }

    @Test
    fun sembrarNoPisaLoQueYaHay() {
        val h = Historial(ficheroTemporal())
        h.anotarPartida("monkey2", 5)
        val ficha = Ficha(null, null, null, null, null, null, null, favorito = true, vecesJugado = 9, ultimaVez = 1, segundosJugados = 0)
        val carpeta = File(".")
        h.sembrar(
            listOf(
                Juego("monkey2", "monkey2", "scumm", "Monkey Island 2", "es", "pc", carpeta, ficha),
                Juego("atlantis", "atlantis", "scumm", "Indiana Jones", "es", "pc", carpeta, ficha),
            ),
        )
        assertEquals(1, h["monkey2"].vecesJugado)
        // De gamelist.xml solo se toma el favorito: los contadores empiezan de cero (D-009).
        assertEquals(0, h["atlantis"].vecesJugado)
        assertEquals(0L, h["atlantis"].ultimaVez)
        assertTrue(h["atlantis"].favorito)
    }

    @Test
    fun historialAntiguoSePoneACeroConservandoFavoritos() {
        val f = ficheroTemporal()
        f.parentFile!!.mkdirs()
        f.writeText(
            "# target\tfavorito\tveces\tultima_vez_ms\tsegundos\n" +
                "loom\t1\t6\t1709700000000\t60\n" +
                "monkey\t0\t3\t1709700000000\t900\n",
        )
        val h = Historial(f)
        assertTrue(h["loom"].favorito)
        assertEquals(0, h["loom"].vecesJugado)
        assertEquals(0L, h["loom"].segundosJugados)
        assertEquals(0, h["monkey"].vecesJugado)
        // Ya convertido: al volver a abrirlo no se vuelve a borrar lo nuevo.
        h.anotarPartida("loom", 5)
        assertEquals(1, Historial(f)["loom"].vecesJugado)
    }
}

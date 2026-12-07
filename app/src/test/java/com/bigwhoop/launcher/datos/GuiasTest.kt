package com.bigwhoop.launcher.datos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class GuiasTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private fun fichero(carpeta: File, nombre: String, texto: String = "x") =
        File(carpeta, nombre).also { it.parentFile?.mkdirs(); it.writeText(texto) }

    @Test
    fun clasificaPorElNombre() {
        assertEquals(Guias.Clase.GUIA, Guias.clase("Walkthrough.txt"))
        assertEquals(Guias.Clase.GUIA, Guias.clase("Solución.pdf"))
        assertEquals(Guias.Clase.GUIA, Guias.clase("Guia.html"))
        assertEquals(Guias.Clase.MANUAL, Guias.clase("Manual.pdf"))
        assertEquals(Guias.Clase.MANUAL, Guias.clase("Weapons.pdf", "DOCS"))
        assertEquals(Guias.Clase.OTRO, Guias.clase("leeme.htm"))
        // Un .txt que no dice qué es puede ser un fichero del juego
        assertNull(Guias.clase("MUSIC.TXT"))
        assertNull(Guias.clase("DATA001.LAB"))
    }

    @Test
    fun buscaEnLaCarpetaDelJuegoYEnGuias() {
        val raiz = tmp.newFolder("roms")
        val juego = File(raiz, "Monkey Island").also { it.mkdirs() }
        fichero(juego, "MONKEY.000")
        fichero(juego, "notas.txt")
        fichero(juego, "Manual.pdf")
        fichero(juego, "DOCS/Referencia.pdf")
        fichero(raiz, "guias/monkey.txt")
        fichero(raiz, "guias/monkey2/Solucion completa.html")
        fichero(raiz, "guias/otro.txt")

        val guias = Guias.buscar(juego, raiz, listOf("monkey", "monkey-cd-es", "Monkey Island"))
        assertEquals(listOf("monkey", "Manual", "Referencia"), guias.map { it.nombre })
        assertEquals(Guias.Tipo.TEXTO, guias[0].tipo)
        assertEquals(Guias.Clase.GUIA, guias[0].clase)
    }

    @Test
    fun guiasDeLaApk() {
        val assets = mapOf(
            "guias" to arrayOf("monkey", "comi"),
            "guias/monkey" to arrayOf("Guia de fan.pdf", "AUTOR.json"),
        )
        val rutas = Guias.delApk(listOf("monkey")) { assets[it] }
        assertEquals(listOf("guias/monkey/Guia de fan.pdf"), rutas)
        val guias = Guias.buscar(null, null, listOf("monkey"), rutas)
        assertEquals(true, guias.single().enApk)
    }

    @Test
    fun textoEnUtf8OWindows1252() {
        assertEquals("Solución\nfin", Guias.leerTexto("Solución\r\nfin".toByteArray(Charsets.UTF_8)))
        assertEquals("Solución", Guias.leerTexto("Solución".toByteArray(charset("windows-1252"))))
    }

    @Test
    fun juegoEnMarchaIdaYVuelta() {
        val d = JuegoEnMarcha.Datos("monkey-cd-es", "monkey", "/sd/roms/Monkey", "/sd/roms", listOf("The Secret of Monkey Island"))
        assertEquals(d, JuegoEnMarcha.leer(JuegoEnMarcha.texto(d)))
        assertEquals(listOf("monkey", "monkey-cd-es", "Monkey", "The Secret of Monkey Island"), d.nombres)
    }
}

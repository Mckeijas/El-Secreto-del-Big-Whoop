package com.bigwhoop.launcher.datos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenScraperTest {

    private val cr = ScreenScraper.Credenciales("dev", "clave&rara", "BigWhoop")

    private val respuesta = """
        {"header":{"success":"true"},"response":{"jeux":[
          {"id":"1001","noms":[{"region":"wor","text":"Monkey Island 2 : LeChuck's Revenge"}],
           "medias":[{"type":"ss","url":"https://x/ss.png"},{"type":"video","url":"https://x/video.mp4"},
                     {"type":"video-normalized","url":"https://x/norm.mp4"}]},
          {"id":"1002","noms":[{"region":"wor","text":"The Secret of Monkey Island"}],
           "medias":[{"type":"ss","url":"https://x/ss2.png"}]}
        ]}}
    """.trimIndent()

    @Test
    fun laUrlLlevaLasCredencialesCodificadas() {
        val u = ScreenScraper.urlBusqueda(cr, "Monkey Island 2")
        assertTrue(u.startsWith("https://api.screenscraper.fr/api2/jeuRecherche.php?"))
        assertTrue("devpassword=clave%26rara" in u)
        assertTrue("systemeid=123" in u)
        assertTrue("recherche=Monkey+Island+2" in u)
        assertFalse("ssid=" in u) // sin cuenta de usuario
        val conCuenta = ScreenScraper.urlBusqueda(cr.copy(usuario = "ana", contrasena = "x y"), "a")
        assertTrue("ssid=ana&sspassword=x+y" in conCuenta)
    }

    @Test
    fun leeLosJuegosYPrefiereElVideoNormalizado() {
        val c = ScreenScraper.candidatos(respuesta)
        assertEquals(2, c.size)
        assertEquals("https://x/norm.mp4", c[0].video)
        assertNull(c[1].video)
    }

    @Test
    fun leeLaFotoFijaYReconoceLaImagen() {
        val c = ScreenScraper.candidatos(respuesta)
        assertEquals("https://x/ss.png", c[0].foto)
        assertEquals("https://x/ss2.png", c[1].foto)
        val png = byteArrayOf(0x89.toByte()) + "PNG\r\n".toByteArray()
        val jpg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())
        assertEquals("png", ScreenScraper.extensionImagen(png))
        assertEquals("jpg", ScreenScraper.extensionImagen(jpg))
        assertNull(ScreenScraper.extensionImagen("<html>".toByteArray()))
    }

    @Test
    fun eligeSoloSiElNombreCoincide() {
        val c = ScreenScraper.candidatos(respuesta)
        assertEquals("1001", ScreenScraper.elegir(c, listOf("Monkey Island 2: LeChuck's Revenge (CD/DOS/Spanish)"))?.id)
        assertEquals("1002", ScreenScraper.elegir(c, listOf("Secret of Monkey Island, The"))?.id)
        assertNull(ScreenScraper.elegir(c, listOf("Monkey Island 3")))
    }

    @Test
    fun sinResultadosNoHayCandidatos() {
        assertEquals(emptyList<ScreenScraper.Candidato>(), ScreenScraper.candidatos("""{"response":{"jeux":[{}]}}"""))
        assertEquals(emptyList<ScreenScraper.Candidato>(), ScreenScraper.candidatos("""{"header":{}}"""))
    }

    @Test
    fun textoDeBusquedaYMp4() {
        assertEquals("Full Throttle", ScreenScraper.textoBusqueda("Full Throttle (CD/DOS/Spanish)"))
        assertTrue(ScreenScraper.esMp4(byteArrayOf(0, 0, 0, 0x18) + "ftypmp42".toByteArray()))
        assertFalse(ScreenScraper.esMp4("<html>error".toByteArray()))
        assertEquals(null, ScreenScraper.motivoParada(404))
        assertTrue(ScreenScraper.motivoParada(430)!!.contains("cupo"))
    }
}

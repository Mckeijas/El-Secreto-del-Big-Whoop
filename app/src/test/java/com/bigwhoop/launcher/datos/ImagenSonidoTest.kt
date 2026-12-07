package com.bigwhoop.launcher.datos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ImagenSonidoTest {

    @get:Rule val carpeta = TemporaryFolder()

    private fun ini() = EditorIni(carpeta.root.resolve("scummvm.ini").apply { if (!isFile) writeText("[scummvm]\ngfx_mode=opengl\n") })

    @Test
    fun losShadersSonRutasDeShadersDatONinguno() {
        assertEquals("default", ImagenSonido.SHADERS.first().ini)
        ImagenSonido.SHADERS.drop(1).forEach { assertTrue(it.ini, it.ini.endsWith(".glslp")) }
        assertTrue(Ajustes.LISTA.any { it.clave == "shader" })
    }

    @Test
    fun soundfontsPropiasSoloSf2YSf3Ordenadas() {
        val juegos = carpeta.newFolder("juegos")
        File(juegos, "soundfonts").apply {
            mkdirs()
            File(this, "Zeta.SF2").writeText("x")
            File(this, "alfa.sf3").writeText("x")
            File(this, "leeme.txt").writeText("x")
        }
        assertEquals(listOf("alfa.sf3", "Zeta.SF2"), ImagenSonido.soundfontsPropias(juegos).map { it.name })
        assertEquals(emptyList<File>(), ImagenSonido.soundfontsPropias(null))
    }

    @Test
    fun mt32SoloConUnJuegoCompletoDeRom() {
        val juegos = carpeta.newFolder("juegos")
        val mt32 = File(juegos, "mt32").apply { mkdirs() }
        assertNull(ImagenSonido.carpetaMt32(juegos))
        File(mt32, "mt32_control.rom").writeText("x")
        assertNull(ImagenSonido.carpetaMt32(juegos))
        File(mt32, "MT32_PCM.ROM").writeText("x")
        assertEquals(mt32, ImagenSonido.carpetaMt32(juegos))
        assertFalse(ImagenSonido.musica(false).valores.any { it.ini == "mt32" })
        assertTrue(ImagenSonido.musica(true).valores.any { it.ini == "mt32" })
    }

    @Test
    fun ponerAlDiaPoneLaSoundfontIncluidaYElMt32SinPisarLoDelUsuario() {
        val incluida = carpeta.newFile("Roland_SC-55.sf2")
        val mt32 = carpeta.newFolder("mt32")
        val e = ini()
        assertTrue(ImagenSonido.ponerAlDia(e, incluida, mt32))
        assertEquals(incluida.absolutePath, e.leer("scummvm", "soundfont"))
        assertEquals(mt32.absolutePath, e.leer("scummvm", "extrapath"))
        assertFalse(ImagenSonido.ponerAlDia(e, incluida, mt32))

        // Soundfont y ruta extra del usuario: se respetan
        val propia = carpeta.newFile("mia.sf2")
        e.poner("scummvm", "soundfont", propia.absolutePath)
        e.poner("scummvm", "extrapath", "/otra")
        assertFalse(ImagenSonido.ponerAlDia(e, incluida, mt32))
        assertEquals(propia.absolutePath, e.leer("scummvm", "soundfont"))

        // Si la soundfont elegida ya no existe, vuelve la incluida
        propia.delete()
        assertTrue(ImagenSonido.ponerAlDia(e, incluida, null))
        assertEquals(incluida.absolutePath, e.leer("scummvm", "soundfont"))
    }

    @Test
    fun listasDeLaPantalla() {
        val sonido = ImagenSonido.ajustesSonido(null, emptyList(), false)
        val lista = Ajustes.lista(sonido)
        assertTrue(lista.map { it.clave }.containsAll(listOf("shader", "music_driver", "opl_driver", "soundfont", Mando.CLAVE)))
        val global = Ajustes.listaGlobal(sonido).associate { it.first.clave to it.second }
        assertEquals(false, global[Mando.CLAVE])
        assertEquals(false, global["shader"])
        assertEquals(false, global["soundfont"])
        assertEquals(true, global["music_driver"])
    }
}

package com.bigwhoop.launcher.datos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class EditorIniTest {

    @get:Rule val carpeta = TemporaryFolder()

    private val original = """
        [scummvm]
        versioninfo=2026.4.1git
        gfx_mode=opengl

        [sword1-win-es]
        description=Broken Sword: The Shadow of the Templars (Windows/Spanish)
        path=/storage/emulated/0/roms/Broken Sword
        engineid=sword1
        gameid=sword1
        language=es

        # comentario que no se toca
        [monkey2]
        gameid=monkey2
        path=/storage/emulated/0/roms/Monkey 2
    """.trimIndent() + "\n"

    @Test
    fun cambiaAnadeYQuitaSinTocarLoDemas() {
        val f = carpeta.newFile("scummvm.ini").apply { writeText(original) }

        EditorIni(f).apply {
            poner("sword1-win-es", "stretch_mode", "stretch")   // nueva
            poner("sword1-win-es", "language", "en")            // cambia
            poner("monkey2", "path", null)                      // quita
            poner("scummvm", "subtitles", "true")               // nueva en global
            poner("nuevo", "gameid", "x")                       // sección nueva
            guardar()
        }

        val esperado = """
            [scummvm]
            versioninfo=2026.4.1git
            gfx_mode=opengl
            subtitles=true

            [sword1-win-es]
            description=Broken Sword: The Shadow of the Templars (Windows/Spanish)
            path=/storage/emulated/0/roms/Broken Sword
            engineid=sword1
            gameid=sword1
            language=en
            stretch_mode=stretch

            # comentario que no se toca
            [monkey2]
            gameid=monkey2

            [nuevo]
            gameid=x
        """.trimIndent() + "\n"
        assertEquals(esperado, f.readText())
    }

    @Test
    fun leeYNoCreaNadaAlQuitarLoQueNoExiste() {
        val f = carpeta.newFile("scummvm.ini").apply { writeText(original) }
        val e = EditorIni(f)
        assertEquals("es", e.leer("sword1-win-es", "language"))
        assertEquals("/storage/emulated/0/roms/Monkey 2", e.leer("monkey2", "PATH"))
        assertNull(e.leer("sword1-win-es", "subtitles"))
        assertNull(e.leer("no-existe", "gameid"))
        e.poner("no-existe", "gameid", null)
        e.guardar()
        assertEquals(original, f.readText())
    }

    @Test
    fun guardaCopiaYLaRecuperaSiElIniSeQuedaVacio() {
        val f = carpeta.newFile("scummvm.ini").apply { writeText(original) }
        EditorIni(f).apply { poner("scummvm", "gfx_mode", "opengl2"); guardar() }
        assertEquals(original, EditorIni.copia(f).readText())

        // Ini bueno: no se toca.
        assertEquals(false, EditorIni.recuperar(f))
        assertEquals("opengl2", EditorIni(f).leer("scummvm", "gfx_mode"))

        // Ini vacío (apagado a mitad): vuelve la copia.
        f.writeText("")
        assertEquals(true, EditorIni.recuperar(f))
        assertEquals(original, f.readText())
    }
}

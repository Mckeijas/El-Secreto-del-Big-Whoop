package com.bigwhoop.launcher.datos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class ReubicadorTest {

    @Test
    fun trasladaLosQueEstanYQuitaLosQueNo() {
        val dir = Files.createTempDirectory("reubicar").toFile()
        val sd = File(dir, "sd/roms/scummvm").apply { mkdirs() }
        File(sd, "Indy3").mkdirs()
        File(sd, "Ya en la SD").mkdirs()
        val ini = File(dir, "scummvm.ini")
        ini.writeText(
            """
            [scummvm]
            stretch_mode=fit

            [indy3-fm]
            gameid=indy3
            path=/storage/USB/roms/scummvm/Indy3
            stretch_mode=pixel-perfect

            [indy3-fm]
            gameid=indy3
            path=/storage/USB/roms/scummvm/Indy3

            [loom-fm]
            gameid=loom
            path=/storage/USB/roms/scummvm/Loom

            [sky]
            gameid=sky
            path=${sd.absolutePath}/Ya en la SD

            """.trimIndent(),
        )

        val r = Reubicador.reubicar(ini, sd)

        assertEquals(Reubicador.Resultado(movidos = 1, quitados = 1), r)
        val e = EditorIni(ini)
        assertEquals(File(sd, "Indy3").absolutePath, e.leer("indy3-fm", "path"))
        assertEquals("pixel-perfect", e.leer("indy3-fm", "stretch_mode"))
        // La sección repetida queda una sola vez.
        assertEquals(1, ini.readLines().count { it.trim() == "[indy3-fm]" })
        assertFalse("loom-fm" in e.secciones())
        assertTrue("sky" in e.secciones())
        assertEquals("fit", e.leer("scummvm", "stretch_mode"))
    }
}

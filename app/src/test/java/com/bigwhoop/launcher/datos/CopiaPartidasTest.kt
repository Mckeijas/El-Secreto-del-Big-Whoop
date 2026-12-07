package com.bigwhoop.launcher.datos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class CopiaPartidasTest {

    private fun carpeta(nombre: String): File = Files.createTempDirectory(nombre).toFile()

    @Test
    fun exportaSoloLoNuevoYNoBorraNada() {
        val app = carpeta("app"); val copia = carpeta("copia")
        File(app, "monkey2.s01").writeText("partida 1")
        File(app, "sub").mkdirs(); File(app, "sub/grim.gsv").writeText("grim")
        File(copia, "otra-consola.s05").writeText("no tocar")

        val r1 = CopiaPartidas.exportar(app, copia)
        assertEquals(2, r1.copiadas)
        assertEquals("partida 1", File(copia, "monkey2.s01").readText())
        assertEquals("grim", File(copia, "sub/grim.gsv").readText())
        assertTrue(File(copia, "otra-consola.s05").isFile)

        val r2 = CopiaPartidas.exportar(app, copia)
        assertEquals(0, r2.copiadas)
        assertEquals(2, r2.iguales)

        File(app, "monkey2.s01").writeText("partida 1 cambiada")
        assertEquals(1, CopiaPartidas.exportar(app, copia).copiadas)
        assertEquals("partida 1 cambiada", File(copia, "monkey2.s01").readText())
        assertFalse(copia.walkTopDown().any { it.name.endsWith(".tmp") })
    }

    @Test
    fun importaSinPisarPartidasMasNuevasYApartaLasViejas() {
        val copia = carpeta("copia"); val app = carpeta("app"); val apartado = carpeta("antes")
        File(copia, "nueva.s01").writeText("de la copia")
        File(copia, "vieja.s01").apply { writeText("copia antigua"); setLastModified(1_000_000_000_000) }
        File(copia, "reciente.s01").apply { writeText("copia reciente"); setLastModified(1_700_000_000_000) }
        File(app, "vieja.s01").apply { writeText("app más nueva"); setLastModified(1_600_000_000_000) }
        File(app, "reciente.s01").apply { writeText("app anterior"); setLastModified(1_600_000_000_000) }

        val r = CopiaPartidas.importar(copia, app, apartado)
        assertEquals(2, r.copiadas)
        assertEquals("de la copia", File(app, "nueva.s01").readText())
        assertEquals("app más nueva", File(app, "vieja.s01").readText())
        assertEquals("copia reciente", File(app, "reciente.s01").readText())
        assertEquals("app anterior", File(apartado, "reciente.s01").readText())
    }

    @Test
    fun sinCarpetaDeOrigenNoHaceNada() {
        val r = CopiaPartidas.exportar(File(carpeta("x"), "no-existe"), carpeta("y"))
        assertEquals(CopiaPartidas.Resultado(0, 0, 0), r)
    }
}

package com.bigwhoop.launcher.datos

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/** Elección de variante cuando ScummVM devuelve varias para la misma carpeta (Coleccion.elegirVariante). */
class VarianteTest {

    private fun t(nombre: String, vararg v: Pair<String, String>) = IniScummVM.Target(nombre, mapOf(*v))

    @Test
    fun indy3SaleEnFmTowns() {
        // Lo que detectó ScummVM en la Odin 2 Portal con la carpeta de FM-Towns traducida.
        val variantes = listOf(
            t("indy3-vga", "gameid" to "indy3", "extra" to "VGA", "platform" to "pc", "description" to "Indiana Jones and the Last Crusade (VGA/DOS)"),
            t("indy3-steam", "gameid" to "indy3", "extra" to "Steam", "description" to "Indiana Jones and the Last Crusade (Steam)"),
            t("indy3-fm", "gameid" to "indy3", "extra" to "FM-TOWNS", "platform" to "fmtowns", "description" to "Indiana Jones and the Last Crusade (FM-TOWNS/FM-TOWNS)"),
        )
        assertEquals("indy3-fm", Coleccion.elegirVariante(variantes).nombre)
    }

    @Test
    fun monkeySaleEnSeTalkieAntesQueFmTowns() {
        val variantes = listOf(
            t("monkey-fm", "gameid" to "monkey", "platform" to "fmtowns", "extra" to "FM-TOWNS"),
            t("monkey-se-talkie", "gameid" to "monkey", "extra" to "SE Talkie"),
            t("monkey-cd", "gameid" to "monkey", "extra" to "CD"),
        )
        assertEquals("monkey-se-talkie", Coleccion.elegirVariante(variantes).nombre)
    }

    @Test
    fun conVocesDePcNoSaleFmTowns() {
        // Lo que detectó ScummVM en la Odin con Monkey Island 2 SE Talkie (MONKEY2.000/001 + monkey2.sog).
        val monkey2 = listOf(
            t("monkey2", "gameid" to "monkey2", "description" to "Monkey Island 2: LeChuck's Revenge"),
            t("monkey2-demo", "gameid" to "monkey2", "extra" to "Demo"),
            t("monkey2-amiga", "gameid" to "monkey2", "extra" to "Amiga", "platform" to "amiga"),
            t("monkey2-fm", "gameid" to "monkey2", "extra" to "FM-TOWNS", "platform" to "fmtowns"),
        )
        assertEquals("monkey2", Coleccion.elegirVariante(monkey2, vocesPc = true).nombre)

        val monkey = listOf(
            t("monkey", "gameid" to "monkey", "extra" to "CD"),
            t("monkey-fm", "gameid" to "monkey", "extra" to "FM-TOWNS", "platform" to "fmtowns"),
            t("monkey-sega", "gameid" to "monkey", "extra" to "SEGA", "platform" to "segacd"),
        )
        assertEquals("monkey", Coleccion.elegirVariante(monkey, vocesPc = true).nombre)

        val atlantis = listOf(
            t("atlantis", "gameid" to "atlantis"),
            t("atlantis-steam", "gameid" to "atlantis", "extra" to "Steam"),
            t("atlantis-amiga", "gameid" to "atlantis", "extra" to "Amiga", "platform" to "amiga"),
            t("atlantis-fm", "gameid" to "atlantis", "extra" to "FM-TOWNS", "platform" to "fmtowns"),
        )
        assertEquals("atlantis", Coleccion.elegirVariante(atlantis, vocesPc = true).nombre)
    }

    @Test
    fun elMismoJuegoEnUnaSubcarpetaSaleUnaVez() {
        // Lo que detectó ScummVM en la Odin: Goblins 3 CD y, dentro, una copia de disquetes.
        val targets = listOf(
            t("gob3-cd-es", "engineid" to "gob", "gameid" to "gob3", "language" to "es", "path" to "/roms/Goblins_3"),
            t("gob3-cd", "engineid" to "gob", "gameid" to "gob3", "language" to "en", "path" to "/roms/Goblins_3"),
            t("gob3-es", "engineid" to "gob", "gameid" to "gob3", "language" to "es", "path" to "/roms/Goblins_3/gob"),
            // Otro juego en una subcarpeta sí se queda; y una carpeta hermana con nombre parecido también
            t("otro", "engineid" to "gob", "gameid" to "gob2", "path" to "/roms/Goblins_3/extra"),
            t("gob3-copia", "engineid" to "gob", "gameid" to "gob3", "path" to "/roms/Goblins_3 copia"),
        )
        assertEquals(setOf("gob3-cd-es", "otro", "gob3-copia"), Coleccion.quitarVariantes(targets).map { it.nombre }.toSet())
    }

    @Test
    fun vocesDePcEnLaCarpeta() {
        val carpeta = kotlin.io.path.createTempDirectory("voces").toFile()
        try {
            File(carpeta, "MONKEY2.000").writeText("x")
            assertEquals(false, Coleccion.tieneVocesPc(carpeta))
            File(carpeta, "monkey2.sog").writeText("x")
            assertEquals(true, Coleccion.tieneVocesPc(carpeta))
        } finally {
            carpeta.deleteRecursively()
        }
    }

    @Test
    fun bladeRunnerSaleUnaVezConContenidoRestaurado() {
        val carpeta = "/sd/roms/Blade Runner (CD Spanish)"
        val targets = listOf(
            t("bladerunner-win-es", "gameid" to "bladerunner", "engineid" to "bladerunner", "path" to carpeta,
                "language" to "es", "description" to "Blade Runner (Windows/Spanish)"),
            t("bladerunner-final-win-es", "gameid" to "bladerunner-final", "engineid" to "bladerunner", "path" to carpeta,
                "language" to "es", "description" to "Blade Runner with restored content (Windows/Spanish)"),
            // Otro juego del mismo motor en otra carpeta no se toca.
            t("otro", "gameid" to "bladerunner", "engineid" to "bladerunner", "path" to "/sd/roms/otro"),
        )
        assertEquals(listOf("bladerunner-final-win-es", "otro"), Coleccion.quitarVariantes(targets).map { it.nombre })
    }

    @Test
    fun juegosDistintosEnLaMismaCarpetaSeQuedan() {
        val targets = listOf(
            t("kq1", "gameid" to "kq1", "engineid" to "agi", "path" to "/sd/agi"),
            t("kq2", "gameid" to "kq2", "engineid" to "agi", "path" to "/sd/agi"),
        )
        assertEquals(listOf("kq1", "kq2"), Coleccion.quitarVariantes(targets).map { it.nombre })
    }

    @Test
    fun unFallbackEnLaCarpetaDeOtroJuegoSeQuita() {
        // Lo que detectó ScummVM en la Odin: Director toma un ejecutable de Hollywood Monsters por otro juego.
        val carpeta = "/sd/roms/Hollywood Monsters"
        val targets = listOf(
            t("director-win-fallback", "gameid" to "director", "engineid" to "director", "path" to carpeta),
            t("hollywood-win-es", "gameid" to "hollywood", "engineid" to "hollywood", "path" to carpeta, "language" to "es"),
            // Un fallback solo en su carpeta es un juego de verdad (SCI sin MD5 conocido): se queda.
            t("kq4sci-fallback", "gameid" to "kq4sci", "engineid" to "sci", "path" to "/sd/roms/kq4"),
        )
        assertEquals(listOf("hollywood-win-es", "kq4sci-fallback"), Coleccion.quitarVariantes(targets).map { it.nombre })
    }

    @Test
    fun lasVariantesDescartadasQuedanEnSuGrupo() {
        val carpeta = "/sd/roms/Blade Runner (CD Spanish)"
        val targets = listOf(
            t("bladerunner-win-es", "gameid" to "bladerunner", "engineid" to "bladerunner", "path" to carpeta),
            t("bladerunner-final-win-es", "gameid" to "bladerunner-final", "engineid" to "bladerunner", "path" to carpeta),
        )
        val grupos = Coleccion.agruparVariantes(targets)
        assertEquals(1, grupos.size)
        assertEquals(setOf("bladerunner-win-es", "bladerunner-final-win-es"), grupos[0].map { it.nombre }.toSet())
    }

    @Test
    fun elIdiomaVaPrimero() {
        val variantes = listOf(
            t("dw-fm", "gameid" to "dw", "language" to "en", "platform" to "fmtowns"),
            t("dw-es", "gameid" to "dw", "language" to "es"),
        )
        assertEquals("dw-es", Coleccion.elegirVariante(variantes).nombre)
    }
}

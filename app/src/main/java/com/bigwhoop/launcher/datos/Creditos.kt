package com.bigwhoop.launcher.datos

/**
 * Contenido de la pantalla de créditos.
 *
 * Lo fijo (software y licencias) va aquí. Las compañías de los juegos NO van escritas a mano: salen de
 * las fichas (gamelist.xml) de la colección que tenga cada usuario, para que valga para cualquier juego
 * importado y no se nombre nada que no esté en su colección.
 */
object Creditos {

    /** Una línea de los créditos: quién o qué, y un detalle (autor, licencia…). */
    data class Linea(val nombre: String, val detalle: String = "")

    /** Motor de juegos: ScummVM. Sus licencias completas van en files/doc (COPYING*, AUTHORS). */
    val MOTOR = listOf(
        Linea("ScummVM", "© The ScummVM Team · GNU GPL v3 o posterior · scummvm.org"),
        Linea("Cambios de Big Whoop a ScummVM", "Parches propios, con la misma licencia (GPL v3)"),
    )

    /** Bibliotecas que lleva el motor compilado para Android (config.h: USE_*). */
    val BIBLIOTECAS_MOTOR = listOf(
        Linea("FluidSynth", "LGPL 2.1"),
        Linea("Sonivox EAS", "Apache 2.0"),
        Linea("Munt (emulador MT-32)", "LGPL 2.1 o posterior"),
        Linea("Nuked OPL3, DOSBox y MAME OPL", "Emuladores AdLib incluidos en ScummVM"),
        Linea("libogg, libvorbis, libtheora, FLAC", "Xiph.Org · BSD"),
        Linea("libmad, liba52, libmpeg2, FAAD2", "GPL"),
        Linea("Musepack (libmpcdec)", "BSD"),
        Linea("libvpx", "WebM Project · BSD"),
        Linea("libjpeg-turbo, libpng, giflib, zlib", "Licencias IJG/BSD, libpng, MIT y zlib"),
        Linea("FreeType, FriBidi", "Licencia FreeType · LGPL 2.1"),
        Linea("libcurl, ENet, Lua, libmikmod", "Licencia curl · MIT · MIT · LGPL"),
        Linea("TinyGL, GLAD", "Licencia TinyGL · MIT"),
    )

    /** Shaders de la lista corta (ImagenSonido.SHADERS), según la cabecera de cada fichero. */
    val SHADERS = listOf(
        Linea("Colección de shaders", "libretro (glsl-shaders), incluida en ScummVM"),
        Linea("sharp-bilinear-simple", "rsn8887, basado en Themaister · dominio público"),
        Linea("zfast-crt", "Greg Hogan (SoltanGris42) · GPL 2 o posterior"),
        Linea("crt-lottes-fast", "Timothy Lottes, adaptado por hunterk · dominio público"),
        Linea("crt-geom", "cgwg, Themaister y DOLLS · GPL 2 o posterior"),
        Linea("crt-VGA", "libretro"),
        Linea("xBRZ freescale", "Zenju (GPL 3) y Hyllian (MIT)"),
        Linea("hq2x", "Maxim Stepin, Cameron Zemek y Jules Blok · LGPL 2.1 o posterior"),
    )

    /** Sonido incluido. */
    val SONIDO = listOf(
        Linea("Roland_SC-55.sf2", "© 2015 deemster · GPL v3 o posterior (viene con ScummVM)"),
    )

    /** Música, logos y textos que van dentro de la APK (D-024, D-026, D-022). */
    val ARTE = listOf(
        Linea("Música de la ruleta: «Grim Fandango Suite for Brass Ensemble»", "The Game Brass, con Mariachi Entertainment System (2020) · música de Peter McConnell, © 1998 LucasArts"),
        Linea("Logo de arranque «Patrulla Retro»", "© Patrulla Retro"),
        Linea("Logo e icono de Big Whoop", "© Big Whoop"),
        Linea("Fichas de los juegos (gamelist.xml)", "Datos de ScreenScraper.fr y textos propios de Big Whoop"),
    )

    /** Software del propio launcher. */
    val LAUNCHER = listOf(
        Linea("Kotlin y Jetpack Compose", "JetBrains y Google · Apache 2.0"),
        Linea("AndroidX Media3 (ExoPlayer)", "Google · Apache 2.0"),
        Linea("Letra Fredoka", "The Fredoka Project Authors · SIL Open Font License 1.1"),
        Linea("Capturas que faltan", "libretro-thumbnails (repositorio público de libretro)"),
        Linea("Vídeos que faltan", "ScreenScraper.fr · contenido CC BY-NC-SA 4.0, solo para programas gratuitos"),
    )

    private val SUFIJOS = Regex(
        """(,?\s+(inc\.?|ltd\.?|llc|s\.?l\.?|s\.?a\.?|gmbh|corp\.?|co\.?)|\s*\([^)]*\))+$""",
        RegexOption.IGNORE_CASE,
    )

    /** Palabras que aparecen en el campo de compañía pero no son compañías. */
    private val NO_COMPANIA = setOf("gratuito", "freeware", "desconocido", "unknown", "")

    /**
     * Compañías de los juegos de la colección (desarrolladora y distribuidora de cada ficha), sin
     * repetir y en orden alfabético. Junta variantes del mismo nombre: «Sierra On-Line, Inc.» y
     * «Sierra On-Line»; «Lucasfilm Games LLC» y «Lucasfilm Games»; erratas de una letra
     * («Cocktel Vision» y «Coktel Vision»). Se queda con la forma que más se repite.
     */
    fun companias(nombres: List<String?>): List<String> {
        val cuenta = LinkedHashMap<String, Int>()
        for (n in nombres) {
            val limpio = n?.trim()?.replace(SUFIJOS, "")?.trim()?.trimEnd(',') ?: continue
            if (limpio.lowercase() in NO_COMPANIA) continue
            cuenta[limpio] = (cuenta[limpio] ?: 0) + 1
        }
        // Grupos de nombres que son la misma compañía.
        val grupos = mutableListOf<MutableList<String>>()
        for (nombre in cuenta.keys.sortedByDescending { cuenta[it] }) {
            val grupo = grupos.firstOrNull { g -> g.any { mismaCompania(it, nombre) } }
            if (grupo != null) grupo.add(nombre) else grupos.add(mutableListOf(nombre))
        }
        return grupos
            .map { g -> g.maxWith(compareBy<String> { cuenta[it] ?: 0 }.thenBy { it.length }) }
            .sortedBy { clave(it) }
    }

    private fun clave(s: String): String =
        java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
            .lowercase()

    private fun letras(s: String) = clave(s).filter { it.isLetterOrDigit() }

    private fun mismaCompania(a: String, b: String): Boolean {
        val la = letras(a)
        val lb = letras(b)
        if (la == lb) return true
        // Una es la otra más palabras detrás: «Virgin» y «Virgin Interactive».
        val pa = clave(a).split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }
        val pb = clave(b).split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }
        val (corta, larga) = if (pa.size <= pb.size) pa to pb else pb to pa
        if (corta.isNotEmpty() && larga.take(corta.size) == corta && corta.joinToString("").length >= 5) return true
        // Errata de una letra en nombres largos.
        return la.length >= 8 && lb.length >= 8 && distancia(la, lb) <= 1
    }

    /** Distancia de Levenshtein (los nombres son cortos). */
    private fun distancia(a: String, b: String): Int {
        var previa = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val fila = IntArray(b.length + 1)
            fila[0] = i
            for (j in 1..b.length) {
                val coste = if (a[i - 1] == b[j - 1]) 0 else 1
                fila[j] = minOf(fila[j - 1] + 1, previa[j] + 1, previa[j - 1] + coste)
            }
            previa = fila
        }
        return previa[b.length]
    }
}

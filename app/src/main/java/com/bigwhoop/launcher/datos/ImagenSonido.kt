package com.bigwhoop.launcher.datos

import java.io.File

/**
 * Shaders y música (D-014). Todo son claves de scummvm.ini que ScummVM ya entiende; no hace falta
 * parche. La APK no añade nada con copyright:
 * - los shaders vienen en shaders.dat (colección libre de libretro que distribuye ScummVM);
 * - la única soundfont incluida es Roland_SC-55.sf2, que también distribuye ScummVM;
 * - las soundfonts propias y las ROM del MT-32 las pone el usuario en la carpeta de juegos:
 *   `soundfonts/` (*.sf2, *.sf3) y `mt32/` (MT32_CONTROL.ROM + MT32_PCM.ROM, o las CM32L_*).
 */
object ImagenSonido {

    const val CARPETA_SOUNDFONTS = "soundfonts"
    const val CARPETA_MT32 = "mt32"

    /** "default" es el valor de ScummVM para "sin shader" (OpenGLGraphicsManager::setShader). */
    const val SIN_SHADER = "default"

    /** Lista corta de shaders, con rutas dentro de shaders.dat. Genéricos: valen para cualquier juego. */
    val SHADERS = listOf(
        Ajustes.Valor("Ninguno", SIN_SHADER),
        Ajustes.Valor("Nítido (escalado limpio)", "interpolation/sharp-bilinear-simple.glslp"),
        Ajustes.Valor("CRT ligero", "crt/zfast-crt.glslp"),
        Ajustes.Valor("CRT (Lottes)", "crt/crt-lottes-fast.glslp"),
        Ajustes.Valor("CRT curvo", "crt/crt-geom.glslp"),
        Ajustes.Valor("Monitor VGA", "crt/crt-VGA.glslp"),
        Ajustes.Valor("Suavizado xBRZ", "xbrz/xbrz-freescale.glslp"),
        Ajustes.Valor("Suavizado HQ2x", "hqx/hq2x.glslp"),
    )

    val SHADER = Ajustes.Ajuste("Shader", "shader", SHADERS)

    val OPL = Ajustes.Ajuste(
        "Emulador AdLib", "opl_driver", listOf(
            Ajustes.Valor("Nuked (el más fiel)", "nuked"),
            Ajustes.Valor("DOSBox", "db"),
            Ajustes.Valor("MAME", "mame"),
        ),
    )

    /** Claves de sonido que se pueden poner por juego (para leer y restaurar). */
    val CLAVES_SONIDO = listOf("music_driver", "opl_driver", "soundfont")

    /** Música: el MT-32 solo se ofrece si están sus ROM. */
    fun musica(hayMt32: Boolean) = Ajustes.Ajuste(
        "Música", "music_driver", listOfNotNull(
            Ajustes.Valor("AdLib (FM)", "adlib"),
            Ajustes.Valor("General MIDI (FluidSynth)", "fluidsynth"),
            Ajustes.Valor("General MIDI ligero (Sonivox)", "eas"),
            if (hayMt32) Ajustes.Valor("Roland MT-32", "mt32") else null,
        ),
    )

    /** Soundfonts para FluidSynth: la incluida y las del usuario, por ruta completa. */
    fun soundfont(incluida: File?, propias: List<File>) = Ajustes.Ajuste(
        "Soundfont", "soundfont",
        listOfNotNull(incluida?.let { Ajustes.Valor("Roland SC-55 (incluida)", it.absolutePath) }) +
            propias.map { Ajustes.Valor(it.nameWithoutExtension, it.absolutePath) },
    )

    /** Soundfont que trae ScummVM, ya copiada a los ficheros de la app al primer arranque. */
    fun soundfontIncluida(filesDir: File): File? = File(filesDir, "assets/Roland_SC-55.sf2").takeIf { it.isFile }

    fun soundfontsPropias(carpetaJuegos: File?): List<File> =
        carpetaJuegos?.let { File(it, CARPETA_SOUNDFONTS) }
            ?.listFiles { f -> f.isFile && f.extension.lowercase() in setOf("sf2", "sf3") }
            ?.sortedBy { it.name.lowercase() }
            .orEmpty()

    /** Carpeta mt32/ si tiene un juego completo de ROM (MT-32 o CM-32L), sin mirar mayúsculas. */
    fun carpetaMt32(carpetaJuegos: File?): File? {
        val carpeta = carpetaJuegos?.let { File(it, CARPETA_MT32) }?.takeIf { it.isDirectory } ?: return null
        val nombres = carpeta.list().orEmpty().map { it.uppercase() }.toSet()
        val completa = listOf("MT32", "CM32L").any { "${it}_CONTROL.ROM" in nombres && "${it}_PCM.ROM" in nombres }
        return carpeta.takeIf { completa }
    }

    /** Ajustes de sonido para la pantalla, según lo que haya en la carpeta de juegos. */
    fun ajustesSonido(incluida: File?, propias: List<File>, hayMt32: Boolean) =
        listOf(musica(hayMt32), OPL, soundfont(incluida, propias))

    /**
     * Al arrancar el launcher, con ScummVM parado (sin pisar lo que haya elegido el usuario):
     * - soundfont global = la incluida, si no hay ninguna o la que había ya no existe
     *   (sin soundfont, FluidSynth deja el juego sin música y muestra un aviso);
     * - extrapath global = mt32/, si tiene ROM y no hay otra ruta extra.
     * Devuelve true si algo cambió.
     */
    fun ponerAlDia(editor: EditorIni, incluida: File?, mt32: File?): Boolean {
        var cambios = false
        val sf = editor.leer("scummvm", "soundfont")
        if (incluida != null && (sf.isNullOrEmpty() || !File(sf).isFile)) {
            editor.poner("scummvm", "soundfont", incluida.absolutePath)
            cambios = true
        }
        if (mt32 != null && editor.leer("scummvm", "extrapath").isNullOrEmpty()) {
            editor.poner("scummvm", "extrapath", mt32.absolutePath)
            cambios = true
        }
        return cambios
    }
}

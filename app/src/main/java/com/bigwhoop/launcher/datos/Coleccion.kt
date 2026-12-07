package com.bigwhoop.launcher.datos

import android.content.Context
import android.os.Environment
import java.io.File
import java.text.Collator
import java.util.Locale

/**
 * Reúne la colección: busca la carpeta de juegos, lee los juegos que ScummVM ha detectado
 * (scummvm.ini) y les añade su ficha de gamelist.xml.
 *
 * La detección la hace el propio ScummVM (--add --recursive), con su base de datos de MD5:
 * así se reconoce exactamente el juego, la versión y el idioma. Ver Motor.detectarJuegos.
 */
class Coleccion(private val contexto: Context) {

    sealed interface Estado {
        /** Aún no se ha elegido carpeta de juegos (o ya no existe). [sugerida]: una que parece valer. */
        data class SinCarpeta(val sugerida: File?) : Estado
        data class Lista(
            val carpeta: File,
            val juegos: List<Juego>,
            /** Hay carpetas que ScummVM todavía no ha revisado: conviene lanzar la detección. */
            val hayCarpetasNuevas: Boolean,
        ) : Estado
    }

    private val prefs = contexto.getSharedPreferences("coleccion", Context.MODE_PRIVATE)

    /** scummvm.ini lo crea ScummVM dentro de los ficheros privados de la app (mismo sitio para los dos procesos). */
    private val ini = File(contexto.filesDir, "scummvm.ini")

    fun cargar(): Estado {
        val carpeta = carpetaElegida() ?: return Estado.SinCarpeta(buscarCarpeta())
        val gamelist = Gamelist.leer(
            carpeta,
            extra = Escrapeador.carpetaPropia(contexto),
            medios = carpetaMediosElegida(),
        ) { contexto.assets.open(Gamelist.EN_APK) }
        // ScummVM guarda en Punycode las partes de la ruta con tildes o eñes: se descodifican para
        // encontrar la carpeta (si no, Mortadelo y Filemón: Una Aventura de Cine no salía).
        val targets = IniScummVM.leer(ini)
            .map { t -> if (t["path"].contains("xn--")) t.copy(valores = t.valores + ("path" to Punycode.ruta(t["path"]))) else t }
            .filter { File(it["path"]).isDirectory }

        // Un mismo juego puede tener varias variantes en la misma carpeta (idiomas, plataformas).
        // Se queda una por juego y carpeta: ver elegirVariante.
        val grupos = agruparVariantes(targets) { File(it).canonicalPath }

        val collator = Collator.getInstance(Locale.forLanguageTag("es-ES")).apply { strength = Collator.PRIMARY }
        // Los nombres de las variantes no elegidas siguen valiendo para encontrar la ficha y los medios:
        // el vídeo de Blade Runner se llama como la variante normal y sale la restaurada.
        val juegos = distinguirRepetidos(grupos.map { g -> crearJuego(elegirVariante(g, tieneVocesPc(File(g.first()["path"]))), gamelist, g) })
            .sortedWith(compareBy(collator) { it.titulo })

        return Estado.Lista(carpeta, juegos, hayCarpetasNuevas(carpeta))
    }

    /** Antes de lanzar la detección: apunta las carpetas actuales como ya revisadas. */
    fun marcarCarpetasRevisadas(carpeta: File) {
        prefs.edit()
            .putStringSet(CLAVE_REVISADAS, subcarpetas(carpeta))
            .putInt(CLAVE_VERSION_MOTOR, VERSION_MOTOR)
            .apply()
    }

    private fun hayCarpetasNuevas(carpeta: File): Boolean {
        // Motor nuevo (reconoce juegos que el anterior no): se revisa todo otra vez, una vez (D-025).
        if (prefs.getInt(CLAVE_VERSION_MOTOR, 0) != VERSION_MOTOR) return true
        val revisadas = prefs.getStringSet(CLAVE_REVISADAS, emptySet()).orEmpty()
        return !revisadas.containsAll(subcarpetas(carpeta))
    }

    private fun subcarpetas(carpeta: File): Set<String> =
        carpeta.listFiles { f -> f.isDirectory && !f.name.startsWith(".") && f.name !in CARPETAS_NO_JUEGO }
            ?.map { it.name }?.toSet().orEmpty()

    private fun crearJuego(t: IniScummVM.Target, gamelist: Gamelist, variantes: List<IniScummVM.Target> = listOf(t)): Juego {
        val gameId = t["gameid"].substringAfter(':') // "scumm:monkey2" o "monkey2"
        val otras = variantes.filter { it !== t }.flatMap { listOf(it.nombre, it["gameid"].substringAfter(':')) }
        val claves = (listOf(gameId, t.nombre) + otras + listOf(t.nombre.substringBefore('-'), File(t["path"]).name))
            .filter { it.isNotBlank() }.distinct()
        val ficha = gamelist.ficha(claves)
        val descripcion = limpiarDescripcion(t["description"]).ifBlank { gameId }
        // El nombre de gamelist.xml solo se usa si la entrada está trabajada (tiene año o historia);
        // si no, suele ser el nombre del fichero ("sq2").
        val titulo = ficha?.nombre?.takeIf { ficha.anio != null || ficha.historia != null } ?: descripcion
        return Juego(
            target = t.nombre,
            gameId = gameId,
            engineId = t["engineid"],
            titulo = titulo,
            idioma = t["language"],
            plataforma = t["platform"],
            carpeta = File(t["path"]),
            ficha = ficha,
            nombreScummVM = t["description"],
        )
    }

    /** Carpeta de juegos que eligió el usuario, si sigue existiendo. */
    fun carpetaElegida(): File? = prefs.getString(CLAVE_CARPETA, null)?.let { File(it) }?.takeIf { it.isDirectory }

    fun guardarCarpeta(carpeta: File) = prefs.edit().putString(CLAVE_CARPETA, carpeta.absolutePath).apply()

    /**
     * Carpeta de capturas y vídeos que eligió el usuario (D-023), aparte de la de juegos. Si no hay
     * (o ya no existe), se usa <carpeta de juegos>/snaps, como antes.
     */
    fun carpetaMediosElegida(): File? = prefs.getString(CLAVE_MEDIOS, null)?.let { File(it) }?.takeIf { it.isDirectory }

    /** Dónde se guardan las capturas y vídeos descargados: la carpeta elegida o <juegos>/snaps. */
    fun carpetaMedios(juegos: File): File = carpetaMediosElegida() ?: File(juegos, "snaps")

    fun guardarCarpetaMedios(carpeta: File?) = prefs.edit()
        .putString(CLAVE_MEDIOS, carpeta?.absolutePath)
        .putBoolean(CLAVE_MEDIOS_PREGUNTADA, true)
        .apply()

    /** Ya se ha preguntado por la carpeta de capturas (se haya elegido una o no): no se vuelve a pedir sola. */
    fun mediosPreguntada(): Boolean = prefs.getBoolean(CLAVE_MEDIOS_PREGUNTADA, false)

    /**
     * Solo una sugerencia para la pantalla de elegir carpeta: busca en la memoria interna y en las
     * tarjetas SD la primera que tenga gamelist.xml o, si no, la primera que exista. Nunca se revisa
     * sin que el usuario la confirme: en Android las mayúsculas no cuentan y «roms» puede ser la
     * carpeta ROMs de ES-DE con todos los sistemas.
     */
    fun buscarCarpeta(): File? {
        val volumenes = buildList {
            add(Environment.getExternalStorageDirectory())
            File("/storage").listFiles()?.filter { it.isDirectory && it.name != "emulated" && it.name != "self" }?.let { addAll(it) }
        }
        val candidatas = volumenes.flatMap { v -> SUBCARPETAS.map { File(v, it) } }.filter { it.isDirectory }
        return candidatas.firstOrNull { File(it, "gamelist.xml").isFile } ?: candidatas.firstOrNull()
    }

    /**
     * Si hay varias versiones del mismo juego (p. ej. Monkey Island de PC, FM-Towns y Sega CD),
     * se añade la plataforma al título para distinguirlas en la ruleta.
     */
    private fun distinguirRepetidos(juegos: List<Juego>): List<Juego> {
        val repetidos = juegos.groupingBy { it.titulo }.eachCount().filterValues { it > 1 }.keys
        return juegos.map { j ->
            if (j.titulo in repetidos && j.plataforma.isNotBlank()) j.copy(titulo = "${j.titulo} (${nombrePlataforma(j.plataforma)})")
            else j
        }
    }

    private fun nombrePlataforma(p: String): String = when (p.lowercase()) {
        "pc", "dos" -> "PC"
        "windows" -> "Windows"
        "macintosh" -> "Mac"
        "amiga" -> "Amiga"
        "atari", "atarist" -> "Atari ST"
        "fmtowns" -> "FM-Towns"
        "pc98" -> "PC-98"
        "segacd" -> "Sega CD"
        "pce" -> "PC Engine"
        "nes" -> "NES"
        "c64" -> "C64"
        "apple2gs" -> "Apple IIGS"
        "3do" -> "3DO"
        else -> p
    }

    companion object {
        /** Dónde se busca la carpeta de juegos dentro de cada almacenamiento, por orden. */
        val SUBCARPETAS = listOf("ROMs/scummvm", "BigWhoop", "roms")

        /**
         * Cuando ScummVM no reconoce exactamente los ficheros (MD5 desconocido, por ejemplo por una
         * traducción), devuelve todas las variantes posibles. Se elige:
         * 1. el idioma (español, luego sin idioma, luego inglés);
         * 2. la edición más completa: Talkie (SE con voces), FM-Towns, CD; las de Steam, demo y
         *    la de PC VGA van detrás. Así Indy 3 y Loom salen en FM-Towns y Monkey 1 y 2 en SE Talkie
         *    (docs/COLECCION.md). Elegir mal la variante hace que el juego no arranque.
         */
        /**
         * Deja una entrada por juego y carpeta. Cuentan como el mismo juego las de igual gameid y las
         * del mismo motor cuyo gameid es otro más un sufijo: Blade Runner sale como «bladerunner» y
         * «bladerunner-final» (con contenido restaurado) en la misma carpeta. [ruta] normaliza la carpeta.
         */
        fun quitarVariantes(targets: List<IniScummVM.Target>, ruta: (String) -> String = { it }): List<IniScummVM.Target> =
            agruparVariantes(targets, ruta).map { elegirVariante(it) }

        /**
         * Las variantes de cada juego, agrupadas (ver [quitarVariantes]). Además, en una carpeta con
         * un juego detectado de verdad se quitan las detecciones de último recurso de ScummVM
         * (targets «…-fallback»): en la de Hollywood Monsters, Director tomaba un ejecutable suelto
         * por otro juego. Un fallback solo en su carpeta (p. ej. un SCI sin MD5 conocido) se queda.
         */
        fun agruparVariantes(targets: List<IniScummVM.Target>, ruta: (String) -> String = { it }): List<List<IniScummVM.Target>> =
            quitarAnidados(agruparPorCarpeta(targets, ruta), ruta)

        /**
         * Un juego que ya está en una carpeta y otra vez en una subcarpeta suya (Goblins 3: el CD en
         * `Goblins_3` y una copia de disquetes en `Goblins_3/gob`) sale una sola vez: el de fuera.
         * Cuenta como el mismo juego el mismo motor y gameid. D-033.
         */
        private fun quitarAnidados(grupos: List<List<IniScummVM.Target>>, ruta: (String) -> String): List<List<IniScummVM.Target>> {
            fun carpeta(g: List<IniScummVM.Target>) = ruta(g.first()["path"]).replace('\\', '/').trimEnd('/')
            fun juego(g: List<IniScummVM.Target>) = g.first()["engineid"] to g.first()["gameid"]
            return grupos.filterNot { g ->
                val dentro = carpeta(g)
                grupos.any { otro -> otro !== g && juego(otro) == juego(g) && dentro.startsWith(carpeta(otro) + "/") }
            }
        }

        private fun agruparPorCarpeta(targets: List<IniScummVM.Target>, ruta: (String) -> String): List<List<IniScummVM.Target>> =
            targets.groupBy { ruta(it["path"]) }.flatMap { (_, enCarpetaTodos) ->
                val enCarpeta = enCarpetaTodos.filterNot { esFallback(it) }.ifEmpty { enCarpetaTodos }
                enCarpeta.groupBy { it["engineid"] }.flatMap { (_, delMotor) ->
                    val ids = delMotor.map { it["gameid"] }.toSet()
                    delMotor.groupBy { t ->
                        val id = t["gameid"]
                        ids.filter { it != id && id.startsWith("$it-") }.minByOrNull { it.length } ?: id
                    }.values
                }
            }

        private fun esFallback(t: IniScummVM.Target) = t.nombre.endsWith("-fallback")

        /**
         * [vocesPc]: la carpeta tiene ficheros de voces de la versión CD de PC (ver [tieneVocesPc]).
         * Entonces es una versión de PC (CD o «SE Talkie» hecha por fans) y las variantes de otras
         * plataformas van detrás: Monkey Island 1 y 2 o Atlantis SE Talkie en FM-Towns salen con los
         * colores del menú de verbos y del inventario mal (D-032).
         */
        fun elegirVariante(variantes: List<IniScummVM.Target>, vocesPc: Boolean = false): IniScummVM.Target =
            variantes.minWith(compareBy({ prioridadIdioma(it["language"]) }, { prioridadEdicion(it, vocesPc) }))

        /** Plataformas que no son PC y que ScummVM propone a veces para una carpeta de PC. */
        private val OTRAS_PLATAFORMAS = setOf("fmtowns", "amiga", "segacd", "pce", "macintosh", "atari", "nes", "c64", "apple2gs")

        /** Extensiones de los ficheros de voces de los juegos SCUMM en CD de PC (y sus versiones comprimidas). */
        private val EXT_VOCES = setOf("sou", "so3", "sog", "sof")

        /** La carpeta tiene un fichero de voces de PC: monster.sou o <juego>.sou (o .so3, .sog, .sof). */
        fun tieneVocesPc(carpeta: File): Boolean =
            carpeta.listFiles()?.any { it.isFile && it.extension.lowercase() in EXT_VOCES } == true

        private fun prioridadEdicion(t: IniScummVM.Target, vocesPc: Boolean): Int {
            val texto = (t["extra"] + " " + t["description"] + " " + t.nombre).lowercase()
            val plataforma = t["platform"].lowercase()
            val otraPlataforma = plataforma in OTRAS_PLATAFORMAS ||
                listOf("fm-towns", "amiga", "sega", "pc-engine").any { it in texto }
            return when {
                "talkie" in texto || "restored content" in texto -> 0
                vocesPc && otraPlataforma -> 6
                plataforma == "fmtowns" || "fm-towns" in texto -> 1
                "cd" in texto.split(Regex("[^a-z0-9]+")) -> 2
                "demo" in texto || "steam" in texto -> 5
                "vga" in texto -> 4
                else -> 3
            }
        }

        /** Idiomas de ScummVM con letras chinas, japonesas o coreanas (necesitan fonts-cjk.dat en algunos motores). */
        fun esIdiomaCjk(idioma: String): Boolean = idioma.lowercase() in setOf("jp", "ja", "zh", "zh-cn", "cn", "zh-tw", "tw", "ko", "kr")

        fun prioridadIdioma(idioma: String): Int = when (idioma.lowercase()) {
            "es" -> 0
            "" -> 1
            "en", "gb", "us" -> 2
            else -> 3
        }

        /** Carpetas típicas de otros sistemas (ES-DE, RetroArch): si hay varias, no es la carpeta de ScummVM. */
        private val SISTEMAS = setOf(
            "nes", "snes", "n64", "gb", "gbc", "gba", "nds", "3ds", "gc", "wii", "wiiu", "switch", "psx", "ps2", "psp",
            "psvita", "megadrive", "genesis", "mastersystem", "gamegear", "segacd", "saturn", "dreamcast", "arcade",
            "mame", "fbneo", "neogeo", "atari2600", "pcengine", "msx", "c64", "amiga", "dos", "n3ds", "ps3",
        )

        /** Cuántas subcarpetas de [carpeta] son de otros sistemas (para avisar antes de revisarla entera). */
        fun carpetasDeSistemas(carpeta: File): List<String> =
            carpeta.listFiles { f -> f.isDirectory }?.map { it.name }?.filter { it.lowercase() in SISTEMAS }.orEmpty()
        private val CARPETAS_NO_JUEGO = setOf(
            "snaps", "media", "videos", "images", "manuals", "marquees", "other", "downloaded_media",
            // Del usuario, para el sonido (D-014): no son juegos
            ImagenSonido.CARPETA_SOUNDFONTS, ImagenSonido.CARPETA_MT32,
            // Guías del usuario para «Pistas» (D-016)
            Guias.CARPETA_USUARIO,
        )
        private const val CLAVE_REVISADAS = "carpetas_revisadas"
        private const val CLAVE_VERSION_MOTOR = "version_motor_revisadas"

        /**
         * Sube en 1 cada vez que la libscummvm.so que lleva la APK reconozca juegos nuevos (motores
         * añadidos o activados): así las carpetas ya revisadas con el motor anterior se vuelven a mirar.
         * 1 = con monkey4 (Escape from Monkey Island), 0.0.37.
         */
        const val VERSION_MOTOR = 1
        private const val CLAVE_CARPETA = "carpeta_juegos"
        private const val CLAVE_MEDIOS = "carpeta_medios"
        private const val CLAVE_MEDIOS_PREGUNTADA = "carpeta_medios_preguntada"

        /** "Broken Sword: The Shadow of the Templars (Windows/Spanish)" → "Broken Sword: The Shadow of the Templars". */
        fun limpiarDescripcion(d: String): String = d.replace(Regex("\\s*\\([^)]*\\)\\s*$"), "").trim()
    }
}

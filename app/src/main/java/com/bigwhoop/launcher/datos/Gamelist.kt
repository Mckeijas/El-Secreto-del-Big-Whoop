package com.bigwhoop.launcher.datos

import android.util.Xml
import org.xmlpull.v1.XmlPullParser
import java.io.File

/**
 * Lee gamelist.xml (formato EmulationStation) de la carpeta de juegos.
 * Las rutas de gamelist.xml son relativas a su carpeta y pueden no coincidir con las carpetas
 * reales, así que cada entrada se indexa por el nombre (sin extensión) de su fichero de juego y de
 * sus medios: "./snaps/sword1.mp4" → "sword1". Ese nombre suele ser el ID de ScummVM.
 */
class Gamelist private constructor(
    private val raiz: File,
    private val porClave: Map<String, Map<String, String>>,
    /** Fichas del gamelist de la APK (D-022): completan lo que falte en las de la carpeta. */
    private val porClaveApk: Map<String, Map<String, String>> = emptyMap(),
    /** Imágenes descargadas en la app cuando no se pudo escribir en la carpeta de juegos (Escrapeador). */
    private val extra: File? = null,
    /** Carpeta de capturas y vídeos del usuario (D-023): manda sobre todo lo demás. */
    private val medios: File? = null,
) {

    /**
     * Busca la ficha de un juego probando varias claves (ID, target, carpeta…) en orden. Gana la
     * primera ficha cuyo juego existe de verdad; una ficha vieja que apunta a un fichero que ya no
     * está (p. ej. `./sq2.scummvm`, con nombre «sq2») solo vale si no hay otra. D-036.
     */
    fun ficha(claves: List<String>): Ficha? {
        val entrada = juntar(buscarEntrada(porClave, claves), buscarEntrada(porClaveApk, claves))
        val video = medio(entrada?.get("video"), claves, EXT_VIDEO)
        val captura = medio(entrada?.get("image"), claves, EXT_IMAGEN)
            ?: medio(entrada?.get("thumbnail_") ?: entrada?.get("thumbnail"), emptyList(), emptyList())
            ?: medio(entrada?.get("titleshot"), emptyList(), emptyList())
        if (entrada == null && video == null && captura == null) return null
        return Ficha(
            nombre = entrada?.get("name")?.takeIf { it.isNotBlank() },
            anio = anio(entrada?.get("releasedate")),
            compania = (entrada?.get("developer") ?: entrada?.get("publisher"))?.takeIf { it.isNotBlank() },
            genero = entrada?.get("genre")?.takeIf { it.isNotBlank() },
            historia = entrada?.get("desc")?.trim()?.takeIf { it.isNotBlank() },
            captura = captura,
            video = video,
            favorito = entrada?.get("favorite")?.trim() == "true",
            vecesJugado = entrada?.get("playcount")?.trim()?.toIntOrNull() ?: 0,
            ultimaVez = fechaES(entrada?.get("lastplayed")),
            segundosJugados = entrada?.get("gametime")?.trim()?.toLongOrNull() ?: 0,
            distribuidora = entrada?.get("publisher")?.takeIf { it.isNotBlank() },
        )
    }

    private fun buscarEntrada(indice: Map<String, Map<String, String>>, claves: List<String>): Map<String, String>? {
        val todas = claves.mapNotNull { indice[it.lowercase()] }
        return todas.firstOrNull { existe(raiz, it) } ?: todas.firstOrNull()
    }

    /**
     * La ficha de la carpeta manda; lo que le falte (campo vacío, o año 1970, que es «sin fecha» en
     * EmulationStation) se toma de la ficha de la APK.
     */
    private fun juntar(carpeta: Map<String, String>?, apk: Map<String, String>?): Map<String, String>? {
        if (carpeta == null || apk == null) return carpeta ?: apk
        val vale = carpeta.filter { (k, v) ->
            v.isNotBlank() && !(k == "releasedate" && anio(v) == null) && !(k == "name" && esNombreDeFichero(carpeta))
        }
        return apk + vale
    }

    /**
     * El nombre de la ficha es solo el de su fichero («sq2» para ./sq2.scummvm, «tentacle»): no es un
     * título, así que si la ficha de la APK tiene uno, gana ese. D-036.
     */
    private fun esNombreDeFichero(e: Map<String, String>): Boolean {
        val nombre = e["name"]?.trim()?.lowercase() ?: return false
        val fichero = e["path"]?.trim()?.substringAfterLast('/')?.lowercase() ?: return false
        return nombre == fichero || nombre == fichero.substringBefore('.')
    }

    /** Fecha de EmulationStation → año ("1996"); null si no hay o es 1970 («sin fecha»). */
    private fun anio(fecha: String?): String? =
        fecha?.trim()?.take(4)?.takeIf { it.length == 4 && it.all(Char::isDigit) && it != "1970" }

    /** Fecha de EmulationStation ("20231105T203011", hora local) → milisegundos; 0 si no hay. */
    private fun fechaES(texto: String?): Long {
        val t = texto?.trim().orEmpty()
        if (t.length < 15 || t.startsWith("1970")) return 0
        return runCatching {
            java.text.SimpleDateFormat("yyyyMMdd'T'HHmmss", java.util.Locale.ROOT).parse(t.take(15))?.time ?: 0
        }.getOrDefault(0)
    }

    /**
     * Fichero del medio: primero <clave>.<ext> en la carpeta de capturas del usuario; luego el que
     * indica gamelist.xml; si no, snaps/<clave>.<ext> en la carpeta de juegos o en la de la app.
     */
    private fun medio(rutaGamelist: String?, claves: List<String>, extensiones: List<String>): File? {
        buscar(medios, claves, extensiones)?.let { return it }
        if (!rutaGamelist.isNullOrBlank()) {
            val f = File(raiz, rutaGamelist.removePrefix("./"))
            if (f.isFile) return f
        }
        return buscar(File(raiz, "snaps"), claves, extensiones) ?: buscar(extra, claves, extensiones)
    }

    private fun buscar(carpeta: File?, claves: List<String>, extensiones: List<String>): File? {
        if (carpeta == null) return null
        for (clave in claves) for (ext in extensiones) {
            val f = File(carpeta, "$clave.$ext")
            if (f.isFile) return f
        }
        return null
    }

    companion object {
        /** Formatos que se reconocen (D-023). Se recomiendan PNG o JPG y MP4. */
        val EXT_IMAGEN = listOf("png", "jpg", "jpeg", "webp")
        val EXT_VIDEO = listOf("mp4", "webm", "mkv")

        private val CAMPOS_FICHERO = listOf("path", "image", "video", "thumbnail_", "thumbnail", "marquee", "titleshot")

        fun vacia(raiz: File, extra: File? = null) = Gamelist(raiz, emptyMap(), extra = extra)

        /** Ruta en los assets del gamelist que lleva la APK (D-022). */
        const val EN_APK = "bigwhoop/gamelist.xml"

        /**
         * Lee el gamelist.xml de la carpeta de juegos. [delApk] abre el que lleva la APK: sus fichas
         * valen para los juegos que no estén en el de la carpeta (o si la carpeta no tiene).
         */
        fun leer(raiz: File, extra: File? = null, medios: File? = null, delApk: (() -> java.io.InputStream)? = null): Gamelist {
            val fichero = File(raiz, "gamelist.xml")
            val indice = mutableMapOf<String, Map<String, String>>()
            if (fichero.isFile) indexar(primeroLasQueExisten(raiz, entradas { fichero.inputStream() }), indice)
            val indiceApk = mutableMapOf<String, Map<String, String>>()
            if (delApk != null) indexar(primeroLasQueExisten(raiz, entradas(delApk)), indiceApk)
            return Gamelist(raiz, indice, porClaveApk = indiceApk, extra = extra, medios = medios)
        }

        /**
         * Al confirmar la carpeta de juegos: si no tiene gamelist.xml, se copia el de la APK. Si ya
         * tiene uno, no se toca (puede ser el del usuario o el de ES-DE). True si lo ha copiado.
         */
        fun copiarDeApk(raiz: File, delApk: () -> java.io.InputStream): Boolean {
            val destino = File(raiz, "gamelist.xml")
            if (destino.exists()) return false
            val tmp = File(raiz, "gamelist.xml.bigwhoop.tmp")
            return runCatching {
                delApk().use { e -> tmp.outputStream().use { e.copyTo(it) } }
                if (!tmp.renameTo(destino)) { tmp.copyTo(destino); tmp.delete() }
                true
            }.onFailure { tmp.delete() }.getOrDefault(false)
        }

        /**
         * Las fichas cuya carpeta de juego existe van antes. Si dos fichas tienen el mismo nombre de
         * fichero (p. ej. `kq1sci.scummvm` en una carpeta vieja y en la actual), gana la de la carpeta
         * que existe; si no, una ficha vieja daba al juego su nombre («kq1sci»). D-033.
         */
        fun primeroLasQueExisten(raiz: File, entradas: List<Map<String, String>>): List<Map<String, String>> =
            entradas.sortedByDescending { e ->
                val ruta = rutaJuego(e)
                when {
                    ruta == null -> 0
                    File(raiz, ruta).exists() -> 2
                    File(raiz, ruta).parentFile?.isDirectory == true -> 1
                    else -> 0
                }
            }

        private fun rutaJuego(e: Map<String, String>): String? =
            e["path"]?.trim()?.removePrefix("./")?.takeIf { it.isNotEmpty() }

        /** El fichero o carpeta del juego que indica la ficha está en la carpeta de juegos. */
        private fun existe(raiz: File, e: Map<String, String>): Boolean =
            rutaJuego(e)?.let { File(raiz, it).exists() } == true

        /**
         * Indexa por el nombre de fichero de la ruta y los medios y, si el juego está en una
         * subcarpeta, también por esa carpeta ("./Space_Quest_2/sq2-amiga.scummvm" → "space_quest_2"):
         * así se encuentra aunque el fichero se llame distinto que el ID del juego. D-036.
         */
        private fun indexar(entradas: List<Map<String, String>>, indice: MutableMap<String, Map<String, String>>) {
            for (e in entradas) {
                for (c in CAMPOS_FICHERO) {
                    val clave = e[c]?.substringAfterLast('/')?.substringBefore('.')?.lowercase()
                    if (!clave.isNullOrBlank()) indice.putIfAbsent(clave, e)
                }
                val carpeta = rutaJuego(e)?.takeIf { '/' in it }?.substringBefore('/')?.lowercase()
                if (!carpeta.isNullOrBlank()) indice.putIfAbsent(carpeta, e)
            }
        }

        private fun entradas(abrir: () -> java.io.InputStream): List<Map<String, String>> {
            val entradas = mutableListOf<Map<String, String>>()
            runCatching {
                abrir().buffered().use { entrada ->
                    val p = Xml.newPullParser()
                    p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                    p.setInput(entrada, null)
                    var juego: MutableMap<String, String>? = null
                    var campo: String? = null
                    while (p.next() != XmlPullParser.END_DOCUMENT) {
                        when (p.eventType) {
                            XmlPullParser.START_TAG -> when {
                                p.name == "game" -> juego = mutableMapOf()
                                juego != null -> campo = p.name
                            }
                            XmlPullParser.TEXT -> if (juego != null && campo != null) {
                                juego[campo] = (juego[campo].orEmpty() + p.text)
                            }
                            XmlPullParser.END_TAG -> when (p.name) {
                                "game" -> { juego?.let { entradas += it }; juego = null }
                                else -> campo = null
                            }
                        }
                    }
                }
            }
            return entradas
        }
    }
}

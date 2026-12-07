package com.bigwhoop.launcher.datos

import android.content.Context
import android.util.Log
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.Normalizer
import java.util.Locale

/**
 * Empareja títulos de ScummVM con las imágenes de libretro-thumbnails (repositorio público
 * libretro-thumbnails/ScummVM). Lógica pura, sin red: la usa [Escrapeador].
 *
 * Sus ficheros se llaman como el juego, con etiquetas entre paréntesis y «_» donde había
 * caracteres no válidos: "Monkey Island 2_ LeChuck's Revenge (DOS).png",
 * "Legend of Kyrandia, The.png". Se comparan sin etiquetas, sin «the»/«and» y sin signos.
 */
object Libretro {
    const val REPO = "libretro-thumbnails/ScummVM"
    const val ARBOL = "https://api.github.com/repos/$REPO/git/trees/master?recursive=1"

    /** Capturas del juego y, si no hay, la pantalla de título. */
    val CARPETAS = listOf("Named_Snaps", "Named_Titles")

    fun normalizar(titulo: String): String {
        val sinEtiquetas = titulo.split(Regex(" ?[(\\[]"), limit = 2)[0]
        val s = Normalizer.normalize(sinEtiquetas.replace('_', ' ').lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
        return s.split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() && it != "the" && it != "and" }.joinToString(" ")
    }

    /** Nombres (sin «.png») de los ficheros de [carpeta] en el árbol JSON que da la API de GitHub. */
    fun nombres(arbolJson: String, carpeta: String): List<String> {
        val re = Regex("\"path\"\\s*:\\s*\"" + Regex.escape("$carpeta/") + "((?:[^\"\\\\]|\\\\.)*?)\\.png\"")
        return re.findAll(arbolJson).map { desescapar(it.groupValues[1]) }.toList()
    }

    private fun desescapar(s: String): String {
        if ('\\' !in s) return s
        val sb = StringBuilder()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '\\' && i + 1 < s.length) {
                val n = s[i + 1]
                if (n == 'u' && i + 5 < s.length) {
                    sb.append(s.substring(i + 2, i + 6).toInt(16).toChar()); i += 6; continue
                }
                sb.append(if (n == 'n') '\n' else n); i += 2; continue
            }
            sb.append(c); i++
        }
        return sb.toString()
    }

    /** Índice título normalizado → fichero; entre varios, el genérico (sin etiquetas) o el más corto. */
    fun indice(nombres: List<String>): Map<String, String> =
        nombres.groupBy { normalizar(it) }
            .filterKeys { it.isNotEmpty() }
            .mapValues { (_, l) -> l.minWith(compareBy<String>({ '(' in it }, { it.length }, { it })) }

    fun buscar(indice: Map<String, String>, titulos: List<String>): String? =
        titulos.asSequence().filter { it.isNotBlank() }.map(::normalizar).firstNotNullOfOrNull { indice[it] }

    fun url(carpeta: String, nombre: String): String =
        "https://raw.githubusercontent.com/$REPO/master/$carpeta/" +
            URLEncoder.encode("$nombre.png", "UTF-8").replace("+", "%20")
}

/**
 * Descarga las capturas que faltan (D-011). Para cada juego sin imagen busca su nombre de ScummVM
 * en libretro-thumbnails y la guarda como snaps/<gameid>.png en la carpeta de juegos (o, si no se
 * puede escribir ahí, en la carpeta snaps de la app). Nunca sobrescribe ni borra imágenes.
 * Un juego sin imagen en el repositorio no se vuelve a buscar hasta pasada una semana.
 */
class Escrapeador(private val contexto: Context) {

    data class Resultado(val buscados: Int, val descargadas: Int, val sinImagen: Int, val error: String?)

    private val prefs = contexto.getSharedPreferences("escrapeador", Context.MODE_PRIVATE)

    /** Juegos (uno por gameid) sin captura que no se han buscado en la última semana. */
    fun pendientes(juegos: List<Juego>): List<Juego> {
        val ahora = System.currentTimeMillis()
        return juegos.filter { it.ficha?.captura == null }
            .distinctBy { it.gameId }
            .filter { ahora - prefs.getLong(it.gameId, 0) > UNA_SEMANA }
    }

    /** Bloquea mientras descarga: llamar fuera del hilo principal. */
    fun descargar(juegos: List<Juego>, snaps: File): Resultado {
        if (juegos.isEmpty()) return Resultado(0, 0, 0, null)
        val arbol = runCatching { leer(Libretro.ARBOL).toString(Charsets.UTF_8) }
            .getOrElse { return Resultado(juegos.size, 0, 0, it.message ?: it.javaClass.simpleName) }
        val indices = Libretro.CARPETAS.associateWith { Libretro.indice(Libretro.nombres(arbol, it)) }
        if (indices.values.all { it.isEmpty() }) return Resultado(juegos.size, 0, 0, "lista vacía")

        var descargadas = 0
        var sinImagen = 0
        val ahora = System.currentTimeMillis()
        val apuntar = prefs.edit()
        for (j in juegos) {
            val titulos = listOf(j.nombreScummVM, j.titulo, j.ficha?.nombre.orEmpty())
            val encontrado = Libretro.CARPETAS.firstNotNullOfOrNull { c ->
                Libretro.buscar(indices.getValue(c), titulos)?.let { c to it }
            }
            if (encontrado == null) {
                sinImagen++
                apuntar.putLong(j.gameId, ahora)
                continue
            }
            // Un fallo de red no se apunta: se reintenta la próxima vez.
            val png = runCatching { leer(Libretro.url(encontrado.first, encontrado.second)) }
                .onFailure { Log.w(LOG, "No se ha podido descargar ${encontrado.second}", it) }
                .getOrNull() ?: continue
            if (!esPng(png)) continue
            if (guardar(png, snaps, "${j.gameId}.png")) {
                descargadas++
                apuntar.putLong(j.gameId, ahora)
            }
        }
        apuntar.apply()
        Log.i(LOG, "Imágenes: ${juegos.size} buscadas, $descargadas descargadas, $sinImagen sin imagen")
        return Resultado(juegos.size, descargadas, sinImagen, null)
    }

    private fun guardar(png: ByteArray, snaps: File, nombre: String): Boolean {
        for (carpeta in listOf(snaps, carpetaPropia(contexto))) {
            val destino = File(carpeta, nombre)
            if (destino.exists()) return true
            val parcial = File(carpeta, "$nombre.descargando")
            val hecho = runCatching {
                carpeta.mkdirs()
                parcial.writeBytes(png)
                parcial.renameTo(destino)
            }.getOrDefault(false)
            if (hecho) return true
            // Solo se quita el fichero a medias que acaba de crear esta misma descarga.
            runCatching { if (parcial.exists()) parcial.delete() }
        }
        return false
    }

    private fun leer(url: String): ByteArray {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 10_000
            c.readTimeout = 30_000
            c.setRequestProperty("User-Agent", "BigWhoop-launcher")
            if (c.responseCode != HttpURLConnection.HTTP_OK) throw IOException("HTTP ${c.responseCode}")
            return c.inputStream.use { it.readBytes() }
        } finally {
            c.disconnect()
        }
    }

    private fun esPng(b: ByteArray) =
        b.size > 8 && b[0] == 0x89.toByte() && b[1] == 'P'.code.toByte() && b[2] == 'N'.code.toByte() && b[3] == 'G'.code.toByte()

    companion object {
        private const val LOG = "BigWhoop"
        private const val UNA_SEMANA = 7L * 24 * 60 * 60 * 1000

        /** Imágenes descargadas que no se pudieron guardar en la carpeta de juegos. */
        fun carpetaPropia(contexto: Context) = File(contexto.filesDir, "snaps")
    }
}

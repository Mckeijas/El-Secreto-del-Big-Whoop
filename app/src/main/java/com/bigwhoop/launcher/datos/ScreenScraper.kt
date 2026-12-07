package com.bigwhoop.launcher.datos

import android.content.Context
import android.util.Log
import com.bigwhoop.launcher.BuildConfig
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * API v2 de ScreenScraper (D-020), sin red: URLs, lectura de respuestas y elección del juego.
 *
 * Toda llamada lleva las credenciales de desarrollador del programa (devid, devpassword y softname,
 * que se piden en el foro de ScreenScraper y se meten en la APK al compilar desde
 * screenscraper.properties) y, si el usuario la ha puesto, su cuenta (ssid, sspassword), que da más
 * cupo diario. Solo se puede usar en programas gratuitos.
 */
object ScreenScraper {
    const val API = "https://api.screenscraper.fr/api2"
    /** Sistema «ScummVM» en ScreenScraper. */
    const val SISTEMA_SCUMMVM = 123

    /** Tipos de vídeo, del preferido al último: el normalizado pesa menos. */
    val TIPOS_VIDEO = listOf("video-normalized", "video")

    data class Credenciales(
        val devId: String,
        val devPassword: String,
        val softname: String,
        val usuario: String = "",
        val contrasena: String = "",
    ) {
        val hayDesarrollador get() = devId.isNotBlank() && devPassword.isNotBlank()
    }

    /** Imágenes fijas, de la preferida a la última: captura de pantalla y, si no, la del título. */
    val TIPOS_FOTO = listOf("ss", "sstitle")

    /** Un juego de la respuesta: sus nombres y las URL de su vídeo y su captura (null si no tiene). */
    data class Candidato(val id: String, val nombres: List<String>, val video: String?, val foto: String? = null)

    private fun c(s: String) = URLEncoder.encode(s, "UTF-8")

    private fun base(cr: Credenciales) = buildString {
        append("devid=").append(c(cr.devId))
        append("&devpassword=").append(c(cr.devPassword))
        append("&softname=").append(c(cr.softname))
        append("&output=json")
        if (cr.usuario.isNotBlank()) {
            append("&ssid=").append(c(cr.usuario))
            append("&sspassword=").append(c(cr.contrasena))
        }
    }

    /** Búsqueda por nombre en el sistema ScummVM (hasta 30 juegos, del más probable al menos). */
    fun urlBusqueda(cr: Credenciales, nombre: String) =
        "$API/jeuRecherche.php?${base(cr)}&systemeid=$SISTEMA_SCUMMVM&recherche=${c(nombre)}"

    /** Datos de la cuenta del usuario: sirve para comprobar que usuario y contraseña valen. */
    fun urlUsuario(cr: Credenciales) = "$API/ssuserInfos.php?${base(cr)}"

    /** Lee la respuesta de jeuRecherche.php. */
    fun candidatos(json: String): List<Candidato> {
        val respuesta = JSONObject(json).optJSONObject("response") ?: return emptyList()
        val jeux = respuesta.optJSONArray("jeux") ?: respuesta.optJSONObject("jeu")?.let { JSONArray().put(it) } ?: return emptyList()
        return (0 until jeux.length()).mapNotNull { i ->
            val j = jeux.optJSONObject(i) ?: return@mapNotNull null
            val id = j.optString("id")
            if (id.isBlank()) return@mapNotNull null // «juego vacío» cuando no encuentra nada
            Candidato(id, nombres(j), medio(j, TIPOS_VIDEO), medio(j, TIPOS_FOTO))
        }
    }

    private fun nombres(j: JSONObject): List<String> {
        val noms = j.optJSONArray("noms") ?: return listOfNotNull(j.optString("nom").takeIf { it.isNotBlank() })
        return (0 until noms.length()).mapNotNull { i ->
            when (val n = noms.opt(i)) {
                is JSONObject -> n.optString("text").takeIf { it.isNotBlank() }
                is String -> n.takeIf { it.isNotBlank() }
                else -> null
            }
        }
    }

    private fun medio(j: JSONObject, tipos: List<String>): String? {
        val medias = j.optJSONArray("medias") ?: return null
        val lista = (0 until medias.length()).mapNotNull { medias.optJSONObject(it) }
        return tipos.firstNotNullOfOrNull { tipo ->
            lista.firstOrNull { it.optString("type") == tipo && it.optString("url").isNotBlank() }?.optString("url")
        }
    }

    /**
     * El candidato que es el juego: alguno de sus nombres coincide con alguno de [titulos]
     * (sin etiquetas, «the», mayúsculas ni signos). No se acepta el primero «porque sí»: un vídeo
     * de otro juego es peor que ninguno.
     */
    fun elegir(candidatos: List<Candidato>, titulos: List<String>): Candidato? {
        val buscados = titulos.filter { it.isNotBlank() }.map(Libretro::normalizar).filter { it.isNotEmpty() }.toSet()
        return candidatos.firstOrNull { cand -> cand.nombres.any { Libretro.normalizar(it) in buscados } }
    }

    /** Texto para la búsqueda: el nombre sin etiquetas entre paréntesis ni subtítulo tras «:». */
    fun textoBusqueda(titulo: String): String =
        titulo.split(Regex(" ?[(\\[]"), limit = 2)[0].trim()

    /** ¿Empieza como un MP4 (caja «ftyp»)? */
    fun esMp4(cabecera: ByteArray) =
        cabecera.size >= 8 && String(cabecera, 4, 4, Charsets.ISO_8859_1) == "ftyp"

    /** Extensión de una imagen por su cabecera («png» o «jpg»), o null si no es ninguna de las dos. */
    fun extensionImagen(cabecera: ByteArray): String? = when {
        cabecera.size >= 4 && cabecera[0] == 0x89.toByte() && String(cabecera, 1, 3, Charsets.ISO_8859_1) == "PNG" -> "png"
        cabecera.size >= 3 && cabecera[0] == 0xFF.toByte() && cabecera[1] == 0xD8.toByte() && cabecera[2] == 0xFF.toByte() -> "jpg"
        else -> null
    }

    /** Errores de la API que obligan a parar (credenciales, cupo, API cerrada). */
    fun motivoParada(codigo: Int): String? = when (codigo) {
        401 -> "ScreenScraper está cerrado ahora para no socios (servidor saturado). Prueba más tarde."
        403 -> "ScreenScraper no acepta las credenciales de desarrollador (screenscraper.properties)."
        423 -> "La API de ScreenScraper está cerrada ahora mismo."
        426 -> "ScreenScraper no acepta esta versión del programa."
        429 -> "Demasiadas peticiones a la vez: ScreenScraper pide ir más despacio."
        430 -> "Se ha acabado el cupo diario de ScreenScraper. Mañana se sigue."
        431 -> "Demasiadas búsquedas sin resultado hoy. Mañana se sigue."
        else -> null
    }
}

/**
 * Descarga los vídeos que faltan desde ScreenScraper (D-020) y los guarda como snaps/<gameid>.mp4
 * en la carpeta de juegos (o, si no se puede escribir ahí, en la carpeta snaps de la app), que es
 * donde el launcher ya busca los vídeos. Nunca sobrescribe ni borra un vídeo. Va de uno en uno
 * (un solo hilo, como pide ScreenScraper) y se para ante un error de cupo o de credenciales.
 * Un juego que no está en ScreenScraper, o no tiene vídeo, no se vuelve a buscar en una semana.
 */
class DescargaVideos(private val contexto: Context) {

    data class Resultado(val buscados: Int, val descargados: Int, val sinVideo: Int, val parada: String?)

    private val prefs = contexto.getSharedPreferences("screenscraper", Context.MODE_PRIVATE)

    /** Cuenta del usuario (opcional), guardada en los datos privados de la app. */
    var usuario: String
        get() = prefs.getString(USUARIO, "").orEmpty()
        set(v) = prefs.edit().putString(USUARIO, v.trim()).apply()
    var contrasena: String
        get() = prefs.getString(CONTRASENA, "").orEmpty()
        set(v) = prefs.edit().putString(CONTRASENA, v).apply()

    fun credenciales() = ScreenScraper.Credenciales(
        devId = BuildConfig.SS_DEVID,
        devPassword = BuildConfig.SS_DEVPASSWORD,
        softname = BuildConfig.SS_SOFTNAME,
        usuario = usuario,
        contrasena = contrasena,
    )

    /** Juegos (uno por gameid) sin vídeo o sin captura que no se han buscado en la última semana. */
    fun pendientes(juegos: List<Juego>): List<Juego> {
        val ahora = System.currentTimeMillis()
        return juegos.filter { it.ficha?.video == null || it.ficha.captura == null }
            .distinctBy { it.gameId }
            .filter { ahora - prefs.getLong(INTENTO + it.gameId, 0) > UNA_SEMANA }
    }

    /** Comprueba la cuenta: null si vale, o el motivo por el que no. Bloquea: fuera del hilo principal. */
    fun comprobarCuenta(): String? {
        val cr = credenciales()
        if (!cr.hayDesarrollador) return SIN_DESARROLLADOR
        return runCatching { pedir(ScreenScraper.urlUsuario(cr)); null }
            .getOrElse { (it as? ErrorApi)?.motivo ?: "No se ha podido conectar con ScreenScraper." }
    }

    /**
     * Bloquea mientras descarga: llamar fuera del hilo principal. [progreso] recibe cuántos van y
     * cuántos hay.
     */
    fun descargar(juegos: List<Juego>, snaps: File, progreso: (Int, Int) -> Unit = { _, _ -> }): Resultado {
        val cr = credenciales()
        if (!cr.hayDesarrollador) return Resultado(0, 0, 0, SIN_DESARROLLADOR)
        var descargados = 0
        var sinVideo = 0
        var parada: String? = null
        val ahora = System.currentTimeMillis()
        for ((n, j) in juegos.withIndex()) {
            progreso(n, juegos.size)
            val titulos = listOf(j.nombreScummVM, j.titulo, j.ficha?.nombre.orEmpty()).filter { it.isNotBlank() }.distinct()
            try {
                var elegido: ScreenScraper.Candidato? = null
                for (t in titulos.map(ScreenScraper::textoBusqueda).distinct()) {
                    val respuesta = pedir(ScreenScraper.urlBusqueda(cr, t)).toString(Charsets.UTF_8)
                    elegido = ScreenScraper.elegir(ScreenScraper.candidatos(respuesta), titulos)
                    if (elegido != null) break
                }
                val faltaVideo = j.ficha?.video == null
                val faltaFoto = j.ficha?.captura == null
                // Foto fija: si el juego no tiene captura, se baja la de ScreenScraper (aunque luego
                // tenga vídeo, es lo que se ve mientras el vídeo no empieza).
                val foto = elegido?.foto?.takeIf { faltaFoto }?.let { guardar(it, snaps, j.gameId, ::extensionDeImagen) } ?: false
                val url = elegido?.video?.takeIf { faltaVideo }
                val video = url != null && guardar(url, snaps, j.gameId, ::extensionDeVideo)
                if (video || foto) descargados++
                if (faltaVideo && url == null) sinVideo++
                // Se apunta el intento salvo si el vídeo existía y no se ha podido guardar (se reintenta).
                if (url == null || video) prefs.edit().putLong(INTENTO + j.gameId, ahora).apply()
            } catch (e: ErrorApi) {
                if (e.motivo != null) { parada = e.motivo; break }
                // 404 y similares: este juego no está; se apunta para no repetir la búsqueda
                sinVideo++
                prefs.edit().putLong(INTENTO + j.gameId, ahora).apply()
            } catch (e: IOException) {
                // Fallo de red: no se apunta, se reintenta la próxima vez
                Log.w(LOG, "ScreenScraper: fallo con ${j.gameId}", e)
            }
        }
        progreso(juegos.size, juegos.size)
        Log.i(LOG, "Vídeos: ${juegos.size} buscados, $descargados descargados, $sinVideo sin vídeo, parada: $parada")
        return Resultado(juegos.size, descargados, sinVideo, parada)
    }

    private fun extensionDeVideo(cabecera: ByteArray) = if (ScreenScraper.esMp4(cabecera)) "mp4" else null
    private fun extensionDeImagen(cabecera: ByteArray) = ScreenScraper.extensionImagen(cabecera)

    /**
     * Descarga a un fichero «.descargando» y lo renombra a <base>.<extensión> solo si está entero y
     * [extension] reconoce su cabecera (MP4 para vídeos, PNG o JPG para fotos). Nunca sobrescribe.
     */
    private fun guardar(url: String, snaps: File, base: String, extension: (ByteArray) -> String?): Boolean {
        for (carpeta in listOf(snaps, Escrapeador.carpetaPropia(contexto))) {
            val parcial = File(carpeta, "$base.descargando")
            val hecho = try {
                carpeta.mkdirs()
                conectar(url) { c ->
                    c.inputStream.use { entrada -> parcial.outputStream().use { entrada.copyTo(it) } }
                }
                val cabecera = ByteArray(8)
                parcial.inputStream().use { it.read(cabecera) }
                val ext = extension(cabecera)
                val destino = ext?.let { File(carpeta, "$base.$it") }
                when {
                    destino == null -> false
                    destino.exists() -> true // ya estaba: no se toca, y abajo se quita el parcial
                    else -> parcial.renameTo(destino)
                }
            } catch (e: ErrorApi) {
                runCatching { if (parcial.exists()) parcial.delete() }
                throw e
            } catch (e: IOException) {
                Log.w(LOG, "No se ha podido guardar $base en $carpeta", e)
                false
            }
            // Solo se quita el fichero a medias que acaba de crear esta misma descarga.
            runCatching { if (parcial.exists()) parcial.delete() }
            if (hecho) return true
        }
        return false
    }

    private fun pedir(url: String): ByteArray = conectar(url) { c -> c.inputStream.use { it.readBytes() } }

    private fun <T> conectar(url: String, leer: (HttpURLConnection) -> T): T {
        val c = URL(url).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 15_000
            c.readTimeout = 60_000
            c.setRequestProperty("User-Agent", "BigWhoop-launcher")
            val codigo = c.responseCode
            if (codigo != HttpURLConnection.HTTP_OK) throw ErrorApi(codigo, ScreenScraper.motivoParada(codigo))
            return leer(c)
        } finally {
            c.disconnect()
        }
    }

    /** Respuesta de error de la API; [motivo] no es null si hay que dejar de pedir. */
    private class ErrorApi(val codigo: Int, val motivo: String?) : IOException("HTTP $codigo")

    companion object {
        private const val LOG = "BigWhoop"
        private const val USUARIO = "usuario"
        private const val CONTRASENA = "contrasena"
        private const val INTENTO = "intento_"
        private const val UNA_SEMANA = 7L * 24 * 60 * 60 * 1000
        const val SIN_DESARROLLADOR =
            "Faltan las credenciales de desarrollador de ScreenScraper (screenscraper.properties al compilar)."
    }
}

package com.bigwhoop.launcher.datos

import java.io.File
import java.text.Normalizer

/**
 * Guías, soluciones y manuales de un juego, para «Pistas» en el menú de pausa.
 *
 * Genérico para cualquier juego importado; se buscan en tres sitios:
 * 1. La carpeta del juego (y sus subcarpetas, hasta [PROFUNDIDAD]): ficheros .pdf, .htm(l), .txt,
 *    .md, .docx, .rtf o imágenes. Un .txt o una imagen solo cuentan si su nombre dice qué son (guía,
 *    solución, manual, códigos…): muchos juegos traen .txt de datos e imágenes sueltas.
 * 2. `<carpeta de juegos>/guias/`: un fichero o una subcarpeta con el nombre del ID del juego
 *    (`monkey.pdf`, `monkey/…`), de su entrada en scummvm.ini o de su carpeta. Ahí el usuario pone
 *    las suyas sin tocar las de los juegos.
 * 3. Las que vengan dentro de la APK (`assets/guias/<id>/`), solo con permiso de sus autores (D-016).
 *
 * Primero van las guías y soluciones, luego los manuales y al final lo demás (léeme…).
 */
object Guias {

    /** WORD (.docx), RTF e IMAGEN se leen pasándolos a HTML ([Documentos], D-041). */
    enum class Tipo { PDF, HTML, TEXTO, WORD, RTF, IMAGEN }
    enum class Clase { GUIA, MANUAL, OTRO }

    data class Guia(
        /** Nombre que se enseña: el del fichero sin extensión. */
        val nombre: String,
        val tipo: Tipo,
        val clase: Clase,
        /** Fichero en disco, o ruta dentro de assets si [enApk]. */
        val ruta: String,
        val enApk: Boolean = false,
    )

    /** Carpeta de guías del usuario dentro de la carpeta de juegos; no cuenta como juego. */
    const val CARPETA_USUARIO = "guias"
    const val CARPETA_APK = "guias"
    private const val PROFUNDIDAD = 2
    private const val TAMANO_MAX = 200L * 1024 * 1024

    private val PALABRAS_GUIA = listOf(
        "guia", "guide", "walkthrough", "walktrough", "solucion", "solution", "soluc", "pista", "hint",
        "claves", "trucos", "cheat", "faq", "tutorial", "ayuda", "help",
        // Códigos y respuestas de la protección anticopia de la época
        "codigo", "code", "contrasena", "password", "proteccion", "protection", "respuesta", "answer",
    )
    private val PALABRAS_MANUAL = listOf("manual", "reference", "referencia", "instruc", "docs", "libro", "book")
    private val PALABRAS_OTRO = listOf("leeme", "readme", "lisezmoi", "liesmich", "info")

    fun tipo(nombre: String): Tipo? = when (nombre.substringAfterLast('.', "").lowercase()) {
        "pdf" -> Tipo.PDF
        "htm", "html" -> Tipo.HTML
        "txt", "md" -> Tipo.TEXTO
        "docx" -> Tipo.WORD
        "rtf" -> Tipo.RTF
        "png", "jpg", "jpeg", "gif", "bmp", "webp" -> Tipo.IMAGEN
        else -> null
    }

    /**
     * Qué es un fichero según su nombre (y su carpeta); null si un .txt o una imagen no dicen qué
     * son: muchos juegos traen .txt de datos e imágenes que no son guías.
     */
    fun clase(nombre: String, carpeta: String = ""): Clase? {
        val n = normalizar(nombre.substringBeforeLast('.'))
        val c = normalizar(carpeta)
        val t = tipo(nombre) ?: return null
        return when {
            PALABRAS_GUIA.any { it in n } -> Clase.GUIA
            PALABRAS_MANUAL.any { it in n } -> Clase.MANUAL
            PALABRAS_OTRO.any { it in n } -> Clase.OTRO
            t != Tipo.TEXTO && t != Tipo.IMAGEN -> if (PALABRAS_MANUAL.any { it in c }) Clase.MANUAL else Clase.OTRO
            else -> null
        }
    }

    /**
     * Todas las guías del juego. [nombres] son los nombres por los que se le conoce: ID de ScummVM,
     * entrada de scummvm.ini, carpeta. [enApk] son las rutas de assets/guias/ (ver [delApk]).
     */
    fun buscar(carpetaJuego: File?, carpetaJuegos: File?, nombres: List<String>, enApk: List<String> = emptyList()): List<Guia> {
        val lista = mutableListOf<Guia>()
        val vistos = HashSet<String>()
        fun anadir(g: Guia) { if (vistos.add(g.ruta)) lista.add(g) }

        if (carpetaJuego != null && carpetaJuego.isDirectory) {
            carpetaJuego.walkTopDown().maxDepth(PROFUNDIDAD).filter { it.isFile && it.length() in 1..TAMANO_MAX }.forEach { f ->
                val t = tipo(f.name) ?: return@forEach
                val c = clase(f.name, f.parentFile?.name.orEmpty()) ?: return@forEach
                anadir(Guia(f.nameWithoutExtension, t, c, f.path))
            }
        }

        val claves = nombres.filter { it.isNotBlank() }.map(::normalizar).toSet()
        val delUsuario = carpetaJuegos?.let { File(it, CARPETA_USUARIO) }
        if (delUsuario != null && claves.isNotEmpty()) {
            delUsuario.listFiles().orEmpty().filter { normalizar(it.nameWithoutExtensionSiFichero()) in claves }.forEach { e ->
                val ficheros = if (e.isDirectory) e.walkTopDown().maxDepth(PROFUNDIDAD).filter { it.isFile }.toList() else listOf(e)
                ficheros.forEach { f ->
                    // En guias/ todo es guía salvo que el nombre diga otra cosa.
                    val t = tipo(f.name) ?: return@forEach
                    val c = clase(f.name).takeIf { it == Clase.MANUAL || it == Clase.OTRO } ?: Clase.GUIA
                    anadir(Guia(f.nameWithoutExtension, t, c, f.path))
                }
            }
        }

        enApk.forEach { ruta ->
            val nombre = ruta.substringAfterLast('/')
            val t = tipo(nombre) ?: return@forEach
            val c = clase(nombre).takeIf { it == Clase.MANUAL || it == Clase.OTRO } ?: Clase.GUIA
            anadir(Guia(nombre.substringBeforeLast('.'), t, c, ruta, enApk = true))
        }

        return lista.sortedWith(compareBy<Guia>({ it.clase.ordinal }, { if (it.enApk) 0 else 1 }, { normalizar(it.nombre) }))
    }

    /** Rutas de assets/guias/<nombre>/ para los nombres del juego; [listar] es AssetManager.list. */
    fun delApk(nombres: List<String>, listar: (String) -> Array<String>?): List<String> {
        val carpetas = runCatching { listar(CARPETA_APK) }.getOrNull().orEmpty()
        val claves = nombres.filter { it.isNotBlank() }.map(::normalizar).toSet()
        return carpetas.filter { normalizar(it) in claves }.flatMap { c ->
            runCatching { listar("$CARPETA_APK/$c") }.getOrNull().orEmpty()
                .filter { tipo(it) != null }
                .map { "$CARPETA_APK/$c/$it" }
        }
    }

    private fun File.nameWithoutExtensionSiFichero() = if (isDirectory) name else nameWithoutExtension

    /** Minúsculas, sin tildes y sin nada que no sea letra o número: «Solución» → «solucion». */
    fun normalizar(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase().filter { it.isLetterOrDigit() }

    /**
     * Texto de una guía .txt: UTF-8 si lo es; si no, Windows-1252, que es como vienen casi todas las
     * guías antiguas en español. Los saltos de línea se dejan en «\n».
     */
    fun leerTexto(bytes: ByteArray): String {
        val utf8 = Charsets.UTF_8.newDecoder()
        val texto = runCatching { utf8.decode(java.nio.ByteBuffer.wrap(bytes)).toString() }
            .getOrElse { String(bytes, charset("windows-1252")) }
        return texto.removePrefix("﻿").replace("\r\n", "\n").replace('\r', '\n')
    }
}

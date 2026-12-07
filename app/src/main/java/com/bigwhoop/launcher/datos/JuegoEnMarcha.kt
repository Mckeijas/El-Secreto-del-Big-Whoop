package com.bigwhoop.launcher.datos

import java.io.File

/**
 * Qué juego ha arrancado el launcher, para el menú de pausa (que corre en el proceso de ScummVM y no
 * lo sabe). Se escribe en launcher-menu/juego.txt al jugar y se borra al abrir ScummVM a secas: un
 * juego elegido desde dentro de ScummVM no tiene «Pistas».
 */
object JuegoEnMarcha {

    const val FICHERO = "juego.txt"

    data class Datos(
        val target: String,
        val gameId: String,
        val carpeta: String,
        val coleccion: String,
        /** Otros nombres del juego (variantes, título de ScummVM) para buscar guías. */
        val alias: List<String> = emptyList(),
    ) {
        val nombres get() = (listOf(gameId, target, target.substringBefore('-'), File(carpeta).name) + alias).distinct()
    }

    fun texto(d: Datos): String = buildString {
        appendLine("target=${d.target.unaLinea()}")
        appendLine("gameid=${d.gameId.unaLinea()}")
        appendLine("carpeta=${d.carpeta.unaLinea()}")
        appendLine("coleccion=${d.coleccion.unaLinea()}")
        appendLine("alias=${d.alias.joinToString("|") { it.unaLinea().replace("|", "") }}")
    }

    fun leer(texto: String): Datos? {
        val v = texto.lines().mapNotNull { l -> l.indexOf('=').takeIf { it > 0 }?.let { l.substring(0, it) to l.substring(it + 1) } }.toMap()
        val target = v["target"]?.takeIf { it.isNotBlank() } ?: return null
        return Datos(
            target = target,
            gameId = v["gameid"].orEmpty(),
            carpeta = v["carpeta"].orEmpty(),
            coleccion = v["coleccion"].orEmpty(),
            alias = v["alias"].orEmpty().split('|').filter { it.isNotBlank() },
        )
    }

    fun escribir(carpetaMenu: File, d: Datos) = runCatching {
        carpetaMenu.mkdirs()
        File(carpetaMenu, FICHERO).writeText(texto(d))
    }

    fun borrar(carpetaMenu: File) = runCatching { File(carpetaMenu, FICHERO).delete() }

    fun leer(carpetaMenu: File): Datos? = runCatching { leer(File(carpetaMenu, FICHERO).readText()) }.getOrNull()

    private fun String.unaLinea() = replace('\n', ' ').replace('\r', ' ')
}

package com.bigwhoop.launcher.datos

import java.io.File

/**
 * Lee lo que ScummVM deja en command-output.txt al ejecutar un comando
 * (parche 0002: en Android la salida estándar se pierde).
 */
object SalidaComando {

    data class Partida(val ranura: Int, val descripcion: String)

    fun fichero(dirDatos: File) = File(dirDatos, "command-output.txt")

    /**
     * Partidas de `--list-saves --game=<target>`. Formato de ScummVM:
     * ```
     * Save states for target 'monkey2' (gameid 'scumm:monkey2'):
     *   Slot Description
     *   ---- ----------------------------------
     *   0    Autosave
     *   1    Antes del puente
     * ```
     * Devuelve null si no hay salida o no es de ese juego (p. ej. el comando no llegó a ejecutarse).
     */
    fun partidas(texto: String, target: String): List<Partida>? {
        val lineas = texto.lines()
        if (lineas.any { it.startsWith("There are no save states for target '$target'") }) return emptyList()
        val inicio = lineas.indexOfFirst { it.startsWith("Save states for target '$target'") }
        if (inicio < 0) return null
        val partidas = mutableListOf<Partida>()
        for (l in lineas.drop(inicio + 3)) {
            val m = FILA.matchEntire(l) ?: break
            partidas += Partida(m.groupValues[1].toInt(), m.groupValues[2].trim())
        }
        return partidas
    }

    /** Número de juegos añadidos por `--add` ("Added 12 games"); null si no hay salida. */
    fun juegosAnadidos(texto: String): Int? =
        Regex("""^Added (\d+) games""", RegexOption.MULTILINE).find(texto)?.groupValues?.get(1)?.toIntOrNull()

    private val FILA = Regex("""^\s{2}(-?\d+)\s+(.*)$""")
}

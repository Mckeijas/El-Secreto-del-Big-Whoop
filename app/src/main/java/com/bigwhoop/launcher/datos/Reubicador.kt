package com.bigwhoop.launcher.datos

import java.io.File

/**
 * Al elegir una carpeta de juegos nueva, pone al día scummvm.ini.
 *
 * ScummVM, al buscar juegos, se salta los que ya tienen entrada con el mismo nombre («already
 * added»), aunque estén en otra carpeta. Si los juegos se han movido (del disco USB a la SD, por
 * ejemplo), no aparecerían nunca. Por eso, para cada entrada que apunta fuera de la carpeta nueva:
 * - si en la carpeta nueva hay una subcarpeta con el mismo nombre, se cambia la ruta a esa
 *   (se conservan los ajustes del juego);
 * - si no, se quita la entrada; la búsqueda la volverá a crear si el juego está.
 * Las partidas guardadas no se tocan: van por el nombre de la entrada, que no cambia.
 *
 * Solo se debe usar con ScummVM parado (ver EditorIni).
 */
object Reubicador {

    data class Resultado(val movidos: Int, val quitados: Int)

    private val SECCIONES_GLOBALES = setOf("scummvm", "cloud", "keymapper")

    fun reubicar(ini: File, carpeta: File): Resultado {
        if (!ini.isFile) return Resultado(0, 0)
        val editor = EditorIni(ini)
        val raiz = carpeta.absolutePath.trimEnd('/')
        var movidos = 0
        var quitados = 0
        for (s in editor.secciones()) {
            if (s.lowercase() in SECCIONES_GLOBALES) continue
            if (editor.leer(s, "gameid").isNullOrEmpty()) continue
            val ruta = editor.leer(s, "path").orEmpty().trimEnd('/')
            if (ruta.isEmpty() || ruta == raiz || ruta.startsWith("$raiz/")) continue
            // El nombre puede venir en Punycode (tildes, eñes): se busca la carpeta con su nombre real.
            val nueva = File(carpeta, Punycode.nombre(File(ruta).name))
            if (nueva.isDirectory) {
                // Se reescribe la sección entera: ScummVM a veces la repite y hay que juntar las copias.
                val valores = editor.valores(s)
                valores["path"] = nueva.absolutePath
                editor.quitarSeccion(s)
                valores.forEach { (k, v) -> editor.poner(s, k, v) }
                movidos++
            } else {
                editor.quitarSeccion(s)
                quitados++
            }
        }
        if (movidos + quitados > 0) editor.guardar()
        return Resultado(movidos, quitados)
    }
}

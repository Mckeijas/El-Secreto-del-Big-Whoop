package com.bigwhoop.launcher.datos

import java.io.File

/**
 * Lector mínimo de scummvm.ini. Solo lee; quien escribe el fichero es ScummVM.
 * Devuelve las secciones de juegos (las que tienen "gameid"), con sus claves en minúsculas.
 */
object IniScummVM {

    data class Target(val nombre: String, val valores: Map<String, String>) {
        operator fun get(clave: String): String = valores[clave].orEmpty()
    }

    fun leer(fichero: File): List<Target> {
        if (!fichero.isFile) return emptyList()
        val targets = mutableListOf<Target>()
        var seccion: String? = null
        var valores = mutableMapOf<String, String>()

        fun cerrarSeccion() {
            val s = seccion ?: return
            if (s != "scummvm" && s != "cloud" && s != "keymapper" && valores.containsKey("gameid")) {
                targets += Target(s, valores)
            }
        }

        fichero.forEachLine(Charsets.UTF_8) { linea ->
            val l = linea.trim()
            when {
                l.isEmpty() || l.startsWith("#") || l.startsWith(";") -> Unit
                l.startsWith("[") && l.endsWith("]") -> {
                    cerrarSeccion()
                    seccion = l.substring(1, l.length - 1)
                    valores = mutableMapOf()
                }
                else -> {
                    val igual = l.indexOf('=')
                    if (igual > 0 && seccion != null) {
                        valores[l.substring(0, igual).trim().lowercase()] = l.substring(igual + 1).trim()
                    }
                }
            }
        }
        cerrarSeccion()
        return targets
    }
}

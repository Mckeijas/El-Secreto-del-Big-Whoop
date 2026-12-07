package com.bigwhoop.launcher.datos

import java.io.File

/**
 * Edita scummvm.ini sin estropear lo demás: mantiene el orden, los comentarios y todas las claves
 * que no toca. Escribe en un fichero temporal y lo cambia por el bueno de una vez, para que un
 * corte a mitad no deje el ini a medias.
 *
 * Ojo: ScummVM guarda su configuración al salir. Si estuviera abierto mientras se edita, al cerrarse
 * podría pisar estos cambios. Por eso solo se escribe con el motor parado (ver Motor.enMarcha).
 */
class EditorIni(private val fichero: File) {

    private val lineas: MutableList<String> =
        if (fichero.isFile) fichero.readLines(Charsets.UTF_8).toMutableList() else mutableListOf()

    fun leer(seccion: String, clave: String): String? {
        val (inicio, fin) = rango(seccion) ?: return null
        for (i in inicio + 1 until fin) {
            val (k, v) = claveValor(lineas[i]) ?: continue
            if (k.equals(clave, ignoreCase = true)) return v
        }
        return null
    }

    /** Pone [clave]=[valor] en la sección; con valor null quita la clave (vuelve al valor por defecto). */
    fun poner(seccion: String, clave: String, valor: String?) {
        var r = rango(seccion)
        if (r == null) {
            if (valor == null) return
            if (lineas.isNotEmpty() && lineas.last().isNotBlank()) lineas += ""
            lineas += "[$seccion]"
            r = (lineas.size - 1) to lineas.size
        }
        val (inicio, fin) = r
        for (i in inicio + 1 until fin) {
            val (k, _) = claveValor(lineas[i]) ?: continue
            if (k.equals(clave, ignoreCase = true)) {
                if (valor == null) lineas.removeAt(i) else lineas[i] = "$clave=$valor"
                return
            }
        }
        if (valor == null) return
        // Clave nueva: detrás de la última clave de la sección (no detrás de huecos ni comentarios,
        // que suelen ir con la sección siguiente).
        var donde = fin
        while (donde > inicio + 1 && claveValor(lineas[donde - 1]) == null) donde--
        lineas.add(donde, "$clave=$valor")
    }

    /** Nombres de las secciones, en orden y sin repetir. */
    fun secciones(): List<String> = lineas.mapNotNull { l ->
        val t = l.trim()
        if (t.startsWith("[") && t.endsWith("]") && t.length > 2) t.substring(1, t.length - 1) else null
    }.distinct()

    /** Todas las claves de la sección; si está repetida, se juntan sus copias (la última manda). */
    fun valores(seccion: String): LinkedHashMap<String, String> {
        val mapa = LinkedHashMap<String, String>()
        var dentro = false
        for (l in lineas) {
            val t = l.trim()
            if (t.startsWith("[")) { dentro = t == "[$seccion]"; continue }
            if (dentro) claveValor(l)?.let { (k, v) -> mapa[k] = v }
        }
        return mapa
    }

    /** Quita la sección entera (todas sus copias, si ScummVM la repitió) y su línea en blanco de después. */
    fun quitarSeccion(seccion: String) {
        while (true) {
            val (inicio, fin) = rango(seccion) ?: return
            repeat(fin - inicio) { lineas.removeAt(inicio) }
            // rango() incluye los huecos hasta la siguiente cabecera, así que no quedan líneas sueltas.
        }
    }

    /**
     * Trae de [otro] (la copia de seguridad) los ajustes que aquí faltan, sin cambiar nada de lo que
     * ya hay (D-027). Solo en secciones que existen en los dos: un juego que esta consola no tiene
     * no se añade, porque su carpeta sería de otro sitio. Se saltan las rutas (claves que acaban en
     * «path» y la soundfont), que dependen de cada consola. Devuelve cuántas claves ha puesto.
     */
    fun fusionar(otro: EditorIni): Int {
        val aqui = secciones().toSet()
        var puestas = 0
        for (s in otro.secciones()) {
            if (s !in aqui) continue
            val actuales = valores(s).keys.map { it.lowercase() }.toSet()
            for ((k, v) in otro.valores(s)) {
                val kl = k.lowercase()
                if (kl in actuales || kl.endsWith("path") || kl == "soundfont") continue
                poner(s, k, v)
                puestas++
            }
        }
        return puestas
    }

    /**
     * Guarda en un temporal, lo fuerza al disco y lo cambia por el bueno. Antes deja una copia del
     * ini anterior en scummvm.ini.bak (D-022): tiene la lista de juegos y sus ajustes.
     */
    fun guardar() {
        fichero.parentFile?.mkdirs()
        if (fichero.isFile && fichero.length() > 0) runCatching { fichero.copyTo(copia(fichero), overwrite = true) }
        val temporal = File(fichero.parentFile, fichero.name + ".bigwhoop.tmp")
        java.io.FileOutputStream(temporal).use { s ->
            s.write(lineas.joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8))
            s.fd.sync()
        }
        if (!temporal.renameTo(fichero)) {
            fichero.writeText(temporal.readText(Charsets.UTF_8), Charsets.UTF_8)
            temporal.delete()
        }
    }

    companion object {
        fun copia(fichero: File) = File(fichero.parentFile, fichero.name + ".bak")

        /**
         * Si el ini no está o está vacío (por ejemplo, un apagado a mitad de guardar) y hay copia,
         * la recupera. Devuelve true si la ha recuperado. Llamar con ScummVM cerrado.
         */
        fun recuperar(fichero: File): Boolean {
            val bak = copia(fichero)
            val roto = !fichero.isFile || fichero.length() == 0L || fichero.readText(Charsets.UTF_8).isBlank()
            if (!roto || !bak.isFile || bak.length() == 0L) return false
            return runCatching { bak.copyTo(fichero, overwrite = true); true }.getOrDefault(false)
        }
    }

    /** Índice de la cabecera de la sección y de la primera línea que ya no le pertenece. */
    private fun rango(seccion: String): Pair<Int, Int>? {
        val inicio = lineas.indexOfFirst { it.trim().equals("[$seccion]", ignoreCase = false) }
        if (inicio < 0) return null
        var fin = inicio + 1
        while (fin < lineas.size && !lineas[fin].trim().startsWith("[")) fin++
        return inicio to fin
    }

    private fun claveValor(linea: String): Pair<String, String>? {
        val l = linea.trim()
        if (l.isEmpty() || l.startsWith("#") || l.startsWith(";")) return null
        val igual = l.indexOf('=')
        if (igual <= 0) return null
        return l.substring(0, igual).trim() to l.substring(igual + 1).trim()
    }
}

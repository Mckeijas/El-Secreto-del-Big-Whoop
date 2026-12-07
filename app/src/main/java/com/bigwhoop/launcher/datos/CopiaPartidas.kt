package com.bigwhoop.launcher.datos

import java.io.File

/**
 * Copia de las partidas guardadas fuera de la app (D-022), en una carpeta propia que no depende de
 * la de juegos: así no se pierden al desinstalar y se pueden pasar a otra consola.
 *
 * - **Exportar** copia las partidas de la app a la carpeta. Se hace sola al acabar cada partida y
 *   también desde Ajustes. Solo copia lo nuevo o cambiado y nunca borra nada de la carpeta.
 * - **Importar** trae las partidas de la carpeta a la app. Una partida que ya existe en la app solo
 *   se cambia si la de la carpeta es más nueva, y antes se guarda la de la app en [ANTES_DE_IMPORTAR].
 *   Con ScummVM cerrado: si no, al salir podría escribir encima.
 */
object CopiaPartidas {

    /** Nombre de la carpeta, en la raíz de la memoria interna. No es «BigWhoop» porque así puede llamarse la de juegos. */
    const val CARPETA = "BigWhoop-partidas"
    const val ANTES_DE_IMPORTAR = "saves-antes-de-importar"

    /**
     * Subcarpeta de la copia con lo que no son partidas (D-027): historial.tsv (favoritos, veces y
     * tiempo jugado) y scummvm.ini (ajustes de cada juego). No se copia a la carpeta de partidas.
     */
    const val EXTRA = "_bigwhoop"
    const val HISTORIAL = "historial.tsv"
    const val AJUSTES = "scummvm.ini"

    data class Resultado(val copiadas: Int, val iguales: Int, val fallos: Int)

    /** Partidas de la app: ScummVM las guarda en files/saves. */
    fun partidasApp(filesDir: File) = File(filesDir, "saves")

    /** true si en [carpeta] hay alguna partida (sin contar la subcarpeta [EXTRA]). */
    fun hayPartidas(carpeta: File): Boolean =
        carpeta.isDirectory && carpeta.walkTopDown().onEnter { it == carpeta || it.name != EXTRA }
            .any { it.isFile && !it.name.endsWith(TEMPORAL) && it.name != "timestamps" }

    /** Copia historial.tsv y scummvm.ini de la app a la subcarpeta [EXTRA] de la copia. */
    fun exportarExtra(filesDir: File, copia: File): Resultado {
        val carpeta = File(copia, EXTRA)
        var copiadas = 0; var iguales = 0; var fallos = 0
        for (nombre in listOf(HISTORIAL, AJUSTES)) {
            val o = File(filesDir, nombre)
            if (!o.isFile || o.length() == 0L) continue
            val d = File(carpeta, nombre)
            if (d.isFile && iguales(o, d)) { iguales++; continue }
            runCatching {
                carpeta.mkdirs()
                val tmp = File(carpeta, nombre + TEMPORAL)
                o.copyTo(tmp, overwrite = true)
                if (!tmp.renameTo(d)) { tmp.copyTo(d, overwrite = true); tmp.delete() }
            }.onSuccess { copiadas++ }.onFailure { fallos++ }
        }
        return Resultado(copiadas, iguales, fallos)
    }

    /** Fichero [nombre] de la subcarpeta [EXTRA] de la copia, si existe. */
    fun extra(copia: File, nombre: String): File? = File(File(copia, EXTRA), nombre).takeIf { it.isFile && it.length() > 0 }

    fun exportar(origen: File, destino: File): Resultado =
        copiar(origen, destino, sobrescribir = { o, d -> !iguales(o, d) }, antes = null)

    fun importar(origen: File, destino: File, apartado: File): Resultado =
        copiar(origen, destino, sobrescribir = { o, d -> !iguales(o, d) && o.lastModified() > d.lastModified() }, antes = apartado)

    /** Copia [origen] en [destino] (con subcarpetas). Un fichero que ya existe solo se cambia si [sobrescribir]. */
    private fun copiar(origen: File, destino: File, sobrescribir: (File, File) -> Boolean, antes: File?): Resultado {
        var copiadas = 0; var iguales = 0; var fallos = 0
        if (!origen.isDirectory) return Resultado(0, 0, 0)
        origen.walkTopDown().onEnter { it == origen || it.name != EXTRA }.filter { it.isFile && !it.name.endsWith(TEMPORAL) }.forEach { o ->
            val relativa = o.relativeTo(origen)
            val d = File(destino, relativa.path)
            if (d.isFile && !sobrescribir(o, d)) { iguales++; return@forEach }
            runCatching {
                if (d.isFile && antes != null) d.copyTo(File(antes, relativa.path), overwrite = true)
                d.parentFile?.mkdirs()
                // Primero a un temporal: un corte a mitad no deja una partida rota con el nombre bueno.
                val tmp = File(d.parentFile, d.name + TEMPORAL)
                o.copyTo(tmp, overwrite = true)
                tmp.setLastModified(o.lastModified())
                if (!tmp.renameTo(d)) { tmp.copyTo(d, overwrite = true); tmp.delete() }
                d.setLastModified(o.lastModified())
            }.onSuccess { copiadas++ }.onFailure { fallos++ }
        }
        return Resultado(copiadas, iguales, fallos)
    }

    private fun iguales(a: File, b: File): Boolean =
        a.length() == b.length() && (a.lastModified() == b.lastModified() || a.readBytes().contentEquals(b.readBytes()))

    private const val TEMPORAL = ".bigwhoop.tmp"
}

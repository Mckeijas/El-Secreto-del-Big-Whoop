package com.bigwhoop.launcher.datos

import java.io.File

/**
 * Favoritos y uso de cada juego (veces jugado, última vez, tiempo total), por target de ScummVM.
 *
 * Se guarda en un fichero de texto propio (historial.tsv, una línea por juego) dentro de los ficheros
 * privados de la app. Los contadores (veces, última vez, tiempo) empiezan siempre de cero en cada
 * instalación: de gamelist.xml solo se toma si el juego es favorito (D-009). Un historial de una
 * versión anterior (sin la cabecera «# v2») se pone a cero una vez, conservando los favoritos.
 */
class Historial(private val fichero: File) {

    data class Entrada(
        val favorito: Boolean = false,
        val vecesJugado: Int = 0,
        /** Milisegundos desde 1970; 0 = nunca. */
        val ultimaVez: Long = 0,
        val segundosJugados: Long = 0,
    )

    private val datos: MutableMap<String, Entrada> = leer()

    @Synchronized fun todo(): Map<String, Entrada> = datos.toMap()

    @Synchronized operator fun get(target: String): Entrada = datos[target] ?: Entrada()

    /**
     * Para juegos que aún no tienen historial propio: toma de gamelist.xml solo si es favorito.
     * Las veces jugadas, fechas y tiempo de gamelist.xml son de quien lo creó y no se copian.
     */
    @Synchronized fun sembrar(juegos: List<Juego>) {
        var cambios = false
        for (j in juegos) {
            if (j.target in datos) continue
            if (j.ficha?.favorito != true) continue
            datos[j.target] = Entrada(favorito = true)
            cambios = true
        }
        if (cambios) guardar()
    }

    /**
     * Junta el historial de la copia de seguridad (D-027): favorito si lo es en cualquiera de los dos,
     * y de los contadores se queda el mayor (no se suman: la copia suele ser el mismo historial de
     * antes). Devuelve cuántos juegos han cambiado.
     */
    @Synchronized fun fusionar(otro: Map<String, Entrada>): Int {
        var cambios = 0
        for ((t, o) in otro) {
            val a = datos[t] ?: Entrada()
            val n = Entrada(
                favorito = a.favorito || o.favorito,
                vecesJugado = maxOf(a.vecesJugado, o.vecesJugado),
                ultimaVez = maxOf(a.ultimaVez, o.ultimaVez),
                segundosJugados = maxOf(a.segundosJugados, o.segundosJugados),
            )
            if (n != a) { datos[t] = n; cambios++ }
        }
        if (cambios > 0) guardar()
        return cambios
    }

    fun cambiarFavorito(target: String): Entrada = actualizar(target) { it.copy(favorito = !it.favorito) }

    fun anotarPartida(target: String, ahora: Long): Entrada =
        actualizar(target) { it.copy(vecesJugado = it.vecesJugado + 1, ultimaVez = ahora) }

    fun sumarTiempo(target: String, segundos: Long): Entrada =
        actualizar(target) { it.copy(segundosJugados = it.segundosJugados + segundos) }

    @Synchronized private fun actualizar(target: String, cambio: (Entrada) -> Entrada): Entrada {
        val nueva = cambio(this[target])
        datos[target] = nueva
        guardar()
        return nueva
    }

    private fun leer(): MutableMap<String, Entrada> {
        val mapa = mutableMapOf<String, Entrada>()
        if (!fichero.isFile) return mapa
        val antiguo = fichero.useLines(Charsets.UTF_8) { it.firstOrNull()?.startsWith(CABECERA) != true }
        fichero.forEachLine(Charsets.UTF_8) { linea ->
            val c = linea.split('\t')
            if (c.size >= 5 && !linea.startsWith("#")) {
                mapa[c[0]] = Entrada(
                    favorito = c[1] == "1",
                    vecesJugado = c[2].toIntOrNull() ?: 0,
                    ultimaVez = c[3].toLongOrNull() ?: 0,
                    segundosJugados = c[4].toLongOrNull() ?: 0,
                )
            }
        }
        if (antiguo) {
            // Versiones hasta la 0.0.14 copiaban los contadores de gamelist.xml: se empieza de cero.
            mapa.replaceAll { _, e -> Entrada(favorito = e.favorito) }
            mapa.values.removeAll { !it.favorito }
            escribir(mapa)
        }
        return mapa
    }

    private fun guardar() = escribir(datos)

    private fun escribir(datos: Map<String, Entrada>) {
        val texto = buildString {
            append(CABECERA).append("\ttarget\tfavorito\tveces\tultima_vez_ms\tsegundos\n")
            for ((t, e) in datos.toSortedMap()) {
                append(t).append('\t').append(if (e.favorito) 1 else 0).append('\t').append(e.vecesJugado)
                    .append('\t').append(e.ultimaVez).append('\t').append(e.segundosJugados).append('\n')
            }
        }
        fichero.parentFile?.mkdirs()
        val temporal = File(fichero.parentFile, fichero.name + ".tmp")
        temporal.writeText(texto, Charsets.UTF_8)
        if (!temporal.renameTo(fichero)) {
            fichero.writeText(texto, Charsets.UTF_8)
            temporal.delete()
        }
    }

    companion object {
        private const val CABECERA = "# v2"

        fun de(contexto: android.content.Context) = Historial(File(contexto.filesDir, "historial.tsv"))
    }
}

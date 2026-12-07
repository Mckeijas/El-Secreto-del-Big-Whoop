package com.bigwhoop.launcher.pantallas

import android.content.Context
import android.hardware.display.DisplayManager
import android.util.DisplayMetrics
import android.view.Display
import com.bigwhoop.launcher.R

/**
 * Doble pantalla (M4, D-005): qué pantallas hay y en cuál va cada cosa.
 *
 * Modos:
 * - UNA: todo en la pantalla principal, como en un dispositivo normal.
 * - JUEGO_PRINCIPAL: el juego (y la ruleta) en la principal; en la segunda, la ficha del juego.
 * - JUEGO_SEGUNDA: el juego en la segunda; la ruleta se queda en la principal. Mientras no se juega,
 *   la segunda muestra la ficha (para que no se vea el escritorio); el juego se abre encima.
 *
 * El modo se guarda en el propio dispositivo, así que cada consola recuerda el suyo.
 */
object Pantallas {

    data class Pantalla(val id: Int, val nombre: String, val ancho: Int, val alto: Int) {
        /** Ancho/alto ≥ 1, igual que en la pantalla principal. */
        val relacion: Double get() = maxOf(ancho, alto).toDouble() / minOf(ancho, alto).coerceAtLeast(1)
    }

    enum class Modo(val texto: Int) {
        UNA(R.string.modo_una),
        JUEGO_PRINCIPAL(R.string.modo_juego_principal),
        JUEGO_SEGUNDA(R.string.modo_juego_segunda),
    }

    /** Dónde va cada cosa: id del display, o null para la pantalla principal / no usarla. */
    data class Reparto(val juego: Int?, val panel: Int?, val segunda: Pantalla?)

    /**
     * Pantallas distintas de la principal que se pueden usar: válidas, encendidas y no privadas
     * (una pantalla privada es de otra app, por ejemplo una grabación).
     */
    fun secundarias(contexto: Context): List<Pantalla> {
        val dm = contexto.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        return dm.displays
            .filter { it.displayId != Display.DEFAULT_DISPLAY && it.isValid }
            .filter { it.flags and Display.FLAG_PRIVATE == 0 }
            .filter { it.state != Display.STATE_OFF }
            .map { d ->
                val m = DisplayMetrics()
                @Suppress("DEPRECATION") d.getRealMetrics(m)
                Pantalla(d.displayId, d.name ?: "Pantalla ${d.displayId}", m.widthPixels, m.heightPixels)
            }
    }

    /** Decide el reparto. Si no hay segunda pantalla (o se ha desconectado), todo va a la principal. */
    fun repartir(modo: Modo, secundarias: List<Pantalla>, nombreElegida: String?): Reparto {
        val segunda = secundarias.firstOrNull { it.nombre == nombreElegida } ?: secundarias.firstOrNull()
        if (segunda == null || modo == Modo.UNA) return Reparto(null, null, segunda)
        return when (modo) {
            Modo.JUEGO_PRINCIPAL -> Reparto(juego = null, panel = segunda.id, segunda = segunda)
            Modo.JUEGO_SEGUNDA -> Reparto(juego = segunda.id, panel = segunda.id, segunda = segunda)
            Modo.UNA -> Reparto(null, null, segunda)
        }
    }

    private fun prefs(contexto: Context) = contexto.getSharedPreferences("pantallas", Context.MODE_PRIVATE)

    /** Por defecto, si hay segunda pantalla, se usa para la ficha (el modo más parecido a una sola). */
    fun modo(contexto: Context): Modo =
        prefs(contexto).getString(CLAVE_MODO, null)?.let { n -> Modo.entries.firstOrNull { it.name == n } }
            ?: Modo.JUEGO_PRINCIPAL

    fun guardarModo(contexto: Context, modo: Modo) = prefs(contexto).edit().putString(CLAVE_MODO, modo.name).apply()

    /** Nombre de la segunda pantalla elegida, por si hay más de una (por ejemplo la de la Thor y un monitor). */
    fun nombreElegida(contexto: Context): String? = prefs(contexto).getString(CLAVE_SEGUNDA, null)

    fun guardarElegida(contexto: Context, nombre: String) = prefs(contexto).edit().putString(CLAVE_SEGUNDA, nombre).apply()

    fun reparto(contexto: Context): Reparto = repartir(modo(contexto), secundarias(contexto), nombreElegida(contexto))

    private const val CLAVE_MODO = "modo"
    private const val CLAVE_SEGUNDA = "segunda"
}

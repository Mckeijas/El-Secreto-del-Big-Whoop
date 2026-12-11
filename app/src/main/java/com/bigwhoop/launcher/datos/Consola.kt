package com.bigwhoop.launcher.datos

import android.os.Build
import android.view.KeyEvent

/**
 * Rarezas de cada consola (D-044).
 *
 * La AYN Thor tiene las letras al estilo Nintendo (X arriba, Y a la izquierda), pero manda a Android
 * el botón según su sitio, como un mando de Xbox: la X de arriba llega como BUTTON_Y y la Y de la
 * izquierda como BUTTON_X. En las demás consolas probadas cada letra llega como ella misma.
 */
object Consola {
    /** Si las letras X e Y del mando llegan cruzadas en esta consola. */
    val xyCruzados: Boolean by lazy { esThor(Build.MANUFACTURER, Build.MODEL, Build.DEVICE, Build.PRODUCT) }

    internal fun esThor(vararg datos: String?): Boolean =
        datos.any { it?.contains("thor", ignoreCase = true) == true }

    /** El código del botón tal y como lo lleva escrito la consola: en la Thor, X e Y vuelven a su letra. */
    fun segunLetra(codigo: Int, cruzados: Boolean = xyCruzados): Int = when {
        !cruzados -> codigo
        codigo == KeyEvent.KEYCODE_BUTTON_X -> KeyEvent.KEYCODE_BUTTON_Y
        codigo == KeyEvent.KEYCODE_BUTTON_Y -> KeyEvent.KEYCODE_BUTTON_X
        else -> codigo
    }
}

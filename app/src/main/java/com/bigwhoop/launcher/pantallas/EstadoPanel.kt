package com.bigwhoop.launcher.pantallas

import com.bigwhoop.launcher.datos.Historial
import com.bigwhoop.launcher.datos.Juego
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Lo que comparte la ruleta con el panel de la segunda pantalla. Los dos van en el mismo proceso
 * (el del launcher), así que basta con un objeto en memoria.
 */
object EstadoPanel {

    data class Contenido(
        val juego: Juego,
        val uso: Historial.Entrada,
        /** Hora de arranque si ese juego se está jugando ahora; null si solo está seleccionado. */
        val jugandoDesde: Long? = null,
    )

    /** Juego seleccionado en la ruleta o el que se está jugando. */
    val contenido = MutableStateFlow<Contenido?>(null)

    /** Display donde debe estar el panel; null = no debe haber panel. */
    val pantalla = MutableStateFlow<Int?>(null)

    /** Display donde está abierto el panel ahora (lo pone PanelActivity). */
    @Volatile var abiertoEn: Int? = null
}

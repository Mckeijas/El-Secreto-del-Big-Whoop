package com.bigwhoop.launcher

import android.app.Activity
import android.os.Bundle

/**
 * Actividad invisible que se cierra nada más abrirse (D-021). Solo sirve para devolver el foco del
 * mando a la pantalla principal después de abrir el panel en la segunda: en la AYN Thor, el foco
 * solo cambia de pantalla al abrir una actividad nueva en ella. Ver MainActivity.devolverFoco().
 */
class FocoActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }
}

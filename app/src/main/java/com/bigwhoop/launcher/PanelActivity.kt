package com.bigwhoop.launcher

import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Bundle
import android.view.Display
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.lifecycleScope
import com.bigwhoop.launcher.motor.Motor
import com.bigwhoop.launcher.pantallas.EstadoPanel
import com.bigwhoop.launcher.ui.PanelSegunda
import kotlinx.coroutines.launch

/**
 * Panel de la segunda pantalla (modo «Juego arriba, ficha en la segunda»): muestra la ficha del
 * juego seleccionado en la ruleta y, mientras se juega, el tiempo de partida y un botón para cerrar
 * el juego. Lo abre y lo cierra MainActivity según EstadoPanel.pantalla.
 *
 * La ventana no coge el foco: así el mando sigue yendo a la ruleta o al juego aunque se toque esta
 * pantalla. Si la pantalla se desconecta, el panel se cierra (Android lo movería a la principal).
 */
class PanelActivity : ComponentActivity() {

    private val miPantalla: Int
        @Suppress("DEPRECATION")
        get() = (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) display else windowManager.defaultDisplay)
            ?.displayId ?: Display.DEFAULT_DISPLAY

    private val oyente = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) { comprobarSitio() }
        override fun onDisplayRemoved(displayId: Int) { comprobarSitio() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        if (!comprobarSitio()) return
        EstadoPanel.abiertoEn = miPantalla
        (getSystemService(DISPLAY_SERVICE) as DisplayManager).registerDisplayListener(oyente, null)
        lifecycleScope.launch { EstadoPanel.pantalla.collect { comprobarSitio() } }

        setContent {
            com.bigwhoop.launcher.ui.TemaCine {
                Surface(Modifier.fillMaxSize()) {
                    val contenido by EstadoPanel.contenido.collectAsState()
                    PanelSegunda(contenido, onCerrarJuego = { Motor.cerrar(this) })
                }
            }
        }
    }

    /** Se cierra si ya no debe haber panel, si debe ir a otra pantalla o si Android lo ha movido a la principal. */
    private fun comprobarSitio(): Boolean {
        val aqui = miPantalla
        val ok = aqui != Display.DEFAULT_DISPLAY && EstadoPanel.pantalla.value == aqui
        if (!ok && !isFinishing) finish()
        return ok
    }

    override fun onDestroy() {
        runCatching { (getSystemService(DISPLAY_SERVICE) as DisplayManager).unregisterDisplayListener(oyente) }
        if (EstadoPanel.abiertoEn == miPantalla) EstadoPanel.abiertoEn = null
        super.onDestroy()
    }
}

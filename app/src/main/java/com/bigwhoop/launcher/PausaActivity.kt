package com.bigwhoop.launcher

import android.graphics.BitmapFactory
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.bigwhoop.launcher.datos.EstadoMotor
import com.bigwhoop.launcher.datos.Guias
import com.bigwhoop.launcher.datos.JuegoEnMarcha
import com.bigwhoop.launcher.datos.MenuMotor
import com.bigwhoop.launcher.ui.CierrePausa
import com.bigwhoop.launcher.ui.PantallaPausa
import com.bigwhoop.launcher.ui.PantallaPistas
import com.bigwhoop.launcher.ui.TemaCine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.scummvm.scummvm.ScummVMActivity
import java.io.File

/**
 * Menú de pausa propio (D-008, D-010). Lo abre ScummVMActivity al pulsar Start (parche 0006) en lugar
 * del menú de ScummVM. Corre en el proceso de ScummVM.
 *
 * Antes de abrirlo, el motor deja en launcher-menu/state.txt si se puede guardar o cargar, las
 * opciones de sonido y las partidas con sus miniaturas (parche 0007). Mientras el menú está abierto
 * el juego está en pausa; al cerrarlo se escribe launcher-menu/order.txt (opciones cambiadas y
 * guardar/cargar) y el motor lo ejecuta al volver al juego, sin diálogos de ScummVM.
 */
class PausaActivity : ComponentActivity() {

    private val carpeta by lazy { File(filesDir, MenuMotor.CARPETA) }
    private var estado: EstadoMotor? = null
    private var cerrado = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Como el juego que hay debajo, la pantalla no se apaga con el menú abierto (D-031)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        val titulo = intent.getStringExtra(ScummVMActivity.EXTRA_MENU_TITLE)
        estado = runCatching { MenuMotor.leer(File(carpeta, MenuMotor.ESTADO).readText()) }.getOrNull()
        if (estado == null) Log.w(LOG, "El motor no ha dejado su estado: guardar y cargar usarán los diálogos de ScummVM")
        val e = estado
        setContent {
            TemaCine {
                // «Pistas»: guías del juego que arrancó el launcher (D-016). Se buscan al abrir el menú.
                val guias by produceState(emptyList<Guias.Guia>()) { value = withContext(Dispatchers.IO) { buscarGuias() } }
                var enPistas by remember { mutableStateOf(false) }
                Box(Modifier.fillMaxSize()) {
                    PantallaPausa(titulo, e, ::miniatura, ::cerrar, guias = guias.size, activo = !enPistas, onPistas = { enPistas = true })
                    if (enPistas) PantallaPistas(titulo, guias, onVolver = { enPistas = false })
                }
            }
        }
    }

    private fun buscarGuias(): List<Guias.Guia> = runCatching {
        val juego = JuegoEnMarcha.leer(carpeta) ?: return@runCatching emptyList()
        Guias.buscar(
            carpetaJuego = File(juego.carpeta),
            carpetaJuegos = juego.coleccion.takeIf { it.isNotBlank() }?.let(::File),
            nombres = juego.nombres,
            enApk = Guias.delApk(juego.nombres) { assets.list(it) },
        )
    }.onFailure { Log.w(LOG, "No se han podido buscar las guías", it) }.getOrDefault(emptyList())

    private suspend fun miniatura(ranura: Int): ImageBitmap? = withContext(Dispatchers.IO) {
        runCatching {
            BitmapFactory.decodeFile(File(carpeta, MenuMotor.miniatura(ranura)).path)?.asImageBitmap()
        }.getOrNull()
    }

    private fun cerrar(c: CierrePausa) {
        if (cerrado) return
        cerrado = true
        val orden = MenuMotor.orden(estado?.opciones, c.opciones, c.accion)
        if (orden.isNotEmpty()) {
            val escrito = runCatching {
                carpeta.mkdirs()
                File(carpeta, MenuMotor.ORDEN).writeText(orden)
            }.isSuccess
            when {
                escrito -> pedir(ScummVMActivity.MENU_ACTION_ORDER)
                // Sin poder escribir la orden, al menos los diálogos de ScummVM funcionan sin fichero.
                c.accion is MenuMotor.Accion.Dialogo -> pedir(c.accion.accion)
                else -> Log.w(LOG, "No se ha podido escribir la orden para el motor")
            }
        }
        if (c.salir) pedir(ScummVMActivity.MENU_ACTION_QUIT)
        finish()
        @Suppress("DEPRECATION")
        overridePendingTransition(0, android.R.anim.fade_out)
    }

    private fun pedir(accion: Int) {
        if (!ScummVMActivity.launcherMenuAction(accion)) Log.w(LOG, "No hay juego en marcha para la acción $accion")
    }

    private companion object {
        const val LOG = "BigWhoop"
    }
}

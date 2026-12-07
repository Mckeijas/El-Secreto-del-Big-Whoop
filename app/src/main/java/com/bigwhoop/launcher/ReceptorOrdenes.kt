package com.bigwhoop.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.bigwhoop.launcher.datos.EstadoMotor
import com.bigwhoop.launcher.datos.MenuMotor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.scummvm.scummvm.ScummVMActivity
import java.io.File

/**
 * Órdenes al juego desde el panel de la segunda pantalla (D-021). El panel corre en el proceso del
 * launcher y no puede llamar al motor; este receptor corre en el de ScummVM (`:scummvm` en el
 * manifiesto) y le pasa la acción igual que el menú de pausa (parches 0006 y 0007). No se exporta:
 * solo lo usa la propia app.
 */
class ReceptorOrdenes : BroadcastReceiver() {

    override fun onReceive(contexto: Context, intent: Intent) {
        val accion = intent.getIntExtra(EXTRA_ACCION, 0)
        if (accion != 0 && !ScummVMActivity.launcherMenuAction(accion)) Log.w(LOG, "Panel: no hay juego en marcha para la acción $accion")
    }

    companion object {
        private const val LOG = "BigWhoop"
        private const val EXTRA_ACCION = "accion"
        private const val LISTO = "state.ready"

        private fun pedir(contexto: Context, accion: Int) =
            contexto.sendBroadcast(Intent(contexto, ReceptorOrdenes::class.java).putExtra(EXTRA_ACCION, accion))

        /**
         * Pide al juego su estado (si se puede guardar o cargar y sus partidas, con miniaturas) y lo
         * lee. null si el juego no contesta (no hay juego, o está en pausa o en un diálogo).
         */
        suspend fun estado(contexto: Context): EstadoMotor? = withContext(Dispatchers.IO) {
            val carpeta = File(contexto.filesDir, MenuMotor.CARPETA)
            runCatching {
                carpeta.mkdirs()
                File(carpeta, MenuMotor.ESTADO).delete()
                File(carpeta, LISTO).delete()
            }
            pedir(contexto, ScummVMActivity.MENU_ACTION_PREPARE)
            val listo = File(carpeta, LISTO)
            val limite = System.currentTimeMillis() + 2_500
            while (!listo.exists() && System.currentTimeMillis() < limite) delay(50)
            runCatching { MenuMotor.leer(File(carpeta, MenuMotor.ESTADO).readText()) }.getOrNull()
        }

        /** Manda al juego guardar o cargar (order.txt + MENU_ACTION_ORDER). false si no se ha podido escribir. */
        suspend fun ejecutar(contexto: Context, accion: MenuMotor.Accion): Boolean = withContext(Dispatchers.IO) {
            val escrito = runCatching {
                val carpeta = File(contexto.filesDir, MenuMotor.CARPETA)
                carpeta.mkdirs()
                File(carpeta, MenuMotor.ORDEN).writeText(MenuMotor.orden(null, null, accion))
            }.isSuccess
            if (escrito) pedir(contexto, ScummVMActivity.MENU_ACTION_ORDER)
            escrito
        }

        /** Miniatura que dejó el juego para una ranura, o null. */
        fun miniatura(contexto: Context, ranura: Int) = File(File(contexto.filesDir, MenuMotor.CARPETA), MenuMotor.miniatura(ranura))
    }
}

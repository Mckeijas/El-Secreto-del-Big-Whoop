package com.bigwhoop.launcher.motor

import android.app.ActivityManager
import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.os.Build
import org.scummvm.scummvm.ScummVMActivity
import java.io.File

/**
 * Arranca ScummVM (en su propio proceso, ":scummvm") con la línea de comandos que toque.
 * Usa el extra EXTRA_ARGS que añade patches/0001-android-args-desde-intent.patch.
 */
object Motor {

    /**
     * Arranca un juego por su target de scummvm.ini, en la pantalla [pantalla] (null = la normal).
     * Al salir del juego se vuelve a la ruleta.
     */
    fun arrancarJuego(contexto: Context, target: String, titulo: String, pantalla: Int? = null) =
        lanzar(contexto, arrayOf(target), pantalla, titulo)

    /**
     * Ejecuta el detector de ScummVM sobre la carpeta de juegos y añade a scummvm.ini todo lo que
     * reconozca. Los juegos ya añadidos se saltan. ScummVM termina solo al acabar.
     */
    fun detectarJuegos(contexto: Context, carpeta: File) {
        borrarSalida(contexto)
        lanzar(contexto, arrayOf("--add", "--recursive", "--path=${carpeta.absolutePath}"))
    }

    /** Arranca un juego cargando directamente la partida de esa ranura. */
    fun cargarPartida(contexto: Context, target: String, titulo: String, ranura: Int, pantalla: Int? = null) =
        lanzar(contexto, arrayOf("--save-slot=$ranura", target), pantalla, titulo)

    /**
     * Pide a ScummVM la lista de partidas guardadas del juego. La escribe en command-output.txt
     * (parche 0002) y termina solo; se lee al volver con SalidaComando.partidas.
     */
    fun listarPartidas(contexto: Context, target: String) {
        borrarSalida(contexto)
        lanzar(contexto, arrayOf("--list-saves", "--game=$target"))
    }

    /** command-output.txt de un comando anterior: se borra para no confundirlo con el nuevo. */
    fun borrarSalida(contexto: Context) {
        com.bigwhoop.launcher.datos.SalidaComando.fichero(contexto.filesDir).delete()
    }

    fun leerSalida(contexto: Context): String? =
        com.bigwhoop.launcher.datos.SalidaComando.fichero(contexto.filesDir).takeIf { it.isFile }?.readText(Charsets.UTF_8)

    /** Abre la pantalla normal de ScummVM (opciones, añadir juegos a mano…). */
    fun abrirScummVM(contexto: Context) {
        // Lo que se elija dentro de ScummVM no es el último juego del launcher: sin «Pistas».
        com.bigwhoop.launcher.datos.JuegoEnMarcha.borrar(
            java.io.File(contexto.filesDir, com.bigwhoop.launcher.datos.MenuMotor.CARPETA),
        )
        lanzar(contexto, null)
    }

    /**
     * ¿Hay un juego abierto en ScummVM (por ejemplo, uno que se dejó con el botón Inicio)?
     *
     * No basta con que el proceso exista: al salir de un juego, Android puede dejar el proceso
     * en caché sin ninguna pantalla. Se mira también que siga viva la tarea de ScummVMActivity.
     */
    fun enMarcha(contexto: Context): Boolean {
        if (pidMotor(contexto) == null) return false
        // Primero las tareas en marcha: appTasks sale de «recientes» y Android puede quitar de ahí la
        // tarea de ScummVM mientras se juega (en la Thor, a los 30 s con el juego en la segunda
        // pantalla), y entonces el juego parecía cerrado sin estarlo (5-dic-2026).
        val am = contexto.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val nombre = ScummVMActivity::class.java.name
        @Suppress("DEPRECATION")
        val enMarcha = runCatching { am.getRunningTasks(50) }.getOrNull().orEmpty().any { t ->
            val esMotor = t.baseActivity?.className == nombre || t.topActivity?.className == nombre
            esMotor && (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) t.isRunning else t.numActivities > 0)
        }
        if (enMarcha) return true
        val tarea = tareaMotor(contexto)?.let { runCatching { it.taskInfo }.getOrNull() } ?: return false
        @Suppress("DEPRECATION")
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) tarea.isRunning else tarea.numActivities > 0
    }

    /**
     * Cierra ScummVM: quita su tarea y mata el proceso. Lo que no se haya guardado en el juego
     * abierto se pierde, así que solo se usa cuando el usuario lo pide.
     */
    fun cerrar(contexto: Context) {
        tareaMotor(contexto)?.let { runCatching { it.finishAndRemoveTask() } }
        pidMotor(contexto)?.let { android.os.Process.killProcess(it) }
    }

    private fun tareaMotor(contexto: Context): ActivityManager.AppTask? {
        val am = contexto.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val nombre = ScummVMActivity::class.java.name
        return am.appTasks.firstOrNull { t ->
            val info = runCatching { t.taskInfo }.getOrNull()
            info?.baseActivity?.className == nombre || info?.topActivity?.className == nombre
        }
    }

    private fun pidMotor(contexto: Context): Int? {
        val am = contexto.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        return am.runningAppProcesses
            ?.firstOrNull { it.processName == contexto.packageName + PROCESO_MOTOR }
            ?.pid
    }

    private const val PROCESO_MOTOR = ":scummvm"

    /**
     * [pantalla]: id del display donde abrir ScummVM (doble pantalla), o null para la misma del
     * launcher. ScummVMActivity es singleInstance, así que va en su propia tarea y puede abrirse en
     * otro display. Si Android no deja usar ese display, se abre en la normal.
     *
     * [tituloMenu]: si se da (al jugar), Start abre nuestro menú de pausa (PausaActivity, parche
     * 0006) en lugar del de ScummVM, con ese título.
     */
    private fun lanzar(contexto: Context, args: Array<String>?, pantalla: Int? = null, tituloMenu: String? = null) {
        val intent = Intent(contexto, ScummVMActivity::class.java)
        if (args != null) intent.putExtra(ScummVMActivity.EXTRA_ARGS, args)
        if (tituloMenu != null) intent.putExtra(ScummVMActivity.EXTRA_MENU_TITLE, tituloMenu)
        if (pantalla != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val opciones = ActivityOptions.makeBasic().setLaunchDisplayId(pantalla).toBundle()
            val ok = runCatching { contexto.startActivity(intent, opciones) }.isSuccess
            if (ok) return
        }
        contexto.startActivity(intent)
    }
}

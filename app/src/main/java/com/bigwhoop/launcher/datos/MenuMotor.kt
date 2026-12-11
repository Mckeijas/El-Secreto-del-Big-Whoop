package com.bigwhoop.launcher.datos

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Una partida guardada tal como la describe el motor (parche 0007). */
data class PartidaMotor(
    val ranura: Int,
    /** No se puede sobrescribir (autoguardado o protegida por el juego). */
    val protegida: Boolean,
    /** Hay miniatura en launcher-menu/thumb-<ranura>.png. */
    val conMiniatura: Boolean,
    val fecha: String,
    val hora: String,
    val tiempoJugado: String,
    val descripcion: String,
)

/**
 * Opciones del juego que se cambian desde el menú de pausa, con los valores de scummvm.ini:
 * volúmenes de 0 a 256, velocidad del texto de 0 a 255; imagen como en Ajustes (stretch_mode,
 * filtering, aspect_ratio y shader, parches 0008 y 0011).
 */
data class OpcionesJuego(
    val musica: Int = 192,
    val efectos: Int = 192,
    val voces: Int = 192,
    val velocidadTexto: Int = 60,
    val subtitulos: Boolean = true,
    val sinVoces: Boolean = false,
    val silencio: Boolean = false,
    val estirado: String = "fit",
    val suave: Boolean = false,
    val proporcion: Boolean = true,
    /** Ruta dentro de shaders.dat, o "default" (sin shader). */
    val shader: String = ImagenSonido.SIN_SHADER,
) {
    /** Cómo se oyen y se leen los diálogos: voces y subtítulos, solo voces o solo subtítulos. */
    enum class Dialogos { VOCES_Y_SUBTITULOS, SOLO_VOCES, SOLO_SUBTITULOS }

    val dialogos: Dialogos
        get() = when {
            !subtitulos -> Dialogos.SOLO_VOCES
            sinVoces -> Dialogos.SOLO_SUBTITULOS
            else -> Dialogos.VOCES_Y_SUBTITULOS
        }

    fun conDialogos(d: Dialogos) = when (d) {
        Dialogos.VOCES_Y_SUBTITULOS -> copy(subtitulos = true, sinVoces = false)
        Dialogos.SOLO_VOCES -> copy(subtitulos = false, sinVoces = false)
        Dialogos.SOLO_SUBTITULOS -> copy(subtitulos = true, sinVoces = true)
    }
}

/** Lo que el motor dice al abrir el menú: qué se puede hacer ahora, las opciones y las partidas. */
data class EstadoMotor(
    val puedeGuardar: Boolean,
    val puedeCargar: Boolean,
    val ranuraAutoguardado: Int,
    val ranuraMaxima: Int,
    val opciones: OpcionesJuego,
    val partidas: List<PartidaMotor>,
)

/**
 * Comunicación con el motor por ficheros (parche 0007, D-010), en <datos de la app>/launcher-menu/:
 * - state.txt lo escribe el motor justo antes de abrirse el menú;
 * - order.txt lo escribe el menú al cerrarse, y el motor lo ejecuta al volver al juego.
 */
object MenuMotor {
    /** Igual que ScummVMActivity.LAUNCHER_MENU_DIR. */
    const val CARPETA = "launcher-menu"
    const val ESTADO = "state.txt"
    const val ORDEN = "order.txt"
    fun miniatura(ranura: Int) = "thumb-$ranura.png"

    /** Lee state.txt. Devuelve null si está incompleto (sin la línea «end»). */
    fun leer(texto: String): EstadoMotor? {
        val lineas = texto.lines()
        if (lineas.none { it.trim() == "end" }) return null
        val valores = HashMap<String, String>()
        val partidas = ArrayList<PartidaMotor>()
        for (linea in lineas) {
            val c = linea.split('\t')
            if (c[0] == "save" && c.size >= 8) {
                val ranura = c[1].toIntOrNull() ?: continue
                partidas += PartidaMotor(
                    ranura = ranura,
                    protegida = c[2] == "1",
                    conMiniatura = c[3] == "1",
                    fecha = c[4], hora = c[5], tiempoJugado = c[6],
                    descripcion = c.subList(7, c.size).joinToString(" ").trim(),
                )
            } else if (c.size >= 2) {
                valores[c[0]] = c[1]
            }
        }
        fun entero(k: String, def: Int) = valores[k]?.trim()?.toIntOrNull() ?: def
        fun logico(k: String, def: Boolean) = valores[k]?.trim()?.let { it == "1" || it == "true" } ?: def
        val d = OpcionesJuego()
        return EstadoMotor(
            puedeGuardar = logico("can_save", false),
            puedeCargar = logico("can_load", false),
            ranuraAutoguardado = entero("autosave_slot", -1),
            ranuraMaxima = entero("max_slot", 99),
            opciones = OpcionesJuego(
                musica = entero("music_volume", d.musica).coerceIn(0, 256),
                efectos = entero("sfx_volume", d.efectos).coerceIn(0, 256),
                voces = entero("speech_volume", d.voces).coerceIn(0, 256),
                velocidadTexto = entero("talkspeed", d.velocidadTexto).coerceIn(0, 255),
                subtitulos = logico("subtitles", d.subtitulos),
                sinVoces = logico("speech_mute", d.sinVoces),
                silencio = logico("mute", d.silencio),
                estirado = valores["stretch_mode"]?.trim()?.takeIf { it.isNotEmpty() } ?: d.estirado,
                suave = logico("filtering", d.suave),
                proporcion = logico("aspect_ratio", d.proporcion),
                shader = valores["shader"]?.trim()?.takeIf { it.isNotEmpty() } ?: d.shader,
            ),
            partidas = partidas.sortedBy { it.ranura },
        )
    }

    /**
     * Ranura para una partida nueva: la primera libre que no sea la de autoguardado, empezando por
     * la 1 (la 0 suele ser el autoguardado). null si están todas ocupadas.
     */
    fun ranuraNueva(e: EstadoMotor): Int? {
        val ocupadas = e.partidas.map { it.ranura }.toSet()
        val libres = (0..e.ranuraMaxima.coerceAtLeast(0)).filter { it !in ocupadas && it != e.ranuraAutoguardado }
        return libres.firstOrNull { it >= 1 } ?: libres.firstOrNull()
    }

    /** Descripción de una partida nueva, p. ej. «Partida del 4 dic, 18:20». */
    fun descripcionNueva(cuando: Date = Date()): String =
        "Partida del " + SimpleDateFormat("d MMM, HH:mm", Locale("es", "ES")).format(cuando).replace(".", "")

    /** Qué hacer al volver al juego. */
    sealed interface Accion {
        data class Guardar(val ranura: Int, val descripcion: String) : Accion
        data class Cargar(val ranura: Int) : Accion
        /** Un diálogo de ScummVM: ScummVMActivity.MENU_ACTION_SAVE, _LOAD u _OPTIONS. */
        data class Dialogo(val accion: Int) : Accion
        /** Pulsar una tecla en el juego (parche 0012): uno de los nombres de [TECLAS]. */
        data class Tecla(val nombre: String) : Accion
    }

    /** Una tecla del panel «Teclas»: nombre que entiende el motor y texto del botón. */
    data class Tecla(val nombre: String, val texto: String)

    /**
     * Teclas para las pantallas que solo atienden al teclado (Fascination pide F1 o F2 al empezar,
     * otros juegos Esc, un número o S/N). De 5 en 5: cada grupo es una fila del panel.
     * Ctrl+Alt+X salta las preguntas de edad y la protección anticopia de los Larry de Sierra
     * (parche 0019 para las combinaciones, D-040).
     */
    val TECLAS: List<Tecla> =
        (1..10).map { Tecla("f$it", "F$it") } +
            listOf(Tecla("esc", "Esc"), Tecla("intro", "Intro"), Tecla("espacio", "Espacio"), Tecla("tab", "Tab"), Tecla("retroceso", "⌫")) +
            ((1..9) + 0).map { Tecla("$it", "$it") } +
            listOf("s", "n", "y").map { Tecla(it, it.uppercase()) } +
            Tecla("ctrl+alt+x", "Ctrl+Alt+X")

    /** Teclas por fila en el panel. */
    const val TECLAS_POR_FILA = 5

    /**
     * Texto de order.txt: primero las opciones que han cambiado ("set"), luego la acción.
     * Vacío si no hay nada que hacer.
     */
    fun orden(antes: OpcionesJuego?, despues: OpcionesJuego?, accion: Accion?): String {
        val sb = StringBuilder()
        if (despues != null && despues != antes) {
            val a = antes ?: OpcionesJuego()
            fun set(clave: String, va: Any, vd: Any) {
                if (antes == null || va != vd) sb.append("set\t").append(clave).append('\t').append(valor(vd)).append('\n')
            }
            set("music_volume", a.musica, despues.musica)
            set("sfx_volume", a.efectos, despues.efectos)
            set("speech_volume", a.voces, despues.voces)
            set("talkspeed", a.velocidadTexto, despues.velocidadTexto)
            set("subtitles", a.subtitulos, despues.subtitulos)
            set("speech_mute", a.sinVoces, despues.sinVoces)
            set("mute", a.silencio, despues.silencio)
            set("stretch_mode", a.estirado, despues.estirado)
            set("filtering", a.suave, despues.suave)
            set("aspect_ratio", a.proporcion, despues.proporcion)
            set("shader", a.shader, despues.shader)
        }
        when (accion) {
            is Accion.Guardar -> sb.append("save\t").append(accion.ranura).append('\t')
                .append(accion.descripcion.replace(Regex("[\\t\\r\\n]"), " ").trim()).append('\n')
            is Accion.Cargar -> sb.append("load\t").append(accion.ranura).append('\n')
            is Accion.Dialogo -> sb.append("dialog\t").append(accion.accion).append('\n')
            is Accion.Tecla -> sb.append("key\t").append(accion.nombre).append('\n')
            null -> {}
        }
        return sb.toString()
    }

    private fun valor(v: Any) = when (v) {
        is Boolean -> if (v) "true" else "false"
        else -> v.toString()
    }
}

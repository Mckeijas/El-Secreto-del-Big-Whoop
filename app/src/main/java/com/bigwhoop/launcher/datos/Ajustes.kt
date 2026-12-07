package com.bigwhoop.launcher.datos

import android.content.Context
import java.io.File

/**
 * Ajustes de imagen y sonido, con nombres sencillos. Por dentro son claves de scummvm.ini.
 *
 * - El **perfil recomendado** va en la sección global [scummvm] y depende de la pantalla
 *   (16:9 o 4:3, ver plan §5b). Lo escribe el launcher al arrancar.
 * - Los **ajustes personalizados** de un juego van en su sección; "Recomendado" es no poner la clave,
 *   así el juego usa el perfil global. "Restaurar valores" quita todas las claves del juego.
 */
object Ajustes {

    /** Una opción del menú de ajustes: un texto para el usuario y el valor que se escribe en el ini. */
    data class Valor(val texto: String, val ini: String)

    /** Un ajuste: su nombre, la clave de scummvm.ini y los valores posibles (sin contar "Recomendado"). */
    data class Ajuste(val nombre: String, val clave: String, val valores: List<Valor>)

    private fun siNo(si: String = "Sí", no: String = "No") = listOf(Valor(si, "true"), Valor(no, "false"))
    private fun volumen() = (0..10).map { Valor("${it * 10} %", (it * 256 / 10).coerceAtMost(256).toString()) }

    private val IMAGEN_Y_VOLUMEN = listOf(
        Ajuste(
            "Imagen", "stretch_mode", listOf(
                Valor("Original (con bandas)", "fit"),
                Valor("Pantalla completa", "stretch"),
                Valor("Píxel perfecto", "pixel-perfect"),
                Valor("Forzar 4:3", "fit_force_aspect"),
            ),
        ),
        Ajuste("Filtro", "filtering", listOf(Valor("Nítido", "false"), Valor("Suave", "true"))),
        // Shaders de shaders.dat (D-014)
        ImagenSonido.SHADER,
        Ajuste("Corregir proporción", "aspect_ratio", siNo()),
        Ajuste("Subtítulos", "subtitles", siNo()),
        // speech_mute es al revés: "true" quita las voces.
        Ajuste("Voces", "speech_mute", listOf(Valor("Sí", "false"), Valor("No", "true"))),
        Ajuste("Volumen de la música", "music_volume", volumen()),
        Ajuste("Volumen de los efectos", "sfx_volume", volumen()),
        Ajuste("Volumen de las voces", "speech_volume", volumen()),
    )

    private val MANDO = listOf(
        // Perfil de mando (D-013): se escribe con Mando.escribirJuego, que pone también sus botones.
        Ajuste("Mando", Mando.CLAVE, Mando.PLANTILLAS.map { Valor(it.nombre, it.id) }),
        // Claves propias de ScummVM para el cursor con el stick (virtual-mouse.cpp): 0–7, con 2 en Android.
        Ajuste(
            "Velocidad del cursor", "kbdmouse_speed", listOf(
                Valor("Muy lenta", "0"), Valor("Lenta", "1"), Valor("Normal", "2"),
                Valor("Rápida", "4"), Valor("Muy rápida", "6"),
            ),
        ),
        // Recorrido del stick que no mueve el cursor (en miles, sobre 32767); 3 por defecto.
        Ajuste(
            "Zona muerta del stick", "joystick_deadzone", listOf(
                Valor("Pequeña", "1"), Valor("Normal", "3"), Valor("Grande", "6"),
            ),
        ),
    )

    /** Ajustes fijos (los de sonido dependen de la carpeta de juegos: ver [lista]). */
    val LISTA = IMAGEN_Y_VOLUMEN + MANDO

    /** Claves que puede tener un juego: las fijas y las de sonido. */
    private val CLAVES_JUEGO = LISTA.map { it.clave } + ImagenSonido.CLAVES_SONIDO

    /** Lista completa para la pantalla, con las filas de sonido (música, AdLib, soundfont) en su sitio. */
    fun lista(sonido: List<Ajuste>): List<Ajuste> = IMAGEN_Y_VOLUMEN + sonido + MANDO

    /**
     * Filas de "Para todos los juegos" (sección [scummvm]) y si tienen "Recomendado" (= sin clave,
     * lo que decida ScummVM). El mando y la soundfont siempre tienen un valor.
     */
    fun listaGlobal(sonido: List<Ajuste>): List<Pair<Ajuste, Boolean>> = buildList {
        add(LISTA.first { it.clave == Mando.CLAVE } to false)
        add(ImagenSonido.SHADER to false)
        sonido.forEach { add(it to (it.clave != "soundfont")) }
    }

    /** Formato de la pantalla del dispositivo, a partir de ancho/alto (siempre ≥ 1). */
    enum class Formato { PANORAMICO, CLASICO }

    fun formato(relacion: Double): Formato = if (relacion >= 1.5) Formato.PANORAMICO else Formato.CLASICO

    /**
     * Perfil recomendado global. Los juegos (casi todos 4:3) se ven enteros y lo más grandes posible:
     * en 16:9 con bandas a los lados, en 4:3 llenando casi toda la pantalla.
     *
     * En 4:3 se usaba «píxel perfecto» (solo escalado entero, plan §5b), pero en pantallas de unos
     * 1240×1080 (la de abajo de la Thor, la Retroid Classic) un juego de 640×480 solo cabe a ×1 y se
     * veía pequeño en el centro (5-dic-2026). Quien lo prefiera lo pone por juego en Ajustes.
     */
    fun perfilRecomendado(formato: Formato): Map<String, String> = buildMap {
        put("stretch_mode", "fit")
        put("aspect_ratio", "true")
        put("filtering", "false")
        put("subtitles", "true")
        // Hollywood Monsters está "en pruebas" en ScummVM: sin este aviso se entra directo (D-001).
        put("enable_unsupported_game_warning", "false")
        // Al salir del juego se vuelve a la ruleta, nunca a la lista de ScummVM.
        put("gui_return_to_launcher_at_exit", "false")
        put("confirm_exit", "false")
        // Aviso de ScummVM sobre el nuevo acceso a ficheros de Android (base/main.cpp): sale al
        // arrancar cada juego hasta que se pulsa OK. Las carpetas las gestiona el launcher, no hace falta.
        put("android_saf_dialog_shown", "true")
        // Táctil en los menús de ScummVM (pausa, guardar, opciones) como el touchpad de un
        // portátil: el dedo mueve el puntero en vez de pulsar donde toca. En los juegos 2D ya
        // es así por defecto; aquí se dejan los tres fijos para que no dependan de ScummVM.
        put("touch_mode_menus", "touchpad")
        put("touch_mode_2d_games", "touchpad")
        put("touch_mode_3d_games", "gamepad")
    }

    fun ini(contexto: Context) = File(contexto.filesDir, "scummvm.ini")

    /** Escribe el perfil recomendado en [scummvm]. Devuelve false si no hacía falta tocar nada. */
    fun aplicarPerfil(contexto: Context, formato: Formato, carpetaJuegos: File?): Boolean {
        // El ini lo crea ScummVM la primera vez que arranca (con la detección). Antes no se toca,
        // para que ScummVM haga su puesta en marcha normal.
        if (!ini(contexto).isFile) return false
        val editor = EditorIni(ini(contexto))
        var cambios = false
        for ((clave, valor) in perfilRecomendado(formato)) {
            if (editor.leer("scummvm", clave) != valor) {
                editor.poner("scummvm", clave, valor)
                cambios = true
            }
        }
        // Perfiles de mando: global siempre presente y plantillas al día (D-013).
        cambios = Mando.ponerAlDia(editor) || cambios
        // Soundfont incluida y ROM del MT-32 del usuario (D-014).
        cambios = ImagenSonido.ponerAlDia(
            editor,
            ImagenSonido.soundfontIncluida(contexto.filesDir),
            ImagenSonido.carpetaMt32(carpetaJuegos),
        ) || cambios
        if (cambios) editor.guardar()
        return cambios
    }

    /** Valores personalizados de un juego: clave → valor del ini (las que faltan son "Recomendado"). */
    fun leerJuego(contexto: Context, target: String): Map<String, String> {
        val editor = EditorIni(ini(contexto))
        return CLAVES_JUEGO.mapNotNull { c -> editor.leer(target, c)?.let { c to it } }.toMap()
    }

    /** Guarda un ajuste del juego; null = volver a "Recomendado". */
    fun guardarJuego(contexto: Context, target: String, clave: String, valor: String?) {
        EditorIni(ini(contexto)).apply {
            if (clave == Mando.CLAVE) Mando.escribirJuego(this, target, valor) else poner(target, clave, valor)
            guardar()
        }
    }

    fun restaurarJuego(contexto: Context, target: String) {
        EditorIni(ini(contexto)).apply {
            CLAVES_JUEGO.forEach { if (it != Mando.CLAVE) poner(target, it, null) }
            Mando.escribirJuego(this, target, null)
            guardar()
        }
    }

    /** Valores de "Para todos los juegos" ([scummvm]). El mando siempre tiene una plantilla. */
    fun leerGlobal(contexto: Context, claves: List<String>): Map<String, String> {
        val editor = EditorIni(ini(contexto))
        return claves.mapNotNull { c ->
            val v = if (c == Mando.CLAVE) Mando.leerGlobal(editor) else editor.leer("scummvm", c)
            v?.let { c to it }
        }.toMap()
    }

    /** Guarda un ajuste de todos los juegos; null = quitar la clave (lo que decida ScummVM). */
    fun guardarGlobal(contexto: Context, clave: String, valor: String?) {
        if (!ini(contexto).isFile) return
        EditorIni(ini(contexto)).apply {
            if (clave == Mando.CLAVE) Mando.escribirGlobal(this, valor ?: Mando.POR_DEFECTO.id) else poner("scummvm", clave, valor)
            guardar()
        }
    }
}

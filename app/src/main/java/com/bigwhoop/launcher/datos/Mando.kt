package com.bigwhoop.launcher.datos

/**
 * Perfiles de mando (D-013). El parche 0010 traduce el mando a ratón y teclas antes de los mapas
 * de cada motor, según estas claves de scummvm.ini (en [scummvm] para todos, o en la sección de un
 * juego para ese juego):
 *
 * - `bw_mando=<plantilla>`: `original` (o sin clave) deja ScummVM tal cual.
 * - `bw_mando_<botón>=<acción>`: un botón sin clave se deja a ScummVM.
 *
 * Las plantillas son genéricas: no dependen de ningún juego, así que valen para cualquiera que
 * se importe. Lo único que mira el juego es su motor (los 3D sin ratón van en "original").
 */
object Mando {

    const val CLAVE = "bw_mando"
    const val ORIGINAL = "original"

    /** Botones que traduce el parche, con el nombre que se ve en pantalla. */
    val BOTONES = listOf(
        "a" to "A", "b" to "B", "x" to "X", "y" to "Y",
        "l1" to "L1", "r1" to "R1", "l2" to "L2", "r2" to "R2",
        "select" to "Select", "l3" to "L3", "r3" to "R3",
        // La cruceta entera: con "raton" mueve el cursor en todos los juegos (D-033)
        "cruceta" to "Cruceta",
    )

    /** Acciones que entiende el parche, con su descripción. */
    val ACCIONES = linkedMapOf(
        "clic_izq" to "Clic izquierdo",
        "clic_der" to "Clic derecho",
        "clic_medio" to "Clic central",
        "esc" to "Esc (saltar escena)",
        "punto" to "Punto (saltar frase)",
        "espacio" to "Espacio (pausa)",
        "intro" to "Intro",
        "f5" to "F5 (menú del juego)",
        "rueda_arriba" to "Rueda arriba",
        "rueda_abajo" to "Rueda abajo",
        "cursor_lento" to "Cursor lento",
        "raton" to "Mover el ratón (solo la cruceta)",
        // Saca o quita el teclado en pantalla en cualquier juego (D-045, parche 0021)
        "teclado" to "Teclado en pantalla",
        // Lo mismo que sin clave, pero en la sección de un juego quita el botón a la plantilla global (D-043)
        "juego" to "Lo que haga el juego",
        "nada" to "Nada",
    )

    data class Plantilla(val id: String, val nombre: String, val botones: Map<String, String>)

    val CLASICO = Plantilla(
        "clasico", "Clásico", mapOf(
            "a" to "clic_izq",
            "b" to "clic_der",
            "x" to "punto",
            "y" to "esc",
            "l1" to "cursor_lento",
            // Para escribir donde el juego no saca el teclado solo, como al guardar partida (D-045).
            // Antes era clic central, que casi ningún juego usa.
            "r1" to "teclado",
            "l2" to "rueda_arriba",
            "r2" to "rueda_abajo",
            "select" to "f5",
            "l3" to "espacio",
            "r3" to "intro",
            // Sin seta analógica (Retroid Pocket Classic) es la única forma de mover el cursor, y
            // los motores usan la cruceta para andar o como flechas (D-033)
            "cruceta" to "raton",
        ),
    )

    val CAMBIADO = Plantilla("cambiado", "A↔B cambiados", CLASICO.botones + mapOf("a" to "clic_der", "b" to "clic_izq"))

    val ORIGINAL_SCUMMVM = Plantilla(ORIGINAL, "Original de ScummVM", emptyMap())

    val PLANTILLAS = listOf(CLASICO, CAMBIADO, ORIGINAL_SCUMMVM)

    /** La de todos los juegos si el usuario no ha elegido otra. */
    val POR_DEFECTO = CLASICO

    /** Motores 3D que se juegan con el mando propio de ScummVM, sin ratón (Grim Fandango, Monkey Island 4). */
    val MOTORES_SIN_RATON = setOf("grim")

    /**
     * Juegos (gameid de ScummVM) que se mueven con la cruceta y no usan el ratón al jugar: Crusader
     * No Remorse y No Regret (D-043). Con cualquier plantilla que no sea la original, su cruceta va
     * al juego en vez de mover el ratón; el resto de botones sigue la plantilla.
     */
    val JUEGOS_CRUCETA_DEL_JUEGO = setOf("remorse", "regret")

    fun plantilla(id: String?): Plantilla? = PLANTILLAS.firstOrNull { it.id == id }

    fun claveBoton(boton: String) = "${CLAVE}_$boton"

    /** Todas las claves que puede escribir el launcher (para "Restaurar"). */
    val CLAVES: List<String> = listOf(CLAVE) + BOTONES.map { claveBoton(it.first) }

    /**
     * Claves que deja la plantilla en una sección; null = quitar la clave. Sin plantilla, se quita todo,
     * salvo en los juegos de [JUEGOS_CRUCETA_DEL_JUEGO], que guardan la cruceta para el juego.
     */
    fun claves(p: Plantilla?, gameId: String? = null): Map<String, String?> = buildMap {
        put(CLAVE, p?.id)
        BOTONES.forEach { (b, _) -> put(claveBoton(b), p?.botones?.get(b)) }
        if (gameId in JUEGOS_CRUCETA_DEL_JUEGO && p?.id != ORIGINAL) put(claveBoton("cruceta"), "juego")
    }

    /** Escribe las claves en la sección. Devuelve true si algo cambió. */
    private fun asegurar(editor: EditorIni, seccion: String, p: Plantilla?, gameId: String? = null): Boolean {
        var cambios = false
        for ((clave, valor) in claves(p, gameId)) {
            if (editor.leer(seccion, clave) != valor) {
                editor.poner(seccion, clave, valor)
                cambios = true
            }
        }
        return cambios
    }

    /**
     * La plantilla que toca a un juego cuando se elige [id] en sus ajustes. null es "Recomendado"
     * (la de todos los juegos), salvo en los motores sin ratón, que siempre necesitan la original.
     */
    fun paraJuego(id: String?, engineId: String?): Plantilla? =
        plantilla(id) ?: if (engineId in MOTORES_SIN_RATON) ORIGINAL_SCUMMVM else null

    /** Guarda en la sección de un juego la plantilla elegida (null = "Recomendado"). */
    fun escribirJuego(editor: EditorIni, target: String, id: String?) {
        asegurar(editor, target, paraJuego(id, editor.leer(target, "engineid")), editor.leer(target, "gameid"))
    }

    /** Guarda la plantilla de todos los juegos en [scummvm]. */
    fun escribirGlobal(editor: EditorIni, id: String) {
        asegurar(editor, "scummvm", plantilla(id) ?: POR_DEFECTO)
    }

    fun leerGlobal(editor: EditorIni): String = plantilla(editor.leer("scummvm", CLAVE))?.id ?: POR_DEFECTO.id

    /**
     * Al arrancar el launcher, con ScummVM parado:
     * - [scummvm] lleva siempre una plantilla (Clásico si no hay ninguna), con sus botones al día;
     * - cada juego con plantilla propia conocida se pone al día (por si cambió la plantilla);
     * - los juegos de motores sin ratón sin elección propia pasan a "original";
     * - los de [JUEGOS_CRUCETA_DEL_JUEGO] sin elección propia guardan solo la cruceta para el juego.
     * Una plantilla desconocida (escrita a mano) no se toca. Devuelve true si algo cambió.
     */
    fun ponerAlDia(editor: EditorIni): Boolean {
        val global = editor.leer("scummvm", CLAVE)
        var cambios = if (global == null || plantilla(global) != null) asegurar(editor, "scummvm", plantilla(global) ?: POR_DEFECTO) else false
        for (seccion in editor.secciones()) {
            if (seccion == "scummvm") continue
            val engineId = editor.leer(seccion, "engineid") ?: continue
            val gameId = editor.leer(seccion, "gameid")
            val propia = editor.leer(seccion, CLAVE)
            when {
                propia == null && engineId in MOTORES_SIN_RATON -> cambios = asegurar(editor, seccion, ORIGINAL_SCUMMVM) || cambios
                propia == null && gameId in JUEGOS_CRUCETA_DEL_JUEGO -> cambios = asegurar(editor, seccion, null, gameId) || cambios
                propia != null && plantilla(propia) != null -> cambios = asegurar(editor, seccion, plantilla(propia), gameId) || cambios
            }
        }
        return cambios
    }
}

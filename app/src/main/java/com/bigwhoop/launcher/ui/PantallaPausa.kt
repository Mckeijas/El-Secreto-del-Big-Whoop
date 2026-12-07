package com.bigwhoop.launcher.ui

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bigwhoop.launcher.R
import com.bigwhoop.launcher.datos.Ajustes
import com.bigwhoop.launcher.datos.EstadoMotor
import com.bigwhoop.launcher.datos.ImagenSonido
import com.bigwhoop.launcher.datos.MenuMotor
import com.bigwhoop.launcher.datos.OpcionesJuego
import com.bigwhoop.launcher.datos.PartidaMotor
import org.scummvm.scummvm.ScummVMActivity
import kotlin.math.roundToInt

/** Entradas del menú principal de pausa. */
enum class OpcionPausa(val texto: Int) {
    CONTINUAR(R.string.pausa_continuar),
    GUARDAR(R.string.pausa_guardar),
    CARGAR(R.string.pausa_cargar),
    OPCIONES(R.string.pausa_opciones_sonido),
    IMAGEN(R.string.pausa_imagen),
    PISTAS(R.string.pausa_pistas),
    TECLAS(R.string.pausa_teclas),
    SALIR(R.string.pausa_salir),
}

/**
 * Cómo se cierra el menú: qué pedir al motor, si hay que salir a la ruleta y las opciones de sonido
 * tal como han quedado (null si el motor no las ha dado).
 */
data class CierrePausa(
    val accion: MenuMotor.Accion? = null,
    val salir: Boolean = false,
    val opciones: OpcionesJuego? = null,
)

private enum class Seccion { PRINCIPAL, GUARDAR, CARGAR, OPCIONES, IMAGEN, TECLAS }

/** Filas de las pantallas de opciones: las de [imagen] van en «Imagen»; las demás, en «Sonido y subtítulos». */
private enum class FilaOpcion(val texto: Int, val imagen: Boolean = false) {
    MUSICA(R.string.pausa_op_musica),
    EFECTOS(R.string.pausa_op_efectos),
    VOCES(R.string.pausa_op_voces),
    DIALOGOS(R.string.pausa_op_dialogos),
    VELOCIDAD(R.string.pausa_op_velocidad),
    SILENCIO(R.string.pausa_op_silencio),
    ESTIRADO(R.string.pausa_op_estirado, imagen = true),
    FILTRO(R.string.pausa_op_filtro, imagen = true),
    SHADER(R.string.pausa_op_shader, imagen = true),
    PROPORCION(R.string.pausa_op_proporcion, imagen = true),
}

private fun filas(s: Seccion) = FilaOpcion.entries.filter { it.imagen == (s == Seccion.IMAGEN) }

/** Formatos de imagen, con los mismos textos que en Ajustes. */
private val ESTIRADOS = Ajustes.LISTA.first { it.clave == "stretch_mode" }.valores

/**
 * Menú de pausa propio (D-008, D-010), sobre el juego oscurecido, con sus pantallas de guardar,
 * cargar y sonido. Mando: ▲▼ elegir, ◀▶ cambiar una opción, A aceptar, B volver, Start continuar.
 * Sobrescribir, cargar y salir piden una segunda pulsación.
 *
 * [estado] es lo que ha contado el motor al abrirse el menú (parche 0007). Si es null (el motor no
 * ha contestado a tiempo), guardar, cargar y opciones abren los diálogos de ScummVM, como antes.
 */
@Composable
fun PantallaPausa(
    titulo: String?,
    estado: EstadoMotor?,
    miniatura: suspend (Int) -> ImageBitmap?,
    onCerrar: (CierrePausa) -> Unit,
    /** Cuántas guías tiene el juego («Pistas»); 0 = ninguna. */
    guias: Int = 0,
    /** false mientras «Pistas» está encima: el menú no recibe teclas. */
    activo: Boolean = true,
    onPistas: () -> Unit = {},
) {
    var seccion by remember { mutableStateOf(Seccion.PRINCIPAL) }
    val indices = remember { mutableStateMapOf<Seccion, Int>() }
    /** Fila elegida de la sección actual; se lee al momento (también desde los clics). */
    fun elegida() = indices[seccion] ?: 0
    var confirmar by remember { mutableStateOf(false) }
    var opciones by remember { mutableStateOf(estado?.opciones) }
    val foco = remember { FocusRequester() }

    // Entrada: el fondo se oscurece y la tarjeta aparece creciendo con un pequeño rebote.
    val entrada = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        foco.requestFocus()
        entrada.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = 500f))
    }
    val latido = rememberInfiniteTransition(label = "latido")
    val brillo by latido.animateFloat(
        0.35f, 0.6f,
        infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "brillo",
    )

    // --- Lo que hay en cada sección ----------------------------------------------------------
    val principal = OpcionPausa.entries
    fun aviso(o: OpcionPausa): Int? = when {
        o == OpcionPausa.PISTAS && guias == 0 -> R.string.pausa_sin_pistas
        estado == null -> null
        o == OpcionPausa.GUARDAR && !estado.puedeGuardar -> R.string.pausa_no_guardar
        o == OpcionPausa.CARGAR && estado.partidas.isEmpty() -> R.string.pausa_sin_partidas
        o == OpcionPausa.CARGAR && !estado.puedeCargar -> R.string.pausa_no_cargar
        else -> null
    }
    val ranuraNueva = estado?.let { MenuMotor.ranuraNueva(it) }
    // En «Guardar», null es «Nueva partida».
    val filasGuardar: List<PartidaMotor?> =
        (if (ranuraNueva != null) listOf(null) else emptyList()) + estado?.partidas.orEmpty().filter { !it.protegida }
    val filasCargar = estado?.partidas.orEmpty()

    fun tamano(s: Seccion) = when (s) {
        Seccion.PRINCIPAL -> principal.size
        Seccion.GUARDAR -> filasGuardar.size
        Seccion.CARGAR -> filasCargar.size
        Seccion.OPCIONES, Seccion.IMAGEN -> filas(s).size
        Seccion.TECLAS -> MenuMotor.TECLAS.size
    }

    /** Fila de opciones elegida en la sección actual (null fuera de las pantallas de opciones). */
    fun filaElegida() = filas(seccion).getOrNull(elegida())?.takeIf { seccion == Seccion.OPCIONES || seccion == Seccion.IMAGEN }

    // --- Acciones ------------------------------------------------------------------------------
    fun cerrar(accion: MenuMotor.Accion? = null, salir: Boolean = false) =
        onCerrar(CierrePausa(accion, salir, opciones))

    fun ir(s: Seccion) {
        seccion = s
        if (s != Seccion.PRINCIPAL) indices[s] = 0
        confirmar = false
    }

    fun mover(paso: Int) {
        val n = tamano(seccion)
        if (n == 0) return
        indices[seccion] = Math.floorMod(elegida() + paso, n)
        confirmar = false
    }

    /** Moverse por el panel de teclas: [fila] ±1 es arriba/abajo, [columna] ±1 izquierda/derecha. */
    fun moverTecla(fila: Int, columna: Int) {
        val n = MenuMotor.TECLAS.size
        val porFila = MenuMotor.TECLAS_POR_FILA
        val i = elegida()
        val destino = when {
            columna != 0 -> (i + columna).coerceIn(0, n - 1)
            else -> {
                val d = i + fila * porFila
                when {
                    d < 0 -> i
                    // Bajando a la última fila, que es más corta: a su última tecla
                    d >= n -> if (i / porFila < (n - 1) / porFila) n - 1 else i
                    else -> d
                }
            }
        }
        indices[Seccion.TECLAS] = destino
    }

    fun cambiar(fila: FilaOpcion, paso: Int) {
        val o = opciones ?: return
        fun porcentaje(v: Int, max: Int): Int {
            val p = ((v * 100f / max) / 10f).roundToInt() * 10
            return ((p + paso * 10).coerceIn(0, 100) * max / 100f).roundToInt()
        }
        opciones = when (fila) {
            FilaOpcion.MUSICA -> o.copy(musica = porcentaje(o.musica, 256))
            FilaOpcion.EFECTOS -> o.copy(efectos = porcentaje(o.efectos, 256))
            FilaOpcion.VOCES -> o.copy(voces = porcentaje(o.voces, 256))
            FilaOpcion.VELOCIDAD -> o.copy(velocidadTexto = porcentaje(o.velocidadTexto, 255))
            FilaOpcion.DIALOGOS -> {
                val todos = OpcionesJuego.Dialogos.entries
                o.conDialogos(todos[Math.floorMod(o.dialogos.ordinal + paso, todos.size)])
            }
            FilaOpcion.SILENCIO -> o.copy(silencio = !o.silencio)
            FilaOpcion.ESTIRADO -> {
                val i = ESTIRADOS.indexOfFirst { it.ini == o.estirado }.coerceAtLeast(0)
                o.copy(estirado = ESTIRADOS[Math.floorMod(i + paso, ESTIRADOS.size)].ini)
            }
            FilaOpcion.FILTRO -> o.copy(suave = !o.suave)
            FilaOpcion.SHADER -> {
                // Un shader que no está en la lista corta (puesto a mano) cuenta como el primero
                val lista = ImagenSonido.SHADERS
                val i = lista.indexOfFirst { it.ini == o.shader }.coerceAtLeast(0)
                o.copy(shader = lista[Math.floorMod(i + paso, lista.size)].ini)
            }
            FilaOpcion.PROPORCION -> o.copy(proporcion = !o.proporcion)
        }
    }

    fun aceptar() {
        when (seccion) {
            Seccion.PRINCIPAL -> {
                val o = principal.getOrNull(elegida()) ?: return
                if (aviso(o) != null) return
                when (o) {
                    OpcionPausa.CONTINUAR -> cerrar()
                    OpcionPausa.GUARDAR ->
                        if (estado == null) cerrar(MenuMotor.Accion.Dialogo(ScummVMActivity.MENU_ACTION_SAVE)) else ir(Seccion.GUARDAR)
                    OpcionPausa.CARGAR ->
                        if (estado == null) cerrar(MenuMotor.Accion.Dialogo(ScummVMActivity.MENU_ACTION_LOAD)) else ir(Seccion.CARGAR)
                    OpcionPausa.OPCIONES ->
                        if (estado == null) cerrar(MenuMotor.Accion.Dialogo(ScummVMActivity.MENU_ACTION_OPTIONS)) else ir(Seccion.OPCIONES)
                    OpcionPausa.IMAGEN ->
                        if (estado == null) cerrar(MenuMotor.Accion.Dialogo(ScummVMActivity.MENU_ACTION_OPTIONS)) else ir(Seccion.IMAGEN)
                    OpcionPausa.PISTAS -> onPistas()
                    OpcionPausa.TECLAS -> ir(Seccion.TECLAS)
                    OpcionPausa.SALIR -> if (confirmar) cerrar(salir = true) else confirmar = true
                }
            }
            Seccion.GUARDAR -> {
                if (elegida() !in filasGuardar.indices) return
                val p = filasGuardar[elegida()]
                when {
                    p == null && ranuraNueva != null -> cerrar(MenuMotor.Accion.Guardar(ranuraNueva, MenuMotor.descripcionNueva()))
                    p != null && confirmar -> cerrar(MenuMotor.Accion.Guardar(p.ranura, MenuMotor.descripcionNueva()))
                    else -> confirmar = true
                }
            }
            Seccion.CARGAR -> {
                val p = filasCargar.getOrNull(elegida()) ?: return
                if (confirmar) cerrar(MenuMotor.Accion.Cargar(p.ranura)) else confirmar = true
            }
            Seccion.OPCIONES, Seccion.IMAGEN -> filaElegida()?.let { cambiar(it, 1) }
            Seccion.TECLAS -> MenuMotor.TECLAS.getOrNull(elegida())?.let { cerrar(MenuMotor.Accion.Tecla(it.nombre)) }
        }
    }

    fun atras() {
        if (seccion == Seccion.PRINCIPAL) cerrar() else ir(Seccion.PRINCIPAL)
    }

    BackHandler(enabled = activo) { atras() }
    // Al volver de «Pistas», el menú recupera el foco del mando.
    LaunchedEffect(activo) { if (activo) runCatching { foco.requestFocus() } }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = entrada.value.coerceIn(0f, 1f) }
            .background(Noche.FondoProfundo.copy(alpha = 0.72f))
            .focusRequester(foco)
            .focusable()
            .onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (e.key.nativeKeyCode) {
                    KeyEvent.KEYCODE_DPAD_UP -> { if (seccion == Seccion.TECLAS) moverTecla(-1, 0) else mover(-1); true }
                    KeyEvent.KEYCODE_DPAD_DOWN -> { if (seccion == Seccion.TECLAS) moverTecla(1, 0) else mover(1); true }
                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                        if (seccion == Seccion.TECLAS) moverTecla(0, -1) else filaElegida()?.let { cambiar(it, -1) }; true
                    }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        if (seccion == Seccion.TECLAS) moverTecla(0, 1) else filaElegida()?.let { cambiar(it, 1) }; true
                    }
                    KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> { aceptar(); true }
                    KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE -> { atras(); true }
                    KeyEvent.KEYCODE_BUTTON_START -> { cerrar(); true }
                    else -> false
                }
            }
            // Tocar fuera de la tarjeta también continúa.
            .clickable(interactionSource = null, indication = null) { cerrar() },
        contentAlignment = Alignment.Center,
    ) {
        val altoMax = maxHeight - 24.dp
        Box(
            Modifier.graphicsLayer {
                val e = 0.88f + 0.12f * entrada.value
                scaleX = e; scaleY = e
            },
        ) {
            AnimatedContent(
                targetState = seccion,
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(tween(220), initialScale = 0.94f)) togetherWith fadeOut(tween(120))
                },
                label = "seccion",
            ) { s ->
                when (s) {
                    Seccion.PRINCIPAL -> Tarjeta(420.dp, altoMax, scroll = true) {
                        Text(stringResource(R.string.pausa_titulo), style = Noche.marca)
                        if (!titulo.isNullOrBlank()) {
                            Text(
                                titulo,
                                style = MaterialTheme.typography.titleSmall,
                                color = Noche.TextoTenue,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        val i = indices[Seccion.PRINCIPAL] ?: 0
                        principal.forEachIndexed { n, o ->
                            val sel = n == i
                            val avisoTexto = aviso(o)
                            val texto = when {
                                sel && avisoTexto != null -> stringResource(avisoTexto)
                                sel && confirmar && o == OpcionPausa.SALIR -> stringResource(R.string.pausa_salir_confirmar)
                                else -> stringResource(o.texto)
                            }
                            Pildora(sel, brillo, onClick = { indices[Seccion.PRINCIPAL] = n; if (!sel) confirmar = false; aceptar() }) {
                                Text(
                                    texto,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = when {
                                        sel && (avisoTexto != null || confirmar) -> Noche.Naranja
                                        avisoTexto != null -> Noche.TextoTenue.copy(alpha = 0.5f)
                                        sel -> Noche.Texto
                                        else -> Noche.TextoTenue
                                    },
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        Ayuda(R.string.pausa_ayuda)
                    }

                    Seccion.GUARDAR, Seccion.CARGAR -> {
                        val guardar = s == Seccion.GUARDAR
                        val filas = if (guardar) filasGuardar else filasCargar
                        val i = indices[s] ?: 0
                        Tarjeta(600.dp, altoMax) {
                            Text(stringResource(if (guardar) R.string.pausa_guardar else R.string.pausa_cargar), style = Noche.marca)
                            if (guardar && ranuraNueva == null) {
                                Text(
                                    stringResource(R.string.pausa_ocupadas),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Noche.Naranja,
                                    textAlign = TextAlign.Center,
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            val lista = rememberLazyListState()
                            LaunchedEffect(i) { if (filas.isNotEmpty()) lista.animateScrollToItem((i - 1).coerceAtLeast(0)) }
                            LazyColumn(
                                state = lista,
                                modifier = Modifier.weight(1f, fill = false),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                itemsIndexed(filas) { n, p ->
                                    val sel = n == i
                                    val avisoFila = when {
                                        !sel || !confirmar || p == null -> null
                                        guardar -> stringResource(R.string.pausa_sobrescribir)
                                        else -> stringResource(R.string.pausa_salir_confirmar)
                                    }
                                    FilaPartida(
                                        partida = p,
                                        ranuraNueva = ranuraNueva,
                                        autoguardado = p != null && p.ranura == estado?.ranuraAutoguardado,
                                        sel = sel,
                                        brillo = brillo,
                                        aviso = avisoFila,
                                        miniatura = miniatura,
                                        onClick = { indices[s] = n; if (!sel) confirmar = false; aceptar() },
                                    )
                                }
                            }
                            Ayuda(R.string.pausa_ayuda_lista)
                        }
                    }

                    Seccion.OPCIONES, Seccion.IMAGEN -> {
                        val i = indices[s] ?: 0
                        val o = opciones ?: OpcionesJuego()
                        Tarjeta(520.dp, altoMax, scroll = true) {
                            Text(stringResource(if (s == Seccion.IMAGEN) R.string.pausa_imagen else R.string.pausa_opciones_sonido), style = Noche.marca)
                            Spacer(Modifier.height(4.dp))
                            filas(s).forEachIndexed { n, f ->
                                val sel = n == i
                                Pildora(sel, brillo, vertical = 6.dp, onClick = { indices[s] = n }) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            stringResource(f.texto),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (sel) Noche.Texto else Noche.TextoTenue,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Flecha("◀", sel) { indices[s] = n; cambiar(f, -1) }
                                        when (f) {
                                            FilaOpcion.MUSICA -> Barra(o.musica / 256f, sel)
                                            FilaOpcion.EFECTOS -> Barra(o.efectos / 256f, sel)
                                            FilaOpcion.VOCES -> Barra(o.voces / 256f, sel)
                                            FilaOpcion.VELOCIDAD -> Barra(o.velocidadTexto / 255f, sel)
                                            FilaOpcion.DIALOGOS -> Valor(
                                                stringResource(
                                                    when (o.dialogos) {
                                                        OpcionesJuego.Dialogos.VOCES_Y_SUBTITULOS -> R.string.pausa_dialogos_ambos
                                                        OpcionesJuego.Dialogos.SOLO_VOCES -> R.string.pausa_dialogos_voces
                                                        OpcionesJuego.Dialogos.SOLO_SUBTITULOS -> R.string.pausa_dialogos_subtitulos
                                                    },
                                                ),
                                                sel,
                                            )
                                            FilaOpcion.SILENCIO -> Valor(stringResource(if (o.silencio) R.string.pausa_si else R.string.pausa_no), sel)
                                            FilaOpcion.ESTIRADO -> Valor(ESTIRADOS.firstOrNull { it.ini == o.estirado }?.texto ?: o.estirado, sel)
                                            FilaOpcion.FILTRO -> Valor(stringResource(if (o.suave) R.string.pausa_filtro_suave else R.string.pausa_filtro_nitido), sel)
                                            FilaOpcion.SHADER -> Valor(
                                                ImagenSonido.SHADERS.firstOrNull { it.ini == o.shader }?.texto
                                                    ?: o.shader.substringAfterLast('/').substringBeforeLast('.'),
                                                sel,
                                            )
                                            FilaOpcion.PROPORCION -> Valor(stringResource(if (o.proporcion) R.string.pausa_si else R.string.pausa_no), sel)
                                        }
                                        Flecha("▶", sel) { indices[s] = n; cambiar(f, 1) }
                                    }
                                }
                            }
                            Ayuda(R.string.pausa_ayuda_opciones)
                        }
                    }

                    Seccion.TECLAS -> {
                        val i = indices[s] ?: 0
                        Tarjeta(560.dp, altoMax, scroll = true) {
                            Text(stringResource(R.string.pausa_teclas), style = Noche.marca)
                            Text(
                                stringResource(R.string.pausa_teclas_texto),
                                style = MaterialTheme.typography.labelMedium,
                                color = Noche.TextoTenue,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(4.dp))
                            MenuMotor.TECLAS.chunked(MenuMotor.TECLAS_POR_FILA).forEachIndexed { f, fila ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    fila.forEachIndexed { c, t ->
                                        val n = f * MenuMotor.TECLAS_POR_FILA + c
                                        BotonTecla(t.texto, n == i, brillo, Modifier.weight(1f)) {
                                            indices[s] = n
                                            aceptar()
                                        }
                                    }
                                    // La última fila es más corta: las teclas mantienen su ancho
                                    repeat(MenuMotor.TECLAS_POR_FILA - fila.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                            Ayuda(R.string.pausa_ayuda_teclas)
                        }
                    }
                }
            }
        }
    }
}

/** Tarjeta del menú: degradado morado, borde naranja→violeta; no deja pasar los toques al fondo. */
@Composable
private fun Tarjeta(ancho: Dp, altoMax: Dp, scroll: Boolean = false, contenido: @Composable ColumnScope.() -> Unit) {
    val forma = RoundedCornerShape(28.dp)
    Column(
        Modifier
            .widthIn(min = 320.dp, max = ancho)
            .heightIn(max = altoMax)
            .clip(forma)
            .background(Brush.verticalGradient(listOf(Noche.Superficie, Noche.Fondo)))
            .border(2.dp, Brush.linearGradient(listOf(Noche.Naranja, Noche.Violeta)), forma)
            .clickable(interactionSource = null, indication = null) { } // no continuar al tocar la tarjeta
            .then(if (scroll) Modifier.verticalScroll(rememberScrollState()) else Modifier)
            .padding(horizontal = 22.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        content = contenido,
    )
}

/**
 * La fila elegida se desplaza hasta verse dentro de la tarjeta. Sin esto, con la cruceta se podía
 * elegir una fila que no cabía (p. ej. «Salir» tras añadir «Teclas») y la lista no bajaba.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.seguirSeleccion(sel: Boolean): Modifier {
    val traer = remember { BringIntoViewRequester() }
    LaunchedEffect(sel) { if (sel) runCatching { traer.bringIntoView() } }
    return this.bringIntoViewRequester(traer)
}

/** Fila elegible con forma de píldora; la elegida late en violeta con borde naranja. */
@Composable
private fun Pildora(
    sel: Boolean,
    brillo: Float,
    vertical: Dp = 9.dp,
    forma: Shape = RoundedCornerShape(50),
    onClick: () -> Unit,
    contenido: @Composable () -> Unit,
) {
    Box(
        Modifier
            .seguirSeleccion(sel)
            .fillMaxWidth()
            .clip(forma)
            .then(
                if (sel) Modifier
                    .background(
                        Brush.horizontalGradient(
                            0f to Noche.Violeta.copy(alpha = brillo + 0.25f),
                            1f to Noche.Violeta.copy(alpha = brillo * 0.4f),
                        ),
                    )
                    .border(1.5.dp, Noche.Naranja.copy(alpha = brillo + 0.2f), forma)
                else Modifier.background(Color.Transparent),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = vertical),
        contentAlignment = Alignment.Center,
    ) { contenido() }
}

/** Un botón del panel de teclas, con forma de tecla; el elegido late como las píldoras. */
@Composable
private fun BotonTecla(texto: String, sel: Boolean, brillo: Float, modifier: Modifier, onClick: () -> Unit) {
    val forma = RoundedCornerShape(12.dp)
    Box(
        modifier
            .seguirSeleccion(sel)
            .height(44.dp)
            .clip(forma)
            .background(if (sel) Noche.Violeta.copy(alpha = brillo + 0.25f) else Noche.FondoProfundo.copy(alpha = 0.8f))
            .border(
                if (sel) 2.dp else 1.dp,
                if (sel) Noche.Naranja.copy(alpha = brillo + 0.2f) else Noche.Violeta.copy(alpha = 0.5f),
                forma,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            texto,
            style = MaterialTheme.typography.titleSmall,
            color = if (sel) Noche.Texto else Noche.TextoTenue,
            maxLines = 1,
        )
    }
}

/** Una partida (o «Nueva partida» si [partida] es null) con su miniatura, fecha y tiempo jugado. */
@Composable
private fun FilaPartida(
    partida: PartidaMotor?,
    ranuraNueva: Int?,
    autoguardado: Boolean,
    sel: Boolean,
    brillo: Float,
    aviso: String?,
    miniatura: suspend (Int) -> ImageBitmap?,
    onClick: () -> Unit,
) {
    val imagen by produceState<ImageBitmap?>(null, partida?.ranura, partida?.conMiniatura) {
        value = if (partida != null && partida.conMiniatura) miniatura(partida.ranura) else null
    }
    Pildora(sel, brillo, vertical = 6.dp, forma = RoundedCornerShape(18.dp), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(width = 96.dp, height = 60.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Noche.FondoProfundo)
                    .border(1.dp, if (sel) Noche.Naranja.copy(alpha = 0.7f) else Noche.Violeta.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                val img = imagen
                if (img != null) {
                    Image(img, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Text(if (partida == null) "+" else "♦", style = MaterialTheme.typography.titleLarge, color = Noche.VioletaClaro)
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        partida == null -> stringResource(R.string.pausa_nueva)
                        partida.descripcion.isNotBlank() -> partida.descripcion
                        else -> stringResource(R.string.pausa_ranura, partida.ranura)
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = if (sel) Noche.Texto else Noche.TextoTenue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val detalle = if (partida == null) {
                    ranuraNueva?.let { stringResource(R.string.pausa_nueva_detalle, it) }.orEmpty()
                } else {
                    listOfNotNull(
                        if (autoguardado) stringResource(R.string.pausa_autoguardado) else stringResource(R.string.pausa_ranura, partida.ranura),
                        listOf(partida.fecha, partida.hora).filter { it.isNotBlank() }.joinToString(" ").ifBlank { null },
                        partida.tiempoJugado.ifBlank { null }?.let { stringResource(R.string.pausa_jugado, it) },
                    ).joinToString(" · ")
                }
                Text(
                    aviso ?: detalle,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (aviso != null) Noche.Naranja else Noche.TextoTenue,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun Flecha(texto: String, sel: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 2.dp),
    ) {
        Text(texto, style = MaterialTheme.typography.labelLarge, color = if (sel) Noche.Naranja else Noche.TextoTenue.copy(alpha = 0.5f))
    }
}

/** Barra de volumen o velocidad, con el porcentaje. */
@Composable
private fun Barra(fraccion: Float, sel: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(width = 120.dp, height = 8.dp)
                .clip(RoundedCornerShape(50))
                .background(Noche.FondoProfundo),
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraccion.coerceIn(0f, 1f))
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(Noche.Naranja, Noche.Violeta))),
            )
        }
        Text(
            "${(fraccion * 100).roundToInt()}%",
            style = MaterialTheme.typography.labelMedium,
            color = if (sel) Noche.Texto else Noche.TextoTenue,
            textAlign = TextAlign.End,
            modifier = Modifier.width(44.dp),
        )
    }
}

@Composable
private fun Valor(texto: String, sel: Boolean) {
    Text(
        texto,
        style = MaterialTheme.typography.labelLarge,
        color = if (sel) Noche.Texto else Noche.TextoTenue,
        textAlign = TextAlign.Center,
        modifier = Modifier.width(164.dp),
    )
}

@Composable
private fun Ayuda(texto: Int) {
    Spacer(Modifier.height(4.dp))
    Text(
        stringResource(texto),
        style = MaterialTheme.typography.labelMedium,
        color = Noche.TextoTenue,
        textAlign = TextAlign.Center,
    )
}

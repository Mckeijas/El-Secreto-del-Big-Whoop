package com.bigwhoop.launcher.ui

import android.view.KeyEvent
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.key
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bigwhoop.launcher.R
import com.bigwhoop.launcher.datos.Consola
import com.bigwhoop.launcher.datos.Historial
import com.bigwhoop.launcher.datos.Juego
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlinx.coroutines.launch

/**
 * Pantalla principal: ruleta de juegos a la izquierda y ficha del seleccionado a la derecha.
 *
 * Mando: cruceta arriba/abajo gira la ruleta, L1/R1 saltan de 10 en 10, izquierda/derecha cambian
 * de lista (Todos, Favoritos), A juega, X abre los ajustes, R2 las partidas guardadas,
 * Start marca o quita favorito, L2 abre las opciones de pantallas, Y elige otra carpeta de juegos,
 * Select (o ⟳) vuelve a buscar juegos en la carpeta, R3 (o Ⓒ) los créditos y L3 las guías del juego. También con el dedo.
 */
@Composable
fun PantallaRuleta(
    todos: List<Juego>,
    usos: Map<String, Historial.Entrada>,
    inicialTarget: String?,
    /** Lo que va a la derecha del número de juegos: versión y autor. */
    firma: String,
    onJugar: (Juego) -> Unit,
    onBuscar: () -> Unit,
    /** Vuelve a buscar juegos en la carpeta actual (Select o ⟳). Nunca se hace solo (D-035). */
    onRefrescar: () -> Unit,
    onAjustes: (Juego) -> Unit,
    onPartidas: (Juego) -> Unit,
    onFavorito: (Juego) -> Unit,
    onPantallas: () -> Unit,
    onSeleccion: (Juego?) -> Unit,
    onCreditos: () -> Unit,
    /** Guías del juego elegido (L3), D-018. */
    onPistas: (Juego) -> Unit,
) {
    var lista by rememberSaveable { mutableStateOf(Lista.TODOS) }
    // Juego que está en el centro; se conserva al cambiar de lista o al marcar favoritos.
    var actual by remember { mutableStateOf(inicialTarget) }

    val juegos = remember(lista, todos, usos) {
        when (lista) {
            Lista.TODOS -> todos
            Lista.FAVORITOS -> todos.filter { usos[it.target]?.favorito == true }
        }
    }
    val estado = remember(juegos) {
        EstadoRuleta(juegos.indexOfFirst { it.target == actual }.coerceAtLeast(0))
    }
    var seleccionado by remember(juegos) { mutableIntStateOf(estado.seleccionado(juegos.size)) }
    val juegoSeleccionado = juegos.getOrNull(seleccionado)
    LaunchedEffect(juegoSeleccionado) { onSeleccion(juegoSeleccionado) }
    val scope = rememberCoroutineScope()
    val foco = remember { FocusRequester() }
    LaunchedEffect(Unit) { foco.requestFocus() }

    fun jugar(indice: Int) = juegos.getOrNull(indice)?.let(onJugar)
    fun conActual(accion: (Juego) -> Unit) = juegos.getOrNull(estado.seleccionado(juegos.size))?.let(accion)
    fun cambiarLista(paso: Int) {
        lista = Lista.entries[Math.floorMod(lista.ordinal + paso, Lista.entries.size)]
    }

    // La captura del juego seleccionado, difuminada, de fondo a toda la pantalla.
    Box(Modifier.fillMaxSize()) {
    FondoCine(juegoSeleccionado?.ficha?.captura)
    Column(
        Modifier
            .fillMaxSize()
            .focusRequester(foco)
            .focusable()
            .onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                // En la Thor, X e Y llegan cruzados: se usan por la letra que llevan escrita (D-044).
                when (Consola.segunLetra(e.key.nativeKeyCode)) {
                    KeyEvent.KEYCODE_DPAD_UP -> { scope.launch { estado.mover(-1) }; true }
                    KeyEvent.KEYCODE_DPAD_DOWN -> { scope.launch { estado.mover(1) }; true }
                    KeyEvent.KEYCODE_BUTTON_L1, KeyEvent.KEYCODE_PAGE_UP -> { scope.launch { estado.mover(-10) }; true }
                    KeyEvent.KEYCODE_BUTTON_R1, KeyEvent.KEYCODE_PAGE_DOWN -> { scope.launch { estado.mover(10) }; true }
                    KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                        jugar(estado.seleccionado(juegos.size)); true
                    }
                    KeyEvent.KEYCODE_DPAD_LEFT -> { cambiarLista(-1); true }
                    KeyEvent.KEYCODE_DPAD_RIGHT -> { cambiarLista(1); true }
                    KeyEvent.KEYCODE_BUTTON_Y -> { onBuscar(); true }
                    KeyEvent.KEYCODE_BUTTON_X -> { conActual(onAjustes); true }
                    KeyEvent.KEYCODE_BUTTON_R2 -> { conActual(onPartidas); true }
                    KeyEvent.KEYCODE_BUTTON_L2 -> { onPantallas(); true }
                    KeyEvent.KEYCODE_BUTTON_START -> { conActual(onFavorito); true }
                    KeyEvent.KEYCODE_BUTTON_THUMBR -> { onCreditos(); true }
                    KeyEvent.KEYCODE_BUTTON_SELECT -> { onRefrescar(); true }
                    KeyEvent.KEYCODE_BUTTON_THUMBL -> { conActual(onPistas); true }
                    else -> false
                }
            },
    ) {
        // Cabecera: nombre, listas en píldoras (◀▶ para cambiar) y número de juegos.
        // Si no cabe (pantallas 4:3), se reduce entera en vez de cortarse (D-034).
        AjustarAncho(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.nombre_app), style = Noche.marca, maxLines = 1, softWrap = false)
            Spacer(Modifier.width(18.dp))
            Lista.entries.forEach { l ->
                val elegida = l == lista
                val fondo by animateColorAsState(if (elegida) Noche.Violeta else Color.Transparent, tween(250), label = "pestaña")
                Text(
                    stringResource(l.texto),
                    style = MaterialTheme.typography.titleSmall,
                    color = if (elegida) Noche.Texto else Noche.TextoTenue,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .clip(RoundedCornerShape(50))
                        .background(fondo)
                        .clickable { lista = l }
                        .padding(horizontal = 14.dp, vertical = 5.dp),
                )
            }
            Spacer(Modifier.width(6.dp))
            // ⟳: refrescar la lista de juegos, junto a las listas (también con Select), D-035.
            SimboloRefrescar(Modifier.size(28.dp).clip(CircleShape).clickable(onClick = onRefrescar))
            Spacer(Modifier.weight(1f))
            Text(
                stringResource(R.string.ruleta_num_juegos, juegos.size) + "  ·  " + firma,
                style = MaterialTheme.typography.labelLarge,
                color = Noche.TextoTenue,
                maxLines = 1,
                softWrap = false,
            )
            Spacer(Modifier.width(12.dp))
            // Ⓒ: créditos (también con R3).
            SimboloCreditos(Modifier.size(28.dp).clip(CircleShape).clickable(onClick = onCreditos))
        }
        }

        Row(Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (juegos.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Text(
                        stringResource(R.string.lista_sin_favoritos),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Ruleta(
                    titulos = juegos.map { (if (usos[it.target]?.favorito == true) "★ " else "") + it.titulo },
                    estado = estado,
                    onSeleccion = { seleccionado = it; actual = juegos.getOrNull(it)?.target },
                    onJugar = ::jugar,
                    modifier = Modifier.weight(0.38f).fillMaxHeight(),
                )
                Box(Modifier.weight(0.62f).fillMaxHeight()) {
                    juegos.getOrNull(seleccionado)?.let {
                        PanelFicha(it, usos[it.target] ?: Historial.Entrada(), Modifier.fillMaxSize())
                    }
                }
            }
        }

        // Pie: cada acción es un botón con el botón del mando que la hace. Nunca se parte en dos
        // líneas: si no cabe (pantallas 4:3), se reduce entero para que se vean todos (D-034).
        AjustarAncho(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Accion("A", stringResource(R.string.ruleta_jugar)) { jugar(seleccionado) }
                Accion("Start", stringResource(R.string.ruleta_favorito)) { juegos.getOrNull(seleccionado)?.let(onFavorito) }
                Accion("R2", stringResource(R.string.ruleta_partidas)) { juegos.getOrNull(seleccionado)?.let(onPartidas) }
                Accion("X", stringResource(R.string.ruleta_ajustes)) { juegos.getOrNull(seleccionado)?.let(onAjustes) }
                Accion("L3", stringResource(R.string.pausa_pistas)) { juegos.getOrNull(seleccionado)?.let(onPistas) }
                Accion("L2", stringResource(R.string.ruleta_pantallas), onPantallas)
                Accion("Y", stringResource(R.string.ruleta_buscar), onBuscar)
            }
        }
    }
    }
}

/**
 * Flecha circular en un círculo, como el Ⓒ de créditos: refrescar la lista de juegos. Se dibuja en
 * vez de usar el carácter «⟳», que en muchas letras sale torcido, pequeño o sin centrar.
 */
@Composable
private fun SimboloRefrescar(modifier: Modifier = Modifier) {
    Box(
        modifier
            .border(2.dp, Noche.Naranja, CircleShape)
            .background(Noche.Superficie.copy(alpha = 0.85f), CircleShape)
            .drawBehind {
                val grosor = 2.4.dp.toPx()
                val radio = size.minDimension * 0.24f
                // La punta sobresale a la izquierda del arco (lo que mide «brazo»): se desplaza
                // todo medio brazo a la derecha para que el dibujo entero quede centrado.
                val brazo = radio * 0.6f
                val centro = Offset(size.width / 2 + brazo / 2, size.height / 2)
                // Degradado de naranja (izquierda) a amarillo (derecha).
                val pincel = Brush.horizontalGradient(
                    listOf(Color(0xFFF15A24), Color(0xFFFFD43B)),
                    startX = centro.x - radio - brazo,
                    endX = centro.x + radio,
                )
                // Arco de 270°: empieza abajo (las 6) y sube por la derecha hasta la izquierda (las 9).
                drawArc(
                    brush = pincel,
                    startAngle = 90f,
                    sweepAngle = -270f,
                    useCenter = false,
                    topLeft = Offset(centro.x - radio, centro.y - radio),
                    size = Size(radio * 2, radio * 2),
                    style = Stroke(width = grosor, cap = StrokeCap.Butt),
                )
                // Punta abierta (una V) que apunta hacia abajo desde el final del arco.
                val fin = Offset(centro.x - radio, centro.y)
                val vertice = Offset(fin.x, fin.y + brazo)
                val punta = Path().apply {
                    moveTo(fin.x, fin.y)
                    lineTo(vertice.x, vertice.y)
                    moveTo(vertice.x - brazo, vertice.y - brazo)
                    lineTo(vertice.x, vertice.y)
                    lineTo(vertice.x + brazo, vertice.y - brazo)
                }
                drawPath(punta, pincel, style = Stroke(width = grosor, cap = StrokeCap.Round, join = StrokeJoin.Round))
            },
    )
}

/** Botón del pie: insignia naranja con el botón del mando y el nombre de la acción. */
@Composable
private fun Accion(boton: String, texto: String, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Noche.Superficie.copy(alpha = 0.85f))
            .clickable(onClick = onClick)
            .padding(start = 3.dp, end = 10.dp, top = 3.dp, bottom = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            boton,
            style = MaterialTheme.typography.labelSmall,
            color = Noche.FondoProfundo,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(Noche.Naranja)
                .padding(horizontal = 7.dp, vertical = 2.dp),
        )
        Spacer(Modifier.width(5.dp))
        Text(texto, style = MaterialTheme.typography.labelMedium, color = Noche.Texto, maxLines = 1, softWrap = false)
    }
}

/**
 * Listas de la ruleta; se cambia con la cruceta izquierda/derecha. «Recientes» se quitó para ganar
 * sitio en la cabecera (D-035); el historial sigue guardándose.
 */
enum class Lista(val texto: Int) {
    TODOS(R.string.lista_todos),
    FAVORITOS(R.string.lista_favoritos),
}

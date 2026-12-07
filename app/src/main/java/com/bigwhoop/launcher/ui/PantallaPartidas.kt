package com.bigwhoop.launcher.ui

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bigwhoop.launcher.R
import com.bigwhoop.launcher.datos.Juego
import com.bigwhoop.launcher.datos.SalidaComando

/** Lo que se sabe de las partidas del juego mientras se piden a ScummVM. */
sealed interface EstadoPartidas {
    /** ScummVM está abierto con otro juego: no se puede lanzar el comando sin cerrarlo. */
    data object MotorAbierto : EstadoPartidas
    data object Leyendo : EstadoPartidas
    data object Error : EstadoPartidas
    data class Lista(val partidas: List<SalidaComando.Partida>) : EstadoPartidas
}

/**
 * Partidas guardadas de un juego. La primera fila arranca el juego sin cargar nada; el resto carga
 * la partida de esa ranura directamente (ScummVM --save-slot). B (atrás) vuelve a la ruleta.
 */
@Composable
fun PantallaPartidas(
    juego: Juego,
    estado: EstadoPartidas,
    onCargar: (ranura: Int) -> Unit,
    onEmpezar: () -> Unit,
    onReleer: () -> Unit,
    onCerrarMotor: () -> Unit,
    onVolver: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.partidas_titulo), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(juego.titulo, style = MaterialTheme.typography.headlineSmall)
            }
            TextButton(onClick = onReleer) { Text(stringResource(R.string.partidas_releer)) }
            TextButton(onClick = onVolver) { Text(stringResource(R.string.volver)) }
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (estado) {
                EstadoPartidas.MotorAbierto -> Row(
                    Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.errorContainer, RoundedCornerShape(10.dp)).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.partidas_motor_abierto),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(onClick = onCerrarMotor) { Text(stringResource(R.string.ajustes_cerrar_motor)) }
                }
                EstadoPartidas.Leyendo -> Aviso(stringResource(R.string.partidas_leyendo))
                EstadoPartidas.Error -> ListaPartidas(emptyList(), stringResource(R.string.partidas_error), onCargar, onEmpezar)
                is EstadoPartidas.Lista -> ListaPartidas(
                    estado.partidas,
                    if (estado.partidas.isEmpty()) stringResource(R.string.partidas_ninguna) else null,
                    onCargar,
                    onEmpezar,
                )
            }
        }

        Text(
            stringResource(R.string.partidas_ayuda),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Aviso(texto: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(texto, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ListaPartidas(
    partidas: List<SalidaComando.Partida>,
    aviso: String?,
    onCargar: (Int) -> Unit,
    onEmpezar: () -> Unit,
) {
    val primero = remember { FocusRequester() }
    LaunchedEffect(partidas) { runCatching { primero.requestFocus() } }
    val scroll = rememberLazyListState()
    LazyColumn(state = scroll, verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Fila(
                izquierda = "",
                texto = stringResource(R.string.partidas_nueva),
                modifier = Modifier.focusRequester(primero),
                onElegir = onEmpezar,
            )
        }
        if (aviso != null) {
            item {
                Text(
                    aviso,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
        itemsIndexed(partidas, key = { _, p -> p.ranura }) { _, p ->
            Fila(
                izquierda = stringResource(R.string.partidas_ranura, p.ranura),
                texto = p.descripcion,
                modifier = Modifier,
                onElegir = { onCargar(p.ranura) },
            )
        }
    }
}

@Composable
private fun Fila(izquierda: String, texto: String, modifier: Modifier, onElegir: () -> Unit) {
    var enfocada by remember { mutableStateOf(false) }
    Row(
        modifier
            .fillMaxWidth()
            .onFocusChanged { enfocada = it.isFocused }
            .onKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (e.key.nativeKeyCode) {
                    KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> { onElegir(); true }
                    else -> false
                }
            }
            .focusable()
            .clickable(onClick = onElegir)
            .border(
                if (enfocada) 2.dp else 1.dp,
                if (enfocada) MaterialTheme.colorScheme.primary else Color.Transparent,
                RoundedCornerShape(10.dp),
            )
            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(10.dp))
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            izquierda,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.widthIn(min = 120.dp),
        )
        Text(texto, style = MaterialTheme.typography.titleMedium)
    }
}

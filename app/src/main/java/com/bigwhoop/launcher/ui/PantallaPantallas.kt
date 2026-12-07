package com.bigwhoop.launcher.ui

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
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
import com.bigwhoop.launcher.pantallas.Pantallas
import java.util.Locale

/**
 * Opciones de doble pantalla: en qué pantalla va el juego y qué se ve en la otra. Se guardan en el
 * dispositivo y se aplican al arrancar el siguiente juego. Si solo hay una pantalla, solo informa.
 */
@Composable
fun PantallaPantallas(
    principal: String,
    secundarias: List<Pantallas.Pantalla>,
    modo: Pantallas.Modo,
    elegida: Pantallas.Pantalla?,
    motorEnMarcha: Boolean,
    onModo: (Pantallas.Modo) -> Unit,
    onElegir: (Pantallas.Pantalla) -> Unit,
    onVolver: () -> Unit,
) {
    val primero = remember { FocusRequester() }
    LaunchedEffect(secundarias.isEmpty()) { runCatching { primero.requestFocus() } }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.pantallas_titulo), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            TextButton(onClick = onVolver, modifier = if (secundarias.isEmpty()) Modifier.focusRequester(primero) else Modifier) {
                Text(stringResource(R.string.volver))
            }
        }

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (secundarias.isEmpty()) {
                Text(stringResource(R.string.pantallas_solo_una), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                if (motorEnMarcha) {
                    Text(
                        stringResource(R.string.pantallas_motor_abierto),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.errorContainer, RoundedCornerShape(10.dp)).padding(12.dp),
                    )
                }
                val modos = Pantallas.Modo.entries
                FilaCiclo(
                    nombre = stringResource(R.string.pantallas_modo),
                    valor = stringResource(modo.texto),
                    modifier = Modifier.focusRequester(primero),
                    onPaso = { paso -> onModo(modos[Math.floorMod(modo.ordinal + paso, modos.size)]) },
                )
                if (secundarias.size > 1) {
                    val i = secundarias.indexOf(elegida).coerceAtLeast(0)
                    FilaCiclo(
                        nombre = stringResource(R.string.pantallas_segunda),
                        valor = elegida?.nombre ?: secundarias.first().nombre,
                        modifier = Modifier,
                        onPaso = { paso -> onElegir(secundarias[Math.floorMod(i + paso, secundarias.size)]) },
                    )
                }
            }

            Text(
                stringResource(R.string.pantallas_detectadas),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 12.dp),
            )
            Text("${stringResource(R.string.pantallas_principal)}: $principal", style = MaterialTheme.typography.bodyMedium)
            secundarias.forEach { p ->
                val rel = String.format(Locale.forLanguageTag("es-ES"), "%.2f", p.relacion)
                Text("${p.nombre} (id ${p.id}): ${p.ancho}×${p.alto} ($rel)", style = MaterialTheme.typography.bodyMedium)
            }
        }

        Text(stringResource(R.string.pantallas_ayuda), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Fila "Nombre ◀ valor ▶"; ◀ ▶ (o tocar) cambian el valor. */
@Composable
private fun FilaCiclo(nombre: String, valor: String, modifier: Modifier, onPaso: (Int) -> Unit) {
    var enfocada by remember { mutableStateOf(false) }
    Row(
        modifier
            .fillMaxWidth()
            .onFocusChanged { enfocada = it.isFocused }
            .onKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (e.key.nativeKeyCode) {
                    KeyEvent.KEYCODE_DPAD_LEFT -> { onPaso(-1); true }
                    KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> { onPaso(1); true }
                    else -> false
                }
            }
            .focusable()
            .clickable { onPaso(1) }
            .border(
                if (enfocada) 2.dp else 1.dp,
                if (enfocada) MaterialTheme.colorScheme.primary else Color.Transparent,
                RoundedCornerShape(10.dp),
            )
            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(10.dp))
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(nombre, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Text("◀", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.clickable { onPaso(-1) }.padding(horizontal = 10.dp))
        Text(valor, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.widthIn(min = 260.dp))
        Text("▶", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.clickable { onPaso(1) }.padding(horizontal = 10.dp))
    }
}

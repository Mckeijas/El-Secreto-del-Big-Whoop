package com.bigwhoop.launcher.ui

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import com.bigwhoop.launcher.datos.Ajustes
import com.bigwhoop.launcher.datos.Juego

/**
 * Ajustes de un juego. Cada fila es un ajuste: con la cruceta ◀ ▶ (o tocando) se cambia el valor,
 * y se guarda al momento en scummvm.ini. "Recomendado" usa el perfil global de este dispositivo.
 *
 * Si ScummVM está abierto (un juego dejado en segundo plano), no se puede escribir: al cerrarse
 * pisaría los cambios. Se avisa y se ofrece cerrarlo.
 */
@Composable
fun PantallaAjustes(
    juego: Juego,
    lista: List<Ajustes.Ajuste>,
    valoresIniciales: Map<String, String>,
    listaGlobal: List<Pair<Ajustes.Ajuste, Boolean>>,
    globalesIniciales: Map<String, String>,
    motorEnMarcha: Boolean,
    onCambiar: (clave: String, valor: String?) -> Unit,
    onCambiarGlobal: (clave: String, valor: String?) -> Unit,
    onRestaurar: () -> Unit,
    onCerrarMotor: () -> Unit,
    onVolver: () -> Unit,
    /** Abre la pantalla de vídeos de ScreenScraper (D-020). */
    onVideos: () -> Unit = {},
    /** Carpeta de la copia de partidas (D-022), para enseñarla. */
    carpetaPartidas: String = "",
    onExportarPartidas: () -> Unit = {},
    onImportarPartidas: () -> Unit = {},
    /** Abre la elección de la carpeta de capturas y vídeos (D-023). */
    onMedios: () -> Unit = {},
) {
    var valores by remember(valoresIniciales) { mutableStateOf(valoresIniciales) }
    var globales by remember(globalesIniciales) { mutableStateOf(globalesIniciales) }
    val primero = remember { FocusRequester() }
    LaunchedEffect(Unit) { primero.requestFocus() }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.ajustes_titulo), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(juego.titulo, style = MaterialTheme.typography.headlineSmall)
                Text(
                    stringResource(R.string.ajustes_id_juego, juego.gameId),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onVolver) { Text(stringResource(R.string.volver)) }
        }

        if (motorEnMarcha) {
            Row(
                Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.errorContainer, RoundedCornerShape(10.dp)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.ajustes_motor_abierto),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(onClick = onCerrarMotor) { Text(stringResource(R.string.ajustes_cerrar_motor)) }
            }
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            lista.forEachIndexed { i, ajuste ->
                FilaAjuste(
                    ajuste = ajuste,
                    valorIni = valores[ajuste.clave],
                    activa = !motorEnMarcha,
                    modifier = if (i == 0) Modifier.focusRequester(primero) else Modifier,
                    onCambiar = { nuevo ->
                        valores = if (nuevo == null) valores - ajuste.clave else valores + (ajuste.clave to nuevo)
                        onCambiar(ajuste.clave, nuevo)
                    },
                )
            }
            Spacer(Modifier.padding(4.dp))
            OutlinedButton(
                onClick = { valores = emptyMap(); onRestaurar() },
                enabled = !motorEnMarcha,
            ) { Text(stringResource(R.string.ajustes_restaurar)) }

            // Para todos los juegos ([scummvm]): mando (D-013), shader y sonido (D-014).
            // Las filas sin "Recomendado" siempre muestran un valor (el primero si no hay clave).
            Spacer(Modifier.padding(4.dp))
            Text(stringResource(R.string.ajustes_todos), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            listaGlobal.forEach { (ajuste, conRecomendado) ->
                FilaAjuste(
                    ajuste = ajuste,
                    valorIni = globales[ajuste.clave] ?: if (conRecomendado) null else ajuste.valores.firstOrNull()?.ini,
                    activa = !motorEnMarcha,
                    modifier = Modifier,
                    conRecomendado = conRecomendado,
                    onCambiar = { nuevo ->
                        globales = if (nuevo == null) globales - ajuste.clave else globales + (ajuste.clave to nuevo)
                        onCambiarGlobal(ajuste.clave, nuevo)
                    },
                )
            }
            Text(
                stringResource(R.string.ajustes_sonido_explicacion),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                stringResource(R.string.ajustes_mando_explicacion),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.padding(4.dp))
            OutlinedButton(onClick = onVideos) { Text(stringResource(R.string.videos_abrir)) }
            OutlinedButton(onClick = onMedios) { Text(stringResource(R.string.medios_abrir)) }

            // Copia de partidas en su propia carpeta (D-022).
            Spacer(Modifier.padding(4.dp))
            Text(stringResource(R.string.partidas_copia_titulo), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = onExportarPartidas) { Text(stringResource(R.string.partidas_exportar)) }
                OutlinedButton(onClick = onImportarPartidas, enabled = !motorEnMarcha) { Text(stringResource(R.string.partidas_importar)) }
            }
            Text(
                stringResource(R.string.partidas_copia_explicacion, carpetaPartidas),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Text(
            stringResource(R.string.ajustes_ayuda),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Una fila "Nombre ◀ valor ▶". Los valores van en círculo: Recomendado → opción 1 → … → Recomendado.
 */
@Composable
private fun FilaAjuste(
    ajuste: Ajustes.Ajuste,
    valorIni: String?,
    activa: Boolean,
    modifier: Modifier,
    conRecomendado: Boolean = true,
    onCambiar: (String?) -> Unit,
) {
    // Posición actual en la lista circular: -1 = Recomendado.
    val indice = valorIni?.let { v -> indiceMasCercano(ajuste, v) } ?: -1
    val texto = when {
        valorIni == null -> stringResource(R.string.ajustes_recomendado)
        else -> ajuste.valores.getOrNull(indice)?.texto ?: valorIni
    }
    fun mover(paso: Int) {
        if (!activa) return
        if (!conRecomendado) {
            onCambiar(ajuste.valores[Math.floorMod(indice.coerceAtLeast(0) + paso, ajuste.valores.size)].ini)
            return
        }
        val total = ajuste.valores.size + 1 // + Recomendado
        val siguiente = Math.floorMod(indice + 1 + paso, total) - 1
        onCambiar(if (siguiente < 0) null else ajuste.valores[siguiente].ini)
    }

    var enfocada by remember { mutableStateOf(false) }
    Row(
        modifier
            .fillMaxWidth()
            .onFocusChanged { enfocada = it.isFocused }
            .onKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onKeyEvent false
                when (e.key.nativeKeyCode) {
                    KeyEvent.KEYCODE_DPAD_LEFT -> { mover(-1); true }
                    KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> { mover(1); true }
                    else -> false
                }
            }
            .focusable()
            .clickable { mover(1) }
            .border(
                if (enfocada) 2.dp else 1.dp,
                if (enfocada) MaterialTheme.colorScheme.primary else Color.Transparent,
                RoundedCornerShape(10.dp),
            )
            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(10.dp))
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(ajuste.nombre, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        Text("◀", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.clickable { mover(-1) }.padding(horizontal = 10.dp))
        Text(
            texto,
            style = MaterialTheme.typography.titleMedium,
            color = if (valorIni == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
            modifier = Modifier.widthIn(min = 200.dp),
        )
        Text("▶", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.clickable { mover(1) }.padding(horizontal = 10.dp))
    }
}

/** Índice del valor igual o, en los volúmenes, del más cercano (ScummVM usa 0–256, p. ej. 192). */
private fun indiceMasCercano(ajuste: Ajustes.Ajuste, valor: String): Int {
    val exacto = ajuste.valores.indexOfFirst { it.ini.equals(valor, ignoreCase = true) }
    if (exacto >= 0) return exacto
    val n = valor.toIntOrNull() ?: return -1
    return ajuste.valores.withIndex().minByOrNull { (_, v) -> kotlin.math.abs((v.ini.toIntOrNull() ?: 0) - n) }?.index ?: -1
}

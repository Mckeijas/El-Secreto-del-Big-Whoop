package com.bigwhoop.launcher.ui

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bigwhoop.launcher.R
import com.bigwhoop.launcher.datos.Creditos
import kotlinx.coroutines.launch

/** Paso de la cruceta al desplazar los créditos, en píxeles. */
private const val PASO_SCROLL = 160

/**
 * Créditos: qué es Big Whoop, el software que usa con su licencia y las compañías de los juegos de
 * la colección (sacadas de sus fichas). Cruceta arriba/abajo desplaza, L1/R1 de página en página,
 * B vuelve.
 */
@Composable
fun PantallaCreditos(version: String, companias: List<String>, onVolver: () -> Unit) {
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    val foco = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { foco.requestFocus() } }

    Box(Modifier.fillMaxSize().background(Noche.Fondo)) {
        Column(
            Modifier
                .fillMaxSize()
                .focusRequester(foco)
                .focusable()
                .onPreviewKeyEvent { e ->
                    if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    val paso = when (e.key.nativeKeyCode) {
                        KeyEvent.KEYCODE_DPAD_UP -> -PASO_SCROLL
                        KeyEvent.KEYCODE_DPAD_DOWN -> PASO_SCROLL
                        KeyEvent.KEYCODE_BUTTON_L1, KeyEvent.KEYCODE_PAGE_UP -> -PASO_SCROLL * 4
                        KeyEvent.KEYCODE_BUTTON_R1, KeyEvent.KEYCODE_PAGE_DOWN -> PASO_SCROLL * 4
                        else -> return@onPreviewKeyEvent false
                    }
                    scope.launch { scroll.animateScrollBy(paso.toFloat()) }
                    true
                }
                .padding(horizontal = 32.dp, vertical = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SimboloCreditos(Modifier.size(30.dp))
                Spacer(Modifier.size(12.dp))
                Text(stringResource(R.string.creditos_titulo), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
                TextButton(onClick = onVolver) { Text(stringResource(R.string.volver)) }
            }

            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(scroll),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(R.string.nombre_app), style = Noche.marca.copy(fontSize = 34.sp), modifier = Modifier.padding(top = 12.dp))
                Text(stringResource(R.string.creditos_version, version), style = MaterialTheme.typography.labelLarge, color = Noche.TextoTenue)
                Text(stringResource(R.string.creditos_autor), style = MaterialTheme.typography.titleSmall, color = Noche.Texto)
                Spacer(Modifier.height(10.dp))
                Text(
                    stringResource(R.string.creditos_lema),
                    style = MaterialTheme.typography.titleMedium,
                    color = Noche.Naranja,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Parrafo(stringResource(R.string.creditos_sin_animo))

                Seccion(stringResource(R.string.creditos_motor), Creditos.MOTOR)
                Parrafo(stringResource(R.string.creditos_gracias_scummvm))
                Seccion(stringResource(R.string.creditos_bibliotecas), Creditos.BIBLIOTECAS_MOTOR)
                Seccion(stringResource(R.string.creditos_shaders), Creditos.SHADERS)
                Seccion(stringResource(R.string.creditos_sonido), Creditos.SONIDO)
                Seccion(stringResource(R.string.creditos_arte), Creditos.ARTE)
                Seccion(stringResource(R.string.creditos_launcher), Creditos.LAUNCHER)
                Parrafo(stringResource(R.string.creditos_licencias))

                if (companias.isNotEmpty()) {
                    Titulo(stringResource(R.string.creditos_companias))
                    Parrafo(stringResource(R.string.creditos_companias_texto))
                    Text(
                        companias.joinToString("  ·  "),
                        style = MaterialTheme.typography.bodyLarge,
                        color = Noche.Texto,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 760.dp).padding(top = 4.dp),
                    )
                }

                Titulo(stringResource(R.string.creditos_aviso_titulo))
                Parrafo(stringResource(R.string.creditos_aviso))
                Spacer(Modifier.height(24.dp))
            }

            Text(
                stringResource(R.string.creditos_ayuda),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Titulo(texto: String) {
    Text(
        texto,
        style = MaterialTheme.typography.titleLarge,
        color = Noche.VioletaClaro,
        textAlign = TextAlign.Center,
        modifier = Modifier.padding(top = 22.dp, bottom = 4.dp),
    )
}

@Composable
private fun Parrafo(texto: String) {
    Text(
        texto,
        style = MaterialTheme.typography.bodyMedium,
        color = Noche.TextoTenue,
        textAlign = TextAlign.Center,
        modifier = Modifier.widthIn(max = 720.dp).padding(vertical = 2.dp),
    )
}

@Composable
private fun Seccion(titulo: String, lineas: List<Creditos.Linea>) {
    Titulo(titulo)
    lineas.forEach { l ->
        Text(l.nombre, style = MaterialTheme.typography.titleSmall, color = Noche.Texto, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
        if (l.detalle.isNotEmpty()) {
            Text(l.detalle, style = MaterialTheme.typography.bodySmall, color = Noche.TextoTenue, textAlign = TextAlign.Center)
        }
    }
}

/** La «C» dentro de un círculo: botón de créditos de la pantalla principal. */
@Composable
fun SimboloCreditos(modifier: Modifier = Modifier) {
    Box(
        modifier
            .border(2.dp, Noche.Naranja, CircleShape)
            .background(Noche.Superficie.copy(alpha = 0.85f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text("C", style = Noche.marca.copy(fontSize = 15.sp), maxLines = 1)
    }
}

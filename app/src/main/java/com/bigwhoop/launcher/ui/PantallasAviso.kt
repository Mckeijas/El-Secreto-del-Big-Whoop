package com.bigwhoop.launcher.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bigwhoop.launcher.R

/** Pantalla centrada con un mensaje y, si hace falta, un botón (con el foco, para el mando). */
@Composable
fun PantallaAviso(
    titulo: String,
    texto: String,
    boton: String? = null,
    onBoton: () -> Unit = {},
    botonSecundario: String? = null,
    onBotonSecundario: () -> Unit = {},
    cargando: Boolean = false,
) {
    val foco = remember { FocusRequester() }
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(titulo, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Text(
            texto,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 560.dp),
        )
        if (cargando) CircularProgressIndicator()
        if (boton != null) {
            Button(onClick = onBoton, modifier = Modifier.focusRequester(foco)) { Text(boton) }
            LaunchedEffect(Unit) { foco.requestFocus() }
        }
        if (botonSecundario != null) {
            OutlinedButton(onClick = onBotonSecundario) { Text(botonSecundario) }
        }
    }
}

/**
 * «¿Salir de Big Whoop?», al pulsar Atrás o B en la pantalla principal. El foco empieza en «Salir»,
 * así que A confirma y B (o Atrás) cancela. Si hay un juego abierto, se avisa de que se cerrará.
 */
@Composable
fun DialogoSalir(juegoAbierto: Boolean, onSalir: () -> Unit, onCancelar: () -> Unit) {
    val foco = remember { FocusRequester() }
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(stringResource(R.string.salir_titulo)) },
        text = {
            Text(stringResource(if (juegoAbierto) R.string.salir_texto_juego_abierto else R.string.salir_texto))
        },
        confirmButton = {
            Button(onClick = onSalir, modifier = Modifier.focusRequester(foco)) { Text(stringResource(R.string.salir_si)) }
        },
        dismissButton = {
            OutlinedButton(onClick = onCancelar) { Text(stringResource(R.string.salir_no)) }
        },
    )
    LaunchedEffect(Unit) { foco.requestFocus() }
}

@Composable
fun PantallaPermiso(onConceder: () -> Unit) = PantallaAviso(
    titulo = stringResource(R.string.permiso_titulo),
    texto = stringResource(R.string.permiso_texto),
    boton = stringResource(R.string.permiso_boton),
    onBoton = onConceder,
)

/** Primera vez (o la carpeta ya no existe): se pide la carpeta de juegos. [sugerida]: una que parece valer. */
@Composable
fun PantallaSinCarpeta(sugerida: String?, onElegir: () -> Unit, onUsarSugerida: () -> Unit) = PantallaAviso(
    titulo = stringResource(R.string.sin_carpeta_titulo),
    texto = stringResource(R.string.sin_carpeta_texto),
    boton = stringResource(R.string.elegir_carpeta),
    onBoton = onElegir,
    botonSecundario = sugerida?.let { stringResource(R.string.usar_sugerida, it) },
    onBotonSecundario = onUsarSugerida,
)

/**
 * Carpeta de capturas y vídeos (D-023), aparte de la de juegos. Sale una vez tras elegir la carpeta de
 * juegos y desde Ajustes. Explica cómo tienen que ser los ficheros para que la ruleta los coja.
 * [actual]: la que se usa ahora; [porDefecto]: <carpeta de juegos>/snaps.
 */
@Composable
fun PantallaCarpetaMedios(
    actual: String?,
    porDefecto: String,
    onElegir: () -> Unit,
    onPorDefecto: () -> Unit,
    onVolver: () -> Unit,
) {
    val foco = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { foco.requestFocus() } }
    Column(
        Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(stringResource(R.string.medios_titulo), style = MaterialTheme.typography.headlineSmall)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.medios_texto), style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(R.string.medios_actual, actual ?: porDefecto),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(stringResource(R.string.medios_como), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            listOf(R.string.medios_nombre, R.string.medios_fotos, R.string.medios_videos, R.string.medios_juegos).forEach {
                Text("•  " + stringResource(it), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(onClick = onElegir, modifier = Modifier.focusRequester(foco)) { Text(stringResource(R.string.medios_elegir)) }
            OutlinedButton(onClick = onPorDefecto) { Text(stringResource(R.string.medios_por_defecto)) }
            OutlinedButton(onClick = onVolver) { Text(stringResource(R.string.medios_ahora_no)) }
        }
    }
}

/** La carpeta elegida parece la de todos los sistemas (ES-DE): se avisa antes de revisarla entera. */
@Composable
fun PantallaCarpetaGrande(carpeta: String, sistemas: List<String>, onOtra: () -> Unit, onRevisar: () -> Unit) = PantallaAviso(
    titulo = stringResource(R.string.carpeta_grande_titulo),
    texto = stringResource(R.string.carpeta_grande_texto, carpeta, sistemas.take(6).joinToString(", ")),
    boton = stringResource(R.string.elegir_carpeta),
    onBoton = onOtra,
    botonSecundario = stringResource(R.string.carpeta_grande_revisar),
    onBotonSecundario = onRevisar,
)

@Composable
fun PantallaSinJuegos(carpeta: String, detectando: Boolean, onBuscar: () -> Unit, onScummVM: () -> Unit) =
    if (detectando) {
        PantallaAviso(
            titulo = stringResource(R.string.detectando_titulo),
            texto = stringResource(R.string.detectando_texto, carpeta),
            cargando = true,
        )
    } else {
        PantallaAviso(
            titulo = stringResource(R.string.sin_juegos_titulo),
            texto = stringResource(R.string.sin_juegos_texto, carpeta),
            boton = stringResource(R.string.ruleta_buscar),
            onBoton = onBuscar,
            botonSecundario = stringResource(R.string.ruleta_scummvm),
            onBotonSecundario = onScummVM,
        )
    }

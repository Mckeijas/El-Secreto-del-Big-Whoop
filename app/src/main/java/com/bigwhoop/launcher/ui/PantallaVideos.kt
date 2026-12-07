package com.bigwhoop.launcher.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.bigwhoop.launcher.R

/**
 * Vídeos de los juegos desde ScreenScraper (D-020): la cuenta del usuario (opcional, da más cupo
 * diario) y el botón para buscar los vídeos que faltan. Se llega desde Ajustes (X).
 */
@Composable
fun PantallaVideos(
    /** La APK lleva las credenciales de desarrollador (screenscraper.properties al compilar). */
    hayDesarrollador: Boolean,
    usuarioInicial: String,
    contrasenaInicial: String,
    /** Juegos sin vídeo que se buscarían ahora. */
    faltan: Int,
    /** Lo que está pasando o el resultado de lo último (null: nada). */
    estado: String?,
    buscando: Boolean,
    onGuardar: (usuario: String, contrasena: String) -> Unit,
    onBuscar: () -> Unit,
    onVolver: () -> Unit,
) {
    var usuario by remember { mutableStateOf(usuarioInicial) }
    var contrasena by remember { mutableStateOf(contrasenaInicial) }
    val primero = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { primero.requestFocus() } }

    Column(
        Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.videos_titulo), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.videos_subtitulo), style = MaterialTheme.typography.headlineSmall)
            }
            TextButton(onClick = onVolver) { Text(stringResource(R.string.volver)) }
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (!hayDesarrollador) {
                Text(
                    stringResource(R.string.videos_sin_desarrollador),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Text(
                stringResource(R.string.videos_explicacion),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Text(stringResource(R.string.videos_cuenta), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = usuario,
                    onValueChange = { usuario = it },
                    label = { Text(stringResource(R.string.videos_usuario)) },
                    singleLine = true,
                    modifier = Modifier.widthIn(max = 260.dp).focusRequester(primero),
                )
                OutlinedTextField(
                    value = contrasena,
                    onValueChange = { contrasena = it },
                    label = { Text(stringResource(R.string.videos_contrasena)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.widthIn(max = 260.dp),
                )
                OutlinedButton(onClick = { onGuardar(usuario, contrasena) }, enabled = !buscando) {
                    Text(stringResource(R.string.videos_guardar))
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = onBuscar, enabled = hayDesarrollador && !buscando && faltan > 0) {
                    Text(stringResource(R.string.videos_buscar))
                }
                Text(
                    if (faltan > 0) stringResource(R.string.videos_faltan, faltan) else stringResource(R.string.videos_no_faltan),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            estado?.let {
                Text(it, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.fillMaxWidth())
            }
        }

        Text(
            stringResource(R.string.videos_ayuda),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

package com.bigwhoop.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bigwhoop.launcher.R
import com.bigwhoop.launcher.pantallas.EstadoPanel
import kotlinx.coroutines.delay

/**
 * Contenido del panel de la segunda pantalla. También lo usa la pantalla principal en el modo
 * «Juego en la segunda» mientras se juega, para no dejar la ruleta a mano con un juego abierto.
 *
 * Sin juego seleccionado muestra solo el nombre de la app; con uno, su ficha. Mientras se juega:
 * tiempo de partida, «Cerrar el juego» (pide una segunda pulsación porque se pierde lo no guardado)
 * y tres pestañas táctiles: Partidas (guardar y cargar sin salir del juego), Pistas y Ficha (D-021).
 */
@Composable
fun PanelSegunda(contenido: EstadoPanel.Contenido?, onCerrarJuego: () -> Unit) {
    if (contenido == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.nombre_app), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        }
        return
    }
    val desde = contenido.jugandoDesde
    Column(Modifier.fillMaxSize()) {
        if (desde != null) {
            // Mientras se juega (D-021): partidas, pistas y ficha, todo con el dedo.
            BarraJugando(desde, onCerrarJuego)
            var pestana by remember(desde) { mutableStateOf(PestanaPanel.PARTIDAS) }
            PestanasPanel(pestana) { pestana = it }
            Box(Modifier.weight(1f).fillMaxWidth().padding(top = 8.dp)) {
                when (pestana) {
                    PestanaPanel.PARTIDAS -> PanelPartidas(desde)
                    PestanaPanel.PISTAS -> PanelPistas(contenido.juego.titulo)
                    PestanaPanel.FICHA -> PanelFicha(
                        juego = contenido.juego,
                        uso = contenido.uso,
                        modifier = Modifier.fillMaxSize(),
                        conVideo = false,
                        historiaCompleta = true,
                    )
                }
            }
            return@Column
        }
        PanelFicha(
            juego = contenido.juego,
            uso = contenido.uso,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            conVideo = false,
            historiaCompleta = true,
        )
    }
}

@Composable
private fun BarraJugando(desde: Long, onCerrarJuego: () -> Unit) {
    var ahora by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(desde) {
        while (true) {
            ahora = System.currentTimeMillis()
            delay(15_000)
        }
    }
    var confirmar by remember(desde) { mutableStateOf(false) }
    LaunchedEffect(confirmar) {
        if (confirmar) {
            delay(4_000)
            confirmar = false
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(12.dp)
            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(10.dp))
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.panel_jugando, duracion((ahora - desde) / 1000)),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
        if (confirmar) {
            Button(
                onClick = { confirmar = false; onCerrarJuego() },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            ) { Text(stringResource(R.string.panel_cerrar_confirmar), textAlign = TextAlign.Center) }
        } else {
            OutlinedButton(onClick = { confirmar = true }) { Text(stringResource(R.string.panel_cerrar_juego)) }
        }
    }
}

/** "1 h 5 min", "12 min" o "0 min". */
private fun duracion(segundos: Long): String {
    val min = (segundos / 60).coerceAtLeast(0)
    return if (min >= 60) "${min / 60} h ${min % 60} min" else "$min min"
}

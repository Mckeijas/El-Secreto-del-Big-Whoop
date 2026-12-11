package com.bigwhoop.launcher.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bigwhoop.launcher.R
import com.bigwhoop.launcher.ReceptorOrdenes
import com.bigwhoop.launcher.datos.EstadoMotor
import com.bigwhoop.launcher.datos.Guias
import com.bigwhoop.launcher.datos.JuegoEnMarcha
import com.bigwhoop.launcher.datos.MenuMotor
import com.bigwhoop.launcher.datos.PartidaMotor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Pestañas del panel mientras se juega (D-021). */
enum class PestanaPanel { PARTIDAS, PISTAS, FICHA }

@Composable
fun PestanasPanel(actual: PestanaPanel, onElegir: (PestanaPanel) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (p in PestanaPanel.entries) {
            val sel = p == actual
            Text(
                stringResource(
                    when (p) {
                        PestanaPanel.PARTIDAS -> R.string.panel_pestana_partidas
                        PestanaPanel.PISTAS -> R.string.pausa_pistas
                        PestanaPanel.FICHA -> R.string.panel_pestana_ficha
                    },
                ),
                style = MaterialTheme.typography.titleMedium,
                color = if (sel) Noche.Texto else Noche.TextoTenue,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .background(if (sel) Noche.Violeta else Noche.Superficie, RoundedCornerShape(50))
                    .clickable { onElegir(p) }
                    .padding(vertical = 10.dp),
            )
        }
    }
}

/** Tiempo desde que se lanza el juego hasta que el panel le pide sus partidas (D-038). */
private const val ESPERA_ARRANQUE_MS = 4_000L

/**
 * Guardar y cargar sin salir del juego (D-021). Pide al juego su estado al abrirse y tras cada
 * acción; el juego no se pausa. Cargar pide una segunda pulsación: se pierde lo no guardado.
 */
@Composable
fun PanelPartidas(desde: Long) {
    val contexto = LocalContext.current
    val scope = rememberCoroutineScope()
    var estado by remember { mutableStateOf<EstadoMotor?>(null) }
    var leyendo by remember { mutableStateOf(true) }
    var aviso by remember { mutableStateOf<String?>(null) }
    // Cambia cada vez que el juego rehace las miniaturas, para volver a leerlas.
    var vuelta by remember { mutableIntStateOf(0) }
    var confirmar by remember { mutableStateOf<Int?>(null) }

    suspend fun releer() {
        leyendo = true
        estado = ReceptorOrdenes.estado(contexto)
        vuelta++
        leyendo = false
    }
    // No se pregunta al juego mientras arranca: los motores aún no están listos y algunos (SCI)
    // se cerraban. ScummVM además guarda la pregunta hasta 3 s después de arrancar (D-038).
    LaunchedEffect(desde) { delay(maxOf(300L, desde + ESPERA_ARRANQUE_MS - System.currentTimeMillis())); releer() }
    LaunchedEffect(confirmar) { if (confirmar != null) { delay(4_000); confirmar = null } }

    val txtGuardando = stringResource(R.string.panel_guardando)
    val txtGuardada = stringResource(R.string.panel_guardada)
    val txtCargando = stringResource(R.string.panel_cargando)
    val txtError = stringResource(R.string.panel_no_responde)
    val txtLlena = stringResource(R.string.panel_sin_ranura)

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val e = estado
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                enabled = !leyendo && e?.puedeGuardar == true,
                onClick = {
                    val ranura = e?.let(MenuMotor::ranuraNueva)
                    if (ranura == null) { aviso = txtLlena; return@Button }
                    scope.launch {
                        aviso = txtGuardando
                        val ok = ReceptorOrdenes.ejecutar(contexto, MenuMotor.Accion.Guardar(ranura, MenuMotor.descripcionNueva()))
                        delay(1_500)
                        releer()
                        aviso = if (ok && estado?.partidas?.any { it.ranura == ranura } == true) txtGuardada else txtError
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Noche.Naranja, contentColor = Noche.FondoProfundo),
                modifier = Modifier.weight(1f),
            ) { Text(stringResource(R.string.panel_guardar_nueva), style = MaterialTheme.typography.titleMedium) }
            OutlinedButton(enabled = !leyendo, onClick = { aviso = null; scope.launch { releer() } }) {
                Text(stringResource(R.string.partidas_releer))
            }
        }
        val nota = when {
            leyendo -> stringResource(R.string.partidas_leyendo)
            e == null -> txtError
            !e.puedeGuardar && !e.puedeCargar -> stringResource(R.string.panel_ahora_no)
            !e.puedeGuardar -> stringResource(R.string.panel_no_guardar)
            else -> aviso
        }
        if (nota != null) Text(nota, style = MaterialTheme.typography.bodyMedium, color = Noche.Naranja)
        if (e != null && e.partidas.isEmpty() && !leyendo) {
            Text(stringResource(R.string.partidas_ninguna), color = Noche.TextoTenue)
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(e?.partidas.orEmpty(), key = { it.ranura }) { p ->
                FilaPartida(
                    p = p,
                    vuelta = vuelta,
                    puedeCargar = !leyendo && e?.puedeCargar == true,
                    confirmando = confirmar == p.ranura,
                    onCargar = {
                        if (confirmar != p.ranura) { confirmar = p.ranura; return@FilaPartida }
                        confirmar = null
                        scope.launch {
                            aviso = txtCargando
                            if (!ReceptorOrdenes.ejecutar(contexto, MenuMotor.Accion.Cargar(p.ranura))) aviso = txtError
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun FilaPartida(p: PartidaMotor, vuelta: Int, puedeCargar: Boolean, confirmando: Boolean, onCargar: () -> Unit) {
    val contexto = LocalContext.current
    val mini by produceState<ImageBitmap?>(null, p.ranura, vuelta) {
        value = if (!p.conMiniatura) null else withContext(Dispatchers.IO) {
            runCatching { BitmapFactory.decodeFile(ReceptorOrdenes.miniatura(contexto, p.ranura).path)?.asImageBitmap() }.getOrNull()
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .border(if (confirmando) 2.dp else 0.dp, if (confirmando) Noche.Naranja else Color.Transparent, RoundedCornerShape(12.dp))
            .background(Noche.Superficie, RoundedCornerShape(12.dp))
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.width(120.dp).aspectRatio(4f / 3f).background(Noche.FondoProfundo, RoundedCornerShape(8.dp))) {
            mini?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
        }
        Column(Modifier.weight(1f)) {
            Text(
                p.descripcion.ifBlank { stringResource(R.string.partidas_ranura, p.ranura) },
                style = MaterialTheme.typography.titleSmall,
                color = Noche.Texto,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                listOf(p.fecha, p.hora, p.tiempoJugado).filter { it.isNotBlank() }.joinToString(" · "),
                style = MaterialTheme.typography.labelMedium,
                color = Noche.TextoTenue,
            )
        }
        Button(
            enabled = puedeCargar,
            onClick = onCargar,
            colors = if (confirmando) ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error) else ButtonDefaults.buttonColors(),
        ) {
            Text(stringResource(if (confirmando) R.string.panel_cargar_confirmar else R.string.panel_cargar), textAlign = TextAlign.Center)
        }
    }
}

/** «Pistas» en el panel: las guías del juego que arrancó el launcher, con el lector táctil. */
@Composable
fun PanelPistas(titulo: String) {
    val contexto = LocalContext.current
    val guias by produceState<List<Guias.Guia>?>(null) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val j = JuegoEnMarcha.leer(File(contexto.filesDir, MenuMotor.CARPETA)) ?: return@runCatching emptyList()
                Guias.buscar(
                    carpetaJuego = File(j.carpeta),
                    carpetaJuegos = j.coleccion.takeIf { it.isNotBlank() }?.let(::File),
                    nombres = j.nombres,
                    enApk = Guias.delApk(j.nombres) { contexto.assets.list(it) },
                )
            }.getOrDefault(emptyList())
        }
    }
    val g = guias ?: return
    if (g.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.pausa_sin_pistas), style = MaterialTheme.typography.titleMedium, color = Noche.TextoTenue)
        }
    } else {
        PantallaPistas(titulo, g, onVolver = {}, tactil = true)
    }
}

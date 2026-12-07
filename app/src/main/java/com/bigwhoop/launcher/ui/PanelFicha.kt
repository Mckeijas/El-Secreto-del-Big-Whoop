package com.bigwhoop.launcher.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bigwhoop.launcher.R
import com.bigwhoop.launcher.datos.Historial
import com.bigwhoop.launcher.datos.Juego
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Parte derecha: captura (y vídeo encima, si lo hay), título, año, compañía e historia.
 * En la segunda pantalla se usa sin vídeo y con la historia entera (desplazable).
 */
@Composable
fun PanelFicha(
    juego: Juego,
    uso: Historial.Entrada,
    modifier: Modifier = Modifier,
    conVideo: Boolean = true,
    historiaCompleta: Boolean = false,
) {
    // Al cambiar de juego la ficha entra deslizándose un poco desde la derecha.
    AnimatedContent(
        targetState = juego to uso,
        modifier = modifier,
        transitionSpec = {
            (fadeIn(tween(260)) + slideInHorizontally(tween(320)) { it / 12 }) togetherWith fadeOut(tween(160))
        },
        contentKey = { it.first.target },
        label = "ficha",
    ) { (j, u) ->
        if (historiaCompleta) FichaLarga(j, u, conVideo) else FichaAjustada(j, u, conVideo)
    }
}

/** Ruleta: todo cabe en la altura disponible y va centrado; la captura cede sitio al texto. */
@Composable
private fun FichaAjustada(juego: Juego, uso: Historial.Entrada, conVideo: Boolean) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        // weight(fill = false): la captura usa lo que dejan los textos, sin pasar de 4:3.
        MarcoCaptura(juego, conVideo, Modifier.weight(1f, fill = false))
        Textos(juego, uso, lineasHistoria = 4)
    }
}

/** Segunda pantalla: historia completa, desplazable. */
@Composable
private fun FichaLarga(juego: Juego, uso: Historial.Entrada, conVideo: Boolean) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        MarcoCaptura(juego, conVideo, Modifier.heightIn(max = 340.dp))
        Textos(juego, uso, lineasHistoria = Int.MAX_VALUE)
    }
}

@Composable
private fun ColumnScope.MarcoCaptura(juego: Juego, conVideo: Boolean, modifier: Modifier) {
    val forma = RoundedCornerShape(18.dp)
    Box(
        modifier
            .fillMaxWidth()
            .aspectRatio(4f / 3f, matchHeightConstraintsFirst = true)
            .align(Alignment.CenterHorizontally)
            .shadow(16.dp, forma, ambientColor = Noche.Violeta, spotColor = Noche.Violeta)
            .clip(forma)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            .border(2.dp, Brush.linearGradient(listOf(Noche.Naranja, Noche.Violeta)), forma),
        contentAlignment = Alignment.Center,
    ) {
        Captura(juego.ficha?.captura, juego)
        if (conVideo) VistaPreviaVideo(juego.ficha?.video, Modifier.fillMaxSize())
    }
}

@Composable
private fun Textos(juego: Juego, uso: Historial.Entrada, lineasHistoria: Int) {
    val ficha = juego.ficha
    Text(
        (if (uso.favorito) "★ " else "") + juego.titulo,
        style = MaterialTheme.typography.headlineSmall,
        color = Noche.Texto,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )

    val datos = listOfNotNull(ficha?.anio, ficha?.compania, ficha?.genero, nombreIdioma(juego.idioma))
    if (datos.isNotEmpty()) {
        Text(datos.joinToString(" · "), style = MaterialTheme.typography.titleSmall, color = Noche.Naranja, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }

    textoUso(uso)?.let {
        Text(it, style = MaterialTheme.typography.labelLarge, color = Noche.VioletaClaro, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }

    Text(
        ficha?.historia ?: stringResource(R.string.ficha_sin_historia),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = lineasHistoria,
        overflow = TextOverflow.Ellipsis,
    )
}

/** Estado de la captura: cargando, cargada, o no hay (sin fichero o no se puede leer). */
private sealed interface EstadoCaptura {
    data object Cargando : EstadoCaptura
    data object Ninguna : EstadoCaptura
    data class Lista(val bmp: Bitmap) : EstadoCaptura
}

@Composable
private fun Captura(fichero: File?, juego: Juego) {
    // Se espera un poco antes de decodificar: al girar rápido la ruleta no se cargan imágenes de paso.
    val estado by produceState<EstadoCaptura>(EstadoCaptura.Cargando, fichero) {
        value = EstadoCaptura.Cargando
        if (fichero == null) { value = EstadoCaptura.Ninguna; return@produceState }
        delay(120)
        value = withContext(Dispatchers.IO) { decodificar(fichero, 800) }?.let { EstadoCaptura.Lista(it) } ?: EstadoCaptura.Ninguna
    }
    Crossfade(estado, label = "captura") { e ->
        when (e) {
            is EstadoCaptura.Lista ->
                Image(e.bmp.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
            EstadoCaptura.Ninguna -> PortadaFija(juego)
            EstadoCaptura.Cargando -> Box(Modifier.fillMaxSize())
        }
    }
}

/**
 * Foto fija para un juego sin vídeo ni imagen: una portada hecha con su título, año y compañía
 * sobre un degradado. No usa nada con copyright y vale para cualquier juego.
 */
@Composable
private fun PortadaFija(juego: Juego) {
    val ficha = juego.ficha
    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(Noche.Violeta.copy(alpha = 0.55f), Noche.FondoProfundo, Noche.Naranja.copy(alpha = 0.35f)),
                ),
            )
            .padding(22.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                juego.titulo,
                style = Noche.marca,
                color = Noche.Texto,
                textAlign = TextAlign.Center,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
            )
            val datos = listOfNotNull(ficha?.anio, ficha?.compania)
            if (datos.isNotEmpty()) {
                Text(
                    datos.joinToString(" · "),
                    style = MaterialTheme.typography.titleSmall,
                    color = Noche.Naranja,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

internal fun decodificarImagen(fichero: File, anchoMax: Int): Bitmap? = decodificar(fichero, anchoMax)

/** Decodifica reduciendo la imagen a unos [anchoMax] píxeles de ancho para no gastar memoria. */
private fun decodificar(fichero: File, anchoMax: Int): Bitmap? = runCatching {
    val tam = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(fichero.path, tam)
    var muestra = 1
    while (tam.outWidth / (muestra * 2) >= anchoMax) muestra *= 2
    BitmapFactory.decodeFile(fichero.path, BitmapFactory.Options().apply { inSampleSize = muestra })
}.getOrNull()

/** "Jugado 4 veces · última vez 05/03/2024 · 1 h 6 min en total", o null si nunca se ha jugado. */
private fun textoUso(uso: Historial.Entrada): String? {
    if (uso.vecesJugado == 0 && uso.ultimaVez == 0L) return null
    val partes = mutableListOf<String>()
    if (uso.vecesJugado > 0) partes += if (uso.vecesJugado == 1) "Jugado 1 vez" else "Jugado ${uso.vecesJugado} veces"
    if (uso.ultimaVez > 0) {
        val fecha = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.forLanguageTag("es-ES")).format(java.util.Date(uso.ultimaVez))
        partes += "última vez $fecha"
    }
    val min = uso.segundosJugados / 60
    if (min > 0) partes += (if (min >= 60) "${min / 60} h ${min % 60} min" else "$min min") + " en total"
    return partes.joinToString(" · ").replaceFirstChar { it.uppercase() }
}

private fun nombreIdioma(codigo: String): String? = when (codigo.lowercase()) {
    "" -> null
    "es" -> "Español"
    "en", "gb", "us" -> "Inglés"
    "fr" -> "Francés"
    "de" -> "Alemán"
    "it" -> "Italiano"
    "pt", "br" -> "Portugués"
    "ca" -> "Catalán"
    "eu" -> "Euskera"
    else -> codigo
}

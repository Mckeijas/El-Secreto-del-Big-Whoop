package com.bigwhoop.launcher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.runtime.getValue
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.offset
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * Estado de la ruleta: una posición continua (para animar) sobre una lista circular.
 * El juego seleccionado es la posición redondeada, módulo el número de juegos.
 */
class EstadoRuleta(inicial: Int) {
    val posicion = Animatable(inicial.toFloat())

    fun seleccionado(total: Int): Int =
        if (total == 0) 0 else Math.floorMod(posicion.targetValue.roundToInt(), total)

    suspend fun mover(pasos: Int) {
        posicion.animateTo(
            posicion.targetValue.roundToInt().toFloat() + pasos,
            // Pequeño rebote al llegar (estilo «Aventura nocturna»).
            spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
        )
    }

    suspend fun arrastrar(delta: Float) = posicion.snapTo(posicion.value + delta)

    suspend fun asentar() = posicion.animateTo(posicion.value.roundToInt().toFloat(), spring(stiffness = Spring.StiffnessMediumLow))
}

/**
 * Ruleta vertical de títulos. El del centro es el seleccionado; los demás se hacen pequeños,
 * se apagan y se separan del borde siguiendo un arco, como una rueda vista de lado.
 *
 * Con mando o teclado la mueve la pantalla principal (EstadoRuleta.mover). Con el dedo:
 * arrastrar para girar, tocar un título para llevarlo al centro, tocar el del centro para jugar.
 */
@Composable
fun Ruleta(
    titulos: List<String>,
    estado: EstadoRuleta,
    onSeleccion: (Int) -> Unit,
    onJugar: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val total = titulos.size
    val scope = rememberCoroutineScope()

    LaunchedEffect(estado, total) {
        snapshotFlow { estado.seleccionado(total) }.collect { onSeleccion(it) }
    }

    // Brillo del seleccionado: late suavemente.
    val latido = rememberInfiniteTransition(label = "latido")
    val brillo by latido.animateFloat(
        0.35f, 0.6f,
        infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "brillo",
    )

    BoxWithConstraints(modifier.fillMaxSize().clipToBounds()) {
        // 7 huecos a la vista, pero nunca menos de 52 dp por título (en la Odin, ~350 dp de alto).
        val alturaHueco = maxOf(maxHeight / 7f, 52.dp)
        val visibles = ((maxHeight / alturaHueco) / 2f).toInt() + 1
        val huecoPx = with(LocalDensity.current) { alturaHueco.toPx() }
        val centroPx = with(LocalDensity.current) { (maxHeight / 2f - alturaHueco / 2f).toPx() }
        val anchoPx = with(LocalDensity.current) { maxWidth.toPx() }

        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(total) {
                    detectVerticalDragGestures(
                        onDragEnd = { scope.launch { estado.asentar() } },
                        onDragCancel = { scope.launch { estado.asentar() } },
                    ) { _, dy -> scope.launch { estado.arrastrar(-dy / huecoPx) } }
                }
                .pointerInput(total) {
                    detectTapGestures { toque ->
                        val pasos = ((toque.y - centroPx - huecoPx / 2f) / huecoPx).roundToInt()
                        if (pasos == 0) onJugar(estado.seleccionado(total))
                        else scope.launch { estado.mover(pasos) }
                    }
                },
        ) {
            if (total == 0) return@Box
            val pos = estado.posicion.value
            val base = floor(pos).toInt()
            for (i in base - visibles..base + visibles + 1) {
                val distancia = i - pos
                val d = abs(distancia)
                if (d > visibles + 0.5f) continue
                // Con pocos juegos (Favoritos, Recientes) la rueda no repite títulos para llenar los
                // huecos: cada uno sale una sola vez, en su posición más cercana al centro.
                if (distancia > total / 2f || distancia <= -total / 2f) continue
                val indice = Math.floorMod(i, total)
                val centro = d < 0.5f
                // Cerca del centro el título crece; el resto se encoge y se aparta siguiendo un arco.
                // Sin pasar de 1: si creciera, la píldora se saldría por la derecha y se cortaría.
                val escala = (1f - 0.11f * d).coerceAtLeast(0.55f)
                val sangria = with(LocalDensity.current) { (anchoPx * 0.2f * (1f - cos(distancia * 0.34f))).toDp() }
                Box(
                    Modifier
                        .offset { IntOffset(0, (centroPx + distancia * huecoPx).roundToInt()) }
                        .fillMaxWidth()
                        .height(alturaHueco)
                        .padding(start = 14.dp + sangria, end = 16.dp, top = 4.dp, bottom = 4.dp)
                        .graphicsLayer {
                            scaleX = escala; scaleY = escala
                            alpha = (1f - 0.2f * d).coerceAtLeast(0.12f)
                            transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                        }
                        .then(
                            // El seleccionado va en una píldora violeta que brilla y late.
                            if (centro) Modifier
                                .background(
                                    Brush.horizontalGradient(
                                        0f to Noche.Violeta.copy(alpha = brillo + 0.25f),
                                        1f to Noche.Violeta.copy(alpha = brillo * 0.25f),
                                    ),
                                    RoundedCornerShape(50),
                                )
                                .border(1.5.dp, Noche.Naranja.copy(alpha = brillo + 0.2f), RoundedCornerShape(50))
                            else Modifier
                        ),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        titulos[indice],
                        style = if (centro) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                        color = if (centro) Noche.Texto else Noche.TextoTenue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 18.dp),
                    )
                }
            }
        }
    }
}

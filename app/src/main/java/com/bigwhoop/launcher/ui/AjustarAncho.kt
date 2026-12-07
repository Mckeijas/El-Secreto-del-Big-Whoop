package com.bigwhoop.launcher.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import kotlin.math.roundToInt

/**
 * Una fila que no se parte ni se corta: si su contenido cabe, ocupa el ancho disponible como
 * siempre (los `weight` y los centrados funcionan); si no cabe, se reduce entera lo justo para
 * caber. En pantallas más estrechas que 16:9 (la Retroid Pocket Classic, 1240×1080) la cabecera y
 * el pie de la ruleta se salían por la derecha (D-034).
 */
@Composable
fun AjustarAncho(modifier: Modifier = Modifier, contenido: @Composable () -> Unit) {
    Layout(contenido, modifier) { medibles, restricciones ->
        val medible = medibles.single()
        val disponible = if (restricciones.hasBoundedWidth) restricciones.maxWidth else Int.MAX_VALUE
        val natural = medible.maxIntrinsicWidth(Constraints.Infinity)
        val ancho = maxOf(natural, if (restricciones.hasBoundedWidth) disponible else natural)
        val hijo = medible.measure(Constraints(minWidth = ancho, maxWidth = ancho, maxHeight = Constraints.Infinity))
        val escala = if (ancho > disponible) disponible.toFloat() / ancho else 1f
        val anchoFinal = if (escala < 1f) disponible else hijo.width
        val altoFinal = (hijo.height * escala).roundToInt().coerceAtLeast(restricciones.minHeight)
        layout(anchoFinal, altoFinal) {
            hijo.placeWithLayer(0, 0) {
                scaleX = escala
                scaleY = escala
                transformOrigin = TransformOrigin(0f, 0f)
            }
        }
    }
}

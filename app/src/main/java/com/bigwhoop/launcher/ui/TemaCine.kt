package com.bigwhoop.launcher.ui

import android.graphics.Bitmap
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bigwhoop.launcher.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Estilo «Aventura nocturna» (D-007): morado noche con la captura del juego difuminada de fondo,
 * violeta para lo seleccionado, naranja cálido como acento y letra Fredoka (redondeada, OFL,
 * docs/licencias/Fredoka-OFL.txt). Sustituye a «Cine oscuro» (D-006); el fondo difuminado se conserva.
 */
object Noche {
    val Fondo = Color(0xFF1B1033)
    val FondoProfundo = Color(0xFF120A24)
    val Superficie = Color(0xFF2A1A4D)
    val Violeta = Color(0xFF7B3FE4)
    val VioletaClaro = Color(0xFFA77BFF)
    val Naranja = Color(0xFFFFB347)
    val Texto = Color(0xFFFFF4E0)
    val TextoTenue = Color(0xFFC9BBDD)

    @OptIn(ExperimentalTextApi::class)
    private fun peso(w: Int) = Font(
        R.font.fredoka,
        FontWeight(w),
        variationSettings = FontVariation.Settings(FontVariation.weight(w)),
    )

    @OptIn(ExperimentalTextApi::class)
    val fredoka = FontFamily(peso(400), peso(500), peso(600), peso(700))

    val colores = darkColorScheme(
        primary = Naranja,
        onPrimary = FondoProfundo,
        secondary = Violeta,
        onSecondary = Texto,
        primaryContainer = Violeta,
        onPrimaryContainer = Texto,
        background = Fondo,
        onBackground = Texto,
        surface = Fondo,
        onSurface = Texto,
        onSurfaceVariant = TextoTenue,
        surfaceContainer = Superficie,
        surfaceContainerHighest = Color(0xFF34225C),
        outline = VioletaClaro,
    )

    /** Toda la tipografía de Material con Fredoka; los títulos, algo más gruesos. */
    val letras = Typography().let { t ->
        fun TextStyle.f(peso: FontWeight? = null) = copy(fontFamily = fredoka, fontWeight = peso ?: fontWeight)
        Typography(
            displayLarge = t.displayLarge.f(), displayMedium = t.displayMedium.f(), displaySmall = t.displaySmall.f(),
            headlineLarge = t.headlineLarge.f(FontWeight.SemiBold),
            headlineMedium = t.headlineMedium.f(FontWeight.SemiBold),
            headlineSmall = t.headlineSmall.f(FontWeight.SemiBold),
            titleLarge = t.titleLarge.f(FontWeight.SemiBold),
            titleMedium = t.titleMedium.f(FontWeight.Medium),
            titleSmall = t.titleSmall.f(FontWeight.Medium),
            bodyLarge = t.bodyLarge.f(), bodyMedium = t.bodyMedium.f(), bodySmall = t.bodySmall.f(),
            labelLarge = t.labelLarge.f(FontWeight.Medium),
            labelMedium = t.labelMedium.f(FontWeight.Medium),
            labelSmall = t.labelSmall.f(FontWeight.Medium),
        )
    }

    /** Nombre de la app en la cabecera. */
    val marca = TextStyle(fontFamily = fredoka, fontWeight = FontWeight.Bold, fontSize = 22.sp, letterSpacing = 1.sp, color = Naranja)
}

@Composable
fun TemaCine(contenido: @Composable () -> Unit) =
    MaterialTheme(colorScheme = Noche.colores, typography = Noche.letras, content = contenido)

/**
 * Fondo: la captura del juego, difuminada y teñida de morado, ocupando toda la pantalla.
 * La parte izquierda (ruleta) y los bordes quedan más oscuros para que se lea el texto.
 * El difuminado necesita Android 12; en versiones anteriores la imagen solo se oscurece más.
 */
@Composable
fun FondoCine(captura: File?, modifier: Modifier = Modifier) {
    val imagen by produceState<Bitmap?>(null, captura) {
        if (captura == null) { value = null; return@produceState }
        delay(250) // al girar rápido la ruleta no se cargan fondos de paso
        value = withContext(Dispatchers.IO) { decodificarImagen(captura, 480) }
    }
    Box(modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Noche.Fondo, Noche.FondoProfundo)))) {
        Crossfade(imagen, animationSpec = tween(700), label = "fondo") { bmp ->
            if (bmp != null) {
                Image(
                    bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = if (android.os.Build.VERSION.SDK_INT >= 31) 0.6f else 0.3f,
                    modifier = Modifier.fillMaxSize().blur(24.dp),
                )
            }
        }
        // Tinte morado y oscurecido hacia la ruleta.
        Box(
            Modifier.fillMaxSize().background(
                Brush.horizontalGradient(
                    0f to Noche.FondoProfundo.copy(alpha = 0.92f),
                    0.4f to Noche.Fondo.copy(alpha = 0.7f),
                    1f to Noche.Fondo.copy(alpha = 0.35f),
                ),
            ),
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to Noche.FondoProfundo.copy(alpha = 0.7f),
                    0.18f to Color.Transparent,
                    0.82f to Color.Transparent,
                    1f to Noche.FondoProfundo.copy(alpha = 0.9f),
                ),
            ),
        )
    }
}

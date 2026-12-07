package com.bigwhoop.launcher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.res.imageResource
import com.bigwhoop.launcher.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Logo de arranque (D-024): negro → logo → negro → la pantalla de debajo (la ruleta) aparece con un
 * fundido. Va encima de todo; un toque lo acorta. Las teclas del mando las retiene MainActivity
 * mientras dura, para que no muevan la ruleta que hay debajo.
 */
@Composable
fun PantallaLogo(onFin: () -> Unit) {
    val fin by rememberUpdatedState(onFin)
    val logo = remember { Animatable(0f) }
    val telon = remember { Animatable(1f) }
    var saltando by remember { mutableStateOf(false) }

    LaunchedEffect(saltando) {
        if (!saltando) {
            delay(250)
            logo.animateTo(1f, tween(900, easing = LinearEasing))
            delay(1600)
        }
        launch { logo.animateTo(0f, tween(if (saltando) 300 else 900, easing = LinearEasing)) }.join()
        telon.animateTo(0f, tween(700, easing = LinearEasing))
        fin()
    }

    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = telon.value }
            .background(Color.Black)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { saltando = true },
        contentAlignment = Alignment.Center,
    ) {
        // Logo y «PRESENTA» debajo, con la letra de la marca de la ruleta (Fredoka negrita, naranja).
        Column(
            Modifier.fillMaxWidth(0.64f).graphicsLayer { alpha = logo.value },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val imagen = ImageBitmap.imageResource(R.drawable.logo_inicio)
            Image(
                painter = remember(imagen) { BitmapPainter(imagen, filterQuality = FilterQuality.High) },
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(28.dp))
            Text(
                stringResource(R.string.logo_presenta),
                style = Noche.marca.copy(fontSize = 34.sp, letterSpacing = 12.sp),
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

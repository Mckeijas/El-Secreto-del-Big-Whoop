package com.bigwhoop.launcher.ui

import android.view.LayoutInflater
import androidx.annotation.OptIn
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.bigwhoop.launcher.R
import kotlinx.coroutines.delay
import java.io.File

/** Tiempo con el selector quieto encima de un juego antes de empezar su vídeo. */
private const val ESPERA_VIDEO_MS = 1000L

/** Volumen de los vídeos de vista previa (0 = silencio, 1 = máximo). */
private const val VOLUMEN_VIDEO = 0f

/**
 * Vídeo de vista previa en bucle. Empieza cuando el selector lleva un segundo quieto sobre el
 * juego y aparece encima de la captura al pintarse el primer fotograma. Se para al salir de la app.
 */
@OptIn(UnstableApi::class)
@Composable
fun VistaPreviaVideo(fichero: File?, modifier: Modifier = Modifier) {
    val contexto = LocalContext.current
    var visible by remember { mutableStateOf(false) }
    val reproductor = remember {
        ExoPlayer.Builder(contexto).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
            volume = VOLUMEN_VIDEO
            addListener(object : Player.Listener {
                override fun onRenderedFirstFrame() { visible = true }
            })
        }
    }

    DisposableEffect(Unit) { onDispose { reproductor.release() } }

    val ciclo = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(ciclo) {
        val observador = LifecycleEventObserver { _, evento ->
            when (evento) {
                Lifecycle.Event.ON_STOP -> reproductor.pause()
                Lifecycle.Event.ON_START -> if (reproductor.mediaItemCount > 0) reproductor.play()
                else -> Unit
            }
        }
        ciclo.addObserver(observador)
        onDispose { ciclo.removeObserver(observador) }
    }

    LaunchedEffect(fichero) {
        visible = false
        reproductor.stop()
        reproductor.clearMediaItems()
        if (fichero == null) return@LaunchedEffect
        delay(ESPERA_VIDEO_MS)
        reproductor.setMediaItem(MediaItem.fromUri(fichero.toUri()))
        reproductor.prepare()
        reproductor.play()
    }

    // La vista tiene que estar siempre puesta: sin ella el reproductor no tiene dónde pintar y nunca
    // llega el primer fotograma. Se deja transparente hasta entonces (TextureView admite alfa).
    val alfa by animateFloatAsState(if (visible) 1f else 0f, label = "video")
    AndroidView(
        factory = { ctx ->
            (LayoutInflater.from(ctx).inflate(R.layout.vista_video, null) as PlayerView).apply {
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                player = reproductor
            }
        },
        modifier = modifier.alpha(alfa),
        onRelease = { it.player = null },
    )
}

private fun File.toUri() = android.net.Uri.fromFile(this)

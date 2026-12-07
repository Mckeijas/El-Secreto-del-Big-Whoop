package com.bigwhoop.launcher.ui

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.bigwhoop.launcher.R
import kotlinx.coroutines.delay

/** Volumen de la música de la ruleta (0 = silencio, 1 = máximo). */
private const val VOLUMEN_MUSICA = 0.35f

/** Duración del fundido al entrar o volver a sonar. */
private const val FUNDIDO_MS = 1500L

/**
 * Música de fondo del launcher (D-026), en bucle y a volumen bajo. Suena mientras el launcher está
 * a la vista y [activa] es true (ya se ha llegado a la ruleta y no hay partida en marcha). Al abrir
 * un juego o salir de la app se pausa, y al volver sigue por donde iba, con un fundido. Cede el
 * sonido si otra app lo pide (foco de audio).
 */
@Composable
fun MusicaRuleta(activa: Boolean) {
    val contexto = LocalContext.current
    val reproductor = remember {
        ExoPlayer.Builder(contexto).build().apply {
            setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_GAME).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(),
                /* handleAudioFocus = */ true,
            )
            repeatMode = Player.REPEAT_MODE_ONE
            volume = 0f
            setMediaItem(MediaItem.fromUri(Uri.parse("android.resource://${contexto.packageName}/${R.raw.musica_ruleta}")))
            prepare()
        }
    }
    DisposableEffect(Unit) { onDispose { reproductor.release() } }

    var aLaVista by remember { mutableStateOf(true) }
    val ciclo = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(ciclo) {
        val observador = LifecycleEventObserver { _, evento ->
            when (evento) {
                Lifecycle.Event.ON_START -> aLaVista = true
                Lifecycle.Event.ON_STOP -> aLaVista = false
                else -> Unit
            }
        }
        ciclo.addObserver(observador)
        onDispose { ciclo.removeObserver(observador) }
    }

    val sonar = activa && aLaVista
    LaunchedEffect(sonar) {
        if (sonar) {
            reproductor.volume = 0f
            reproductor.play()
            val pasos = 30
            repeat(pasos) { i ->
                reproductor.volume = VOLUMEN_MUSICA * (i + 1) / pasos
                delay(FUNDIDO_MS / pasos)
            }
        } else {
            reproductor.pause()
        }
    }
}

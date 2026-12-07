package com.bigwhoop.launcher.datos

import java.io.File

/** Un juego de la ruleta: un target de scummvm.ini más su ficha de gamelist.xml (si la hay). */
data class Juego(
    /** Nombre de la sección en scummvm.ini; es lo que se pasa a ScummVM para arrancarlo. */
    val target: String,
    /** ID del juego en ScummVM (p. ej. "sword1"). Es la clave para asociar ficha y medios. */
    val gameId: String,
    val engineId: String,
    val titulo: String,
    /** Código de idioma de ScummVM ("es", "en"…), vacío si el juego no lo indica. */
    val idioma: String,
    val plataforma: String,
    val carpeta: File,
    val ficha: Ficha?,
    /** Nombre que da ScummVM en scummvm.ini (en inglés); sirve para buscar sus imágenes (Escrapeador). */
    val nombreScummVM: String = "",
)

/** Datos de un juego sacados de gamelist.xml y de la carpeta snaps. */
data class Ficha(
    val nombre: String?,
    val anio: String?,
    val compania: String?,
    val genero: String?,
    val historia: String?,
    val captura: File?,
    val video: File?,
    // Uso según gamelist.xml: solo sirve de punto de partida para el historial (ver Historial.sembrar).
    val favorito: Boolean = false,
    val vecesJugado: Int = 0,
    val ultimaVez: Long = 0,
    val segundosJugados: Long = 0,
    /** Distribuidora (publisher); solo para los créditos. */
    val distribuidora: String? = null,
)

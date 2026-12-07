package com.bigwhoop.launcher.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.view.KeyEvent
import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.bigwhoop.launcher.R
import com.bigwhoop.launcher.datos.Guias
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/** Paso de la cruceta al leer una guía, en dp. */
private const val PASO_DP = 90

/**
 * «Pistas» del menú de pausa: lista de guías del juego y lector. Mando: ▲▼ elegir o desplazar,
 * L1/R1 página, A abrir, B volver (del lector a la lista y de la lista al menú de pausa).
 * Recuerda por dónde iba cada guía. Con [tactil] (panel de la segunda pantalla, que no recibe el
 * mando) el lector lleva un botón para volver a la lista.
 */
@Composable
fun PantallaPistas(titulo: String?, guias: List<Guias.Guia>, onVolver: () -> Unit, tactil: Boolean = false) {
    var abierta by remember { mutableStateOf<Guias.Guia?>(null) }
    // Con una sola guía se abre directamente.
    LaunchedEffect(guias) { if (guias.size == 1) abierta = guias.first() }
    val g = abierta
    Box(Modifier.fillMaxSize().background(Noche.FondoProfundo)) {
        if (g == null) {
            ListaGuias(titulo, guias, onAbrir = { abierta = it }, onVolver = onVolver)
        } else {
            LectorGuia(g, botonLista = tactil && guias.size > 1, onVolver = { if (guias.size == 1) onVolver() else abierta = null })
        }
    }
}

@Composable
private fun ListaGuias(titulo: String?, guias: List<Guias.Guia>, onAbrir: (Guias.Guia) -> Unit, onVolver: () -> Unit) {
    var elegida by remember { mutableIntStateOf(0) }
    val foco = remember { FocusRequester() }
    val estado = rememberLazyListState()
    LaunchedEffect(Unit) { runCatching { foco.requestFocus() } }
    LaunchedEffect(elegida) { if (guias.isNotEmpty()) estado.animateScrollToItem(elegida.coerceAtLeast(0)) }
    BackHandler(onBack = onVolver)

    Column(
        Modifier
            .fillMaxSize()
            .focusRequester(foco)
            .focusable()
            .onPreviewKeyEvent { e ->
                if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (e.key.nativeKeyCode) {
                    KeyEvent.KEYCODE_DPAD_UP -> { if (guias.isNotEmpty()) elegida = Math.floorMod(elegida - 1, guias.size); true }
                    KeyEvent.KEYCODE_DPAD_DOWN -> { if (guias.isNotEmpty()) elegida = Math.floorMod(elegida + 1, guias.size); true }
                    KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> { guias.getOrNull(elegida)?.let(onAbrir); true }
                    KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE -> { onVolver(); true }
                    else -> false
                }
            }
            .padding(horizontal = 32.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(stringResource(R.string.pistas_titulo), style = Noche.marca)
        if (!titulo.isNullOrBlank()) Text(titulo, style = MaterialTheme.typography.titleSmall, color = Noche.TextoTenue, maxLines = 1, overflow = TextOverflow.Ellipsis)
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = estado, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            itemsIndexed(guias) { i, g ->
                val sel = i == elegida
                Row(
                    Modifier
                        .fillMaxWidth()
                        .border(if (sel) 2.dp else 1.dp, if (sel) Noche.Naranja else Color.Transparent, RoundedCornerShape(12.dp))
                        .background(Noche.Superficie, RoundedCornerShape(12.dp))
                        .clickable { elegida = i; onAbrir(g) }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(
                            when (g.clase) {
                                Guias.Clase.GUIA -> R.string.pistas_clase_guia
                                Guias.Clase.MANUAL -> R.string.pistas_clase_manual
                                Guias.Clase.OTRO -> R.string.pistas_clase_otro
                            },
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = Noche.FondoProfundo,
                        modifier = Modifier.background(Noche.Naranja, RoundedCornerShape(50)).padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                    Text(
                        g.nombre,
                        style = MaterialTheme.typography.titleMedium,
                        color = Noche.Texto,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                    )
                    Text(g.tipo.name, style = MaterialTheme.typography.labelMedium, color = Noche.TextoTenue)
                }
            }
        }
        Text(stringResource(R.string.pistas_ayuda_lista), style = MaterialTheme.typography.labelMedium, color = Noche.TextoTenue)
    }
}

@Composable
private fun LectorGuia(guia: Guias.Guia, botonLista: Boolean, onVolver: () -> Unit) {
    val contexto = LocalContext.current
    val fichero by produceState<File?>(null, guia) { value = withContext(Dispatchers.IO) { ficheroDe(contexto, guia) } }
    BackHandler(onBack = onVolver)
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            if (botonLista) {
                Text(
                    stringResource(R.string.pistas_volver_lista),
                    style = MaterialTheme.typography.titleSmall,
                    color = Noche.FondoProfundo,
                    modifier = Modifier
                        .padding(end = 12.dp)
                        .background(Noche.Naranja, RoundedCornerShape(50))
                        .clickable(onClick = onVolver)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
            Text(guia.nombre, style = MaterialTheme.typography.titleMedium, color = Noche.Naranja, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (!botonLista) Text(stringResource(R.string.pistas_ayuda_lector), style = MaterialTheme.typography.labelMedium, color = Noche.TextoTenue)
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            val f = fichero
            when {
                f == null -> Unit
                guia.tipo == Guias.Tipo.PDF -> LectorPdf(f, guia.ruta, onVolver)
                guia.tipo == Guias.Tipo.HTML -> LectorHtml(f, guia.ruta, onVolver)
                else -> LectorTexto(f, guia.ruta, onVolver)
            }
        }
    }
}

/** Las guías de la APK se copian a la caché: PdfRenderer y WebView necesitan un fichero. */
private fun ficheroDe(contexto: Context, guia: Guias.Guia): File? = runCatching {
    if (!guia.enApk) return@runCatching File(guia.ruta).takeIf { it.isFile }
    val destino = File(contexto.cacheDir, guia.ruta)
    if (!destino.isFile) {
        destino.parentFile?.mkdirs()
        contexto.assets.open(guia.ruta).use { e -> destino.outputStream().use { e.copyTo(it) } }
    }
    destino
}.getOrNull()

/** Teclas comunes del lector: ▲▼ desplazan [pasoPx], L1/R1 (o ◀▶) una página, B vuelve. */
private fun Modifier.teclasLector(
    foco: FocusRequester,
    pasoPx: Float,
    paginaPx: Float,
    desplazar: (Float) -> Unit,
    onVolver: () -> Unit,
) =
    this.focusRequester(foco).focusable().onPreviewKeyEvent { e ->
        if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        when (e.key.nativeKeyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> { desplazar(-pasoPx); true }
            KeyEvent.KEYCODE_DPAD_DOWN -> { desplazar(pasoPx); true }
            KeyEvent.KEYCODE_BUTTON_L1, KeyEvent.KEYCODE_PAGE_UP, KeyEvent.KEYCODE_DPAD_LEFT -> { desplazar(-paginaPx); true }
            KeyEvent.KEYCODE_BUTTON_R1, KeyEvent.KEYCODE_PAGE_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT -> { desplazar(paginaPx); true }
            KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE -> { onVolver(); true }
            else -> false
        }
    }

/** Posición guardada de cada guía (por su ruta). */
private fun posiciones(contexto: Context) = contexto.getSharedPreferences("pistas", Context.MODE_PRIVATE)

@Composable
private fun LectorTexto(fichero: File, clave: String, onVolver: () -> Unit) {
    val contexto = LocalContext.current
    val lineas by produceState<List<String>?>(null, fichero) {
        value = withContext(Dispatchers.IO) { runCatching { Guias.leerTexto(fichero.readBytes()).split('\n') }.getOrDefault(emptyList()) }
    }
    val l = lineas ?: return
    val prefs = remember { posiciones(contexto) }
    val estado = rememberLazyListState(initialFirstVisibleItemIndex = prefs.getInt(clave, 0).coerceIn(0, (l.size - 1).coerceAtLeast(0)))
    LaunchedEffect(estado) { snapshotFlow { estado.firstVisibleItemIndex }.collect { prefs.edit().putInt(clave, it).apply() } }
    LectorDesplazable(estado, onVolver) {
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 24.dp), state = estado) {
            itemsIndexed(l) { _, linea ->
                Text(
                    linea.ifEmpty { " " },
                    color = Noche.Texto,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 15.sp,
                    lineHeight = 20.sp,
                )
            }
        }
    }
}

/** Envuelve un LazyColumn con las teclas del lector. */
@Composable
private fun LectorDesplazable(
    estado: androidx.compose.foundation.lazy.LazyListState,
    onVolver: () -> Unit,
    contenido: @Composable () -> Unit,
) {
    val foco = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    val densidad = LocalDensity.current
    LaunchedEffect(Unit) { runCatching { foco.requestFocus() } }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize().teclasLector(
                foco,
                pasoPx = with(densidad) { PASO_DP.dp.toPx() },
                paginaPx = with(densidad) { maxHeight.toPx() } * 0.9f,
                desplazar = { px -> scope.launch { estado.animateScrollBy(px) } },
                onVolver = onVolver,
            ),
        ) {
            contenido()
        }
    }
}

@Composable
private fun LectorPdf(fichero: File, clave: String, onVolver: () -> Unit) {
    val contexto = LocalContext.current
    val pdf = remember(fichero) {
        runCatching { PdfRenderer(ParcelFileDescriptor.open(fichero, ParcelFileDescriptor.MODE_READ_ONLY)) }.getOrNull()
    }
    DisposableEffect(pdf) { onDispose { runCatching { pdf?.close() } } }
    if (pdf == null) {
        Text(stringResource(R.string.pistas_no_abre), color = Noche.TextoTenue, modifier = Modifier.padding(24.dp))
        return
    }
    val cerrojo = remember { Mutex() }
    val prefs = remember { posiciones(contexto) }
    val estado = rememberLazyListState(initialFirstVisibleItemIndex = prefs.getInt(clave, 0).coerceIn(0, (pdf.pageCount - 1).coerceAtLeast(0)))
    LaunchedEffect(estado) { snapshotFlow { estado.firstVisibleItemIndex }.collect { prefs.edit().putInt(clave, it).apply() } }
    val foco = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    val densidad = LocalDensity.current
    LaunchedEffect(Unit) { runCatching { foco.requestFocus() } }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val anchoPx = with(densidad) { maxWidth.toPx() }.toInt().coerceIn(200, 2000)
        LazyColumn(
            Modifier.fillMaxSize().teclasLector(
                foco,
                pasoPx = with(densidad) { PASO_DP.dp.toPx() },
                paginaPx = with(densidad) { maxHeight.toPx() } * 0.9f,
                desplazar = { px -> scope.launch { estado.animateScrollBy(px) } },
                onVolver = onVolver,
            ),
            state = estado,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(pdf.pageCount) { i -> PaginaPdf(pdf, cerrojo, i, anchoPx) }
        }
    }
}

@Composable
private fun PaginaPdf(pdf: PdfRenderer, cerrojo: Mutex, indice: Int, anchoPx: Int) {
    // Proporción de la página para reservar su hueco antes de pintarla.
    val proporcion = remember(indice) {
        runCatching { pdf.openPage(indice).use { it.width.toFloat() / it.height.coerceAtLeast(1) } }.getOrDefault(0.75f)
    }
    val imagen by produceState<Bitmap?>(null, indice, anchoPx) {
        value = withContext(Dispatchers.IO) {
            cerrojo.withLock {
                runCatching {
                    pdf.openPage(indice).use { p ->
                        val alto = (anchoPx * p.height.toFloat() / p.width.coerceAtLeast(1)).toInt().coerceAtLeast(1)
                        Bitmap.createBitmap(anchoPx, alto, Bitmap.Config.ARGB_8888).also { b ->
                            b.eraseColor(android.graphics.Color.WHITE)
                            p.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        }
                    }
                }.getOrNull()
            }
        }
    }
    DisposableEffect(imagen) { val b = imagen; onDispose { b?.recycle() } }
    Box(Modifier.fillMaxWidth().aspectRatio(proporcion).background(Color.White)) {
        imagen?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.FillWidth) }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun LectorHtml(fichero: File, clave: String, onVolver: () -> Unit) {
    val contexto = LocalContext.current
    val prefs = remember { posiciones(contexto) }
    var vista by remember { mutableStateOf<WebView?>(null) }
    val foco = remember { FocusRequester() }
    val densidad = LocalDensity.current
    LaunchedEffect(Unit) { runCatching { foco.requestFocus() } }
    DisposableEffect(Unit) { onDispose { vista?.let { prefs.edit().putInt(clave, it.scrollY).apply() } } }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val paginaPx = with(densidad) { maxHeight.toPx() } * 0.9f
        Box(
            Modifier.fillMaxSize().teclasLector(
                foco,
                pasoPx = with(densidad) { PASO_DP.dp.toPx() },
                paginaPx = paginaPx,
                desplazar = { px -> vista?.scrollBy(0, px.toInt()) },
                onVolver = onVolver,
            ),
        ) {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    // Solo el fichero local: sin JavaScript ni red.
                    settings.javaScriptEnabled = false
                    settings.allowFileAccess = true
                    settings.blockNetworkLoads = true
                    settings.builtInZoomControls = true
                    settings.displayZoomControls = false
                    isFocusable = false
                    setBackgroundColor(android.graphics.Color.WHITE)
                    val y = prefs.getInt(clave, 0)
                    webViewClient = object : android.webkit.WebViewClient() {
                        override fun onPageFinished(view: WebView, url: String?) { if (y > 0) view.scrollTo(0, y) }
                        override fun shouldOverrideUrlLoading(view: WebView, request: android.webkit.WebResourceRequest) =
                            request.url.scheme != "file"
                    }
                    loadUrl(android.net.Uri.fromFile(fichero).toString())
                    vista = this
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
        }
    }
}

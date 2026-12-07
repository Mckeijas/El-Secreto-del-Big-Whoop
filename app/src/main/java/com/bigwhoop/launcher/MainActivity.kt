package com.bigwhoop.launcher

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.util.DisplayMetrics
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import com.bigwhoop.launcher.datos.Ajustes
import com.bigwhoop.launcher.ui.PantallaAjustes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.input.key.onPreviewKeyEvent
import com.bigwhoop.launcher.ui.PantallaLogo
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import android.widget.Toast
import android.provider.DocumentsContract
import android.util.Log
import androidx.activity.result.contract.ActivityResultContracts
import com.bigwhoop.launcher.datos.RutaCarpeta
import com.bigwhoop.launcher.datos.Reubicador
import com.bigwhoop.launcher.ui.PantallaCarpetaGrande
import com.bigwhoop.launcher.ui.PantallaCarpetaMedios
import android.app.ActivityOptions
import android.hardware.display.DisplayManager
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.res.stringResource
import com.bigwhoop.launcher.pantallas.EstadoPanel
import com.bigwhoop.launcher.pantallas.Pantallas
import com.bigwhoop.launcher.ui.PanelSegunda
import com.bigwhoop.launcher.ui.PantallaPantallas
import kotlinx.coroutines.delay
import com.bigwhoop.launcher.datos.Coleccion
import com.bigwhoop.launcher.datos.CopiaPartidas
import com.bigwhoop.launcher.datos.Escrapeador
import com.bigwhoop.launcher.datos.Historial
import com.bigwhoop.launcher.datos.ImagenSonido
import com.bigwhoop.launcher.datos.Creditos
import com.bigwhoop.launcher.datos.Guias
import com.bigwhoop.launcher.datos.DescargaVideos
import com.bigwhoop.launcher.ui.PantallaPistas
import com.bigwhoop.launcher.ui.PantallaVideos
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.bigwhoop.launcher.ui.PantallaCreditos
import com.bigwhoop.launcher.datos.Juego
import com.bigwhoop.launcher.datos.JuegoEnMarcha
import com.bigwhoop.launcher.datos.MenuMotor
import com.bigwhoop.launcher.datos.SalidaComando
import com.bigwhoop.launcher.ui.EstadoPartidas
import com.bigwhoop.launcher.ui.PantallaPartidas
import com.bigwhoop.launcher.motor.Motor
import com.bigwhoop.launcher.ui.PantallaPermiso
import com.bigwhoop.launcher.ui.DialogoSalir
import com.bigwhoop.launcher.ui.PantallaRuleta
import com.bigwhoop.launcher.ui.PantallaSinCarpeta
import com.bigwhoop.launcher.ui.PantallaSinJuegos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

/**
 * Launcher de Big Whoop. Al abrirse:
 * 1. Pide el permiso de acceso a todos los archivos (una vez).
 * 2. Busca la carpeta de juegos (roms) en la memoria interna o la SD.
 * 3. Si hay carpetas nuevas, lanza el detector de ScummVM (--add --recursive) y vuelve sola.
 * 4. Muestra la ruleta con los juegos detectados; A arranca el juego en ScummVM.
 */
class MainActivity : ComponentActivity() {

    /** Cambia cada vez que la app vuelve a primer plano: obliga a releer permiso y colección. */
    private var recarga by mutableIntStateOf(0)

    /** Juego cuyos ajustes se están viendo (null = ruleta). */
    private var enAjustes by mutableStateOf<Juego?>(null)

    /** Último juego seleccionado al salir de la ruleta, para volver al mismo sitio. */
    private var ultimoVisto: String? = null

    /** Ancho/alto de la pantalla (≥ 1): decide el perfil 16:9 o 4:3. */
    private var relacionPantalla = 16.0 / 9.0

    /** Partidas guardadas que se están viendo (null = ruleta). */
    private var enPartidas by mutableStateOf<Juego?>(null)
    private var estadoPartidas by mutableStateOf<EstadoPartidas>(EstadoPartidas.Leyendo)

    /** Target cuyo --list-saves se ha lanzado y aún no se ha leído. */
    private var partidasPendientes: String? = null

    /** Favoritos y uso de cada juego (por target). */
    private var usos by mutableStateOf<Map<String, Historial.Entrada>>(emptyMap())
    private val historial by lazy { Historial.de(applicationContext) }

    private val coleccion by lazy { Coleccion(applicationContext) }
    private val escrapeador by lazy { Escrapeador(applicationContext) }
    private var escrapeando = false
    /** Vídeos de ScreenScraper (D-020): pantalla abierta, lo que está pasando y si está buscando. */
    private val descargaVideos by lazy { DescargaVideos(applicationContext) }
    private var enVideos by mutableStateOf(false)
    private var estadoVideos by mutableStateOf<String?>(null)
    private var buscandoVideos by mutableStateOf(false)
    private val prefs by lazy { getSharedPreferences("ruleta", Context.MODE_PRIVATE) }

    // --- Doble pantalla (D-005) ---

    /** Opciones de pantallas abiertas. */
    private var enPantallas by mutableStateOf(false)
    /** «Pistas» abierto desde la ruleta: el juego y sus guías (D-018). */
    private var enPistas by mutableStateOf<Pair<Juego, List<Guias.Guia>>?>(null)
    private var enCreditos by mutableStateOf(false)

    /** Cambia al conectar, quitar o cambiar una pantalla. */
    private var cambiosPantallas by mutableIntStateOf(0)

    /** Target del juego que se está jugando (lo arrancó el launcher y sigue abierto), o null. */
    private var jugando by mutableStateOf<String?>(null)

    /** El juego de [jugando] está en la segunda pantalla: la principal muestra el panel en vez de la ruleta. */
    private var jugandoFuera by mutableStateOf(false)

    /** Juegos de la última carga y el que está en el centro de la ruleta, para el panel. */
    private var juegosConocidos: List<Juego> = emptyList()
    private var seleccionado: Juego? = null

    /** Carpeta elegida que parece la de todos los sistemas, con esos sistemas: falta confirmarla. */
    private var carpetaPorConfirmar by mutableStateOf<Pair<File, List<String>>?>(null)

    /** Selector de carpetas de Android: se usa al empezar y en «Buscar juegos». */
    private val selectorCarpeta = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri == null) return@registerForActivityResult
        val id = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull()
        val ruta = id?.let { RutaCarpeta.desdeDocumento(it) { v -> RutaCarpeta.raizVolumen(this, v) } }
        // Tiene que poder leerse como carpeta normal: ScummVM no usa el selector de Android.
        val legible = ruta != null && ruta.isDirectory && ruta.listFiles() != null
        Log.i(LOG, "Carpeta elegida: $uri → id=$id → ${ruta?.path} (legible: $legible)")
        if (legible) comprobarCarpeta(ruta!!)
        else Toast.makeText(this, getString(R.string.carpeta_no_valida_detalle, id ?: uri.toString(), ruta?.path ?: "?"), Toast.LENGTH_LONG).show()
    }

    /** Una búsqueda de juegos se cortó a mitad: no se repite hasta el siguiente arranque (D-027). */
    private var deteccionAplazada = false

    /** La ruleta ya se ha mostrado: a partir de ahí suena la música de fondo (D-026). */
    private var ruletaVista by mutableStateOf(false)

    /** Logo de arranque en pantalla (D-024). */
    private var mostrandoLogo by mutableStateOf(false)

    /** Pantalla de la carpeta de capturas y vídeos (D-023) abierta. */
    private var enMedios by mutableStateOf(false)

    /** Selector de la carpeta de capturas y vídeos (D-023). */
    private val selectorMedios = registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri == null) return@registerForActivityResult
        val id = runCatching { DocumentsContract.getTreeDocumentId(uri) }.getOrNull()
        val ruta = id?.let { RutaCarpeta.desdeDocumento(it) { v -> RutaCarpeta.raizVolumen(this, v) } }
        val legible = ruta != null && ruta.isDirectory && ruta.listFiles() != null
        Log.i(LOG, "Carpeta de capturas: $uri → ${ruta?.path} (legible: $legible)")
        if (legible) {
            coleccion.guardarCarpetaMedios(ruta)
            enMedios = false
            recarga++
        } else {
            Toast.makeText(this, getString(R.string.carpeta_no_valida_detalle, id ?: uri.toString(), ruta?.path ?: "?"), Toast.LENGTH_LONG).show()
        }
    }

    private val oyentePantallas = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = alCambiarPantallas()
        override fun onDisplayRemoved(displayId: Int) = alCambiarPantallas()
        override fun onDisplayChanged(displayId: Int) = alCambiarPantallas()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // La pantalla no se apaga por inactividad mientras la app está delante (D-031)
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        pantallaCompleta()
        val infoPantalla = describirPantalla()
        jugando = prefs.getString(CLAVE_JUGANDO, null)
        jugandoFuera = jugando != null && prefs.getBoolean(CLAVE_JUGANDO_FUERA, false)
        // scummvm.ini vacío o perdido (apagado a mitad de guardar): se recupera la copia (D-022).
        if (!Motor.enMarcha(this) && com.bigwhoop.launcher.datos.EditorIni.recuperar(File(filesDir, "scummvm.ini"))) {
            Log.w(LOG, "scummvm.ini estaba vacío: recuperada la copia scummvm.ini.bak")
        }
        (getSystemService(DISPLAY_SERVICE) as DisplayManager).registerDisplayListener(oyentePantallas, null)
        // Búsqueda de juegos que quedó a medias al matar la app (D-027): se olvida y, como sus carpetas
        // no se apuntaron, se repite en este arranque.
        if (savedInstanceState == null && !Motor.enMarcha(this) && prefs.getBoolean(CLAVE_DETECTANDO, false)) {
            prefs.edit().remove(CLAVE_DETECTANDO).remove(CLAVE_CARPETA_DETECTANDO).apply()
        }
        // Logo de arranque (D-024): solo al abrir la app de cero, con la carpeta de juegos ya elegida y
        // sin partida en marcha. La ruleta se va cargando debajo mientras dura.
        mostrandoLogo = savedInstanceState == null && jugando == null && tienePermiso() && coleccion.carpetaElegida() != null
        setContent {
            com.bigwhoop.launcher.ui.TemaCine {
                // Mientras sale el logo, las teclas del mando no llegan a la ruleta de debajo.
                Box(Modifier.fillMaxSize().onPreviewKeyEvent { mostrandoLogo }) {
                    Surface(Modifier.fillMaxSize()) { Contenido(infoPantalla) }
                    if (mostrandoLogo) PantallaLogo(onFin = { mostrandoLogo = false })
                }
                // Música de fondo en bucle (D-026): empieza al llegar a la ruleta (no durante el logo ni en
                // las pantallas de primera vez) y se pausa mientras hay una partida en marcha.
                com.bigwhoop.launcher.ui.MusicaRuleta(activa = ruletaVista && !mostrandoLogo && jugando == null)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        actualizarPanel()
    }

    override fun onResume() {
        super.onResume()
        // Vuelta de FocoActivity (se abre y se cierra al instante): no hay nada que releer.
        if (volviendoDeFoco) { volviendoDeFoco = false; return }
        alVolverDeScummVM()
        recarga++
    }

    override fun onDestroy() {
        runCatching { (getSystemService(DISPLAY_SERVICE) as DisplayManager).unregisterDisplayListener(oyentePantallas) }
        // Al salir del launcher (no al girar o recrearse) se quita también el panel de la segunda pantalla.
        if (isFinishing) EstadoPanel.pantalla.value = null
        super.onDestroy()
    }

    private fun alCambiarPantallas() {
        cambiosPantallas++
        actualizarPanel()
    }

    /** Abre el panel en la segunda pantalla si el modo lo pide; si no, PanelActivity se cierra sola. */
    private fun actualizarPanel() {
        val id = Pantallas.reparto(this).panel
        EstadoPanel.pantalla.value = id
        if (id == null || EstadoPanel.abiertoEn == id) return
        val intent = Intent(this, PanelActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { startActivity(intent, ActivityOptions.makeBasic().setLaunchDisplayId(id).toBundle()) }
        publicarPanel()
        // Cuando el panel ya está abierto, y solo si la ruleta sigue delante (no se ha lanzado un juego).
        window.decorView.postDelayed({ devolverFoco() }, 300)
    }

    /** true mientras FocoActivity está abierta encima de la ruleta. */
    private var volviendoDeFoco = false

    /**
     * Abrir el panel en otra pantalla le da a esa pantalla el foco del mando, pero el panel no lo
     * acepta (FLAG_NOT_FOCUSABLE): las teclas no tendrían a dónde ir y Android diría «no responde».
     * Traer la ruleta al frente no basta (la Thor no mueve el foco si la tarea ya está delante): hace
     * falta abrir una actividad nueva en la pantalla principal. FocoActivity es invisible y se cierra
     * sola; al cerrarse, la ruleta queda delante y con el foco. Nunca por encima de un juego.
     */
    private fun devolverFoco() {
        if (!lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED) || isFinishing) return
        volviendoDeFoco = true
        runCatching {
            startActivity(
                Intent(this, FocoActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION),
                ActivityOptions.makeBasic().setLaunchDisplayId(android.view.Display.DEFAULT_DISPLAY).toBundle(),
            )
        }.onFailure { volviendoDeFoco = false; Log.w(LOG, "No se ha podido devolver el foco a la ruleta", it) }
    }

    /** Lo que muestra el panel: el juego en marcha o, si no hay, el seleccionado en la ruleta. */
    private fun publicarPanel() {
        val enMarcha = jugando?.let { t -> juegosConocidos.firstOrNull { it.target == t } }
        val juego = enMarcha ?: seleccionado
        EstadoPanel.contenido.value = juego?.let {
            EstadoPanel.Contenido(
                juego = it,
                uso = usos[it.target] ?: Historial.Entrada(),
                jugandoDesde = if (enMarcha != null) prefs.getLong(CLAVE_JUGANDO_DESDE, 0) else null,
            )
        }
    }

    /** Relación de la pantalla donde se juega: decide el perfil 16:9 o 4:3. */
    private fun relacionJuego(): Double {
        val r = Pantallas.reparto(this)
        return if (r.juego != null) r.segunda?.relacion ?: relacionPantalla else relacionPantalla
    }

    @Composable
    private fun Contenido(infoPantalla: String) {
        val permiso = remember(recarga) { tienePermiso() }
        if (!permiso) {
            PantallaPermiso(onConceder = ::pedirPermiso)
            return
        }

        val estado by produceState<Coleccion.Estado?>(null, recarga) {
            // Copia de partidas (D-027): recuperación automática tras reinstalar, y ajustes pendientes.
            val recuperadas = withContext(Dispatchers.IO) {
                recuperarSiHaceFalta().also { aplicarAjustesPendientes() }
            }
            if (recuperadas > 0) {
                Toast.makeText(this@MainActivity, getString(R.string.partidas_recuperadas, recuperadas), Toast.LENGTH_LONG).show()
            }
            value = withContext(Dispatchers.IO) {
                // Perfil recomendado de imagen según la pantalla (16:9 o 4:3). Solo con ScummVM parado,
                // porque al cerrarse guarda su configuración y pisaría el cambio.
                if (!Motor.enMarcha(this@MainActivity)) {
                    Ajustes.aplicarPerfil(this@MainActivity, Ajustes.formato(relacionJuego()), coleccion.carpetaElegida())
                }
                // Se apunta cuánto tarda, para decidir si hace falta una caché (auditoría 0.0.37, punto 5)
                val inicio = android.os.SystemClock.elapsedRealtime()
                coleccion.cargar().also {
                    val juegos = (it as? Coleccion.Estado.Lista)?.juegos?.size ?: 0
                    Log.i(LOG, "Colección cargada: $juegos juegos en ${android.os.SystemClock.elapsedRealtime() - inicio} ms")
                    if (it is Coleccion.Estado.Lista) historial.sembrar(it.juegos)
                }
            }
            usos = historial.todo()
            (value as? Coleccion.Estado.Lista)?.let { juegosConocidos = it.juegos }
            publicarPanel()
        }

        // Fin de partida: se mira cada pocos segundos si ScummVM sigue abierto. Hace falta porque con
        // el juego en la segunda pantalla el launcher no pasa por onResume al terminar.
        LaunchedEffect(jugando) {
            if (jugando == null) return@LaunchedEffect
            var visto = false
            while (true) {
                // Con el juego abajo se mira más a menudo: al cerrarse hay que devolver el mando a la ruleta.
                delay(if (jugandoFuera) 1_000 else 3_000)
                val abierto = Motor.enMarcha(this@MainActivity)
                visto = visto || abierto
                val desde = prefs.getLong(CLAVE_JUGANDO_DESDE, 0)
                // Al arrancar, ScummVM tarda un poco en aparecer: no se da por terminado antes de verlo.
                if (!abierto && (visto || System.currentTimeMillis() - desde > 30_000)) {
                    terminarPartida()
                    break
                }
            }
        }

        val secundarias = remember(cambiosPantallas) { Pantallas.secundarias(this) }

        // Carpeta de capturas y vídeos (D-023): desde Ajustes o, una sola vez, tras tener la de juegos.
        val lista = estado as? Coleccion.Estado.Lista
        LaunchedEffect(lista) {
            if (lista != null && !lista.hayCarpetasNuevas && jugando == null && !coleccion.mediosPreguntada()) enMedios = true
        }
        if (enMedios && lista != null) {
            val cerrar = {
                if (!coleccion.mediosPreguntada()) coleccion.guardarCarpetaMedios(coleccion.carpetaMediosElegida())
                enMedios = false
            }
            BackHandler { cerrar() }
            PantallaCarpetaMedios(
                actual = coleccion.carpetaMediosElegida()?.path,
                porDefecto = File(lista.carpeta, "snaps").path,
                onElegir = {
                    val inicial = (coleccion.carpetaMediosElegida() ?: lista.carpeta).let(::uriDeCarpeta)
                    runCatching { selectorMedios.launch(inicial) }
                        .onFailure { Toast.makeText(this, R.string.carpeta_no_valida, Toast.LENGTH_LONG).show() }
                },
                onPorDefecto = {
                    coleccion.guardarCarpetaMedios(null)
                    enMedios = false
                    recarga++
                },
                onVolver = cerrar,
            )
            return
        }

        // Juego abierto en la segunda pantalla: aquí se muestra su panel, no la ruleta.
        if (jugando != null && jugandoFuera) {
            BackHandler { }
            val contenido by EstadoPanel.contenido.collectAsState()
            PanelSegunda(contenido, onCerrarJuego = { Motor.cerrar(this) })
            return
        }

        // Opciones de pantallas, encima de la ruleta. B (atrás) vuelve.
        if (enPantallas) {
            BackHandler { enPantallas = false }
            var modo by remember { mutableStateOf(Pantallas.modo(this)) }
            var nombreElegida by remember { mutableStateOf(Pantallas.nombreElegida(this)) }
            val reparto = Pantallas.repartir(modo, secundarias, nombreElegida)
            PantallaPantallas(
                principal = infoPantalla,
                secundarias = secundarias,
                modo = modo,
                elegida = reparto.segunda,
                motorEnMarcha = remember(recarga) { Motor.enMarcha(this) },
                onModo = { m ->
                    modo = m
                    Pantallas.guardarModo(this, m)
                    actualizarPanel()
                },
                onElegir = { p ->
                    nombreElegida = p.nombre
                    Pantallas.guardarElegida(this, p.nombre)
                    actualizarPanel()
                },
                onVolver = {
                    enPantallas = false
                    recarga++ // vuelve a aplicar el perfil 16:9 / 4:3 por si el juego cambia de pantalla
                },
            )
            return
        }

        // Vídeos de ScreenScraper, desde Ajustes. B (atrás) vuelve a los ajustes.
        if (enVideos) {
            BackHandler { enVideos = false }
            val juegos = (estado as? Coleccion.Estado.Lista)?.juegos.orEmpty()
            val faltan = remember(juegos, buscandoVideos) { descargaVideos.pendientes(juegos).size }
            PantallaVideos(
                hayDesarrollador = descargaVideos.credenciales().hayDesarrollador,
                usuarioInicial = descargaVideos.usuario,
                contrasenaInicial = descargaVideos.contrasena,
                faltan = faltan,
                estado = estadoVideos,
                buscando = buscandoVideos,
                onGuardar = ::guardarCuentaVideos,
                onBuscar = { (estado as? Coleccion.Estado.Lista)?.let(::buscarVideos) },
                onVolver = { enVideos = false },
            )
            return
        }

        // Guías del juego elegido («Pistas» desde la ruleta). B (atrás) vuelve.
        enPistas?.let { (juego, guias) ->
            PantallaPistas(juego.titulo, guias, onVolver = { enPistas = null })
            return
        }

        // Créditos, encima de la ruleta. B (atrás) vuelve.
        if (enCreditos) {
            BackHandler { enCreditos = false }
            val juegos = (estado as? Coleccion.Estado.Lista)?.juegos.orEmpty()
            PantallaCreditos(
                version = versionApp(),
                companias = remember(juegos) { Creditos.companias(juegos.flatMap { listOf(it.ficha?.compania, it.ficha?.distribuidora) }) },
                onVolver = { enCreditos = false },
            )
            return
        }

        // Partidas guardadas de un juego, encima de la ruleta. B (atrás) vuelve.
        enPartidas?.let { juego ->
            BackHandler { cerrarPartidas() }
            PantallaPartidas(
                juego = juego,
                estado = estadoPartidas,
                onCargar = { ranura -> cerrarPartidas(); jugar(juego, ranura) },
                onEmpezar = { cerrarPartidas(); jugar(juego) },
                onReleer = { abrirPartidas(juego) },
                onCerrarMotor = { Motor.cerrar(this); abrirPartidas(juego, motorCerrado = true) },
                onVolver = ::cerrarPartidas,
            )
            return
        }

        // Ajustes de un juego, encima de la ruleta. B (atrás) vuelve.
        enAjustes?.let { juego ->
            BackHandler { enAjustes = null }
            var motorAbierto by remember(juego, recarga) { mutableStateOf(Motor.enMarcha(this)) }
            val valores = remember(juego, recarga, motorAbierto) { Ajustes.leerJuego(this, juego.target) }
            // Filas de sonido según lo que haya en la carpeta de juegos (soundfonts/, mt32/), D-014
            val sonido = remember(juego, recarga) {
                val carpeta = coleccion.carpetaElegida()
                ImagenSonido.ajustesSonido(
                    ImagenSonido.soundfontIncluida(filesDir),
                    ImagenSonido.soundfontsPropias(carpeta),
                    ImagenSonido.carpetaMt32(carpeta) != null,
                )
            }
            val listaGlobal = remember(sonido) { Ajustes.listaGlobal(sonido) }
            val globales = remember(juego, recarga, motorAbierto) { Ajustes.leerGlobal(this, listaGlobal.map { it.first.clave }) }
            PantallaAjustes(
                juego = juego,
                lista = remember(sonido) { Ajustes.lista(sonido) },
                valoresIniciales = valores,
                listaGlobal = listaGlobal,
                globalesIniciales = globales,
                motorEnMarcha = motorAbierto,
                onCambiar = { clave, valor -> Ajustes.guardarJuego(this, juego.target, clave, valor) },
                onCambiarGlobal = { clave, valor -> Ajustes.guardarGlobal(this, clave, valor) },
                onRestaurar = { Ajustes.restaurarJuego(this, juego.target) },
                onCerrarMotor = {
                    Motor.cerrar(this)
                    motorAbierto = false
                },
                onVolver = { enAjustes = null },
                onVideos = { enVideos = true },
                carpetaPartidas = carpetaCopiaPartidas().path,
                onExportarPartidas = { copiarPartidas(importar = false, avisar = true) },
                onImportarPartidas = { copiarPartidas(importar = true, avisar = true) },
                onMedios = { enMedios = true },
            )
            return
        }

        // Carpeta elegida que parece la de todos los sistemas: se pide confirmación antes de revisarla.
        carpetaPorConfirmar?.let { (carpeta, sistemas) ->
            BackHandler { carpetaPorConfirmar = null }
            PantallaCarpetaGrande(
                carpeta = carpeta.path,
                sistemas = sistemas,
                onOtra = { carpetaPorConfirmar = null; elegirCarpeta() },
                onRevisar = { carpetaPorConfirmar = null; usarCarpeta(carpeta) },
            )
            return
        }

        // Pantalla principal: Atrás o B pide confirmación y cierra la app entera (ScummVM incluido).
        var pidiendoSalir by remember { mutableStateOf(false) }
        BackHandler { pidiendoSalir = true }
        if (pidiendoSalir) {
            DialogoSalir(
                juegoAbierto = remember { Motor.enMarcha(this) },
                onSalir = ::salirDelTodo,
                onCancelar = { pidiendoSalir = false },
            )
        }

        when (val e = estado) {
            null -> Unit
            is Coleccion.Estado.SinCarpeta -> PantallaSinCarpeta(
                sugerida = e.sugerida?.path,
                onElegir = ::elegirCarpeta,
                onUsarSugerida = { e.sugerida?.let(::comprobarCarpeta) },
            )
            is Coleccion.Estado.Lista -> {
                // Detección automática: solo si han aparecido carpetas que ScummVM no ha revisado.
                // Solo la primera vez (aún sin ningún juego). Después, nunca sola: con un disco que
                // se conecta y desconecta se repetía la búsqueda entera; se refresca a mano (D-035).
                LaunchedEffect(e) { if (e.juegos.isEmpty() && e.hayCarpetasNuevas && !deteccionAplazada) detectar(e.carpeta) }
                // Imágenes que faltan: se descargan en segundo plano y se recarga si llega alguna (D-011).
                LaunchedEffect(e) { escrapear(e) }

                if (e.juegos.isEmpty()) {
                    PantallaSinJuegos(
                        carpeta = e.carpeta.path,
                        detectando = e.hayCarpetasNuevas,
                        onBuscar = ::elegirCarpeta,
                        onScummVM = { Motor.abrirScummVM(this) },
                    )
                } else {
                    // La música suena solo con la ruleta en pantalla (D-030)
                    DisposableEffect(Unit) {
                        ruletaVista = true
                        onDispose { ruletaVista = false }
                    }
                    PantallaRuleta(
                        todos = e.juegos,
                        usos = usos,
                        inicialTarget = ultimoVisto ?: prefs.getString(CLAVE_ULTIMO, null),
                        firma = stringResource(R.string.firma, versionApp()),
                        onJugar = { jugar(it) },
                        onBuscar = ::elegirCarpeta,
                        onRefrescar = { detectar(e.carpeta) },
                        onAjustes = { juego ->
                            ultimoVisto = juego.target
                            enAjustes = juego
                        },
                        onPartidas = { juego ->
                            ultimoVisto = juego.target
                            abrirPartidas(juego)
                        },
                        onFavorito = { juego ->
                            ultimoVisto = juego.target
                            historial.cambiarFavorito(juego.target)
                            usos = historial.todo()
                            publicarPanel()
                        },
                        onPantallas = { enPantallas = true },
                        onCreditos = { enCreditos = true },
                        onPistas = { juego ->
                            ultimoVisto = juego.target
                            abrirPistas(juego)
                        },
                        onSeleccion = { juego ->
                            seleccionado = juego
                            publicarPanel()
                        },
                    )
                }
            }
        }
    }

    /** Versión de la APK (versionName), p. ej. "0.0.23". */
    private fun versionApp(): String =
        runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull().orEmpty()

    /**
     * Cierra Big Whoop del todo: ScummVM (su tarea y su proceso), todas las tareas de la app (también
     * el panel de la segunda pantalla) y, por último, este proceso. Nada queda en recientes ni en memoria.
     */
    private fun salirDelTodo() {
        Motor.cerrar(this)
        val am = getSystemService(ACTIVITY_SERVICE) as android.app.ActivityManager
        am.appTasks.forEach { runCatching { it.finishAndRemoveTask() } }
        finishAndRemoveTask()
        android.os.Process.killProcess(android.os.Process.myPid())
    }

    /** Descarga las capturas que faltan (libretro-thumbnails) y recarga la ruleta si ha llegado alguna. */
    private suspend fun escrapear(e: Coleccion.Estado.Lista) {
        if (escrapeando) return
        val faltan = escrapeador.pendientes(e.juegos)
        if (faltan.isEmpty()) return
        escrapeando = true
        val r = try {
            withContext(Dispatchers.IO) { escrapeador.descargar(faltan, coleccion.carpetaMedios(e.carpeta)) }
        } finally {
            escrapeando = false
        }
        if (r.descargadas > 0) {
            Toast.makeText(this, getString(R.string.escrapeo_hecho, r.descargadas), Toast.LENGTH_SHORT).show()
            recarga++
        }
    }
    /** Guarda la cuenta de ScreenScraper y, si hay usuario, comprueba que vale (D-020). */
    private fun guardarCuentaVideos(usuario: String, contrasena: String) {
        descargaVideos.usuario = usuario
        descargaVideos.contrasena = contrasena
        if (usuario.isBlank()) {
            estadoVideos = getString(R.string.videos_cuenta_borrada)
            return
        }
        lifecycleScope.launch {
            val error = withContext(Dispatchers.IO) { descargaVideos.comprobarCuenta() }
            estadoVideos = error ?: getString(R.string.videos_cuenta_ok)
        }
    }

    /** Busca y descarga los vídeos que faltan; al acabar recarga la ruleta si ha llegado alguno. */
    private fun buscarVideos(e: Coleccion.Estado.Lista) {
        if (buscandoVideos) return
        val pendientes = descargaVideos.pendientes(e.juegos)
        if (pendientes.isEmpty()) return
        buscandoVideos = true
        lifecycleScope.launch {
            val r = try {
                withContext(Dispatchers.IO) {
                    descargaVideos.descargar(pendientes, coleccion.carpetaMedios(e.carpeta)) { n, total ->
                        runOnUiThread { estadoVideos = getString(R.string.videos_buscando, n + 1, total).takeIf { n < total } }
                    }
                }
            } finally {
                buscandoVideos = false
            }
            estadoVideos = listOfNotNull(getString(R.string.videos_hecho, r.descargados, r.sinVideo), r.parada).joinToString("\n")
            if (r.descargados > 0) recarga++
        }
    }

    /** Lo que hace falta para buscar las guías de un juego (D-016): nombres, carpeta y colección. */
    private fun datosPistas(juego: Juego) = JuegoEnMarcha.Datos(
        target = juego.target,
        gameId = juego.gameId,
        carpeta = juego.carpeta.path,
        coleccion = coleccion.carpetaElegida()?.path.orEmpty(),
        alias = listOfNotNull(juego.nombreScummVM.takeIf { it.isNotBlank() }, juego.titulo),
    )

    /** «Pistas» desde la ruleta (D-018): las mismas guías que en el menú de pausa, sin arrancar el juego. */
    private fun abrirPistas(juego: Juego) {
        lifecycleScope.launch {
            val d = datosPistas(juego)
            val guias = withContext(Dispatchers.IO) {
                runCatching {
                    Guias.buscar(
                        carpetaJuego = File(d.carpeta),
                        carpetaJuegos = d.coleccion.takeIf { it.isNotBlank() }?.let(::File),
                        nombres = d.nombres,
                        enApk = Guias.delApk(d.nombres) { assets.list(it) },
                    )
                }.getOrDefault(emptyList())
            }
            if (guias.isEmpty()) Toast.makeText(this@MainActivity, R.string.pausa_sin_pistas, Toast.LENGTH_SHORT).show()
            else enPistas = juego to guias
        }
    }

    /** Arranca el juego; con [ranura], cargando directamente esa partida guardada. */
    private fun jugar(juego: Juego, ranura: Int? = null) {
        val ahora = System.currentTimeMillis()
        historial.anotarPartida(juego.target, ahora)
        usos = historial.todo()
        // Doble pantalla: el juego va a la segunda si el modo lo pide (y la pantalla sigue conectada).
        val pantalla = Pantallas.reparto(this).juego
        prefs.edit()
            .putString(CLAVE_ULTIMO, juego.target)
            .putString(CLAVE_JUGANDO, juego.target)
            .putLong(CLAVE_JUGANDO_DESDE, ahora)
            .putBoolean(CLAVE_JUGANDO_FUERA, pantalla != null)
            .apply()
        jugando = juego.target
        jugandoFuera = pantalla != null
        publicarPanel()
        // Para «Pistas» del menú de pausa, que corre en el proceso de ScummVM (D-016).
        JuegoEnMarcha.escribir(File(filesDir, MenuMotor.CARPETA), datosPistas(juego))
        // fonts-cjk.dat no va en la APK (36 MB): los juegos en chino, japonés o coreano que lo usan
        // lo buscan en su carpeta.
        if (Coleccion.esIdiomaCjk(juego.idioma) && !File(juego.carpeta, FUENTES_CJK).isFile) {
            Toast.makeText(this, getString(R.string.falta_fuentes_cjk, FUENTES_CJK), Toast.LENGTH_LONG).show()
        }
        if (ranura == null) Motor.arrancarJuego(this, juego.target, juego.titulo, pantalla)
        else Motor.cargarPartida(this, juego.target, juego.titulo, ranura, pantalla)
    }

    /**
     * Fin de la partida: suma el tiempo jugado. Menos de 10 s suele ser un fallo al arrancar; más de
     * 12 h, que el reloj ha cambiado o el juego se quedó olvidado en segundo plano.
     */
    private fun terminarPartida() {
        val target = prefs.getString(CLAVE_JUGANDO, null) ?: return
        val segundos = (System.currentTimeMillis() - prefs.getLong(CLAVE_JUGANDO_DESDE, 0)) / 1000
        if (segundos in 10..12 * 3600) historial.sumarTiempo(target, segundos)
        prefs.edit().remove(CLAVE_JUGANDO).remove(CLAVE_JUGANDO_DESDE).remove(CLAVE_JUGANDO_FUERA).apply()
        val estabaFuera = jugandoFuera
        jugando = null
        jugandoFuera = false
        // Al acabar una partida siempre se vuelve a la ruleta, no a una pantalla de opciones que se
        // quedara abierta debajo.
        enPantallas = false
        usos = historial.todo()
        publicarPanel()
        // El juego se cerró en la segunda pantalla: el foco del mando se quedó allí, en el panel.
        if (estabaFuera) devolverFoco()
        // Copia de las partidas fuera de la app (D-022): solo copia lo nuevo o cambiado.
        copiarPartidas(importar = false, avisar = false)
    }

    /** Carpeta de la copia de partidas (D-022), en la raíz de la memoria interna. */
    private fun carpetaCopiaPartidas() = File(Environment.getExternalStorageDirectory(), CopiaPartidas.CARPETA)

    /**
     * Exporta (app → carpeta) o importa (carpeta → app) las partidas. Importar cierra antes ScummVM:
     * si siguiera abierto, al salir podría escribir encima de lo importado.
     */
    private fun copiarPartidas(importar: Boolean, avisar: Boolean) {
        val app = CopiaPartidas.partidasApp(filesDir)
        val copia = carpetaCopiaPartidas()
        if (importar && !copia.isDirectory) {
            Toast.makeText(this, getString(R.string.partidas_sin_copia, copia.path), Toast.LENGTH_LONG).show()
            return
        }
        if (importar && Motor.enMarcha(this)) Motor.cerrar(this)
        lifecycleScope.launch {
            val r = withContext(Dispatchers.IO) {
                runCatching {
                    if (importar) {
                        CopiaPartidas.importar(copia, app, File(filesDir, CopiaPartidas.ANTES_DE_IMPORTAR))
                            .also { importarExtra(copia) }
                    } else {
                        CopiaPartidas.exportarExtra(filesDir, copia)
                        CopiaPartidas.exportar(app, copia)
                    }
                }.onFailure { Log.w(LOG, "Copia de partidas", it) }.getOrNull()
            }
            if (importar) { usos = historial.todo(); recarga++ }
            Log.i(LOG, "Copia de partidas (${if (importar) "importar" else "exportar"}): $r")
            if (!avisar && (r == null || r.fallos == 0)) return@launch
            val texto = when {
                r == null -> getString(R.string.partidas_fallos, 1)
                r.fallos > 0 -> getString(R.string.partidas_fallos, r.fallos)
                importar -> getString(R.string.partidas_importadas, r.copiadas, r.iguales)
                else -> getString(R.string.partidas_exportadas, r.copiadas, r.iguales)
            }
            Toast.makeText(this@MainActivity, texto, Toast.LENGTH_LONG).show()
        }
    }

    /**
     * Lo que no son partidas en la copia (D-027): junta el historial (favoritos, veces, tiempo) y deja
     * pendiente traer los ajustes de cada juego, que se aplican cuando el juego ya esté detectado.
     */
    private fun importarExtra(copia: File) {
        CopiaPartidas.extra(copia, CopiaPartidas.HISTORIAL)?.let { f ->
            val n = historial.fusionar(Historial(f).todo())
            Log.i(LOG, "Historial de la copia: $n juegos actualizados")
        }
        if (CopiaPartidas.extra(copia, CopiaPartidas.AJUSTES) != null) {
            prefs.edit().putBoolean(CLAVE_AJUSTES_PENDIENTES, true).apply()
        }
    }

    /**
     * Ajustes de cada juego desde la copia (D-027): solo los que faltan y en juegos ya detectados.
     * Se intenta en cada carga hasta que haya juegos en scummvm.ini. Con ScummVM cerrado.
     */
    private fun aplicarAjustesPendientes() {
        if (!prefs.getBoolean(CLAVE_AJUSTES_PENDIENTES, false) || Motor.enMarcha(this)) return
        val copia = CopiaPartidas.extra(carpetaCopiaPartidas(), CopiaPartidas.AJUSTES)
        if (copia == null) { prefs.edit().remove(CLAVE_AJUSTES_PENDIENTES).apply(); return }
        val ini = com.bigwhoop.launcher.datos.EditorIni(File(filesDir, "scummvm.ini"))
        if (ini.secciones().none { it != "scummvm" }) return // aún sin juegos: se espera a la búsqueda
        runCatching {
            val n = ini.fusionar(com.bigwhoop.launcher.datos.EditorIni(copia))
            if (n > 0) ini.guardar()
            Log.i(LOG, "Ajustes de la copia: $n claves puestas")
        }.onFailure { Log.w(LOG, "Ajustes de la copia", it) }
        prefs.edit().remove(CLAVE_AJUSTES_PENDIENTES).apply()
    }

    /**
     * Recuperación automática (D-027), una vez por instalación: si la app no tiene partidas y la copia
     * sí (app reinstalada o consola nueva), se traen solas, con el historial y los ajustes.
     * Devuelve cuántas partidas ha traído (0 si nada).
     */
    private fun recuperarSiHaceFalta(): Int {
        if (prefs.getBoolean(CLAVE_RECUPERACION_MIRADA, false) || Motor.enMarcha(this)) return 0
        val copia = carpetaCopiaPartidas()
        // Sin permiso de archivos todavía no se puede mirar: se vuelve a intentar en la siguiente carga.
        if (!tienePermiso()) return 0
        prefs.edit().putBoolean(CLAVE_RECUPERACION_MIRADA, true).apply()
        val app = CopiaPartidas.partidasApp(filesDir)
        if (CopiaPartidas.hayPartidas(app) || !CopiaPartidas.hayPartidas(copia)) return 0
        val r = runCatching { CopiaPartidas.importar(copia, app, File(filesDir, CopiaPartidas.ANTES_DE_IMPORTAR)) }
            .onFailure { Log.w(LOG, "Recuperación de partidas", it) }.getOrNull() ?: return 0
        runCatching { importarExtra(copia) }.onFailure { Log.w(LOG, "Recuperación del historial", it) }
        Log.i(LOG, "Recuperación automática de partidas: $r")
        return r.copiadas
    }

    /** «Buscar juegos»: primero se elige la carpeta (el selector empieza en la actual, si se puede). */
    private fun elegirCarpeta() {
        val inicial = coleccion.carpetaElegida()?.let(::uriDeCarpeta)
        runCatching { selectorCarpeta.launch(inicial) }
            .onFailure { Toast.makeText(this, R.string.carpeta_no_valida, Toast.LENGTH_LONG).show() }
    }

    /** Si la carpeta parece la de todos los sistemas (ES-DE), se avisa antes de revisarla entera. */
    private fun comprobarCarpeta(carpeta: File) {
        val sistemas = Coleccion.carpetasDeSistemas(carpeta)
        if (sistemas.size >= 3) carpetaPorConfirmar = carpeta to sistemas
        else usarCarpeta(carpeta)
    }

    private fun usarCarpeta(carpeta: File) {
        coleccion.guardarCarpeta(carpeta)
        // Fichas de los juegos (D-022): si la carpeta no tiene gamelist.xml, se deja el de la APK.
        if (com.bigwhoop.launcher.datos.Gamelist.copiarDeApk(carpeta) { assets.open(com.bigwhoop.launcher.datos.Gamelist.EN_APK) }) {
            Log.i(LOG, "Copiado el gamelist.xml de la APK a ${carpeta.path}")
        }
        // La búsqueda cerraría igualmente el juego abierto; se cierra antes para poder tocar el ini.
        if (Motor.enMarcha(this)) Motor.cerrar(this)
        val r = Reubicador.reubicar(File(filesDir, "scummvm.ini"), carpeta)
        Log.i(LOG, "Juegos de otra carpeta: ${r.movidos} trasladados, ${r.quitados} quitados")
        detectar(carpeta)
    }

    private fun detectar(carpeta: File) {
        Log.i(LOG, "Detectando juegos en ${carpeta.path}")
        // Las carpetas se apuntan como revisadas al terminar la búsqueda, no antes (D-027): si se corta
        // a mitad, se reintenta en el siguiente arranque. Tras MAX_INTENTOS cortes seguidos se apuntan
        // igualmente, para no repetir una búsqueda que siempre falla.
        val intentos = prefs.getInt(CLAVE_INTENTOS_DETECCION, 0) + 1
        prefs.edit()
            .putBoolean(CLAVE_DETECTANDO, true)
            .putString(CLAVE_CARPETA_DETECTANDO, carpeta.path)
            .putInt(CLAVE_INTENTOS_DETECCION, intentos)
            .apply()
        if (intentos >= MAX_INTENTOS_DETECCION) coleccion.marcarCarpetasRevisadas(carpeta)
        Toast.makeText(this, R.string.buscando_aviso, Toast.LENGTH_LONG).show()
        Motor.detectarJuegos(this, carpeta)
    }

    /** Uri del selector para empezar en [carpeta] (solo memoria interna y SD normales). */
    private fun uriDeCarpeta(carpeta: File): Uri? {
        val interna = Environment.getExternalStorageDirectory().path
        val ruta = carpeta.path
        val id = when {
            ruta.startsWith("$interna/") -> "primary:" + ruta.removePrefix("$interna/")
            ruta.startsWith("/storage/") -> ruta.removePrefix("/storage/").let { it.substringBefore('/') + ":" + it.substringAfter('/', "") }
            else -> return null
        }
        return DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", id)
    }

    /**
     * Abre la pantalla de partidas y pide la lista a ScummVM (--list-saves). ScummVM se abre un
     * momento y termina solo; al volver (onResume) se lee lo que ha escrito en command-output.txt.
     */
    private fun abrirPartidas(juego: Juego, motorCerrado: Boolean = false) {
        enPartidas = juego
        if (!motorCerrado && Motor.enMarcha(this)) {
            estadoPartidas = EstadoPartidas.MotorAbierto
            return
        }
        estadoPartidas = EstadoPartidas.Leyendo
        partidasPendientes = juego.target
        Motor.listarPartidas(this, juego.target)
    }

    private fun cerrarPartidas() {
        enPartidas = null
        partidasPendientes = null
    }

    /** Al volver de ScummVM: tiempo de juego, resultado de la detección y lista de partidas. */
    private fun alVolverDeScummVM() {
        // Si el juego sigue abierto (se salió con Inicio), la partida continúa: se cuenta al cerrarlo.
        if (jugando != null && !Motor.enMarcha(this)) terminarPartida()

        if (prefs.getBoolean(CLAVE_DETECTANDO, false)) {
            val carpeta = prefs.getString(CLAVE_CARPETA_DETECTANDO, null)?.let(::File)
            prefs.edit().remove(CLAVE_DETECTANDO).remove(CLAVE_CARPETA_DETECTANDO).apply()
            val anadidos = Motor.leerSalida(this)?.let(SalidaComando::juegosAnadidos)
            if (anadidos != null) {
                // Búsqueda completa: ahora sí, las carpetas quedan revisadas.
                carpeta?.let(coleccion::marcarCarpetasRevisadas)
                prefs.edit().remove(CLAVE_INTENTOS_DETECCION).apply()
            } else {
                // Cortada a mitad: no se repite ahora (iría en bucle), sino en el siguiente arranque.
                deteccionAplazada = true
                Log.w(LOG, "Búsqueda de juegos sin terminar: se reintentará al volver a abrir la app")
            }
            if (anadidos != null) {
                val texto = if (anadidos > 0) getString(R.string.detectados_nuevos, anadidos) else getString(R.string.detectados_ninguno)
                Toast.makeText(this, texto, Toast.LENGTH_LONG).show()
            }
        }

        partidasPendientes?.let { target ->
            partidasPendientes = null
            val lista = Motor.leerSalida(this)?.let { SalidaComando.partidas(it, target) }
            estadoPartidas = if (lista == null) EstadoPartidas.Error else EstadoPartidas.Lista(lista.sortedBy { it.ranura })
        }
    }

    private fun tienePermiso(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Environment.isExternalStorageManager()
        else checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED

    private fun pedirPermiso() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val deEstaApp = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:$packageName"))
            runCatching { startActivity(deEstaApp) }
                .onFailure { startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)) }
        } else {
            requestPermissions(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE), 1)
        }
    }

    @Deprecated("Solo Android 10 o anterior")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        recarga++
    }

    private fun pantallaCompleta() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }

    /** "1920×1080 · 16:9": para comprobar en cada dispositivo si la pantalla es 16:9 o 4:3. */
    @Suppress("DEPRECATION")
    private fun describirPantalla(): String {
        val dm = DisplayMetrics()
        windowManager.defaultDisplay.getRealMetrics(dm)
        val ancho = maxOf(dm.widthPixels, dm.heightPixels)
        val alto = minOf(dm.widthPixels, dm.heightPixels)
        tailrec fun mcd(a: Int, b: Int): Int = if (b == 0) a else mcd(b, a % b)
        relacionPantalla = ancho.toDouble() / alto
        val d = mcd(ancho, alto)
        val decimal = String.format(Locale.forLanguageTag("es-ES"), "%.2f", ancho.toDouble() / alto)
        return "$ancho×$alto · ${ancho / d}:${alto / d} ($decimal)"
    }

    private companion object {
        const val LOG = "BigWhoop"
        const val FUENTES_CJK = "fonts-cjk.dat"
        const val CLAVE_ULTIMO = "ultimo_juego"
        const val CLAVE_JUGANDO = "jugando_target"
        const val CLAVE_JUGANDO_DESDE = "jugando_desde"
        const val CLAVE_DETECTANDO = "detectando"
        /** D-027: carpeta de la búsqueda en curso e intentos seguidos sin terminar. */
        const val CLAVE_CARPETA_DETECTANDO = "carpeta_detectando"
        const val CLAVE_INTENTOS_DETECCION = "intentos_deteccion"
        const val MAX_INTENTOS_DETECCION = 3
        /** D-027: ya se ha mirado si hacía falta recuperar las partidas de la copia (una vez por instalación). */
        const val CLAVE_RECUPERACION_MIRADA = "recuperacion_mirada"
        /** D-027: hay ajustes de la copia esperando a que los juegos estén detectados. */
        const val CLAVE_AJUSTES_PENDIENTES = "ajustes_copia_pendientes"
        const val CLAVE_JUGANDO_FUERA = "jugando_en_segunda"
    }
}

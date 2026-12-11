# Decisiones del proyecto

Registro de decisiones que se apartan del plan o lo concretan. La más reciente va arriba.

---

## D-045 · R1 saca el teclado en pantalla en cualquier juego (0.0.46)

- **Problema:** el teclado en pantalla solo salía cuando el juego lo pedía (Larry 2). En otros no
  había forma de escribir: al guardar partida en The Curse of Monkey Island no salía.
- **Causa:** el parche 0015 quitó los iconos de ScummVM, y con ellos el del teclado.
- **Arreglo:**
  - parche 0021: acción `teclado` de la capa de mando. Cada pulsación saca o quita el teclado
    (`toggleScreenKeyboard`, lo que hacía la pulsación larga en el icono), aunque Android crea
    que hay un teclado físico. El juego no ve el botón.
  - plantillas Clásico y A↔B: **R1 = teclado** (antes clic central, que casi ningún juego usa).
    Al abrir el launcher se pone al día en todos los juegos. R1 existe en la Odin 2 Portal y en la
    Retroid Classic (que no tiene L3/R3).
- Intro: la tecla del propio teclado en pantalla. En la Odin también R3.

---

## D-044 · En la Thor, X e Y de la pantalla principal van por su letra (0.0.46)

- **Problema:** en la AYN Thor, X (ajustes del juego) abría «elegir carpeta de juegos», que es Y.
- **Causa:** la Thor lleva las letras al estilo Nintendo (X arriba, Y a la izquierda) pero manda a
  Android el botón por su sitio, como un mando de Xbox: la X llega como `BUTTON_Y` y al revés.
  En la Odin 2 Portal y la Retroid Classic cada letra llega como ella misma.
- **Arreglo:** `Consola.xyCruzados` reconoce la Thor (`thor` en fabricante, modelo, dispositivo o
  producto de `Build`) y `Consola.segunLetra` cruza X e Y en la ruleta. Solo en la Thor; el pie
  sigue diciendo X = Ajustes e Y = Buscar, que ahora coincide con la letra escrita.
- Dentro de los juegos no se ha tocado: si allí también salen cruzados, se arregla aparte.

---

## D-043 · En Crusader la cruceta va al juego (0.0.46)

- **Problema:** en Crusader: No Remorse y No Regret las direcciones del mando no hacían nada.
- **Causa:** el motor ultima8 mueve al Silencer con la cruceta (`JOY_UP`… → «Move up»…) y no usa el
  ratón al jugar. La plantilla Clásico convierte la cruceta en ratón (D-033, parche 0016) antes de
  que llegue al mapa del juego.
- **Arreglo:**
  - parche 0020: acción nueva `juego`, que deja el botón a ScummVM aunque la global le dé otra;
  - `Mando.JUEGOS_CRUCETA_DEL_JUEGO` (gameid `remorse` y `regret`): con cualquier plantilla que no
    sea la original, el launcher pone `bw_mando_cruceta=juego` en la sección del juego. El resto de
    botones sigue la plantilla (Y = menú del juego, L3 = Espacio = disparar, R3 = Intro = usar).
  - Ultima 8, del mismo motor, sigue con la cruceta como ratón: se juega con el cursor.
- Va por gameid de ScummVM, no por fichero ni por título: vale para cualquier copia que se importe.

---

## D-042 · Lector de Pistas más estable; los Ultima se quedan en la APK (0.0.46)

- PDF: la proporción de cada página se calcula en segundo plano y con el cerrojo, igual que el
  pintado; el `PdfRenderer` también se cierra con el cerrojo, después de la página en curso.
- PDF: cada página pintada tiene un tope de 6 Mpx (unos 24 MB); con mucho zoom se ve algo menos nítida.
- Word, RTF y HTML: el WebView se destruye al cerrar la guía (antes se quedaba en memoria).
- Revisado el peso: recortar motores no compensa (de 1 a 4 MB cada uno) y rompería que valga para
  cualquier juego. `ultima.dat` (15,6 MB) se deja dentro de la APK por decisión del usuario.

---

## D-041 · Guías en la carpeta de cada juego, en su formato y en español (0.0.46)

- **Petición (8-dic-2026):** que las guías, manuales y códigos de la época vayan con su juego y estén en español. Así no hace falta importar una carpeta de guías aparte.
- **Formatos:** no se pasan a PDF, porque cuesta demasiado. «Pistas» lee cada fichero tal cual:
  - PDF, HTML y TXT, como antes;
  - **Word (.docx), RTF e imágenes** (PNG, JPG, GIF, BMP, WebP), nuevos.
  - `datos/Documentos.kt` convierte el Word y el RTF a HTML, con sus imágenes como `data:`, y la imagen va en una página HTML. Así todo se muestra con el mismo `WebView`.
  - El .doc antiguo (binario) no se lee.
- **Zoom:** en todos los lectores. Con L2/R2 (o −/+) y pellizcando con dos dedos. El PDF se vuelve a pintar a más resolución al acercar, y el texto aumenta el tamaño de letra.
- **Qué cuenta como guía:** se añaden «código», «contraseña», «protección» y «respuesta» (y sus equivalentes en inglés). Una imagen, como un .txt, solo cuenta si su nombre dice lo que es; si no, cualquier captura de la carpeta saldría en Pistas.
- **Las guías:**
  - las 31 en español y los ficheros de códigos se movieron de `Big Whoop FINAL\guias` a la carpeta de su juego en `C:\Proyecto\roms`, como «Guía - X» o «Códigos - X»;
  - las 35 en inglés se tradujeron a `Guía - X.txt` (UTF-8). En los juegos de escribir órdenes, la orden original va entre corchetes.
  - Las de Gabriel Knight 1 y Goblins 3 ya estaban cortadas en el original, y lo indican.
- **Aviso:** la pantalla de elegir la carpeta de juegos explica que las guías se leen de la carpeta de cada juego.

---

## D-040 · Ctrl+Alt+X en el menú de teclas: saltar la protección de los Larry (0.0.46)

- **Petición (8-dic-2026):** los Larry de Sierra hacen preguntas de protección anticopia. Ctrl+Alt+X las salta, y el usuario tiene que poder elegir entre contestarlas o saltarlas.
- **Arreglo:**
  - parche `0019` (ScummVM): `bigWhoopMenuKeyByName` admite los prefijos `ctrl+`, `alt+` y `shift+`, que se pueden combinar;
  - `MenuMotor.kt`: se añade la tecla «Ctrl+Alt+X» a las teclas del menú de pausa. Sale en todos los juegos, porque la lista es genérica, pero solo hace algo en los Larry.

---

## D-039 · Sin el aviso de proporción en los juegos de FM-Towns (0.0.46)

- **Problema (8-dic-2026):** Zak McKracken e Indiana Jones y la Última Cruzada, en sus versiones de FM-Towns, muestran al arrancar un aviso en inglés. Dice que la corrección de proporción no se puede aplicar a 320×240 y manda a una pestaña del launcher de ScummVM que Big Whoop no enseña.
- **Causa:** el perfil recomendado activa `aspect_ratio` para todos los juegos (D-034), porque casi todos son de 320×200. A 320×240 ScummVM no la aplica, así que la imagen es la misma con o sin ella.
- **Arreglo:** parche `0018` (motor SCUMM): se quita ese aviso. Vale para cualquier juego SCUMM v3 de FM-Towns. No se recorta la imagen (`trim_fmtowns_to_200_pixels`), para no perder las 40 líneas de abajo.

---

## D-038 · No preguntar al juego mientras arranca: cierres en la Thor (0.0.46)

- **Problema (8-dic-2026):** en la AYN Thor, muchos juegos entraban y se salían al momento: los de Sierra (SCI), los Discworld, los Crusader y Broken Sword 2. A veces arrancaban. En la Odin, con una sola pantalla, no pasaba. Parecía la memoria, pero no lo era.
- **Causa (log de la Thor):** el panel de la segunda pantalla (pestaña Partidas, D-021) pide al juego su estado (`MENU_ACTION_PREPARE`) a los 300 ms de lanzarlo. El motor ya existe, pero aún no ha terminado de prepararse dentro de `run()`. SCI aborta en `getSciVersion()` (`g_sciVersion != SCI_VERSION_NONE`) o falla en `canLoadGameStateCurrently()`. Que arrancara a veces dependía de quién llegaba antes.
- **Arreglo:**
  - Parche `0017` (ScummVM): las órdenes del menú propio esperan hasta 3 s después de `engineInit()`. Sin juego en marcha se descartan.
  - `PanelJuego.kt`: el panel pide las partidas a los 4 s de lanzar el juego, no a los 300 ms.
- **De paso:** Drascula, Lure of the Temptress y Toonstruck no arrancaban porque su carpeta traía un `.dat` viejo (versiones 6, 6 y 3.5) que tapaba el de la APK (7, 7 y 4.6). Se movieron a `Big Whoop FINAL/a borrar/dat_antiguos/`. No es un fallo de la app.

---

## D-037 · Código público en GitHub, con licencia GPLv3

- **Decisión del usuario (7-dic-2026):** el proyecto se publica en https://github.com/Mckeijas/El-Secreto-del-Big-Whoop sin juegos.
- **Licencia:** GPLv3, la de ScummVM. `LICENSE` es el texto de `COPYING` de ScummVM.
- **Qué se sube:** logos, icono y gamelist de la APK sí.
- **Música:** «Hi Tone Fandango» se cambia por «Grim Fandango Suite for Brass Ensemble» (The Game Brass, 2020; el usuario la eligió para poder subirla). Se recorta a la música real: 0,26 s–430,17 s, 7:10, 4,7 MB; los 18 s finales del vídeo se quitan. La anterior está en `Big Whoop FINAL/musica_ruleta_hitone.ogg`.
- **Ojo:** es una versión de las composiciones de Peter McConnell, así que los derechos de la música siguen siendo de LucasArts.
- **Qué no se sube** (`.gitignore`): roms, keystore y `keystore.properties`, `screenscraper.properties`, compilaciones, `.so` y la copia de ScummVM en `scummvm-glue/`. El motor se reconstruye con `tools/build_scummvm_android.sh` desde el commit fijado (D-001) y `patches/`.
- **Cómo:** el repositorio git lo usa git de WSL. El usuario pone su nombre y correo, hace el commit y el push con su propio token.

---

## D-036 · Las fichas viejas no ponen el nombre del fichero como título (0.0.45)

- **Problema (7-dic-2026):** Space Quest II salía como «sq2» (y Day of the Tentacle podía salir como «tentacle»). En el gamelist de la carpeta quedan fichas viejas sin trabajar, como `./sq2.scummvm` con nombre «sq2» o `./_Maniac_Mansion_2/tentacle.scummvm` con nombre «tentacle». Su nombre ganaba, y el año y la historia se rellenaban con la ficha de la APK, así que «sq2» se tomaba como título.
- **Arreglo (`Gamelist.kt`):**
  - Un nombre de ficha que es solo el de su fichero no cuenta como título, y gana el de la ficha de la APK.
  - Entre las fichas que sirven para un juego, gana la primera cuyo fichero o carpeta existe de verdad, no solo su carpeta de arriba.
  - Las fichas se buscan también por la carpeta del juego: `./Space_Quest_2/sq2-amiga.scummvm` vale para el juego de la carpeta `Space_Quest_2` aunque el fichero no se llame como su ID. Así sale la ficha en español, «Space Quest 2 - La venganza de Vohaul».
- El arreglo vale para cualquier colección con fichas viejas.
- **Limpieza de la colección (7-dic-2026, a petición del usuario):** el `gamelist.xml` de `roms` (PC y Odin) pasa de 129 a 95 fichas, una por juego:
  - Se quitan las fichas basura: nombre de fichero, sin historia ni imagen, carpetas «copia», zips y guías.
  - Las repetidas se juntan en la mejor, que se queda la imagen o el vídeo que le faltara.
  - Las rutas viejas (`./Maniac_Mansion_2/…`, `./Broken_Sword_1/…`) se cambian por las carpetas reales.
  - Copia del anterior en `Big Whoop FINAL/gamelist_antes_limpieza.xml`.
  - Lo obsoleto (`Roms.zip` vacío, `snaps/pq2-amiga-image.png` y en la Odin `gamelist.antes-0.0.15.xml`) va a carpetas «a borrar»: `Big Whoop FINAL/a borrar/` y `ROMS/Apk/Big Whoop/a borrar/` en la Odin.

---

## D-035 · La colección no se vuelve a buscar sola; Refrescar a mano; sin «Recientes» (0.0.44)

- **Decisión del usuario (7-dic-2026):** en la Retroid Pocket Classic los juegos están en un SSD externo. Cada vez que se desconectaba, al abrir Big Whoop se repetía la búsqueda entera de juegos. No se busca nunca sola: se pone un botón pequeño para refrescar.
- **Cómo:** la búsqueda automática solo se hace si aún no hay ningún juego (primera vez). Elegir otra carpeta (Y) sigue buscando en ella. **Refrescar:** botón ⟳ en la cabecera, justo después de Favoritos (antes estaba junto a Ⓒ), o **Select** (libre desde que se quitó el botón de ScummVM): busca juegos nuevos en la carpeta actual. `VERSION_MOTOR` ya no relanza la búsqueda con juegos ya cargados: tras cambiar el motor, se refresca a mano.
- **Recientes:** se quita esa lista de la cabecera para ganar sitio (quedan Todos y Favoritos). El historial (veces, tiempo, última vez) se sigue guardando.

---

## D-034 · La ruleta cabe en pantallas 4:3 (0.0.43)

- **Problema (6-dic-2026):** en la Retroid Pocket Classic (1240×1080) la cabecera de la ruleta perdía la firma y el botón Ⓒ, y la barra de botones de abajo se salía por la derecha. Era lo que el usuario llamaba «se cortan los botones de arriba y de abajo» (no King's Quest 6).
- **Arreglo:** `ui/AjustarAncho.kt`: si una fila no cabe, se reduce entera lo justo para caber; si cabe, se queda igual (en 16:9 no cambia nada). Se usa en la cabecera y en el pie de la ruleta. El pie ya no se desliza: siempre se ven los siete botones.
- **Colección:** el `gamelist.xml` de la Odin (fichas en español) pasa a ser el de `roms` del PC, con la errata de Gabriel Knight 2 corregida y las fichas de La Sexta Secta, La Banda de Corvino y La Fuga de Monkey Island en lugar de las de Operación Moscú, Balones y Patadones y Mamelucos. Copias de los anteriores en `Big Whoop FINAL/`.

---

## D-033 · Retroid Pocket Classic: la cruceta mueve el ratón; fichas y duplicados (0.0.42)

- **Problema (6-dic-2026):** en la Retroid Pocket Classic (sin seta analógica) la cruceta no movía el cursor en los juegos de Sierra, Loom ni Monkey Island: movía al personaje o no hacía nada. ScummVM deja la cruceta al ratón virtual solo si el mapa del juego no la usa, y SCUMM, SCI y otros la usan.
- **Arreglo:** parche `0016` y botón «cruceta» en las plantillas (`Mando.kt`): Clásico y A↔B llevan `bw_mando_cruceta=raton`, así que la cruceta mueve el cursor en todos los motores; L1 lo frena. «Original de ScummVM» no la lleva (los motores sin ratón, como La Fuga de Monkey Island, siguen andando con ella).
- **Fichas:** si dos fichas del gamelist sirven para el mismo juego, gana la que apunta a una carpeta que existe (`Gamelist.primeroLasQueExisten`). Una ficha vieja de King's Quest I (carpeta que ya no existe, nombre «kq1sci») tapaba la buena.
- **Duplicados:** un juego en una carpeta y otra vez en una subcarpeta suya (mismo motor y gameid) sale una vez, el de fuera (`Coleccion.quitarAnidados`): Goblins 3 tenía una copia de disquetes en `Goblins_3/gob`.
- **Errata:** «Gabriel Knoght 2» → «Gabriel Knight 2» en el gamelist de la colección (`roms/gamelist.xml`, que está en solo lectura: se le quitó la marca para el cambio y se le volvió a poner) y en el de la APK. En las consolas hay que copiar el `gamelist.xml` corregido.
- **Música:** «Hi Tone Fandango» sin los silencios del principio (0,44 s) y del final (2,15 s), para que el bucle no tenga hueco. Queda en 1:19, 820 KB.
- **No arreglado, para decidir:** King's Quest IV, Larry 2 y Larry 3 (versiones que ScummVM no reconoce) y Larry 1 piden las preguntas anticopia del manual; ScummVM no se las salta en los juegos SCI. King's Quest I, II, III y VI están en inglés porque sus ficheros son la versión inglesa.

---

## D-032 · Juegos de PC con voces que salían como FM-Towns (0.0.40)

- **Problema (6-dic-2026):** Monkey Island 2 SE Talkie se veía con los colores de los verbos y del inventario mal. ScummVM no reconoce los ficheros de las versiones «SE Talkie» y propone todas las variantes (`monkey2`, `-demo`, `-amiga`, `-fm`); ya no aparece ninguna «Talkie», así que `elegirVariante` cogía FM-Towns (regla de la 0.0.8, pensada para Indiana Jones 3). Pasaba también con Monkey Island 1 SE Talkie (`monkey-fm`) e Indiana Jones Atlantis CD (`atlantis-fm`).
- **Arreglo:** si la carpeta tiene ficheros de voces de PC (`*.sou`, `*.so3`, `*.sog`, `*.sof`: `monster.sou`, `monkey2.sog`…), las variantes de otras plataformas (FM-Towns, Amiga, Sega CD, PC-Engine, Mac…) van las últimas. Indiana Jones 3, Loom y Zak (ficheros `.LFL` sin voces) siguen en FM-Towns. Es genérico: vale para cualquier juego SCUMM con voces. Pruebas en `VarianteTest`.
- No había partidas guardadas con los nombres `-fm` de esos tres juegos, así que no se pierde nada.

---

## D-031 · La pantalla no se apaga con la app abierta (0.0.39)

- **Decisión del usuario (6-dic-2026):** mientras Big Whoop esté en marcha, la pantalla no se apaga por inactividad.
- **Cómo:** `FLAG_KEEP_SCREEN_ON` en `MainActivity` (ruleta y demás pantallas) y `PausaActivity` (menú de pausa). ScummVM (`ScummVMActivity`) y la segunda pantalla (`PanelActivity`) ya lo tenían. Es una marca de la ventana: solo vale con la app delante. Si se sale a otra app, la consola se apaga como siempre, y el botón de encendido funciona igual.

---

## D-030 · Nueva música de la ruleta: «Hi Tone Fandango» (0.0.39)

- **Decisión del usuario (6-dic-2026):** cambiar la canción de D-026 por «Hi Tone Fandango» (Peter McConnell, *Grim Fandango Remastered*), que aporta el usuario (m4a AAC 128 kbps, 1:22).
- **Formato:** igual que D-026: OGG Vorbis `-q:a 2` (≈84 kbps, estéreo 44,1 kHz, sin metadatos) → `res/raw/musica_ruleta.ogg`, 844 KB. Copia en `Big Whoop FINAL/musica_ruleta.ogg`; la anterior queda como `Big Whoop FINAL/musica_ruleta_outlaws.ogg`.
- **Cuándo suena:** solo con la ruleta en pantalla. Se pausa en Ajustes, Créditos, Partidas, etc., y al abrir un juego. Al volver a la ruleta sigue por donde iba, con fundido. Antes seguía sonando en las demás pantallas del launcher.
- Créditos actualizados («Música e imágenes»).

---

## D-029 · Sin el icono de menú de ScummVM dentro de los juegos (0.0.39)

- **Decisión del usuario (6-dic-2026):** quitar de todos los juegos el acceso al menú de ScummVM de la esquina superior derecha.
- **Cómo:** parche `0015`: `updateOnScreenControls()` nunca enseña el icono ☰. Se queda el del modo táctil/ratón (no se pidió quitarlo). El menú de pausa propio sigue con Start.

---

## D-028 · Cruceta de la Odin en La Fuga de Monkey Island (0.0.38)

- **Problema (6-dic-2026):** en *La Fuga de Monkey Island* no hay ratón en ningún modo y la cruceta no hacía nada.
- **Ratón:** el juego original no usa ratón; se juega con flechas/mando y ScummVM no le pone cursor. Es así por diseño, no se cambia.
- **Cruceta:** `getevent` en la Odin 2 muestra que su mando («Xbox Wireless Controller») manda la cruceta como eje HAT (`ABS_HAT0X/Y`), nunca como botones. El mapa de `monkey4` (y el ratón virtual y los menús de ScummVM) usan `JOY_UP`…, que son botones. Una cruceta inyectada como botón sí movía a Guybrush.
- **Arreglo:** parche `0014` (`tools/generar_parche_0014.sh`): cada cambio del HAT envía también pulsar/soltar del botón de cruceta. Vale para cualquier motor y mando; el evento del eje se sigue enviando.

---

## D-027 · Auditoría 0.0.37: recuperación de partidas, búsqueda segura, limpieza y créditos

- **Decisión del usuario (6-dic-2026):** aplicar los puntos 1, 3, 4 y 6 de `docs/AUDITORIA.md` y completar los créditos.
- **1. Copia y recuperación:** la copia `BigWhoop-partidas/` lleva además `_bigwhoop/historial.tsv` y `_bigwhoop/scummvm.ini`; esa subcarpeta nunca se mezcla con las partidas. Al importar se juntan: del historial, favorito si lo es en cualquiera de los dos y el mayor de cada contador; del ini, solo las claves que faltan, en juegos que ya existen y sin rutas (`*path`, `soundfont`). Los ajustes esperan a que haya juegos detectados (`ajustes_copia_pendientes`). **Una vez por instalación**, si la app no tiene partidas y la copia sí, se importa todo solo y se avisa con un Toast. Pruebas: `CopiaExtraTest`.
- **4. Búsqueda de juegos:** las carpetas se apuntan como revisadas **al terminar** (`Added N games` en `command-output.txt`), no antes. Si se corta, no se repite en ese momento (iría en bucle), sino en el siguiente arranque. Tras 3 intentos cortados seguidos se apuntan igualmente.
- **6. Logo:** ampliado 3× en bicúbica y enfocado con máscara de desenfoque (radio 3, 0,9) sobre color premultiplicado, para no dejar halos. Script: `tools/enfocar_logo.ps1`.
- **3. Limpieza:** los ficheros de Windows que ScummVM no usa (VIDS.iso, dgVoodoo, DDrawCompat, desinstaladores, REG, instaladores y launcher de Monkey Island, DLL…) pasan a `to delete/<juego>/` (≈ 175 MB en el PC). En Monkey Island se queda `MonkeyUpdate_ESP.exe`. Script para la Odin: `tools/limpiar_odin.sh`.
- **Créditos:** nueva sección «Música e imágenes»: música de la ruleta (Clint Bajakian, © 1997 LucasArts), logo de Patrulla Retro, logo e icono de Big Whoop y fichas del gamelist. El aviso de marcas dice que el nombre «Big Whoop» homenajea a Monkey Island 2.

---

## D-026 · Música de fondo en la ruleta (0.0.37)

- **Decisión del usuario (6-dic-2026):** una canción de fondo en la ruleta, siempre y en bucle. La aporta el usuario (m4a AAC 128 kbps, 3,1 MB, 3:17).
- **Formato:** convertida a OGG Vorbis (`-q:a 2`, ≈90 kbps, estéreo 44,1 kHz, sin metadatos) → `res/raw/musica_ruleta.ogg`, 2,2 MB. Copia en `Big Whoop FINAL/musica_ruleta.ogg`. Conversión con ffmpeg dentro de un contenedor `ubuntu:24.04` (no hay ffmpeg en WSL).
- **Cómo suena:** `ui/MusicaRuleta.kt` (ExoPlayer, `REPEAT_MODE_ONE`, volumen bajo, 0,35, con fundido de entrada de 1,5 s). Empieza al llegar a la ruleta (no durante el logo ni en las pantallas de primera vez) y desde ahí sigue en las demás pantallas del launcher. Se pausa al abrir un juego, con la app en segundo plano o con el juego en la segunda pantalla, y al volver sigue por donde iba, con fundido. Usa foco de audio: cede si otra app pide sonido.
- Las vistas previas de vídeo siguen sin sonido (`VOLUMEN_VIDEO = 0`), así que no se pisan.

---

## D-025 · Escape from Monkey Island (motor monkey4) y La Sexta Secta unificada (0.0.37)

- **Decisión del usuario (6-dic-2026):** hacer jugable *La Fuga de Monkey Island* (versión española de PC, parche 1.1).
- **Motor:** ScummVM lo trae como subengine `monkey4` de `grim`, apagado por defecto por inestable (ADGF_UNSTABLE). `tools/build_scummvm_android.sh` pasa `--enable-engine=monkey4` a configure (y reconfigura si `config.mk` no lo tiene). La `.so` sigue en ≈134 MB tras quitar símbolos.
- **Parche obligatorio:** el motor exige el parche oficial con su nombre exacto, `MonkeyUpdate_ESP.exe`, en la carpeta del juego; si no está, se cierra con «MonkeyUpdate_ESP.exe not found!». La copia del usuario lo traía en `_exe original/BAK/`: se copió (no movió) a la raíz del juego.
- **Re-detección:** `Coleccion.VERSION_MOTOR` se guarda con las carpetas revisadas; si cambia, se revisan todas otra vez, una sola vez. Subirlo cada vez que la `.so` reconozca juegos nuevos.
- **Aviso de inestable:** no hace falta nada nuevo; `enable_unsupported_game_warning=false` (D-003/Ajustes.kt) también lo quita.
- **Copia del usuario:** `artAll.m4b` coincide con la entrada española (md5 de 5000 bytes 0d459954…, 18.514.404 bytes); vídeos Bink en `Movies/*.m4b`; `patch.m4b` del parche 1.1.
- **La Sexta Secta:** la carpeta unificada «La Sexta Secta» se detecta como `secta-win-es` (Operación Moscú + El escarabajo de Cleopatra, con su música por separado). Los vídeos venían en `VIDS.iso`: se extrajeron a `Bin/` (data00–03.bin), que es donde los busca el motor; sin eso, ScummVM pide extraerlos y se salta todos. Las carpetas sueltas de Moscú y Escarabajo pasaron a `to delete` (PC y Odin).
- **Gamelist de la APK:** fichas nuevas para «La Sexta Secta» y «La Fuga de Monkey Island» (sale la de Escarabajo suelto).

---

## D-024 · Logo de arranque (0.0.37)

- **Decisión del usuario (6-dic-2026):** cada vez que se abre la app, antes de la ruleta: fundido de negro al logo de Patrulla Retro (centrado), y fundido a negro para dar paso a la ruleta. El logo lo aporta el usuario (`res/drawable-nodpi/logo_inicio.png`, 412×107; original en `Big Whoop FINAL/logo/`).
- **Cuándo sale:** solo al abrir la app de cero, con permiso y carpeta de juegos ya elegida y sin partida en marcha. No sale en la primera instalación (antes de elegir carpetas), ni al volver de un juego, ni al girar la pantalla.
- **Cómo:** `ui/PantallaLogo.kt` va encima de todo en `setContent`; la ruleta se carga debajo mientras dura. Tiempos: 0,25 s negro, 0,9 s entrada, 1,6 s quieto, 0,9 s salida y 0,7 s de fundido a la ruleta (≈4,3 s). Un toque lo acorta. Mientras dura, MainActivity retiene las teclas del mando para que no muevan la ruleta.
- **Ajustes (6-dic-2026):** logo al 64 % del ancho, desde una copia reescalada 3× en bicúbica (1236×321) para que no se vean dientes; debajo «PRESENTA» con el estilo de la marca de la ruleta (Fredoka negrita, naranja, 34 sp, letras espaciadas). Se quita el botón ScummVM (Select) de la ruleta; sigue en la pantalla de «sin juegos».
- **Icono de la app (6-dic-2026):** el logo de Big Whoop que dio el usuario, sin el fondo blanco, como icono adaptativo (`mipmap-anydpi-v26/ic_launcher.xml`): primer plano `ic_launcher_foreground.png` (108 dp, logo al 64 %) sobre el violeta de la ruleta `#1B1033`. Sustituye al icono de ScummVM. Originales en `Big Whoop FINAL/logo/`.
- **Pendiente:** música de fondo de la ruleta (la busca el usuario).

---

## D-023 · Carpeta propia de capturas y vídeos (0.0.35)

- **Decisión del usuario (6-dic-2026):** `snaps` no va dentro de la APK (96 MB y con copyright). Igual que se pide la carpeta de roms, se pide una carpeta aparte para capturas y vídeos, y se le explica al usuario cómo tienen que ser los ficheros.
- **Cuándo se pide:** una vez, cuando ya hay carpeta de juegos y ScummVM ha terminado de revisarla, con la pantalla «¿Dónde pondrás tus capturas y vídeos?». Opciones:
  - «Elegir carpeta»: abre el selector de Android.
  - «Usar snaps de la carpeta de juegos»: como hasta ahora.
  - «Ahora no»: no se vuelve a preguntar sola.

  Se puede cambiar en Ajustes (X) → «Carpeta de capturas y vídeos…». También sale una vez a quien actualiza desde una versión anterior.
- **Recomendaciones que se enseñan:**
  - **Nombre:** el ID de ScummVM en minúsculas (`monkey2.png`, `sq4.mp4`). Ajustes muestra ahora «ID para capturas y vídeos» bajo el título de cada juego.
  - **Fotos:** PNG o JPG, apaisadas, 640×480 o 1280×720, de menos de 1 MB.
  - **Vídeos:** MP4 (H.264 + AAC), de 640×480 o 1280×720 como mucho, de 10 a 30 s y menos de 10 MB.
  - El juego tiene que estar reconocido por ScummVM.
- **Orden de búsqueda:**
  1. La carpeta del usuario, que manda sobre todo.
  2. La ruta de `gamelist.xml`.
  3. `<juegos>/snaps`.
  4. La carpeta `snaps` de la app.
- Se aceptan también fotos WebP, aunque no se recomiendan. Las capturas y vídeos que se descargan (libretro, ScreenScraper) se guardan en la carpeta elegida.

## D-022 · Mejoras de la auditoría: partidas, ini, gamelist en la APK y tamaño (0.0.35)

- **Decisión del usuario (6-dic-2026)** sobre `docs/AUDITORIA.md`: sí a los puntos 1 (con carpeta propia e importar/exportar), 2, 3, 4 y 5; no al 6 (copia en la nube) ni al 7 (`-O2`). Además, el gamelist va dentro de la APK.
- **Copia de partidas:** carpeta `BigWhoop-partidas` en la raíz de la memoria interna, independiente de la de juegos (`CopiaPartidas`).
  - **Exportar:** sola al acabar cada partida y con un botón en Ajustes (X). Copia solo lo nuevo o cambiado y nunca borra nada de la carpeta.
  - **Importar:** botón en Ajustes. Cierra antes ScummVM. Una partida que ya está en la app solo se cambia si la de la carpeta es más nueva. Antes de cambiarla, guarda la de la app en `files/saves-antes-de-importar/`.
  - Para pasar las partidas a otra consola: copiar la carpeta e importar.
- **`scummvm.ini`:** `EditorIni.guardar()` fuerza la escritura al disco (`fd.sync()`) antes de renombrar. También deja `scummvm.ini.bak` con el ini anterior. Al abrir la app, si el ini está vacío o no está y ScummVM no está abierto, se recupera la copia.
- **Gamelist en la APK:** `assets/bigwhoop/gamelist.xml`, generado con `tools/gamelist_apk.py` desde el de la Odin completado con `fichas_es.py` (D-009). Sin contadores ni favoritos, que son de quien hizo la lista.
  - Al confirmar la carpeta de juegos, si no tiene `gamelist.xml`, se copia el de la APK. Si ya tiene uno, no se toca, porque puede ser el del usuario o el de ES-DE.
  - Además, la ruleta usa las fichas de la APK para los juegos que no están en el gamelist de la carpeta.
  - **0.0.36:** la ficha junta las dos. Manda la de la carpeta, y lo que le falte lo pone la de la APK. Un año 1970 («sin fecha» en EmulationStation) cuenta como que falta y ya no se muestra. El gamelist de la APK lleva el año real de 17 juegos que tenían 1970 (`ANIOS` en `tools/gamelist_apk.py`).
  - Se aparta de D-018 y de la regla de no meter datos de juegos en la APK: lo pidió el usuario. Los textos son fichas en español escritas para este proyecto.
- **Motor sin símbolos:** `tools/quitar_simbolos.sh` (lo llama el script de compilación) pasa `llvm-strip --strip-unneeded`: `libscummvm.so` baja de 167 a 134 MB. La copia con símbolos queda en `build-out/simbolos/`, para traducir direcciones con `llvm-addr2line` si el motor se cierra de golpe.
- **`fonts-cjk.dat` fuera de la APK (−36,5 MB):** el script de compilación lo mueve a `build-out/extra/` y lo quita de `MD5SUMS`. Así ScummVM vuelve a copiar sus datos y borra la copia vieja del dispositivo. Al jugar un juego en chino, japonés o coreano sin ese fichero en su carpeta, se avisa de que lo copie ahí.
- **Release con el mismo paquete:** release lleva también el sufijo `.debug`. Así se instala encima de la debug sin perder nada y va sin modo depuración, con Compose más fluido. Con release no funciona `adb run-as`: para investigar algo, compilar debug. Cambia lo dicho en D-019 sobre el paquete.
- **Fotos de portada:** las 15 que trajo el usuario se han copiado en `snaps/` con el nombre del juego (`sq4.jpg`, `kq1sci.jpg`…). Las webp y avif se han pasado a jpg; los originales no se han tocado.
- **Juego nuevo:** «Mortadelo y Filemón: El escarabajo de Cleopatra» (`escarabajo`, motor Alcachofa), con su ficha. La carpeta «MyF - La Sexta Secta» es Operación Moscú (`moscu`).
- **Recopilaciones de Alcachofa (0.0.36):** ScummVM reconoce «La Banda de Corvino» (`corvino`) y «La Sexta Secta» (`secta`) solo si las dos partes están en la misma carpeta, con `mapa1.emc` y `mapa2.emc`. Si un juego encaja con más ficheros, ScummVM descarta los que encajan con menos, así que esa carpeta sale una sola vez.
  - La carpeta «La Banda de Corvino» que trajo el usuario el 6-dic encaja exactamente con `corvino`: `MUSEO_O.ANI`, `MAPA1.EMC` y `MAPA2.EMC`, más los vídeos en `Data/`, que es lo que lee el motor para ese juego.
  - Su ficha va en el gamelist de la APK (`NUEVAS` en `tools/gamelist_apk.py`).
  - **Probada en la Odin (6-dic-2026):** ScummVM la reconoce (`corvino-win-es`) y arranca bien. Los vídeos 0 y 1 no salen porque ScummVM los salta adrede: en la edición de Steam usan un formato que no lee.
  - Las carpetas sueltas de Balones y Mamelucos se movieron a «to delete», fuera de la carpeta de juegos (`C:\Proyecto\to delete` y `…/roms/to delete` en la Odin), para que no salgan repetidas.
  - Falta su captura (`corvino.jpg`).

## D-021 · Panel de la segunda pantalla mientras se juega: Partidas, Pistas y Ficha (0.0.29)

- **Decisión del usuario (5-dic-2026):** abajo, una combinación de Pistas y opciones básicas del menú (guardar y cargar). No hay inventario ni mapa: cada juego los guarda a su manera y no serían genéricos.
- **Qué sale:** sigue la barra «Jugando · N min» con «Cerrar el juego». Debajo, tres pestañas táctiles:
  - **Partidas:** «Guardar partida nueva» (primera ranura libre, descripción «Partida del …»), lista de partidas con miniatura y «Cargar», que pide una segunda pulsación. Si el juego no deja guardar o cargar en ese momento (escena, diálogo, menú del juego), lo dice y desactiva los botones.
  - **Pistas:** las mismas guías que en el menú de pausa (D-016), con el lector táctil y un botón «‹ Guías» para volver a la lista.
  - **Ficha:** la de antes.
- **Cómo llega al motor:** sin parche nuevo. El panel corre en el proceso del launcher y no puede llamar a ScummVM. Por eso se añade `ReceptorOrdenes`, un receptor no exportado que corre en el proceso `:scummvm` y llama a `ScummVMActivity.launcherMenuAction()`, como el menú de pausa. Se usan los mismos ficheros: `MENU_ACTION_PREPARE` hace que el motor escriba `state.txt`, miniaturas y `state.ready` (el panel espera hasta 2,5 s); `order.txt` con `save`/`load` se ejecuta con `MENU_ACTION_ORDER`.
- **El juego no se pausa** mientras se usa el panel: es la ventaja de tenerlo abajo. Guardar se hace en el momento, como al cerrar el menú de pausa.
- **Solo con el dedo:** la ventana del panel no coge el foco (D-005), así que el mando sigue en el juego.
- **Arreglo del «Big Whoop no responde» al cambiar el modo en Pantallas (y al abrir la app):** abrir el panel en otra pantalla le pasa el foco del mando a esa pantalla (`FocusedDisplayId=4` en la Thor). Como el panel no acepta el foco, Android esperaba 5 s y daba ANR. En la 0.0.30 se probó a traer la tarea de la ruleta al frente (`moveTaskToFront`), pero la Thor no mueve el foco si la tarea ya está delante, así que no funcionó. En la 0.0.31, 300 ms después de abrir el panel, la ruleta abre `FocoActivity` en la pantalla principal. Es invisible, se cierra sola y, al ser una actividad nueva, devuelve el foco a la pantalla principal (comprobado por adb abriendo otra actividad arriba). Solo se hace si la ruleta sigue delante, nunca encima de un juego, y su vuelta no relee la colección. Caso no cubierto: si cambian las pantallas mientras se juega (conectar un monitor), el panel se abre sin devolver el foco.
- **Modo «Juego en la segunda» (0.0.32):** antes, fuera del juego, la pantalla de abajo mostraba el escritorio de la Thor. Ahora muestra la ficha del juego elegido, como en el otro modo, y el juego se abre encima. Al cerrarse el juego abajo, el foco del mando se quedaba en esa pantalla: la ruleta lo recupera con `FocoActivity` (el fin de partida se mira cada segundo con el juego abajo, cada 3 s con el juego arriba). Además, al acabar cualquier partida se cierra la pantalla de «Pantallas» (L2) si se había quedado abierta debajo: siempre se vuelve a la ruleta.
- **Juego pequeño abajo (0.0.33):** la pantalla de abajo (1240×1080) usa el perfil 4:3, que ponía «píxel perfecto»: un juego de 640×480 solo cabía a ×1. Ahora el perfil es `fit` en todas las pantallas (ver D-003).
- **«No responde» al cerrar el juego abajo (0.0.33):** `Motor.enMarcha` buscaba la tarea de ScummVM en `appTasks`, que sale de «recientes». En la Thor, Android la quitó de ahí a los 30 s de partida (en el registro: «Add Task to hidden list»). El launcher dio el juego por cerrado, le quitó el mando y dejó de vigilarlo; al cerrarlo de verdad, el foco se quedó en el panel de abajo y saltó el ANR. Ahora mira antes `getRunningTasks`, que solo da las tareas de la propia app (incluidas las que no salen en recientes), y `appTasks` queda de respaldo.
- **Probado en la Thor** (5-dic-2026, todo bien): guardar desde abajo y que la partida sale en la lista, cargar, Pistas, y el mando sigue en el juego al tocar abajo.

## D-020 · Vídeos de los juegos desde ScreenScraper (0.0.27)

- **Qué hace:** busca en ScreenScraper (API v2, sistema ScummVM = 123) un vídeo para cada juego que no lo tiene. Lo guarda como `snaps/<gameid>.mp4` en la carpeta de juegos, o en la de la app si no se puede escribir ahí; es donde el launcher ya busca los vídeos. Nunca sobrescribe ni borra.
- **Cómo se elige el juego:** `jeuRecherche.php` con el nombre de ScummVM, el título y el de la ficha. Solo se acepta un resultado si alguno de sus nombres coincide (sin etiquetas, «the», mayúsculas ni signos). Mejor sin vídeo que con el de otro juego. Se prefiere `video-normalized` a `video`.
- **Cuándo:** solo a mano, con el botón «Buscar vídeos» de Ajustes (X) → «Vídeos de los juegos (ScreenScraper)…». Los vídeos pesan, y la descarga va de uno en uno, como pide ScreenScraper.
- **Errores:** se para ante cupo agotado, credenciales malas, API cerrada o demasiadas peticiones (401, 403, 423, 426, 429, 430, 431) y lo dice. Un juego sin vídeo no se vuelve a buscar en una semana; un fallo de red, sí.
- **Credenciales de desarrollador:** ScreenScraper las exige en cada llamada y las da a quien las pide en su foro para un programa gratuito. Van en `screenscraper.properties` (raíz del proyecto, fuera de git; ver `screenscraper.properties.ejemplo`) y Gradle las mete en `BuildConfig` al compilar. Sin ellas, la pantalla avisa y no busca.
- **Cuenta del usuario:** opcional, da más cupo diario. La escribe el usuario en esa pantalla y se guarda en los datos privados de la app. Al guardarla se comprueba con `ssuserInfos.php`.
- **Licencia:** el contenido de ScreenScraper es CC BY-NC-SA 4.0 y la API solo se puede usar en programas gratuitos. Acreditado en Créditos.
- **Sin probar contra la API real:** faltan las credenciales de desarrollador. El formato JSON se ha tomado de la documentación; si la respuesta real difiere, hay que ajustar `ScreenScraper.candidatos()`.
- **Foto fija (0.0.28):** el mismo botón baja también una captura (`ss`, si no `sstitle`) para los juegos que no tienen imagen. Se guarda como `snaps/<gameid>.png` o `.jpg` según su cabecera, sin sobrescribir nada. Si un juego no tiene ni imagen ni vídeo, la ficha muestra una **portada propia**: título, año y compañía sobre un degradado del tema Noche. No lleva nada con copyright y vale para cualquier juego. Antes salía un hueco vacío. Juegos que seguramente no tienen imagen: los cuatro de Mortadelo y Hollywood Monsters, porque no están en libretro-thumbnails.

## D-019 · Firma propia e instalación encima (A8)

- **Clave:** la de depuración con la que se firmaron todas las versiones instaladas hasta la 0.0.26 (PKCS12, alias `androiddebugkey`, válida hasta 2056, SHA-256 `77:74:F1:82:…:C4:6B`). Se ha copiado a `C:\Proyecto\Big Whoop FINAL\BigWhoop-firma\bigwhoop-firma.jks` y pasa a ser la clave propia. Con una clave nueva habría que desinstalar la app instalada y se perderían sus partidas.
- **Gradle:** si existe `keystore.properties` en la raíz del proyecto (fuera de git), debug y release se firman con esa clave. Así se compila en cualquier PC sin perder la posibilidad de instalar encima.
- **Paquete:** se sigue instalando la variante debug (`com.bigwhoop.launcher.debug`), porque las partidas y ajustes viven en los datos privados de ese paquete. Pasar a release (`com.bigwhoop.launcher`) sería otra app, vacía. Solo se haría con una copia de seguridad e importación de partidas.
- **Comprobación:** `tools/comprobar_apk.ps1` verifica la firma de la APK y que su `versionCode` es mayor que el instalado; con `-Instalar` usa `adb install -r`.
- **Contraseña:** cambiada por el usuario el 5-dic-2026 (`keytool -storepasswd`; en PKCS12 cambia la del almacén y la de la clave) y puesta en `keystore.properties`. Gradle firma bien con ella (`signingReport`). La copia de `~/.android/debug.keystore` conserva la contraseña `android`: es la misma clave y sirve de respaldo.
- **Pendiente del usuario:** segunda copia de `bigwhoop-firma.jks` y `keystore.properties` fuera del PC.

## D-018 · «Pistas» también desde la ruleta (0.0.26)

- **No habrá sección de «Trucos»** (decisión del usuario, 5-dic-2026): la sustituyen «Pistas» y sus guías. Esto cierra la fase «Trucos importables». Las guías de D-016 se abren también sin arrancar el juego, con **L3** en la ruleta o con el botón «L3 Pistas» del pie.
- Mismas guías, mismo orden y mismo lector que en el menú de pausa. Si el juego no tiene ninguna, sale el aviso «Este juego no tiene guías».
- Por la regla de copyright, solo se usan los ficheros que el usuario ponga en la carpeta de juegos. Dentro de la APK solo irían guías con permiso de su autor (D-016).

## D-017 · Teclas para las pantallas que solo atienden al teclado (0.0.25)

- **Problema:** algunos juegos se paran en pantallas que solo atienden al teclado. Fascination (CD) empieza con «F1 Demo / F2 Game» y en la Odin no hay teclado.
- **Genérico, para cualquier juego:** opción «Teclas» del menú de pausa (Start), entre «Pistas» y «Salir». Panel de botones F1–F10, Esc, Intro, Espacio, Tab, ⌫, 1–0, S, N e Y, que se maneja con el dedo o con la cruceta y A. La tecla elegida cierra el menú y el motor la pulsa al volver al juego (`key\t<nombre>` en `order.txt`, parche 0012).
- **Solo para Fascination:** en su primera pantalla (`INTRO.TOT`) se toca la opción directamente: la mitad de arriba es F1 y la de abajo F2 (parche 0013, en el motor gob). El launcher no puede saber dónde dibuja cada juego sus opciones, así que «tocar la opción» solo se hace con un parche para cada juego; para los demás está el panel.

## D-016 · «Pistas» en el menú de pausa (0.0.24)

- **Qué es:** opción «Pistas» del menú de pausa (Start), entre «Imagen» y «Salir». Abre a pantalla completa la lista de guías del juego (con una sola, la abre directamente) y un lector con mando: ▲▼ desplazar, L1/R1 o ◀▶ página, B volver. Recuerda por dónde ibas en cada guía.
- **Formatos:** PDF (PdfRenderer, página a página), HTML (WebView sin JavaScript ni red) y texto (.txt/.md; UTF-8 o Windows-1252).
- **Dónde se buscan** (`datos/Guias.kt`), genérico para cualquier juego:
  1. La carpeta del juego y sus subcarpetas (2 niveles). Un .txt solo cuenta si el nombre dice qué es (guía, walkthrough, solución, manual, léeme…).
  2. `<carpeta de juegos>/guias/`: fichero o subcarpeta con el nombre del ID del juego, su entrada de scummvm.ini o su carpeta (`guias/monkey.pdf`, `guias/comi/…`). Esa carpeta no cuenta como juego.
  3. Dentro de la APK, `assets/guias/<id>/`: solo guías con permiso de su autor o con licencia que deje redistribuirlas, y su autor en los créditos (D-015). De momento no hay ninguna.
- **Qué juego es:** el menú de pausa corre en el proceso de ScummVM. El launcher deja `launcher-menu/juego.txt` (target, ID, carpeta) al arrancar un juego y lo borra al abrir ScummVM a secas; un juego elegido desde dentro de ScummVM no tiene «Pistas».
- Orden: guías y soluciones, luego manuales, luego lo demás.

- **Arreglo (0.0.34):** tras añadir «Teclas» (D-017), «Salir» no cabía en la tarjeta del menú en pantallas bajas: con el dedo se podía desplazar, pero con la cruceta la lista no bajaba. Ahora la fila o tecla elegida se desplaza hasta verse (BringIntoViewRequester) en todas las tarjetas del menú de pausa.

## D-015 · Créditos y firma en la cabecera (0.0.23)

- **Cabecera:** a la derecha del número de juegos va `v<versión> · Mckeijas` (la versión sale de la APK). Ya no se muestra la resolución ni «2 pantallas»; eso sigue en la pantalla de pantallas (L2).
- **Botón Ⓒ** a la derecha de la cabecera (tocar o R3) abre los créditos; B vuelve.
- **Contenido** (`datos/Creditos.kt`, `ui/PantallaCreditos.kt`): lema «hecho por fans y para fans, sin ánimo de lucro»; ScummVM y sus bibliotecas con licencia (según `config.h` del motor compilado); los shaders de la lista corta con el autor y la licencia de su cabecera; la soundfont SC-55 (deemster, GPL v3); Kotlin/Compose, Media3, Fredoka y libretro-thumbnails; aviso de marcas.
- **Compañías de los juegos:** no van escritas a mano. Salen de las fichas (`developer` y `publisher` de gamelist.xml) de la colección de cada usuario, juntando variantes («Sierra On-Line, Inc.» = «Sierra On-Line»; erratas de una letra). Así vale para cualquier juego importado.
- **Guías de fans dentro de la APK (para «Pistas»):** el usuario lo prefiere, citando a sus autores en los créditos. Condición: solo guías cuyo autor dé permiso o que tengan una licencia que deje redistribuirlas; una guía de fan también tiene derechos de autor. Pendiente de diseñar.

## D-014 · Imagen y sonido: shaders, música y soundfonts desde Ajustes

**Fecha:** 5-dic-2026 · **Decide:** el usuario (la fase); Claude el detalle, porque la pregunta se quedó sin respuesta · **Estado:** vigente desde la 0.0.20 (`datos/ImagenSonido.kt`); probado en la Odin el 5-dic-2026 (shaders, también desde la pausa; FluidSynth y AdLib). Falta MT-32: el usuario no tiene ROM

**Punto de partida (comprobado en el motor):** ScummVM ya trae lo necesario y se maneja con claves del ini, así que no hace falta parche.
- OpenGL con shaders libretro y `shaders.dat` (131 presets).
- FluidSynth, con `Roland_SC-55.sf2` copiada a `files/assets/` en el primer arranque.
- Emulación MT-32 (Munt) y Sonivox.
- Emuladores OPL Nuked, DOSBox y MAME.

**Decisión:**
- **Shader** (clave `shader`, ruta dentro de `shaders.dat`; `default` = ninguno). Lista corta, genérica para cualquier juego:
  - Ninguno;
  - Nítido (`sharp-bilinear-simple`, escalado limpio en 16:9);
  - CRT ligero (`zfast-crt`);
  - CRT (Lottes, `crt-lottes-fast`);
  - CRT curvo (`crt-geom`);
  - Monitor VGA;
  - Suavizado xBRZ;
  - Suavizado HQ2x.
- **Música** (`music_driver`):
  - AdLib;
  - General MIDI con FluidSynth;
  - General MIDI ligero con Sonivox (`eas`);
  - Roland MT-32, solo si están sus ROM.
- **Emulador AdLib** (`opl_driver`): Nuked, DOSBox o MAME.
- **Soundfont** (`soundfont`, ruta completa): la SC-55 incluida y las del usuario.
- **Sin copyright en la APK:** las soundfonts propias van en `<carpeta de juegos>/soundfonts/` (`.sf2`/`.sf3`) y las ROM del MT-32 en `<carpeta de juegos>/mt32/` (MT32_* o CM32L_*). Esas dos carpetas no cuentan como juegos.
- **Dónde se elige:** en Ajustes del juego (X), con «Recomendado» como siempre. En «Para todos los juegos» se eligen el mando, el shader, la música, el emulador AdLib y la soundfont. El shader, el mando y la soundfont globales siempre tienen un valor.
- **Al arrancar** (`ImagenSonido.ponerAlDia`):
  - Si no hay soundfont global, o la elegida ya no existe, se pone la SC-55. Sin ella, FluidSynth deja el juego mudo con un aviso.
  - Si `mt32/` tiene ROM y no hay `extrapath`, se apunta ahí.
  - Nunca se pisa lo que haya elegido el usuario.
- **Desde la 0.0.21 (parche 0011, pedido por el usuario):** el shader también se cambia en directo desde el menú de pausa (Start → Imagen → Shader), con la misma lista corta. Se guarda en la sección del juego, como el resto de la imagen.

---

## D-013 · Perfiles de mando: capa propia en el motor, elegidos en el launcher

**Fecha:** 5-dic-2026 · **Decide:** el usuario (enfoque, dónde se eligen, tabla de botones) · **Estado:** vigente desde la 0.0.19 (parche 0010, `datos/Mando.kt`); probado en la Odin el 5-dic-2026 (todos los botones de Clásico y A↔B cambiados)

**Dónde se elige:** en Ajustes del juego (X en la ruleta).
- Fila «Mando»: Recomendado (el de todos los juegos), Clásico, A↔B cambiados u Original de ScummVM.
- Filas «Velocidad del cursor» y «Zona muerta del stick».
- Abajo, «Para todos los juegos → Mando».
- Al arrancar, el launcher pone al día las plantillas escritas en el ini (`Mando.ponerAlDia`), así que si cambia una plantilla en otra versión, se corrige sola.
- Una plantilla desconocida escrita a mano no se toca.

**Problema:** el sistema de mandos de ScummVM (keymapper) está repartido. Cada motor define sus propios mapas: en la colección hay unos 30, y Sherlock tiene 30 él solo. Además, cada motor llama a sus acciones a su manera, y si un botón está en el mapa del juego, ese manda sobre el global. Configurarlo motor a motor no escala, y un juego importado de otro motor se quedaría fuera.

**Decisión:**
- **Capa propia en el motor (parche 0010).** Todos los juegos de la colección se manejan con ratón, así que el mando se traduce a ratón y teclas estándar *antes* de los mapas de cada motor. Se hace en `pushEvent`/`JE_GAMEPAD`, donde ya actúa el 0009. El botón traducido no llega al keymapper, de modo que vale igual para cualquier motor y cualquier juego que se importe.
- El parche lee del ini las claves `bw_mando_<botón>=<acción>`.
  - Botones: `a b x y l1 r1 l2 r2 select l3 r3`.
  - Acciones: `clic_izq clic_der clic_medio esc punto espacio intro f5 rueda_arriba rueda_abajo cursor_lento nada`.
  - Si no hay claves, o `bw_mando=original`, se comporta como ScummVM.
- Stick izquierdo y cruceta: el cursor, como ahora. Velocidad y zona muerta: las claves de ScummVM `kbdmouse_speed` y `joystick_deadzone`.
- Start sigue abriendo el menú de pausa propio (parche 0006). Mantener A sigue manteniendo el clic (parche 0009).
- **Plantillas fijas dentro de la app** (sin ficheros externos). Se eligen en Ajustes:
  - **global**, que se escribe en `[scummvm]`;
  - **por juego** (X en la ruleta). «Recomendado» = no poner clave en el juego.
  - Se escribe con ScummVM parado, como en D-003.
- **Plantillas propuestas:**

| Botón | Clásico (por defecto) | A↔B cambiados |
|---|---|---|
| A | Clic izquierdo | Clic derecho |
| B | Clic derecho | Clic izquierdo |
| X | `.` (saltar frase) | `.` |
| Y | Esc (saltar escena) | Esc |
| L1 | Cursor lento | Cursor lento |
| R1 | Clic central | Clic central |
| L2 / R2 | Rueda arriba / abajo | Rueda arriba / abajo |
| Select | F5 (menú del propio juego) | F5 |
| L3 / R3 | Espacio (pausa) / Intro | Espacio / Intro |

  - **Original de ScummVM:** sin capa, cada motor con su mapa. Es el recomendado para los motores 3D sin ratón (`grim`: Grim Fandango y Monkey Island 4), que el launcher elige solo.

---

## D-012 · Logros parados indefinidamente

**Fecha:** 5-dic-2026 · **Decide:** el usuario · **Estado:** vigente

**Decisión:** los logros (trofeos) se paran sin fecha, en todos sus niveles.

**Motivo:**
- La colección tiene muchos juegos de ScummVM y el usuario puede importar más.
- El nivel 1 no sirve: ningún motor de su colección da logros propios.
- Los niveles 2 y 3 obligarían a definir logros juego a juego, y los juegos que se importen después se quedarían sin ellos o darían problemas.

**Consecuencia:** M5 queda en trucos y mejoras de imagen y sonido. No se reserva sitio para logros en la interfaz (ficha, ruleta ni menú de pausa).

---

## D-011 · Capturas que faltan, desde libretro-thumbnails

**Fecha:** 4-dic-2026 · **Decide:** el usuario («avanza con el escrapeo»); Claude la fuente · **Estado:** vigente desde la 0.0.16, sin probar en la Odin

**Decisión:**
- Fuente: el repositorio público `libretro-thumbnails/ScummVM` de GitHub (sin cuenta ni claves). Tiene unas 1.250 capturas (`Named_Snaps`) y otras tantas pantallas de título (`Named_Titles`), que se usan si no hay captura.
- Al cargar la ruleta, la app mira qué juegos no tienen imagen. Para esos pide la lista de ficheros del repositorio (una llamada a la API de GitHub) y busca el nombre del juego en ScummVM (`description` de `scummvm.ini`): sin etiquetas entre paréntesis, sin «the»/«and», sin acentos ni signos.
  - Con la colección de la Odin acierta 133 de 140.
  - No hay imagen para los Mortadelo y Filemón, Hollywood Monsters ni el juego de Director.
- La imagen se guarda como `snaps/<gameid>.png` en la carpeta de juegos, que ya es donde la ficha busca. Si no se puede escribir ahí, se guarda en `snaps/` dentro de la app.
- Nunca sobrescribe ni borra imágenes que ya existan. Solo quita su propio fichero a medio descargar si falla.
- Un juego sin imagen en el repositorio no se vuelve a buscar hasta pasada una semana. Un fallo de red se reintenta la próxima vez que se abra la ruleta.
- Vídeos: siguen pendientes (ScreenScraper, con la cuenta del usuario).

---

## D-010 · Menú de pausa con pantallas propias de guardar, cargar y sonido

**Fecha:** 4-dic-2026 · **Decide:** el usuario («crear dentro del propio menú del launcher los submenús de guardar/cargar partida, opciones…»); Claude el diseño · **Estado:** vigente desde la 0.0.16. Guardar, cargar y sonido comprobados en la Odin con la 0.0.16

**Decisión:**
- El motor y el menú se hablan por ficheros en `<datos de la app>/launcher-menu/` (parche 0007), sin funciones JNI nuevas.
  - Al pulsar Start, ScummVM pide al motor su estado (`MENU_ACTION_PREPARE`). El motor escribe `state.txt` con:
    - si ahora se puede guardar o cargar;
    - la ranura de autoguardado;
    - volúmenes, subtítulos y velocidad del texto;
    - las partidas, con su miniatura en `thumb-<ranura>.png`.
  - El menú se abre cuando el estado está listo, o a los 0,8 s si el motor no contesta.
  - Al cerrar, el menú escribe `order.txt`: las opciones cambiadas (`set`) y, si toca, `save`, `load` o `dialog`. Después pide `MENU_ACTION_ORDER`, y el motor lo ejecuta en `pollEvent()` al volver al juego.
- Pantallas, todas con el estilo Aventura nocturna:
  - **Guardar partida:** «Nueva partida» (primera ranura libre que no sea la de autoguardado) o sobrescribir una existente, con segunda pulsación. El nombre es automático: «Partida del 4 dic, 18:20». Con mando no hay teclado cómodo, así que no se pide.
  - **Cargar partida:** todas las partidas, también el autoguardado, con miniatura, fecha, hora y tiempo jugado. Pide una segunda pulsación, porque se pierde lo no guardado.
  - **Sonido y subtítulos:**
    - música, efectos y voces (de 10 en 10 %);
    - diálogos: voces y subtítulos, solo voces o solo subtítulos;
    - velocidad del texto;
    - silenciar todo.
    Se guardan en la sección del juego de `scummvm.ini`, como hace ScummVM.
  - **Imagen** (desde la 0.0.17, parche 0008; sustituye a «Más opciones (ScummVM)», que seguía abriendo la ventana de ScummVM):
    - formato: original con bandas, pantalla completa, píxel perfecto o forzar 4:3;
    - filtro: nítido o suave;
    - corregir proporción.
    Son las mismas claves que en Ajustes (X). Se guardan en la sección del juego y se aplican al momento al volver, como hace ScummVM al arrancar un juego (`initCommonGFX`).
- Si el motor no ha dado su estado (por ejemplo, con un diálogo de ScummVM ya abierto), guardar, cargar y opciones abren los diálogos de ScummVM, como en la 0.0.15.
- Mando: ▲▼ elegir, ◀▶ cambiar una opción, A aceptar, B volver, Start continuar.

---

## D-009 · Contadores desde cero y fichas en español

**Fecha:** 4-dic-2026 · **Decide:** el usuario («que las veces jugadas, con fechas y tiempo, se reseteen»; «los que salgan en inglés se traduzcan»; «los juegos que le falten la lista .xml crearlos») · **Estado:** vigente desde la 0.0.15

**Decisión:**
- **Contadores:** veces jugadas, última vez y tiempo empiezan siempre de cero. De `gamelist.xml` solo se toma si el juego es favorito. Un `historial.tsv` de la 0.0.14 o anterior (sin cabecera `# v2`) se pone a cero una vez y conserva los favoritos.
- **Fichas:** las escribe Claude a mano en español con `tools/fichas_es.py`, que completa `gamelist.xml`:
  - crea las entradas que faltan (`<path>./<carpeta del juego></path>`);
  - pone en español las historias vacías o en inglés;
  - traduce los géneros;
  - quita `playcount`, `lastplayed` y `gametime`.
  En la colección de la Odin fueron 27 entradas nuevas y 20 historias, y se guardó una copia `gamelist.antes-0.0.15.xml` junto al original.
- Los años de los juegos de Mortadelo y Filemón se dejan vacíos porque no son seguros.
- La app no busca fichas (textos) en internet: si se añaden juegos nuevos, se amplía `FICHAS` en el script y se vuelve a pasar. Las capturas que faltan sí se descargan solas desde la 0.0.16 (D-011). ScreenScraper sigue pendiente para los vídeos.

---

## D-008 · Menú de pausa propio con Start (primera versión)

**Fecha:** 4-dic-2026 · **Decide:** el usuario lo pidió («cuando des al start, sustituir el menú de ScummVM por uno propio con las mismas opciones»); Claude el diseño · **Estado:** vigente desde la 0.0.14, sin probar en la Odin

**Decisión:**
- **Start** en un juego abre `PausaActivity` (estilo Aventura nocturna, tarjeta centrada sobre el juego oscurecido) en vez del menú global de ScummVM. Parche 0006.
- Opciones: **Continuar**, **Guardar partida**, **Cargar partida**, **Opciones del juego**, **Salir a la ruleta**. Salir pide una segunda pulsación, porque lo no guardado se pierde. B, Start, Atrás o tocar fuera de la tarjeta continúan.
- `PausaActivity` va en el proceso `:scummvm` (llama a ScummVM sin intents), en su propia tarea (si no, aparecería la ruleta debajo) y es transparente. Mientras está abierta, ScummVM está en pausa (onPause) y el juego se ve congelado detrás.
- Las acciones se ejecutan en el hilo del motor, en `pollEvent()`, como el menú global. Si ScummVM ya tiene un diálogo abierto o el juego está en pausa interna, se ignoran.
- Abrir ScummVM con Select (sin juego) no cambia nada: ahí Start sigue siendo el menú de ScummVM.

**Segunda versión:** D-010 (0.0.16), con pantallas propias de guardar, cargar y sonido.

---

## D-007 · Estilo «Aventura nocturna» con letra Fredoka (sustituye a Cine oscuro)

**Fecha:** 4-dic-2026 · **Decide:** el usuario (estilo y fuente, elegidos entre tres) · **Estado:** vigente desde la 0.0.11, pendiente de ver en la Odin

**Motivo:** en la Odin (0.0.10) Cine oscuro se veía soso; la ruleta y la ficha quedaban desplazadas hacia abajo y «Buscar juegos» se deformaba en la cabecera. El usuario pidió algo más animado, con letra más amigable, conservando el fondo difuminado.

**Decisión:**
- Colores: morado noche #1B1033, violeta #7B3FE4, crema #FFF4E0 y naranja #FFB347. Letra **Fredoka** (variable, OFL) en `res/font/fredoka.ttf`; licencia en `docs/licencias/Fredoka-OFL.txt`.
- Se conserva la captura difuminada de fondo, ahora teñida de morado.
- Ruleta: rebote al girar, el seleccionado en una píldora violeta con borde naranja que late, y el hueco de cada título se adapta a la altura (mínimo 52 dp) para que no se monten.
- Ficha: centrada en vertical; la captura se encoge para dejar sitio al texto (historia, 4 líneas) y entra deslizándose al cambiar de juego. En la segunda pantalla sigue entera y desplazable.
- Las acciones salen de la cabecera y pasan al pie como botones con la tecla del mando (A Jugar, Start Favorito, R2 Partidas, X Ajustes, L2 Pantallas, Y Buscar juegos, Select ScummVM). El pie se desliza si no cabe y nunca parte el texto.
- El código sigue en `ui/TemaCine.kt` (objeto `Noche`); los nombres `TemaCine` y `FondoCine` se mantienen para no tocar las actividades.

---

## D-006 · Estilo «Cine oscuro», touchpad en menús y siguiente fase (menú de pausa propio y scraper)

**Fecha:** 4-dic-2026 · **Decide:** el usuario el estilo («probamos cine oscuro de momento»); Claude el resto · **Estado:** estilo sustituido por D-007; el resto, vigente

**Decisión:**
- **Estilo Cine oscuro** en la ruleta y en el panel de la segunda pantalla (`ui/TemaCine.kt`):
  - Fondo casi negro (#0B0B0F) con la captura del juego seleccionado difuminada a pantalla completa. El difuminado necesita Android 12+.
  - Un único acento dorado (#E8B85A) y títulos con letra serif.
  - El juego seleccionado lleva una franja dorada y la lista elegida, un subrayado dorado.
- **Táctil en los menús de ScummVM como touchpad de portátil** (`touch_mode_menus=touchpad`): el dedo mueve el puntero en vez de pulsar donde toca. Los juegos 2D ya iban así; en los 3D se deja el modo mando.
- **Pendiente, por orden:**
  1. Quitar el aviso que sale al iniciar cada juego. Hace falta una captura para saber cuál es.
  2. **Menú de pausa propio** al pulsar Start, en lugar del de ScummVM, con las mismas opciones (Continuar, Guardar, Cargar, Ajustes, Salir a la ruleta). Estilo Cine oscuro, en ventana centrada sobre el juego oscurecido; el usuario no eligió otro. Necesita un parche en ScummVM.
  3. **Scraper** de ficha, captura y vídeo para los juegos sin medios. ScreenScraper es el único con vídeos y pide la cuenta del usuario; TheGamesDB, solo ficha e imágenes. Falta que el usuario elija.

---

## D-005 · Doble pantalla: tres modos, panel en una segunda actividad (M4)

**Fecha:** 3-dic-2026 · **Decide:** Claude, siguiendo el plan (A5) · **Estado:** vigente, **es una prueba de concepto sin probar**: hace falta la AYN Thor o un monitor externo

**Decisión:**
- **Detección:** `DisplayManager`. Cuenta como segunda pantalla cualquiera que no sea la principal, que sea válida, no privada y esté encendida. Se vigila con un `DisplayListener`, así que conectar o quitar una pantalla se nota en el momento.
- **Tres modos** (L2 o «Pantallas» en la ruleta). Se guardan en el dispositivo, así que cada consola recuerda el suyo:
  1. **Una sola pantalla.**
  2. **Juego arriba, ficha en la segunda** (por defecto si hay dos). La segunda pantalla muestra la ficha del juego seleccionado, con la historia completa. Mientras se juega, muestra también el tiempo de partida y «Cerrar el juego» (pide dos toques).
  3. **Juego en la segunda, ruleta arriba.** Mientras se juega, la principal muestra ese mismo panel en vez de la ruleta, para no lanzar otro juego encima por error.
  - El modo 3 es el «intercambiar orden» del plan. Si hay más de una segunda pantalla (la de la Thor y un monitor), se elige cuál usar.
- **Cómo se hace:**
  - ScummVM (`singleInstance`, su propia tarea) se abre en el display elegido con `ActivityOptions.setLaunchDisplayId`.
  - El panel es otra actividad (`PanelActivity`), en su propia tarea y en el proceso del launcher. Recibe los datos por memoria (`EstadoPanel`).
  - Se descartó `Presentation`: va pegada a la actividad del launcher y se ocultaría al pasar el juego a primer plano.
- **El mando no se lo queda el panel:** su ventana es `FLAG_NOT_FOCUSABLE`. Tocar la segunda pantalla no debería quitar el mando a la ruleta ni al juego.
- **Perfil 16:9 / 4:3:** se calcula con la pantalla donde va el juego. La inferior de la Thor (casi cuadrada) usa el perfil 4:3.
- **Pantalla que se desconecta:** el panel se cierra solo. Al juego lo mueve Android a la principal. **Falta comprobar** que ScummVM rehace su imagen sin perder la partida (criterio de aceptación de A5).
- **De paso:** «¿ScummVM está abierto?» ya no mira solo el proceso, que Android puede dejar en caché tras salir de un juego. Ahora mira la tarea de ScummVMActivity. El fin de partida se detecta cada 3 s, porque en el modo 3 el launcher no pasa por `onResume`.

**Riesgos que hay que mirar en la Thor:**
- que Android deje abrir actividades en la pantalla inferior;
- a qué pantalla van los botones del mando tras abrir el juego en la segunda;
- si tocar la pantalla de la ruleta durante el modo 3 le quita el mando al juego.

---

## D-004 · Favoritos, recientes y partidas guardadas desde el launcher (M3)

**Fecha:** 3-dic-2026 · **Decide:** Claude, siguiendo el plan (A6), mientras el usuario prueba · **Estado:** vigente, pendiente de probar en dispositivo

**Decisión:**
- **Historial propio** en `historial.tsv`, en los ficheros privados de la app: por target, favorito, veces jugado, última vez y tiempo total. **No se escribe en `gamelist.xml`**, porque la carpeta de juegos es solo de lectura para el launcher (y la comparte ES-DE). La primera vez que aparece un juego se toman de `gamelist.xml` sus datos (`favorite`, `playcount`, `lastplayed`, `gametime`) como punto de partida.
- **Tres listas** en la ruleta, cambiando con ◀ ▶: Todos, Favoritos y Recientes (los 20 últimos jugados, el más reciente arriba). **Start** (o el botón ★) marca o quita el favorito.
- **Tiempo de juego:** se cuenta desde que se arranca un juego hasta que se vuelve a la ruleta. No se cuentan sesiones de menos de 10 s (fallos al arrancar) ni de más de 12 h (reloj cambiado o juego olvidado en segundo plano).
- **Partidas guardadas** (R2 o «Partidas»): el launcher pide la lista a ScummVM con `--list-saves --game=<target>` y la carga con `--save-slot=N <target>`. ScummVM se abre un instante y se cierra solo. Como en Android la salida del comando se perdía, el **parche 0002** la escribe en `command-output.txt`. Si ScummVM está abierto con otro juego, se avisa y se ofrece cerrarlo, igual que en Ajustes.
- Los juegos cuyo motor no permite listar partidas desde fuera muestran un aviso; se cargan desde el propio juego.
- Al terminar la detección se avisa de cuántos juegos ha añadido ScummVM (también con el parche 0002).

---

## D-003 · Ajustes por juego y perfil recomendado 16:9 / 4:3 (inicio de M2)

**Fecha:** 3-dic-2026 · **Decide:** Claude, siguiendo el plan (A2 regla 3, A4, §5b), mientras el usuario prueba la 0.0.2 · **Estado:** vigente, pendiente de probar en dispositivo

**Decisión:**
- **Perfil recomendado** en la sección global `[scummvm]`, según la pantalla del dispositivo (ancho/alto ≥ 1,5 → 16:9):
  - 16:9 → `stretch_mode=fit` (juego entero con bandas). 4:3 → `stretch_mode=pixel-perfect`. **Cambiado en la 0.0.33:** 4:3 también usa `fit`. Con «píxel perfecto», un juego de 640×480 en la pantalla de abajo de la Thor (1240×1080) solo cabía a ×1 y se veía pequeño. «Píxel perfecto» sigue disponible por juego en Ajustes.
  - Siempre: `aspect_ratio=true`, `filtering=false`, `subtitles=true`.
  - `enable_unsupported_game_warning=false`: Hollywood Monsters entra sin el aviso de "en pruebas" (consecuencia de D-001).
  - `gui_return_to_launcher_at_exit=false` y `confirm_exit=false`: al salir del juego se vuelve a la ruleta.
- **Ajustes por juego** (X en la ruleta): Imagen (Original / Pantalla completa / Píxel perfecto / Forzar 4:3), Filtro (Nítido / Suave), Corregir proporción, Subtítulos, Voces y tres volúmenes. Cada uno empieza en **Recomendado**, que es no poner la clave en la sección del juego. «Restaurar» las quita todas.
- **Escritura segura del ini** (`EditorIni`): conserva orden y comentarios, y escribe en un temporal que luego renombra. Tiene pruebas unitarias.
- Solo se escribe **con ScummVM parado**, porque al cerrarse guarda su configuración y pisaría los cambios. Si hay un juego abierto en segundo plano, la pantalla de ajustes lo avisa y ofrece cerrarlo. El perfil global no se escribe hasta que existe el ini, que crea ScummVM en su primera ejecución.

**Pendiente de M2:** perfiles de mando por dispositivo (A4.2 y A4.3). Hace falta saber cómo llegan los botones de cada consola, así que se hace después de las pruebas en el Odin 2 Portal.

---

## D-002 · Pantalla principal en ruleta; detecta ScummVM y la ficha sale de la carpeta de juegos

**Fecha:** 3-dic-2026 · **Decide:** el usuario (diseño y opciones) · **Estado:** vigente

**Decisión:**
- **Ruleta:** al abrir la app sale una ruleta vertical de **títulos de texto**. A la derecha, la ficha del juego seleccionado: captura, año, compañía, género, idioma e historia. Si el selector se queda **1 s quieto**, se reproduce el **vídeo de vista previa** en bucle (sin sonido de momento: `VOLUMEN_VIDEO` en `VistaPreviaVideo.kt`).
- **Detección:** la hace **ScummVM** (`--add --recursive --path=<carpeta>`), con su base de MD5. El launcher lista los juegos de `scummvm.ini`: uno por juego y carpeta, preferentemente en español. Se lanza sola la primera vez y cada vez que aparece una carpeta nueva, y también a mano con «Buscar juegos» (Y). Necesita el parche `0001`.
- **Ficha y medios:** se leen **de la carpeta de juegos del dispositivo** (`gamelist.xml` y `snaps/`), no del APK. Se asocian por el **ID de ScummVM** (`sword1` → `snaps/sword1.mp4`), porque las rutas de `gamelist.xml` no coinciden con las carpetas actuales.
- **Acceso:** permiso **«Acceso a todos los archivos»** (`MANAGE_EXTERNAL_STORAGE`). ScummVM y la ruleta leen rutas normales; sin SAF.
- **Proceso aparte:** ScummVM corre en el proceso `:scummvm`. Al salir de un juego se vuelve a la ruleta, y si el motor mata su proceso el launcher no se cierra.

**Motivo:** lo pidió el usuario el 3-dic-2026. La detección de ScummVM es la única fiable con variantes e idiomas (ver `docs/COLECCION.md`). Además, leer los medios de la carpeta permite cambiarlos sin recompilar y deja el APK igual de grande.

**Consecuencias:**
- Se aparta del plan §1/A3 en un punto: la información (año, historia…) no va en `data/games.json` dentro del APK, sino que se lee de `gamelist.xml`. Si más adelante se quiere ficha propia, se puede añadir como segunda fuente.
- Con la colección actual (simulación con la detección real en Windows): **97 juegos** en la ruleta; **71 con ficha** y **69 con captura y vídeo**. Los 26 restantes (Hollywood Monsters, los Mortadelo, The Longest Journey, Elvira, Gobliins 2/3…) no tienen entrada en `gamelist.xml` ni ficheros en `snaps/`.
- Las versiones repetidas de un juego (Monkey Island PC/FM-Towns/Sega CD) salen como entradas distintas, con la plataforma en el título.
- Pendiente para A5: en la AYN Thor, llevar la ficha o el vídeo a la segunda pantalla.

---

## D-001 · El motor se fija a un commit de `master`, no al tag 2026.4.0

**Fecha:** 2-dic-2026 · **Decide:** el usuario · **Estado:** vigente

**Decisión:** el submódulo `scummvm/` y la build de `libscummvm.so` se fijan al commit de `master`:

```
9398bd8031dd8b0b000ca5e94264c913eab22358   (1-dic-2026, "NGI: Fix -Wenum-compare warning in Notebook")
```

Es el commit de la daily build `2026.4.1git35616-g9398bd8031d` con la que se probó la colección en Windows.

**Motivo:** Hollywood Monsters es obligatorio en la 0.1. El motor `hollywood` no está en el tag `v2026.4.0`, solo en `master`. La copia de la colección (*Spanish Windows first edition*) se detecta y arranca con ese commit. Ver `docs/COLECCION.md`, hallazgo 1.

**Consecuencias:**
- Ese commit va **3469 commits por delante** de `v2026.4.0` (lo incluye entero, `behind = 0`). Es código de desarrollo, no una versión estable. La batería de regresión de A7 pasa a ser **obligatoria antes de cada cambio de commit**, no solo antes de cada versión.
- El motor `hollywood` está marcado `ADGF_TESTING`: ScummVM muestra un aviso de "juego en pruebas" al arrancarlo. El launcher debe aceptarlo por su cuenta, sin enseñar la interfaz de ScummVM (principio 1).
- `tools/update_scummvm.md` debe explicar cómo elegir un commit de `master` sustituto: el de una daily que haya pasado la regresión en Windows, que es como se eligió este.
- Para la prueba en el PC se usa la daily guardada en `C:\Proyecto\herramientas\scummvm-daily\windows-x86-64-master-ed86657b\`. El commit fijado se identifica por la cadena de versión (`g9398bd8031d`), no por el nombre del zip.

**Cuándo se revisa:** al publicarse **ScummVM 2027.1.0** (versión trimestral prevista para enero de 2027). Si incluye el motor `hollywood` y la regresión pasa, se vuelve a fijar a un tag estable y esta decisión queda sustituida.

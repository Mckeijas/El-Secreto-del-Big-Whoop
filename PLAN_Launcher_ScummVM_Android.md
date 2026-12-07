# Plan de proyecto: Launcher a medida + ScummVM para Android

Nombre provisional de la APK: **"Big Whoop"**.
Interfaz **solo en español**. Dispositivos de prueba: **Odin 2 Portal, AYN Thor y Retroid Classic**. Pantallas **16:9 y 4:3 obligatorias**.
**Proyecto personal de fans, sin ánimo de lucro y sin distribución pública.** Firma de la APK personal. La APK no incluye ningún juego.

**Rutas de trabajo (PC):**
- Juegos para pruebas (fuera del repo, nunca se versionan): `C:\Proyecto\roms`
- Proyecto local (Android Studio + repo): `C:\Proyecto\Big Whoop`
- IDE: **Android Studio Rabbit 2** (el instalado en el PC). Los módulos que falten (NDK, CMake, SDK Platform) se instalan cuando haga falta.
- Inventario de la colección: `docs/COLECCION.md` (revisado el 2-dic-2026).

**Principios de producto (prioridad máxima):**
1. **Interfaz propia, más simple y clara que la de ScummVM.** Nada que se parezca al frontend de ScummVM: su lanzador y sus menús no se muestran al usuario.
2. **Cero configuración para empezar:** importas un juego o un pack, la APK los detecta, aplica la configuración recomendada para cada uno y los ejecuta. La configuración personalizada es opcional y está a un nivel por debajo.
3. **Información dentro de la APK** (sinopsis, año, estudio, saga, trucos, logros, perfiles recomendados). **Manuales, carátulas, marquees, fanart y mapas fuera de la APK:** se añaden después importándolos.
4. **Todo en español:** launcher, menú en juego, trucos y fichas. Los textos se guardan en recursos de Android (`strings.xml`) y no dentro del código, para no cerrar la puerta a otro idioma, pero solo se entrega `es`.
5. **16:9 y 4:3 de primera clase:** la imagen debe verse bien y bien optimizada en ambos formatos en los tres dispositivos de prueba (ver §5b). No es una opción secundaria: es criterio de aceptación de cada versión.
6. **Puerta abierta a aventuras gráficas modernas sin ScummVM** (ver §11). No se desarrolla ahora, pero la arquitectura no se cierra a ello.

---

## 0. Resumen ejecutivo

1. **Es viable**, porque ScummVM ya funciona en Android y no hay que portar motores. El trabajo real es: (a) compilar ScummVM como librería nativa, (b) construir un launcher propio alrededor, (c) resolver doble pantalla, mandos de consola y datos de cada juego.
2. **Decisión de arquitectura clave: fork mínimo.** No se reescribe la interfaz de ScummVM. Se mantiene upstream casi intacto y se añade una capa propia (launcher Kotlin) que lo controla por línea de comandos, por `scummvm.ini` y por un puñado de parches pequeños. Esto permite actualizar a cada nueva versión de ScummVM sin dolor (ScummVM publica ahora versión cada ~3 meses).
3. **Versión base:** commit de **`master` `9398bd8031dd`** (1-dic-2026), no el tag 2026.4.0, porque el motor de Hollywood Monsters solo está en `master` (decisión **D-001** en `docs/DECISIONES.md`). Se vuelve a un tag estable cuando salga 2027.1.0 con ese motor.
4. **Hollywood Monsters sí está soportado** por ScummVM (motor `hollywood`, ID `hollywood:hollywood`). Solo hay que añadirlo a la base de metadatos del launcher.
5. **Carátulas, manuales, mapas y fanart quedan fuera de la APK** y se importan después (ver A3 y §8). La información textual sí va dentro.
6. **Proyecto personal:** sin distribución pública, así que se simplifican firma, cuentas de desarrollador y obligaciones de publicación (ver §8).

---

## 1. Hechos verificados (a 29-nov-2026)

| Tema | Estado |
|---|---|
| Última estable | 2026.4.0 (11-oct-2026). Ritmo nuevo: una versión por trimestre |
| Hollywood Monsters | Motor `hollywood`. Soporta ediciones originales en español e italiano y sus demos; incluye subtítulos en inglés. Estado "Good" en la lista de compatibilidad de desarrollo. **Comprobado el 2-dic-2026:** el motor `hollywood` **no está en el tag 2026.4.0, solo en `master`**. Tu copia coincide con la entrada "Spanish Windows first edition" y **arranca con la daily build de `master`**. Ver `docs/COLECCION.md`, hallazgo 1 |
| Detección de la colección | 2-dic-2026, ScummVM 2026.4.0 Windows: 97 de 99 carpetas reconocidas (93 títulos distintos). Detalle en `docs/COLECCION.md` |
| Mortadelo y Filemón | Motor `alcachofa`. Solo versiones de **Windows**. Ver §3b para la lista de títulos y la versión recomendada |
| Otros títulos españoles recientes | Igor: Objective Uikokahonia, Alfred Pelrock (2026.3.0) |
| Audio Android | Desde 2026.3.0 usa la librería Oboe (menos latencia) |
| Compilación Android | Oficialmente: `./configure --host=android-arm64-v8a ...` y `make androiddistdebug`, pensado para Linux/Docker |
| Acceso a ficheros Android | ScummVM usa SAF (Storage Access Framework) desde la 2.7.0 |
| Verificación de desarrollador de Google | Desde el 30-sep-2026 obligatoria en Brasil, Indonesia, Singapur y Tailandia; global en 2027. Para uso personal, instalar por ADB/Android Studio sigue permitido |

---

## 2. Arquitectura recomendada

```
┌────────────────────────── APK (applicationId propio) ──────────────────────────┐
│  CAPA 1: Launcher (Kotlin + Jetpack Compose)                                   │
│   Biblioteca · Fichas · Ajustes · Guardados · Trucos · Logros · Panel 2ª pant. │
│          │ escribe scummvm.ini / lanza con argumentos / lee guardados          │
│  CAPA 2: Puente (Kotlin/Java + JNI mínimo)                                     │
│   Detección, lanzamiento, listado de partidas, config, eventos del motor       │
│          │                                                                     │
│  CAPA 3: ScummVM upstream (master 9398bd80) como libscummvm.so (arm64-v8a)     │
│   + carpeta /patches con parches pequeños y documentados                       │
└────────────────────────────────────────────────────────────────────────────────┘
```

**Por qué no un fork profundo:** cada cambio dentro del motor se convierte en trabajo de fusión en cada versión trimestral. Con parches pequeños y aislados, subir de versión es un `git rebase` y una batería de pruebas.

**Mecanismos de ScummVM que se reutilizan (a verificar en el código del tag en la Fase 0):**
- Detección de juegos con sus tablas internas: `--add --path=<carpeta> --recursive` y `--detect`. Devuelve ID, idioma, plataforma y variante. **No reimplementar la detección**.
- Listado y carga de partidas: `--list-saves=<target>` y `--save-slot=<n>`.
- Configuración por juego en `scummvm.ini` (gráficos, filtro, shader, idioma, subtítulos, volúmenes, driver de música, keymaps).
- `--config=<ruta>` para aislar la configuración del launcher.

**Decisión de build (resolver en la Fase 0 con prueba de concepto, criterio go/no-go):**
- **Opción A (recomendada):** compilar `libscummvm.so` en Linux/WSL2/Docker con el toolchain oficial, y consumirla en tu proyecto Android Studio como librería prebuilt, junto con las clases Java de glue de ScummVM. El proyecto Android Studio queda limpio y controlado por ti.
- **Opción B:** extender el proyecto Gradle que genera `make androiddist*` y añadir el launcher como módulo. Menos limpia, pero más cercana a upstream.
- ABI: **solo arm64-v8a** (Odin 2/3, Portal, Retroid, Thor y móviles actuales son arm64). Reduce mucho el tamaño.
- Motores: **todos** (quieres poder importar "cualquier juego soportado"). Aviso: los motores 3D (Grim Fandango, Myst III, Blade Runner, Stark, etc.) exigirán más al hardware en gama baja.

---

## 3. Análisis de tu gamelist.xml

- Formato tipo **EmulationStation/ES-DE** con campos: `path`, `name`, `desc`, `image`, `video`, `marquee`, `fanart`, `manual`, `map`, `releasedate`, `developer`, `publisher`, `genre`, `lang`, `rating`, `favorite`, `playcount`, `lastplayed`, `gametime`, `md5`.
- Unos **75 títulos únicos** tras deduplicar (hay copias, `.zip`, entradas `_Maniac_Mansion_2`, `- copia`, etc.).
- **Entradas que no son juegos** y deben ignorarse: `0sistema` (presentación), guías `.7z/.rar` ("claves", "Patch"), `_Guias para pasarte un juego`.
- Varias entradas llevan `<core>scummvm_old</core>` (Future Wars, Lure of the Temptress, Toonstruck, I Have No Mouth, Simon the Sorcerer 2, EcoQuest disco) y otras `scummvm_nuevo` (Grim Fandango, Blade Runner). Usabas núcleos distintos de RetroArch por compatibilidad. **Esos 8 títulos pasan a ser la lista de regresión prioritaria** con la versión unificada.
- Los `.scummvm` son ficheros de lanzamiento del frontend, no datos del juego. El launcher importará **carpetas de juego**, no esos ficheros.
- Se **migran** `favorite`, `playcount`, `lastplayed`, `gametime` como importación opcional de estadísticas.
- Contenido para adultos (Leisure Suit Larry, Fascination, Geisha): etiqueta de edad y opción de ocultar en la biblioteca.
- Estructura de metadatos propia del launcher: clave por **ID de ScummVM + variante/idioma**, no por nombre de carpeta.

---

## 3b. ⭐ Juegos a incluir que NO están en tu gamelist.xml (recordatorio)

Estos dos grupos hay que añadirlos a `data/games.json`, a `data/profiles/` y al lote de pruebas. Van marcados como **obligatorios** en la versión 0.1.

### Hollywood Monsters (Pendulo Studios, 1997)
- **Motor:** `hollywood` · **ID:** `hollywood:hollywood` · **Estado:** "Good".
- **Versión que usar:** la **edición original en español** (PC/Windows). También se soporta la italiana y las demos. Incluye subtítulos en inglés.
- **Comprobado (2-dic-2026):** no está en el tag 2026.4.0. Se usa el commit de `master` `9398bd8031dd`, con el que tu copia arranca (decisión D-001).
- Los datos del juego los pones tú en `...\Roms\Hollywood_Monsters`.

### Mortadelo y Filemón (Alcachofa Soft)
- **Motor:** `alcachofa` · **Solo versiones de Windows.** Estado de "Dos vaqueros chapuceros" (`alcachofa:vaqueros`): "Good", con algunos vídeos que pueden no reproducirse aún.
- **Títulos soportados en 2026.4.0 (9):**
  1. Una Aventura de Cine, **Edición Original**
  2. Dos vaqueros chapuceros
  3. Terror, Espanto y Pavor
  4. La Sexta Secta
  5. Operación Moscú
  6. El Escarabajo de Cleopatra
  7. La Banda de Corvino
  8. Balones y Patadones
  9. Mamelucos a la Romana
- **Anteriores:** "Una Aventura de Cine, **Edición Especial**" (desde 2026.1.0), con variante de CD español más antigua y variante rusa (2026.2.0).
- **Versión recomendada para empezar la 0.1:** *Una Aventura de Cine*, en la edición que tengas (Original o Especial, ambas soportadas). Es el título con más historial en el motor.
- **Pendiente de ti:** dime qué títulos de Mortadelo tienes y en qué formato (CD, GOG/Steam, carpeta instalada) para dejar el perfil exacto.
- Importante para el launcher: son juegos de Windows con vídeos, así que el perfil recomendado debe priorizar vídeo estable y se prueba en el lote de regresión.

---

## 4. Estructura del repositorio (carpeta local en tu PC)

Raíz del proyecto: `C:\Proyecto\Big Whoop`
Juegos de trabajo (hermana, **fuera** del repo): `C:\Proyecto\roms`

```
Big Whoop/
├─ app/                      # Android Studio: módulo app (launcher)
├─ core-bridge/              # módulo: puente a ScummVM, parseo de ini, comandos
├─ core-metadata/            # módulo: base de datos de juegos, scraper, caché
├─ core-input/               # módulo: perfiles de control por dispositivo
├─ core-display/             # módulo: gestión de pantallas (doble pantalla)
├─ scummvm/                  # submódulo git: upstream, fijado a un tag
├─ patches/                  # parches sobre ScummVM, numerados y documentados
├─ tools/
│   ├─ build_scummvm_android.sh      # build en WSL2/Docker → libscummvm.so
│   ├─ update_scummvm.md             # procedimiento de subida de versión
│   └─ gen_metadata.py               # genera games.json a partir de tu gamelist.xml
├─ data/                     # INFORMACIÓN que va dentro de la APK
│   ├─ games.json            # ID ScummVM → sinopsis, año, estudio, saga, idiomas
│   ├─ profiles/             # configuración recomendada por juego
│   ├─ cheats/               # trucos por juego
│   └─ achievements/         # definiciones de logros por juego
│   (NO van aquí: carátulas, manuales, mapas, fanart → se importan en el dispositivo)
├─ docs/  (PLAN.md, DECISIONES.md, COMPATIBILIDAD.md, CHANGELOG.md)
└─ release/ (keystore NO se versiona; guía de firma)
```

Reglas: la **keystore nunca entra en git**; copia de seguridad en dos sitios. Perder la keystore impide actualizar la app sobre la instalada (habría que desinstalar y perder partidas), así que haz copia desde el primer día. La carpeta `Roms` tampoco se versiona: añadir `Roms/` y `*.keystore` a `.gitignore`.

**Aviso de rutas:** `Big Whoop` tiene un espacio. La compilación de ScummVM con `configure`/`make` puede fallar con espacios en la ruta. Por eso **la compilación del motor se hace en una copia dentro del sistema Linux** (por ejemplo `~/build/scummvm` en WSL2) y el script deja el `.so` resultante en `Big Whoop\app\src\main\jniLibs\arm64-v8a\`. Android Studio trabaja directamente en `C:\Proyecto\Big Whoop`.
**Estado (2-dic-2026):** proyecto Gradle creado con los módulos `app` (launcher, `com.bigwhoop.launcher`) y `scummvm-glue` (Java de ScummVM, paquete `org.scummvm.scummvm`). El script solo produce `.so` y datos; **el APK se compila en Android Studio** (`tools/ANDROID_STUDIO.md`).
**WSL2:** instalado el 2-dic-2026; falta reiniciar y crear el usuario de Ubuntu (ver `tools/PRIMERA_COMPILACION.md`). **Git no está instalado en Windows**: se usa el de Ubuntu, o se instala Git for Windows si Android Studio lo necesita.

---

## 5. Agentes: misión, entregables y criterios de aceptación

**Reglas comunes a todos los agentes**
1. Trabajan sobre el repo anterior; cada entrega es un commit o PR con descripción y cómo probarlo.
2. Prohibido modificar `scummvm/` directamente: todo cambio al motor va como parche en `patches/NNNN-nombre.patch` con motivo, y se intenta que sea lo más pequeño posible.
3. Prohibido incluir en el repo o en la APK juegos, ROMs MT-32, carátulas, manuales o textos copiados de terceros.
4. Cada agente deja actualizado `docs/COMPATIBILIDAD.md` con lo que ha probado y en qué dispositivo.
5. Si algo contradice este plan, lo anota en `docs/DECISIONES.md` y pregunta; no improvisa.

### A0 · Arquitecto / Coordinador
- **Misión:** mantener la visión, decidir interfaces entre módulos, revisar PRs, controlar versiones.
- **Entregables:** `docs/DECISIONES.md`, definición de interfaces (`GameRepository`, `ScummVMController`, `DisplayManager`, `InputProfile`), calendario de hitos.
- **Aceptación:** ningún módulo depende de otro fuera de las interfaces acordadas.

### A1 · Build y motor (NDK / ScummVM)
- **Misión:** compilar ScummVM (commit de `master` fijado en D-001) para arm64-v8a y mantener la cadena de actualización.
- **Tareas:**
  1. Clonar `https://github.com/scummvm/scummvm` y fijar el commit `9398bd8031dd8b0b000ca5e94264c913eab22358` (D-001).
  2. Preparar entorno (WSL2 + Docker del buildbot oficial, o Ubuntu) y script `build_scummvm_android.sh`.
  3. **Prueba de concepto:** `libscummvm.so` + glue Java dentro de un proyecto Android Studio vacío, arrancando un juego freeware (p. ej. Beneath a Steel Sky) por argumentos.
  4. ~~Confirmar Hollywood Monsters y Mortadelo~~: hecho el 2-dic-2026 en Windows (ver `docs/COLECCION.md`). Falta repetirlo en Android con la `.so` compilada.
  5. Documentar `update_scummvm.md` (subir de versión en menos de un día).
- **Aceptación:** APK de prueba arranca un juego; `build` reproducible con un solo comando; tamaño y tiempos anotados.
- **Riesgo clave:** acoplamiento de los nombres JNI (`org.scummvm.scummvm`). Mantener ese paquete para las clases de glue; el `applicationId` de la app sí es propio.

### A2 · Launcher UI (Kotlin + Compose)
- **Misión:** interfaz propia, **más sencilla y clara que la de ScummVM**, sin ningún parecido con su frontend, y navegable con mando.
- **Reglas de diseño:**
  1. **Un solo flujo principal:** Biblioteca → Ficha → **Jugar**. Máximo 3 pulsaciones desde abrir la app hasta estar jugando.
  2. **Primera vez:** pantalla de bienvenida con un único botón "Importar juegos". Tras importar, la biblioteca ya está lista, con configuración recomendada aplicada.
  2b. **Idioma: solo español.** Todos los textos en `strings.xml` (`values-es`). Sin selector de idioma de la interfaz.
  3. **Dos niveles de ajustes:** (a) "Recomendado" (por defecto, sin tocar nada) y (b) "Personalizado" por juego, con pocas opciones en lenguaje llano (Imagen: nítida/suave/retro; Sonido; Idioma; Controles). Las opciones técnicas de ScummVM quedan en un apartado "Avanzado" oculto.
  4. **Nunca se muestra la interfaz de ScummVM** (lista de juegos, "Add game", pestañas de opciones). El menú en juego es propio (Guardar, Cargar, Opciones, Salir); evaluar parche o interceptación del menú global del motor para sustituirlo.
  5. Textos cortos, iconos grandes, un único color de acento, tema oscuro; foco visible para D-pad.
- **Pantallas:** Biblioteca (cuadrícula con favoritos y "continuar jugando" arriba; filtros mínimos: saga, estudio, idioma), Ficha de juego (carátula si existe o arte por defecto, sinopsis, año, estudio, botones Jugar / Partidas / Ajustes / Trucos / Logros), Importar, Ajustes globales.
- **Requisitos:** navegación completa con D-pad y botones; texto legible en pantallas de 4–8"; funciona sin red.
- **Aceptación:** usable sin tocar la pantalla; una persona que no conoce ScummVM importa un juego y lo juega sin ayuda; verificado en Odin 2 Portal, Retroid Classic y AYN Thor.

### A3 · Importación y detección (SAF + metadatos)
- **Misión:** importar carpetas de juegos del usuario y reconocerlos.
- **Tareas:**
  1. Selector SAF de carpeta raíz con permisos persistentes; soporte de tarjeta SD.
  2. Llamada a detección de ScummVM sobre subcarpetas; resultado → registro en la base de datos del launcher con ID, idioma, plataforma, variante.
  3. Casos especiales: juegos de varios CDs, versiones "CD" vs "disquete", `.zip` (avisar si el motor no lee zips para ese juego), carpetas duplicadas.
  4. Reconocer y **descartar** ficheros no-juego (guías, parches).
  5. **Ficha de información dentro de la APK** (`data/games.json`): sinopsis, año, estudio, saga, género, idiomas. Se puede partir de los textos de tu `gamelist.xml` para uso personal.
  6. **Perfil recomendado por juego** (`data/profiles/`): filtro de imagen, relación de aspecto, driver de música, idioma preferido, modo táctil o de mando. Se aplica automáticamente al importar.
  7. **Importación de pack:** apuntar a una carpeta (p. ej. tu carpeta `Roms`) importa todos los juegos de una vez, con progreso y resumen final ("X reconocidos, Y con aviso, Z no reconocidos").
  8. **Importación posterior de recursos externos** (carátulas, marquees, fanart, manuales, mapas): desde una carpeta o desde la estructura de tu `gamelist.xml`; se copian a almacenamiento privado de la app y se asocian por ID de juego. Hasta entonces la ficha usa arte por defecto. El recurso es siempre opcional.
  9. Importador opcional del `gamelist.xml` para favoritos, veces jugado y tiempo de juego.
- **Colección real:** se lee la carpeta `...\Roms` cuando haya acceso a tu PC (la semana próxima); hasta entonces se trabaja con el `gamelist.xml` y los juegos freeware para la prueba de concepto.
- **Aceptación:** con tu colección real, el 100 % de los juegos soportados se reconocen, arrancan con el perfil recomendado y los no reconocidos se listan con motivo. Importar recursos después no altera partidas ni ajustes.

### A4 · Ajustes, audio/vídeo y control
- **Misión:** opciones por juego y perfiles de mando.
- **Tareas:**
  1. Editor de `scummvm.ini` por juego: filtro, escalado, relación de aspecto, shaders, idioma, subtítulos/voz, volúmenes, driver de música, soundfont.
  2. Perfiles de control: táctil (directo / touchpad), mando (stick = ratón con curva de velocidad y zona muerta; A/B = clic izq/der; gatillos = inventario/saltar escena; Start = menú) y teclado.
  3. Plantillas preconfiguradas por dispositivo, en este orden: **Odin 2 Portal, AYN Thor, Retroid Classic**. Después, si hace falta: móvil y tablet.
  3b. **Perfiles de imagen 16:9 y 4:3** por dispositivo y por juego (ver §5b).
  4. Mejoras de imagen y audio **dentro de lo que ofrece ScummVM** (shaders de escalado, filtros, Oboe). Audio MIDI: permitir soundfonts del usuario; si se incluye uno, solo con licencia redistribuible revisada.
- **Aceptación:** cambiar una opción en el launcher se refleja en el juego sin editar ficheros a mano; "restaurar valores" funciona.
- **Nota legal:** el emulador MT-32 necesita ROMs que no se pueden redistribuir; solo "añadir ROM propia".

### A5 · Doble pantalla
- **Misión:** detectar y usar una segunda pantalla (integrada como la Thor o externa).
- **Diseño:**
  - Autodetección con `DisplayManager` (lista de displays, tamaño, tipo).
  - Modos: (1) Juego en pantalla A, launcher/panel en B; (2) Juego en B; (3) pantalla única.
  - El "panel secundario" puede mostrar: controles táctiles, inventario/notas, mapa, manual del juego, guía/trucos, lista de partidas.
  - Ajuste "intercambiar orden de pantallas" y "recordar por dispositivo".
  - Reacción a conectar/desconectar una pantalla en caliente sin cerrar el juego.
- **Aceptación:** probado en AYN Thor real y con monitor externo por USB-C/HDMI; no se pierde el estado del juego al reconectar.
- **Riesgo:** el motor renderiza sobre una sola superficie; hay que mantener el juego en una Activity y el panel en una segunda Activity o `Presentation`. Resolver con una prueba de concepto antes de diseñar el panel.

### A6 · Guardados, trucos y logros
- **Guardados:** listar partidas por juego (con `--list-saves`), cargar directo a una ranura (`--save-slot`), borrar, copia de seguridad y exportación. Las partidas se guardan con el mecanismo de ScummVM; el launcher solo las muestra y lanza.
- **Trucos:** una ficha por juego con texto **original** (redactado por el proyecto): ayudas, orden de puzles, claves y códigos. Tus guías locales (Lost in Time, Larry 1, etc.) pueden usarse en tu copia personal, pero no redistribuirse sin permiso.
- **Logros:** sistema por niveles, de menor a mayor esfuerzo.
  1. Logros que el propio motor ya exponga (comprobar qué motores de tu lista lo hacen).
  2. Logros de "hitos" del launcher (primer inicio, juego completado, horas jugadas).
  3. Logros por juego leyendo estado/flags del motor mediante parche (alto coste por juego; hacer solo para unos pocos títulos emblemáticos).
- **Aceptación:** guardar/cargar desde el launcher funciona en todos los motores de tu lista; los logros de nivel 1 y 2 funcionan sin tocar el motor.

### A7 · QA y dispositivos
- **Matriz de pruebas (fija):** **Odin 2 Portal, AYN Thor y Retroid Classic.** Cada versión se prueba en los tres, en 16:9 y en 4:3 (ver §5b). Móvil y tablet quedan fuera hasta nueva orden.
- **Lote mínimo por versión:** 1 juego por motor (SCUMM, SCI/AGI, Sword1/2, Sky, Kyra, Gob, SAGA, Tinsel, Toon, Touché, Drascula, Hollywood, Groovie, Myst, Blade Runner, Grim, Access, Lure, Cine, Queen, Sherlock, Tony…), más los 8 de regresión del §3 y los dos juegos nuevos del §3b (Hollywood Monsters y Mortadelo y Filemón).
- **Rendimiento:** FPS y latencia de audio en los 3D; consumo de batería en 30 min.
- **Aceptación:** `docs/COMPATIBILIDAD.md` con tabla Juego × Dispositivo × Estado antes de cada release.

### A8 · Release, firma y legal
- **Firma personal:** una keystore propia, la misma en todas las versiones, `apksigner`, `versionCode` creciente. Sin cuenta de desarrollador ni publicación. **Para qué sirve:** que cada APK nueva se instale encima de la anterior solo subiendo `versionCode`/`versionName`, sin desinstalar y sin perder partidas ni ajustes.
- **Instalación:** por Android Studio o ADB a tus dispositivos (la verificación de desarrolladores de Google permite ADB). Si algún día la instalas por sideload en un dispositivo de uso general y se te bloquea, se revisa entonces.
- **Actualizaciones:** compilar y reinstalar sobre la anterior; se comprueba que las partidas y ajustes se conservan.
- **Legal:** ver §8.
- **Aceptación:** checklist de versión: instalar desde cero y actualizar desde la anterior sin perder partidas.

---

## 5b. Dispositivos de prueba y relaciones de aspecto (16:9 y 4:3)

**Dispositivos:** Odin 2 Portal, AYN Thor (doble pantalla) y Retroid Classic. **La Thor está confirmada como dispositivo de prueba** y es la referencia obligatoria para todo lo de doble pantalla (A5) y para las opciones de cada juego en la segunda pantalla.
**Supuesto de trabajo:** el Odin 2 Portal y la pantalla principal de la Thor son 16:9, y la Retroid Classic es 4:3. Se confirma midiendo resolución y relación real de cada pantalla al recibir los dispositivos (no se da por buena ninguna cifra sin medirla).

**Problema de fondo:** casi todos los juegos de la colección son de origen 4:3 (resoluciones como 320×200 o 640×480). Hay que decidir cómo ocupan una pantalla 16:9 y cómo se ven en una 4:3.

**Estrategias de imagen que ofrece el launcher** (el usuario ve nombres sencillos; por dentro son opciones de ScummVM):

| Nombre en el launcher | Qué hace | Cuándo es el recomendado |
|---|---|---|
| Original | Mantiene 4:3 con barras laterales en 16:9 | Por defecto en 16:9 |
| Pantalla completa | Estira a todo el panel | Opción para quien no quiera barras |
| Ampliar | Recorta bordes para llenar la pantalla | Solo juegos donde no se pierda información |
| Píxel perfecto | Escalado entero, sin distorsión | Retroid Classic, juegos de baja resolución |
| Suave / Nítido / Retro | Filtros de escalado y shaders | Según juego y gusto |

- **Corrección de aspecto de 320×200:** esos juegos se pensaron para verse en 4:3 y no en 16:10; se activa la corrección de aspecto por defecto.
- **Perfil por combinación dispositivo × juego:** cada juego tiene un perfil recomendado para pantalla 16:9 y otro para 4:3. Se aplican solos según la pantalla detectada.
- **Controles en pantalla** (si los hay) no deben tapar la imagen en 4:3, que ya tiene poco margen.
- **Barras laterales en 16:9:** opción de usarlas para mostrar un fondo propio o información (A5, panel secundario) sin recortar el juego.
- **Thor:** dos pantallas de proporciones distintas; la elección de proporción es independiente para cada pantalla.
- **Aceptación:** captura de pantalla de cada juego del lote mínimo en cada dispositivo y formato, archivada en `docs/COMPATIBILIDAD.md`. Sin deformaciones, sin recortes accidentales, texto legible.

---

## 6. Hitos y versiones

| Hito | Versión | Contenido | Agentes |
|---|---|---|---|
| M0 | — | Prueba de concepto: libscummvm.so dentro de Android Studio, lanza un juego | A1 |
| M1 | 0.1 | Importar carpeta, detectar, listar y lanzar. **Incluye Hollywood Monsters y Mortadelo y Filemón** *(3-dic-2026: hecho con la ruleta, D-002; pendiente de probar en dispositivo)* | A1, A2, A3 |
| M2 | 0.2 | Fichas con metadatos, ajustes por juego, perfiles de mando. *(3-dic-2026: fichas (D-002), ajustes por juego y perfil 16:9/4:3 (D-003) hechos sin probar; faltan los perfiles de mando)* | A2, A3, A4 |
| M3 | 0.3 | Guardados desde el launcher, favoritos, recientes *(3-dic-2026: hecho sin probar en la 0.0.4 (D-004, parche 0002))* | A6 |
| M4 | 0.4 | Doble pantalla (autodetección + orden) *(3-dic-2026: prueba de concepto en la 0.0.5 (D-005), sin probar; necesita la Thor)* | A5 |
| M5 | 0.5 | Trucos y logros (niveles 1 y 2), mejoras de imagen/audio *(5-dic-2026: logros parados indefinidamente, ver D-012. El nivel 1 no sirve para esta colección: ningún motor de sus juegos da logros propios, solo AGS, Wintermute, Nancy, Twine y otros que no tiene)* | A4, A6 |
| M6 | 1.0 | Pruebas completas en la matriz de dispositivos, firma e instalación en los tres dispositivos | A7, A8 |
| Mantenimiento | 1.x | Subida a cada nueva versión de ScummVM (trimestral) | A1, A7 |

Si hay que recortar alcance: primero se aplaza el nivel 3 de logros, luego mejoras gráficas extra, nunca guardados ni doble pantalla.

---

## 7. Riesgos principales

| Riesgo | Impacto | Mitigación |
|---|---|---|
| Acoplamiento JNI/Activity de ScummVM | Alto | Prueba de concepto M0 con go/no-go; mantener paquete `org.scummvm.scummvm` en el glue |
| Doble pantalla con una sola superficie de render | Alto | Prueba de concepto en Thor antes de diseñar el panel |
| Subir de versión rompe parches | Medio | Parches mínimos, `update_scummvm.md`, batería de regresión |
| Juegos 3D lentos en gama baja | Medio | Perfiles por dispositivo, aviso en la ficha del juego |
| Rutas con espacios rompen la compilación del motor | Medio | Compilar en `~/build` dentro de WSL2 y copiar el `.so` (ver §4) |
| Sustituir el menú de ScummVM por uno propio | Medio | Parche pequeño y aislado; alternativa: ocultar y reducir el menú original |
| Pérdida de keystore | Alto | Copia en dos sitios desde el primer día; sin ella no se puede actualizar sobre la instalada |
| Importar recursos externos mal asociados a un juego | Bajo | Asociar por ID de ScummVM y mostrar vista previa antes de confirmar |

---

## 8. Legal y uso (resumen práctico, no es asesoramiento jurídico)

Al ser un **proyecto personal sin distribución**, la mayoría de las obligaciones de publicación no se activan. Se mantienen unas reglas de higiene para que, si algún día cambia, no haya que rehacer nada:

1. **ScummVM es software libre bajo GPL.** Usarlo y modificarlo en privado es libre. La obligación de ofrecer el código aparece **solo si compartes la APK** con otras personas. Mantén los parches ordenados en `patches/` y no borres avisos de licencia.
2. **No compartir la APK ni los datos** (ni juegos, ni textos de terceros, ni recursos importados) fuera de tus dispositivos. Si algún día se comparte, habría que: sustituir los textos copiados por textos propios, revisar la marca, y cumplir la GPL.
3. **Sin juegos en la APK:** correcto. Los juegos van en `...\Roms` y se importan en el dispositivo.
4. **Información dentro de la APK:** sinopsis, datos y trucos pueden partir de tu `gamelist.xml` y tus guías, para uso personal. Se guardan en `data/` separados del código para poder reemplazarlos con facilidad.
5. **Manuales, carátulas, marquees, fanart, mapas y vídeos:** fuera de la APK y fuera del repo; se importan después en el dispositivo (A3, punto 8).
6. **MT-32 y soundfonts:** no se incluyen. Si usas ROMs MT-32 o un soundfont, se añaden como recursos importados.
7. **Contenido adulto (Larry, Fascination, Geisha):** opción de ocultarlos en la biblioteca.

---

## 9. Fase 0: comandos iniciales para tu PC

> **Actualizado el 2-dic-2026:** la compilación ya no se hace a mano. Se usa la imagen Docker oficial del buildbot (`scummvm/dockerized-workers:android`, con NDK 23.2 y todas las librerías) mediante `tools/preparar_wsl.sh` y `tools/build_scummvm_android.sh`. Los pasos están en `tools/PRIMERA_COMPILACION.md`. Lo que sigue en esta sección se conserva como referencia.

**Paso 1: repo del proyecto (en Windows, Git Bash o WSL2):**

```bash
cd "/mnt/c/Proyecto/Big Whoop"     # en WSL2
git init
printf "Roms/\n*.keystore\n*.jks\nbuild/\n.gradle/\nlocal.properties\n" > .gitignore
```

**Paso 2: copia del motor para compilar, en el sistema Linux (sin espacios en la ruta):**

```bash
mkdir -p ~/build && cd ~/build
git clone https://github.com/scummvm/scummvm.git
cd scummvm
git checkout 9398bd8031dd8b0b000ca5e94264c913eab22358    # commit fijado (D-001)
```

Después, seguir la guía oficial "Compiling ScummVM/Android" (wiki.scummvm.org) con Docker, con `--host=android-arm64-v8a`, y copiar el resultado a `Big Whoop\app\src\main\jniLibs\arm64-v8a\libscummvm.so`. El script `tools/build_scummvm_android.sh` automatizará estos pasos.

Cuando A1 confirme que compila, el motor se añade al repo como submódulo fijado a ese commit (`scummvm/`) y los parches viven en `patches/`.

---

## 10. Decisiones que necesito de ti

Resueltas: distribución (ninguna, uso personal), firma (personal), carátulas y manuales (fuera, se importan después), ubicación del proyecto y de las ROMs, **nombre provisional (Big Whoop)**, **idioma (solo español)**, **dispositivos de prueba (Odin 2 Portal, AYN Thor, Retroid Classic)** y **formatos 16:9 y 4:3 obligatorios**.

También resueltas (2-dic-2026): rutas (`C:\Proyecto\roms` y `C:\Proyecto\Big Whoop`), IDE (Android Studio Rabbit 2), firma (solo para actualizar sobre la instalada) y la Thor confirmada para pruebas de doble pantalla.

Pendientes:
1. **Lectura de la colección real:** hecha el 2-dic-2026 con detección real (2026.4.0 y `master`), ver `docs/COLECCION.md`. Solo queda confirmar jugando el idioma de los juegos de Sierra traducidos por fans.
2. **Nombre definitivo** (Big Whoop es provisional).
3. **Prioridad para la versión 0.1:** propuesta de lote: Beneath a Steel Sky, Monkey Island 1, Day of the Tentacle, Broken Sword 1, King's Quest 6, **Hollywood Monsters** y **Mortadelo y Filemón: Una Aventura de Cine** (un motor distinto cada uno). ¿Lo ajustamos?
3b. **Mortadelo y Filemón:** resuelto. Tienes Una Aventura de Cine (Edición Especial), Balones y Patadones, Mamelucos a la Romana y Operación Moscú (la carpeta "La Sexta Secta" solo trae esa primera parte y necesita un arreglo de carpetas), todos instalados de Windows. *El Sulfato Atómico* también está en la carpeta, pero no es del motor `alcachofa` (ver `docs/COLECCION.md`).
3c. **Versión del motor:** resuelto el 2-dic-2026. Commit de `master` `9398bd8031dd` (D-001), revisable con 2027.1.0.
4. **Menú en juego:** ¿te vale que el menú de ScummVM se sustituya por uno propio (Guardar / Cargar / Opciones / Salir)? Es lo que mejor cumple tu requisito de interfaz propia, pero exige un parche y es el punto más delicado al actualizar ScummVM.
5. ¿Con qué dispositivo de los tres empezamos las pruebas de la prueba de concepto (M0)? Propuesta: **Odin 2 Portal** (16:9, un solo panel, el más sencillo) y luego Retroid Classic (4:3) y por último la Thor (doble pantalla).

---

## 11. Puerta abierta: aventuras gráficas modernas que no usan ScummVM

**Estado:** fuera del alcance actual. Se estudiará su viabilidad cuando la versión 1.0 esté estable. Lo único que se hace ahora es **no cerrar la puerta** en el diseño:

1. **Modelo de datos neutral:** cada juego tiene un campo `engine` (`scummvm` hoy; en el futuro otros valores). La ficha, los guardados, los trucos y los logros no dependen del motor.
2. **Interfaz de lanzamiento:** `GameRunner` con una implementación actual, `ScummVMRunner`, y espacio para otras. El launcher llama a `GameRunner`, nunca directamente a ScummVM desde la interfaz.
3. **Perfiles por tipo de ejecución,** no solo por juego de ScummVM.

**Preguntas que habrá que responder antes de decidir (estudio de viabilidad futuro):**
- ¿El juego tiene versión **nativa de Android** que se pueda lanzar desde el launcher, o solo Windows?
- Si es solo Windows: ¿hay un motor libre que lo ejecute o una capa de compatibilidad estable en las tres consolas? Es mucho más pesado y menos fiable que ScummVM.
- ¿Se pueden **guardar y cargar partidas** desde fuera del juego? ¿Cómo se hace el mapeo de controles?
- ¿Cómo se integra la **doble pantalla** y el formato 16:9/4:3?
- Licencia y uso personal: quién aporta los ficheros y cómo se importan.

**Candidatos probables (Sierra y estilo Larry).** Primero hay que separar lo que *ya* cubre ScummVM de lo que no:

| Ya soportado por ScummVM (no cuenta como "fuera de ScummVM") | Estado en la lista de compatibilidad de desarrollo |
|---|---|
| Leisure Suit Larry 7: Love for Sail! | Excelente |
| King's Quest VII | Bueno |
| Quest for Glory IV | Excelente |
| Space Quest 6 | Bueno |
| Phantasmagoria y Phantasmagoria 2 | Bueno / Excelente |
| Torin's Passage | Excelente |
| Police Quest IV y Police Quest: SWAT | Bueno |
| Freddy Pharkas: Frontier Pharmacist | Excelente |

| Candidatos reales fuera de ScummVM | Nota |
|---|---|
| Gabriel Knight 3 | No figura en la lista de ScummVM (juego 3D) |
| King's Quest VIII: Mask of Eternity | No figura (juego 3D) |
| Quest for Glory V | No figura (juego 3D) |
| Leisure Suit Larry: Reloaded, Wet Dreams Don't Dry, Box Office Bust, Magna Cum Laude | Juegos modernos de Windows; no son del motor SCI. Comprobar versión y plataforma antes de valorar |

Nota: "Leisure Suit Larry 4" no existe como juego (la saga salta de la 3 a la 5), así que no hay nada que añadir ahí.

**Regla:** antes de tratar un juego como "no ScummVM" se comprueba en la lista de compatibilidad de la versión fijada del motor. Si aparece, entra por el camino normal y no hace falta nada de lo de esta sección.

**Condición para abrir el estudio:** 1.0 estable en los tres dispositivos y una lista concreta de juegos que quieras añadir. Mientras tanto, cualquier idea se anota en `docs/IDEAS.md`.

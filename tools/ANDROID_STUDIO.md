# Compilar Big Whoop en Android Studio

El proyecto **ya está creado**: no hace falta *New Project*. Solo hay que abrir la carpeta.

## Qué hay en el proyecto

| Parte | Qué es | Quién lo genera |
|---|---|---|
| `app/` | Launcher propio (Kotlin + Compose): ruleta de juegos con ficha, captura y vídeo (D-002) | Se edita a mano |
| `app/src/main/jniLibs/arm64-v8a/` | `libscummvm.so` y `libloader.so` (el motor) | `tools/build_scummvm_android.sh` |
| `scummvm-glue/` | Código Java de ScummVM para Android, sus recursos y datos (temas, datos de motores, shaders) | `tools/build_scummvm_android.sh` (salvo `build.gradle.kts`, `AndroidManifest.xml` y `consumer-rules.pro`) |
| `settings.gradle.kts`, `build.gradle.kts`, `gradle/` | Configuración de Gradle (AGP 9.5.2, Gradle 9.7.1, compileSdk 37, como ScummVM) | Se edita a mano |

Si cambias de versión de ScummVM, primero ejecuta el script (WSL) y después sincroniza en Android Studio.

## Primera vez

1. **Abrir:** Android Studio → *File → Open…* → elige la carpeta `C:\Proyecto\Big Whoop` → *OK*. Si pregunta si confías en el proyecto, *Trust Project*.
2. **Sincronizar:** Android Studio ejecuta *Gradle Sync* solo (barra de abajo). La primera vez descarga Gradle 9.7.1 y las librerías; tarda unos minutos.
3. **Si pide instalar algo**, acéptalo. Lo normal es:
   - **Android SDK Platform 37** (*Android 17*): *Tools → SDK Manager → SDK Platforms*.
   - **JDK:** usa el que trae Android Studio. *File → Settings → Build, Execution, Deployment → Build Tools → Gradle → Gradle JDK* = *jbr-21* (o el *Embedded JDK*).
   - No hace falta NDK ni CMake: el motor ya viene compilado.
4. **Aviso de Git:** si Android Studio dice que no encuentra Git, puedes ignorarlo de momento. No hace falta para compilar.

## Compilar e instalar en el dispositivo

1. En el dispositivo: *Ajustes → Acerca del dispositivo* → pulsar 7 veces en *Número de compilación* → *Opciones de desarrollador → Depuración USB* activada.
2. Conéctalo por USB y acepta el aviso de depuración en la pantalla del dispositivo.
3. Arriba en Android Studio: configuración **app**, elige el dispositivo y pulsa **Run ▶** (Mayús+F10). Compila, instala y abre la app.
   - Sin cable: *Build → Generate App Bundles or APKs → Generate APKs*. Después cópialo al dispositivo e instálalo.
   - **Nombre del APK:** `BigWhoop-<versión>.apk`, por ejemplo `BigWhoop-0.0.2.apk`. Al terminar cada compilación se copia a `build-out\apk\debug\` (o `build-out\apk\release\`). La versión es `versionName` en `app/build.gradle.kts`. Los APK de versiones anteriores se quedan en esa carpeta hasta que los borres. Android Studio deja además su propio APK, `BigWhoop-<versión>-debug.apk`, en `app\build\outputs\apk\debug\`. Ese sufijo `-debug` lo pone siempre Android Studio y no se puede quitar. La versión se cambia en `versionApp`, arriba en `app/build.gradle.kts`.
4. La versión de prueba se instala como **Big Whoop** con el paquete `com.bigwhoop.launcher.debug`. El APK pesa unos 250 MB (motor ~170 MB + datos ~85 MB).

## Firma propia: instalar encima sin perder partidas (D-019)

Toda APK se firma con la **clave propia de Big Whoop**. Así cada versión nueva se instala encima de la anterior y conserva las partidas, los ajustes y el historial, compiles en este PC o en otro.

- **La clave:** `C:\Proyecto\Big Whoop FINAL\BigWhoop-firma\bigwhoop-firma.jks`, válida hasta 2056. Es la misma con la que se firmaron todas las versiones hasta la 0.0.26, así que la app instalada sigue actualizándose sin desinstalar nada.
- **`keystore.properties`**, en la raíz del proyecto, dice dónde está la clave. Nunca va a git. Si falta, Android Studio firma con la clave de depuración de ese PC; en otro PC eso obligaría a desinstalar y se perderían los datos.
- **Copia de seguridad:** guarda `bigwhoop-firma.jks` y `keystore.properties` también en otro sitio (un USB, la nube…). **Si se pierde la clave, no se puede actualizar:** habría que desinstalar la app y se perderían las partidas.
- **En otro PC:** copia la clave, pon `keystore.properties` en la raíz del proyecto y cambia en él `storeFile` por la ruta nueva.
- **El paquete no cambia:** la app instalada es `com.bigwhoop.launcher.debug`, y sus datos (partidas, ajustes) dependen de ese nombre. Cambiarlo sería instalar otra app, vacía.

**Antes de instalar** una APK copiada a mano (sin el botón Run), compruébala:

```powershell
powershell -ExecutionPolicy Bypass -File tools\comprobar_apk.ps1
```

El script mira la última APK de `build-out\apk\debug\`:
- que esté firmada con la clave propia;
- que su `versionCode` sea mayor que el de la app instalada, si el dispositivo está conectado por adb.

Con `-Instalar` la instala con `adb install -r`, que conserva los datos. Con `-Apk <ruta>` comprueba otra APK.

**Nunca desinstales** la app para instalar una versión nueva: desinstalar borra las partidas.

## Copiar los juegos al dispositivo

Copia el contenido de `C:\Proyecto\roms` (carpetas de juegos, `gamelist.xml` y `snaps\`) a una carpeta **solo para ScummVM**, en la memoria interna o en la tarjeta SD. Por ejemplo `ROMs/scummvm`, como en ES-DE. **No la mezcles con los demás sistemas**: en Android las mayúsculas no cuentan, así que `roms` y `ROMs` son la misma carpeta. Para empezar no hace falta copiarlo todo: basta con unos pocos juegos, `gamelist.xml` y `snaps`.

## Prueba de la ruleta (en el Odin 2 Portal primero)

1. Abre **Big Whoop**. La primera vez pide **«Acceso a todos los archivos»** → *Abrir Ajustes* → activa Big Whoop → vuelve atrás.
2. La app pregunta **dónde están los juegos**. Pulsa «Elegir carpeta» y escoge la carpeta de ScummVM (si propone una, puedes usarla). Si eliges la carpeta de todos los sistemas, avisa antes de revisarla. Después ScummVM revisa la carpeta con la **pantalla en negro**: puede tardar unos minutos con muchos juegos. No la cierres; al terminar vuelve sola y sale la **ruleta** y un aviso con los juegos añadidos.
3. Comprueba la ruleta:
   - **▲▼** la giran (es circular), **L1/R1** saltan de 10 en 10. Con el dedo: arrastrar para girar y tocar para elegir.
   - A la derecha: captura, año, compañía, idioma e historia. Al dejar el selector **1 segundo quieto** empieza el vídeo (sin sonido).
4. **A** (o tocar el título del centro) arranca el juego. Comprueba imagen, sonido, música, control, guardar y cargar. Al salir del juego debes volver a la ruleta, con el mismo juego seleccionado.
5. **Y** («Buscar juegos») pide primero la carpeta y luego lanza la detección; úsalo después de copiar juegos nuevos (aunque también se lanza sola si aparece una carpeta nueva dentro de la elegida). **Select** abre la pantalla normal de ScummVM.
6. **X** («Ajustes») abre los ajustes del juego seleccionado: ▲▼ para elegir y ◀ ▶ para cambiar. B vuelve. Cambia, por ejemplo, la Imagen a «Pantalla completa», arranca el juego y comprueba que se nota. Después prueba «Restaurar valores recomendados».
7. **Listas y favoritos:** ◀ ▶ cambian entre **Todos**, **Favoritos** y **Recientes**. **Start** (o ★ arriba) marca el juego como favorito: sale ★ delante del título y aparece en Favoritos. Después de jugar, el juego sale el primero en Recientes y la ficha muestra «Jugado N veces · última vez … · X min en total» (solo cuenta si juegas más de 10 s).
8. **Partidas guardadas:** guarda una partida dentro de un juego y sal. En la ruleta pulsa **R2** («Partidas»): ScummVM se abre un momento y sale la lista de ranuras. Elige una con A: el juego debe arrancar directamente en esa partida. «Empezar sin cargar» arranca el juego normal. Pruébalo con un juego SCUMM (Monkey Island 2) y con uno de otro motor.
9. Tras «Buscar juegos» debe salir un aviso abajo con cuántos juegos nuevos ha añadido ScummVM.
10. **Doble pantalla (AYN Thor, o cualquier consola con un monitor por USB-C/HDMI):**
    - **L2** («Pantallas») muestra las pantallas detectadas con su resolución. Apúntalas en `docs/COMPATIBILIDAD.md`.
    - Modo **«Juego arriba, ficha en la segunda»**: abajo debe salir la ficha del juego que elijas en la ruleta (cambia al girarla). Al jugar, abajo sale «Jugando · N min» y «Cerrar el juego» (dos toques). Comprueba que el mando sigue en la ruleta y en el juego aunque toques la pantalla de abajo.
    - Modo **«Juego en la segunda, ruleta arriba»**: el juego debe abrirse abajo y la pantalla de arriba mostrar su ficha. Comprueba a qué pantalla van los botones del mando.
    - Con un monitor: desconéctalo en mitad de una partida. El juego debe pasar a la pantalla principal sin perder la partida.
    - Si algo no funciona, apunta qué pasa (pantalla negra, el juego se abre arriba, el mando no responde…): con eso se ajusta.
11. Arranca **Hollywood Monsters**: debe entrar sin el aviso de «juego en pruebas».
12. Abajo a la derecha sale la resolución y la relación de aspecto. Apúntala en `docs/COMPATIBILIDAD.md`: así se confirma si la pantalla es 16:9 o 4:3.
13. Juegos recomendados: uno de SCUMM (Monkey Island 2), **Hollywood Monsters** (motor nuevo, solo en `master`) y uno con música `.m4a` (Loom FM-Towns).

Apunta el resultado en la tabla *Juego × dispositivo* de `docs/COMPATIBILIDAD.md`. Si algo falla, con el dispositivo conectado abre *Logcat* en Android Studio y filtra por `ScummVM`.

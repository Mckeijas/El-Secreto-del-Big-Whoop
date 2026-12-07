# Auditoría de la APK (0.0.37, 6-dic-2026)

Medido en la Odin 2 Portal (Android 13) y en el proyecto. Ordenado por lo que más se gana.
**Estado (6-dic-2026):** aplicados los puntos 1, 3, 4 y 6 (ver D-027). El 2 (release) lo hace el usuario al compilar. El 5 queda por medir.

## Datos de partida

| Qué | Valor |
|---|---|
| APK | 199,8 MB (antes 255,8 MB; −56 MB por la auditoría anterior) |
| Motor `libscummvm.so` | 134 MB, sin símbolos, con `monkey4` |
| Firma | las APK de `build-out` (0.0.35–0.0.37) llevan el certificado «CN=Android Debug», SHA-256 `7774f182…`; es el de `keystore.properties` (D-019) |
| Variante instalada en la Odin | **debug** (`DEBUGGABLE`): la release (punto 3 anterior) no se está usando |
| Instalación en la Odin | `firstInstallTime` 17:14: **se desinstaló y reinstaló** al pasar a la 0.0.37 |
| Datos de la app tras eso | `files/saves` vacío; historial con 6 juegos; las partidas de Corvino solo quedan en `/storage/emulated/0/BigWhoop-partidas` |

## 1. Recuperar solo las partidas tras una reinstalación (riesgo alto)

Al instalar la 0.0.37 la app se borró y se instaló de cero: la carpeta de datos es nueva (otro
usuario de Android) y `saves/` está vacía. No se sabe qué la desinstaló (Android Studio la quita
si la firma no coincide o al pasar pruebas instrumentadas; hay un `androidTest` de las 16:23).
La copia automática de D-022 funcionó: `BigWhoop-partidas/` tiene las dos partidas de Corvino. Pero
nada las devuelve solo: hay que entrar en Ajustes → Importar. Además, la copia no incluye
favoritos, veces jugadas ni los ajustes de cada juego, que se han perdido.

**Propuesta:**
- Al arrancar, si `saves/` está vacía y `BigWhoop-partidas/` no, importar sin preguntar y avisar
  con un Toast.
- Meter también en la copia `historial.tsv` (favoritos, veces, tiempo) y los ajustes por juego de
  `scummvm.ini`. Al importar, mezclarlos con los actuales, sin pisar los juegos detectados.

## 2. Instalar la variante release (pendiente de la auditoría anterior)

Ya está preparada (mismo paquete y firma), pero la Odin sigue con debug. En debug, Compose va más
lento. Es un cambio en Android Studio: Build Variants → `release`, o `assembleRelease`.
Contra: sin `run-as` no se pueden leer el log y el ini con adb; para investigar, se instala debug.

## 3. Espacio en la carpeta de juegos (≈ 200 MB en la Odin)

Ficheros que ScummVM no usa:
- `La Sexta Secta/VIDS.iso` (137 MB): ya extraído a `Bin/`.
- `La Fuga de Monkey Island/`: `Install/`, `Launcher/`, `_exe original/` (sin contar el parche), los
  instaladores `Update 1.1 *.exe`, `Launcher.exe` y `Manual.pdf`: ≈ 30 MB.
- `La Sexta Secta` y `La Banda de Corvino`: dgVoodoo, DDrawCompat, desinstaladores, `_Redist`.

**Propuesta:** moverlos a `to delete` (el usuario borra). `MonkeyUpdate_ESP.exe` se queda.

## 4. Pantalla negra durante la búsqueda de juegos

La búsqueda (`--add --recursive`) abre la actividad de ScummVM, que se queda en negro hasta acabar
(un minuto con 140 carpetas en la SD). Si se cierra a mitad, la carpeta queda marcada como
revisada y no se reintenta: pasó con La Sexta Secta. La 0.0.37 hará una búsqueda completa la primera
vez (`VERSION_MOTOR`).

**Propuesta:** marcar las carpetas como revisadas al terminar la búsqueda, no antes. Si se
interrumpe, se reintenta la próxima vez. Ya se lee `command-output.txt`: guardar la marca cuando
exista y esté completo.

## 5. Recarga de la colección al volver a la ruleta (punto 8 anterior, sin medir)

Sigue igual: cada `onResume` relee el ini, el gamelist y busca los medios en la SD. Con 95 juegos en
la Odin no se nota a simple vista. **Propuesta:** apuntar en el log cuánto tarda `cargar()` y
decidir con el número.

## 6. Nitidez del logo de arranque

El original mide 412×107. Se amplía 3× con bicúbica y se ve suave, pero algo blando en la Odin.
**Propuesta:** si el usuario tiene el logo en más resolución (≥ 1200 px de ancho), cambiarlo.

## 7. Cosas con derechos dentro de la APK

Además de `gamelist.xml` (excepción aprobada), ahora van el logo de arranque y la música de la ruleta
(tema de *Outlaws*, LucasArts). Para uso personal no importa. Si la APK se comparte, cambiar la
música por una libre de derechos.

## Revisado y bien

- Detección y arranque de los juegos nuevos: La Sexta Secta (`secta-win-es`, con vídeos), La Banda de
  Corvino y La Fuga de Monkey Island (`monkey4-win-es`, intro en español). `monkey4-patch.m4b` va en
  los datos del motor.
- `scummvm.ini`: 140 rutas y ninguna rota (la de Una Aventura de Cine va en Punycode y la app la
  traduce).
- Música: se pausa al jugar y sigue por donde iba; los vídeos de vista previa van sin sonido.
- Aviso de juego inestable: desactivado para todos (`enable_unsupported_game_warning=false`).
- Copia automática de partidas al acabar cada juego: funciona (salvó las de Corvino).

---

# Auditoría anterior (0.0.34, 5-dic-2026)

Medido en la AYN Thor (Android 13) y en el proyecto. Ordenado por lo que más se gana.
**Estado (6-dic-2026):** aplicados en la 0.0.35 los puntos 1, 2, 3, 4 y 5 (ver D-022). El 6 y el 7 los
ha descartado el usuario. El 8 queda pendiente de medir.

## Datos de partida

| Qué | Valor |
|---|---|
| APK | 255,8 MB |
| Motor `libscummvm.so` | 166 MB, 116 motores, compilado con `-Os` |
| Símbolos dentro del motor (`.symtab` + `.strtab`) | ≈ 33 MB (`file`: «not stripped») |
| Datos del motor (assets) | ≈ 85 MB; los mayores: `fonts-cjk.dat` 36,5 MB, `ultima.dat` 15,2 MB, `fonts.dat` 6,2 MB |
| Datos de la app instalada | 83 MB (ScummVM copia sus datos de la APK a `files/` la primera vez) |
| Memoria del launcher | ≈ 150 MB PSS |
| Fluidez de la ruleta | 1,5 % de fotogramas lentos; percentil 90 = 5 ms (bien) |
| Variante instalada | debug (`com.bigwhoop.launcher.debug`, `debuggable=true`, sin R8) |

## 1. Copia de seguridad de las partidas (riesgo alto, recomendado)

Las partidas viven en los datos privados de la app (`files/saves`). Se pierden si se desinstala, si se
pierde la clave de firma (D-019) o si se cambia de consola. No hay forma de sacarlas sin adb.

**Propuesta:** copiar `saves/` y `scummvm.ini` a `<carpeta de juegos>/bigwhoop-copia/` al acabar cada
partida, solo si hay cambios. Añadir en Ajustes «Restaurar partidas desde la copia». Así también se
pasan de la Odin a la Thor con la tarjeta SD.

## 2. Quitar los símbolos del motor (−33 MB de APK, sin riesgo de juego)

El script ya quita la información de depuración (`strip -S`), pero deja la tabla de símbolos.
Con `llvm-strip --strip-unneeded` en `tools/build_scummvm_android.sh`, la APK baja unos 33 MB.

- **Contra:** si el motor se cierra de golpe, el informe de Android sale con direcciones en vez de
  nombres de función. Solución: guardar la `.so` con símbolos en `build-out/simbolos/` para
  traducirlas si hace falta.

## 3. Instalar la variante release con el mismo paquete (más fluidez)

Se instala la variante debug. En debug, Android desactiva optimizaciones de ART y Compose va
bastante más lento (sobre todo al girar la ruleta y en las animaciones). La fluidez medida es buena,
pero en la Retroid Classic, menos potente, se notaría más.

**Propuesta:** dar a release el sufijo `.debug` (mismo paquete, mismos datos, misma clave), y que
el usuario compile `assembleRelease`. Se instala encima sin perder nada.

- **Contra:** con release no funciona `adb run-as` (lo que usa Claude para leer el registro de la
  app y el `scummvm.ini` del dispositivo). Se puede compilar debug cuando haya que investigar algo.
- R8 (reducir el código Java) se queda apagado: ScummVM llama a su Java por nombre desde C++.

## 4. `fonts-cjk.dat` opcional (−36,5 MB)

Solo hace falta para juegos en chino, japonés o coreano. Por la regla de «genérico para cualquier
juego» no se quita sin más. Opción: no meterlo en la APK y, si se detecta un juego en esos idiomas
(`language=jp/zh/ko` en `scummvm.ini`), avisar de que hay que copiarlo a la carpeta de juegos
(`extrapath`). Lo mismo valdría para `ultima.dat` (15 MB, solo juegos Ultima).

## 5. Robustez de `scummvm.ini` (copia y escritura segura)

`EditorIni.guardar()` ya escribe en un temporal y lo renombra (bien), pero:
- no fuerza la escritura al disco (`fd.sync()`) antes de renombrar: un apagado justo después podría
  dejar el fichero vacío (pasa en ext4/f2fs);
- no guarda copia: si `scummvm.ini` se estropea, se pierde la lista de juegos y sus ajustes.

**Propuesta:** `sync()` antes de renombrar y guardar `scummvm.ini.bak` antes de cada cambio. Si al
arrancar el ini no se puede leer o está vacío, recuperar la copia.

## 6. Privacidad: copia en la nube de Android

`allowBackup="true"`: Android puede subir a Google Drive los datos de la app, incluida la contraseña
de ScreenScraper (D-020), que se guarda en claro en `shared_prefs/screenscraper.xml`.

**Propuesta:** excluir `screenscraper.xml` de la copia (`dataExtractionRules` y `fullBackupContent`),
o poner `allowBackup="false"` y confiar en la copia del punto 1.

## 7. Rendimiento: motor con `-O2` en vez de `-Os` (medir antes)

ScummVM para Android compila con `-Os` (tamaño). Los motores 3D (Grim Fandango, Myst III, The Longest
Journey) podrían ir más fluidos con `-O2`, a costa de unos MB más. Solo merece la pena si algún
juego va lento: hay que medirlo en la Retroid Classic antes de cambiar nada.

## 8. Recarga de la colección al volver (medir antes)

Cada vez que la ruleta vuelve a primer plano (`onResume`) se relee `scummvm.ini`, `gamelist.xml`
(150 KB) y se buscan los medios de cada juego en la tarjeta SD (miles de consultas de ficheros con
muchos juegos). Con pocos juegos no se nota. Con 140 en la Odin puede tardar, y la tarjeta SD es
lenta. **Propuesta:** medir el tiempo con un registro; si pasa de ~300 ms, guardar la colección en
memoria y releer solo si han cambiado las fechas de `scummvm.ini`, `gamelist.xml` o `snaps/`.

## Revisado y bien

- Vídeos: el reproductor se libera al salir de la ficha.
- Capturas: se decodifican reducidas (800 px) y con retraso al girar la ruleta.
- Red: solo ScreenScraper y libretro-thumbnails, con HTTPS y de uno en uno.
- Sin trabajo pesado en el hilo principal en lo revisado (lecturas grandes en `Dispatchers.IO`).
- Paquete, firma y `versionCode` correctos para instalar encima (D-019).

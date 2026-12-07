# Compatibilidad

Registro de builds del motor y de pruebas por juego y dispositivo. La colección y su detección están en `docs/COLECCION.md`.

## Builds del motor

### B-001 · 2-dic-2026 · primera compilación (Fase 0, A1)

| Dato | Valor |
|---|---|
| Commit | `9398bd8031dd8b0b000ca5e94264c913eab22358` (D-001) |
| Parches | 0 |
| Imagen | `scummvm/dockerized-workers:android@sha256:13fcbbccea7ec0959c80b64a701fb3f6531419702a3ec740a6ef8874ad5715e2` |
| NDK | r23c (23.2.8568313), API mínima 21 |
| ABI | arm64-v8a |
| Entorno | WSL2 Ubuntu 26.04.1 LTS, i7-13620H, `JOBS=8` |
| Duración | 7 min 7 s (primera vez, con descargas incluidas) |
| `libscummvm.so` | 166 MB, ya sin información de depuración (`strip -S` de la regla de ScummVM); conserva la tabla de símbolos |
| `libloader.so` | 12 KB |
| Datos del motor | 83 MB (temas, datos de motores, shaders, docs) → `scummvm-glue/src/main/assets` |
| `ScummVM-debug.apk` | 133 MB (ScummVM sin modificar). Solo se generó en esta primera compilación; desde entonces el script ya no hace APK |
| Comando | `bash "/mnt/c/Proyecto/Big Whoop/tools/build_scummvm_android.sh"` |

**Librerías incluidas:** Vorbis/Ogg, FLAC, MP3 (MAD), **AAC (FAAD)**, A/52, Musepack, MikMod, FluidSynth, Sonivox, MT-32 (emulador), Theora, VPX, MPEG-2, Bink, JPEG, PNG, GIF, FreeType2, FriBiDi, OpenGL + shaders, TinyGL, Oboe, red (SDL_net, curl), TTS, traducciones.
→ La música `.m4a` de Loom y Zak (FM-Towns) **debería** sonar. Falta comprobarlo en el dispositivo.

**Motores (todos los que hacen falta para la colección):** access, agi, agos/agos2, ags, alcachofa, bladerunner, cine, cruise, director, drascula, dreamweb, gob, grim, groovie, **hollywood**, kyra (+eob), lure, mohawk (myst, mystme), pink, queen, saga (+ihnm), sci/sci32, scumm (+7/8, HE), sherlock, sky, stark, sword1, sword2, sword25, tinsel, toltecs, toon, touche, ultima (+ultima8)… 141 en total. La lista completa está en `build-out/scummvm/BUILD_INFO.txt`.

**Pendiente para cerrar A1 (criterio de aceptación):**
- [x] Proyecto de Android Studio (`app` + `scummvm-glue`) preparado el 2-dic-2026. Comprobado que compila (Java, Kotlin, recursos y manifiesto) sin generar APK.
- [ ] Compilar en Android Studio, instalar en el **Odin 2 Portal** y arrancar un juego (M0). Ver `tools/ANDROID_STUDIO.md`.
- [ ] Repetir la compilación para comprobar que es reproducible y medir el tiempo sin descargas.
- [ ] Valorar quitar también la tabla de símbolos (`llvm-strip --strip-unneeded`) para reducir el tamaño de la `.so`.

### B-002 · 3-dic-2026 · motor con parches 0001 y 0002 (M3)

Mismo commit, imagen, NDK y ABI que B-001. **Parches:** 2 (`0001-android-args-desde-intent`, `0002-android-salida-de-comandos`). `libscummvm.so`: 167 MB. Compila sin errores; el script ya no genera APK. Lo usa Big Whoop 0.0.4.

### B-003 · 4-dic-2026 · parche 0003 (listar partidas por target)

Mismo commit. **Parches:** 3. `libscummvm.so`: 167 MB. Lo usa Big Whoop 0.0.8.

**Visto en la Odin 2 Portal (log por adb, 4-dic-2026):**
- La detección en un disco USB NTFS funcionó: 141 entradas en `scummvm.ini`.
- **Indiana Jones 3** (carpeta de FM-Towns traducida): el MD5 de `00.LFL` no está catalogado, así que ScummVM devuelve las variantes VGA, Steam y FM-Towns. La app cogía la VGA, que falla al arrancar («Bad ID 0000 found in index file directory»), y ScummVM se quedaba en negro con el depurador abierto. Desde la 0.0.8 se elige FM-Towns (`Coleccion.elegirVariante`).
- `--list-saves --game=indy3-vga` → «Unrecognized game»: corregido con el parche 0003.

### B-004 · 4-dic-2026 · parche 0004 (no fallar al salir de un comando)

Mismo commit. **Parches:** 4. `libscummvm.so`: 167 MB. Lo usa Big Whoop 0.0.9.

**Visto en la Odin 2 Portal al cambiar los juegos del disco USB a la SD:**
- `--add` encontró todos los juegos pero los saltó («already added»): ScummVM solo compara el nombre de la entrada, no la carpeta. Desde la 0.0.9, al elegir carpeta la app traslada las entradas a la carpeta nueva (por nombre de subcarpeta) o las quita (`Reubicador`).
- Al terminar `--add`, ScummVM se cerraba con SIGSEGV en `OSystem_Android::quit()`: corregido con el parche 0004.
- Indiana Jones 3 (VGA y FM-Towns) arrancan bien en la 0.0.9.
- Al arrancar cada juego salía el aviso de ScummVM sobre el nuevo acceso a ficheros de Android (`base/main.cpp`, clave `android_saf_dialog_shown`). Como se cierra a ScummVM sin que guarde la configuración, el aviso volvía cada vez. Desde la 0.0.10 el perfil recomendado escribe `android_saf_dialog_shown=true` en `[scummvm]`, sin parche.

### B-005 · 4-dic-2026 · parche 0005 (sin logo naranja)

Mismo commit. **Parches:** 5. `libscummvm.so`: 167 MB. Compila en 16 s (incremental). Lo usa Big Whoop 0.0.13.

### B-006 · 4-dic-2026 · parche 0006 (menú de pausa propio)

Mismo commit. **Parches:** 6. `libscummvm.so`: 167 MB. Compila sin errores. Lo usa Big Whoop 0.0.14.

**Visto en la Odin con la 0.0.14:** Start seguía abriendo el menú de ScummVM. El APK llevaba el parche, pero el menú propio no se abría; el log no lo aclaraba. En la 0.0.15 el parche 0006 decide si hay menú propio según la línea de comandos (si termina en un juego) además del extra, también intercepta la tecla MENU y escribe en el log `Big Whoop: key <código> launcherMenu=<sí/no>` al pulsar Start.

### B-007 · 4-dic-2026 · parche 0007 (guardar, cargar y sonido sin diálogos)

Mismo commit. **Parches:** 7. Compila sin errores ni avisos en `events.cpp`. Lo usa Big Whoop 0.0.16.

**Visto en la Odin con la 0.0.16:**
- Guardar, cargar y el menú de sonido funcionan.
- «Más opciones (ScummVM)» abría la ventana de opciones de ScummVM; en la 0.0.17 se sustituye por la pantalla «Imagen» (B-008).
- Blade Runner salía dos veces: ScummVM detecta la misma carpeta como `bladerunner` y `bladerunner-final` (con contenido restaurado). Desde la 0.0.17 se tratan como variantes del mismo juego y queda la de contenido restaurado.
- En Favoritos (5 juegos) la rueda repetía títulos para llenar los huecos. Desde la 0.0.17, con pocos juegos cada título sale una sola vez.

### B-008 · 4-dic-2026 · parche 0008 (imagen desde el menú de pausa)

Mismo commit. **Parches:** 8. Compila sin errores. Lo usa Big Whoop 0.0.17.

### B-011 · 5-dic-2026 · parche 0011 (shader desde el menú de pausa)

Mismo commit. **Parches:** 11. Compila sin errores. Lo usa Big Whoop 0.0.21.

### B-010 · 5-dic-2026 · parche 0010 (capa de mando)

Mismo commit. **Parches:** 10. Compila sin errores. Lo usa Big Whoop 0.0.19.

**Colección en la Odin (scummvm.ini, 5-dic-2026):** 34 motores. Los que más juegos tienen son SCI (31), Gob (26) y SCUMM (23). Solo `grim` (1 juego) va sin ratón; ese queda en «Original de ScummVM».

### B-009 · 4-dic-2026 · parche 0009 (mantener pulsado)

Mismo commit. **Parches:** 9. Compila sin errores. Lo usa Big Whoop 0.0.18.

**Visto en la Odin:** en Monkey Island 3, mantener A sobre un objeto abría la moneda de verbos y se cerraba al momento (se leía como clics rápidos); con el dedo no se abría. Ver el parche 0009.

## Juego × dispositivo

| Juego | Odin 2 Portal | AYN Thor | Retroid Classic | Notas |
|---|---|---|---|---|
| Indiana Jones and the Last Crusade (VGA) | ✅ 0.0.9 | | | |
| Indiana Jones and the Last Crusade (FM-Towns) | ✅ 0.0.9 | | | |

### Notas de detección (colección de la Odin, 0.0.23)

- **Rutas con tildes:** ScummVM guarda en `scummvm.ini` en Punycode (`xn--…`) cada parte de la ruta con letras no ASCII. Hasta 0.0.22 el launcher no la descodificaba y escondía el juego (Mortadelo y Filemón: Una Aventura de Cine - edición especial). Arreglado con `datos/Punycode.kt`.
- **Mortadelo y Filemón (motor alcachofa):** cada recopilatorio son dos juegos y ScummVM los distingue por `Mapas/mapa1.emc` y `mapa2.emc`. *La Sexta Secta* = Operación Moscú + El escarabajo de Cleopatra; *La Banda de Corvino* = Balones y Patadones + Mamelucos a la Romana. Una carpeta con los dos mapas sale como el recopilatorio; con uno solo, como ese juego.
- **El sulfato atómico:** no está en el motor alcachofa de este ScummVM; no se puede jugar.
- **Copias del mismo juego en otra carpeta:** ScummVM no las añade («already added»); solo sale una.

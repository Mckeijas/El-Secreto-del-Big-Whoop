# Cómo cambiar de versión de ScummVM

Objetivo: subir de versión en menos de un día, sin perder nada.

## Qué está fijado hoy

- **Commit:** `9398bd8031dd8b0b000ca5e94264c913eab22358` (`master`, 1-dic-2026). Motivo en `docs/DECISIONES.md`, D-001.
- **Imagen de compilación:** `scummvm/dockerized-workers:android`, la del buildbot oficial, con NDK 23.2.8568313 y todas las librerías (Vorbis, FLAC, MP3, AAC, Theora, FreeType, Oboe…).
- **NDK:** lo marca `dists/android/build.gradle` (`ndkVersion`) del commit fijado. `configure` avisa si no coincide con el de la imagen.

## Pasos

1. **Elegir el commit nuevo.**
   - *Versión estable:* el tag (`git ls-remote --tags https://github.com/scummvm/scummvm "v2027*"`).
   - *Seguir en `master` (D-001):* un commit que tenga **daily build de Windows** en `https://buildbot.scummvm.org/dailybuilds/master/`. La versión del ejecutable (`scummvm.exe --version`, por ejemplo `…git35616-g9398bd8031d`) da el commit.
2. **Probar la colección en Windows con ese ScummVM**, antes de compilar nada para Android:
   ```powershell
   scummvm.exe --config="<ini temporal>" --detect --path="C:\Proyecto\roms\<carpeta>"
   ```
   Comparar con `docs/COLECCION.md`. Ningún juego que funcionaba puede dejar de detectarse.
3. **Comprobar el NDK:** si `ndkVersion` cambia en `dists/android/build.gradle`, comprobar que la imagen `scummvm/dockerized-workers:android` se ha actualizado (`docker pull`) y trae ese NDK.
4. **Actualizar los parches:** en una copia del motor, `git checkout <commit nuevo>` y `git apply --check` de cada parche de `patches/`. Si alguno falla, rehacerlo y volver a exportarlo con `git format-patch`.
5. **Compilar:**
   ```bash
   SCUMMVM_COMMIT=<commit nuevo> bash "/mnt/c/Proyecto/Big Whoop/tools/build_scummvm_android.sh"
   ```
   El script copia también el código Java, los recursos y los datos de ScummVM a `scummvm-glue/src/main/`.
   **Comparar a mano** con el commit nuevo y actualizar si hace falta:
   - `dists/android/AndroidManifest.xml` → `scummvm-glue/src/main/AndroidManifest.xml` (permisos, actividades, `configChanges`).
   - `dists/android/build.gradle` → versiones de AGP, `compileSdk` y dependencias en `build.gradle.kts`, `scummvm-glue/build.gradle.kts` y `app/build.gradle.kts`.
   - `dists/android/gradle/wrapper/` → `gradle/wrapper/` (versión de Gradle).
   Después, en Android Studio: *Sync Project with Gradle Files* y compilar (`tools/ANDROID_STUDIO.md`).
6. **Regresión en los tres dispositivos** (A7): el lote mínimo por motor, los 8 juegos de regresión del §3, Hollywood Monsters y los Mortadelo, en 16:9 y 4:3.
7. **Fijar:** cambiar el commit por defecto en `tools/build_scummvm_android.sh`, el submódulo `scummvm/` y este documento. Añadir una entrada nueva en `docs/DECISIONES.md` si cambia el criterio (por ejemplo, volver a un tag estable).

## Cuándo revisar

- Al salir cada versión trimestral de ScummVM. La próxima, **2027.1.0**, decide si se vuelve a un tag estable (D-001).

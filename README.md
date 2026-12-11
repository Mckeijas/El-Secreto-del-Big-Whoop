# El Secreto del Big Whoop

Launcher para Android de aventuras gráficas que usa **ScummVM** por dentro. Muestra la colección en
una ruleta con capturas, vídeos y fichas, y se maneja entero con mando.

Pensado para consolas portátiles Android: AYN Odin 2 Portal, Retroid Pocket Classic (4:3) y similares.

> **Este repositorio no incluye juegos.** Big Whoop no trae ni descarga roms: cada usuario pone sus
> propias copias de los juegos en la carpeta que elija.

## Qué hace

- Ruleta de juegos con capturas, vídeos y fichas (lee `gamelist.xml`, formato EmulationStation).
- Detecta los juegos con ScummVM y elige la mejor versión de cada uno (voces de PC, idioma…).
- Perfiles de mando: la cruceta mueve el ratón en todos los motores, también sin seta analógica.
- Ajustes sencillos de imagen y sonido por juego o para todos, menú de pausa, guías y manuales.
- Guías, manuales y códigos dentro de la carpeta de cada juego: los lee en PDF, Word (.docx), RTF,
  HTML, TXT o imagen, con zoom (L2/R2 o pellizcando).
- Refrescar a mano (botón ⟳ o Select): la colección no se vuelve a buscar sola.

## Cómo compilar

1. **Motor (ScummVM):** se compila desde un commit fijado de ScummVM con los parches de `patches/`
   (no se modifica ScummVM directamente). Desde WSL, con Docker:

   ```
   bash "/mnt/c/Proyecto/Big Whoop/tools/build_scummvm_android.sh"
   ```

   Deja `libscummvm.so` en `app/src/main/jniLibs/arm64-v8a/` y el código Java de ScummVM en
   `scummvm-glue/`. El commit y el motivo están en `docs/DECISIONES.md` (D-001).
2. **App:** abre el proyecto en Android Studio y compila. La APK sale como
   `build-out/apk/<debug|release>/BigWhoop-<versión>.apk`.
3. **Opcional:** para descargar vídeos de ScreenScraper, copia `screenscraper.properties.ejemplo` como
   `screenscraper.properties` y pon tus credenciales de desarrollador (nunca se suben a git).
4. **Firma release:** necesita tu propio keystore y `keystore.properties` (nunca se suben a git).

## Documentación

- `docs/DECISIONES.md`: todas las decisiones del proyecto, con el porqué.
- `patches/README.md`: qué cambia cada parche de ScummVM.
- `docs/COMPATIBILIDAD.md`, `docs/JUEGOS.md`, `docs/COLECCION.md`: juegos probados y notas.

## Licencia

**GNU GPL v3** (ver `LICENSE`), la misma que ScummVM, que la app incluye y modifica con los parches de
`patches/`.

Créditos de terceros (ScummVM, bibliotecas, shaders, letra Fredoka con licencia OFL en
`docs/licencias/`, logos y música) en la pantalla de créditos de la app (`Creditos.kt`).

**Música de la ruleta** (`app/src/main/res/raw/musica_ruleta.ogg`): «Grim Fandango Suite for Brass
Ensemble», de The Game Brass con Mariachi Entertainment System (2020). Música original de Peter
McConnell, © 1998 LucasArts. Se incluye como homenaje, sin ánimo de lucro, con todos los derechos de sus
autores. No entra en la licencia GPL del proyecto. Si eres el titular y quieres que se retire, abre
una incidencia y se quitará.

Los juegos, sus nombres y sus marcas son de sus respectivos dueños. Este proyecto no tiene relación
con ellos.

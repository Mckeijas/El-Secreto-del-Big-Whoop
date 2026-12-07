#!/usr/bin/env bash
# Compila ScummVM para Android arm64-v8a con la imagen oficial del buildbot.
#
# Uso (dentro de Ubuntu/WSL2, después de tools/preparar_wsl.sh):
#   bash "/mnt/c/Proyecto/Big Whoop/tools/build_scummvm_android.sh"
#
# Variables opcionales:
#   SCUMMVM_COMMIT  commit a compilar (por defecto, el fijado en docs/DECISIONES.md, D-001)
#   JOBS            compilaciones en paralelo (por defecto, hasta 8 para no agotar la RAM de WSL)
#
# Todo se compila en ~/build (sistema de ficheros Linux, sin espacios en la ruta).
# NO genera ningún APK: el APK se compila en Android Studio (ver tools/ANDROID_STUDIO.md).
# Resultado:
#   app/src/main/jniLibs/arm64-v8a/libscummvm.so y libloader.so  (motor, sin símbolos de depuración)
#   scummvm-glue/src/main/java/org/scummvm/scummvm/              (código Java de ScummVM para Android)
#   scummvm-glue/src/main/res/                                   (recursos Android de ScummVM)
#   scummvm-glue/src/main/assets/                                (temas, datos de motores, shaders, docs)
#   build-out/scummvm/BUILD_INFO.txt                             (commit, imagen, tamaños y tiempos)
set -euo pipefail

SCUMMVM_COMMIT="${SCUMMVM_COMMIT:-9398bd8031dd8b0b000ca5e94264c913eab22358}"
IMAGE="scummvm/dockerized-workers:android"
ABI="arm64-v8a"

PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
WORK="$HOME/build"
SRC="$WORK/scummvm"                 # copia de trabajo del motor (caché de este script)
BUILD="$WORK/scummvm-android-$ABI"  # objetos de compilación (fuera del árbol de fuentes)
CACHE="$WORK/android-cache"         # SDK y Gradle que descarga el contenedor
OUT_LIBS="$PROJECT_DIR/app/src/main/jniLibs/$ABI"
OUT_GLUE="$PROJECT_DIR/scummvm-glue/src/main"
OUT="$PROJECT_DIR/build-out/scummvm"

if [ -z "${JOBS:-}" ]; then
  JOBS=$(nproc); [ "$JOBS" -gt 8 ] && JOBS=8
fi

case "$WORK" in *" "*) echo "ERROR: la ruta de compilación no puede tener espacios: $WORK"; exit 1;; esac
command -v docker >/dev/null || { echo "ERROR: falta docker. Ejecuta antes tools/preparar_wsl.sh"; exit 1; }

mkdir -p "$WORK" "$BUILD" "$CACHE" "$OUT_LIBS" "$OUT"
START=$(date +%s)

echo "== 1/4 Fuentes de ScummVM en $SRC, commit $SCUMMVM_COMMIT =="
if [ ! -d "$SRC/.git" ]; then
  git clone --filter=blob:none --no-checkout https://github.com/scummvm/scummvm.git "$SRC"
fi
git -C "$SRC" fetch --filter=blob:none origin "$SCUMMVM_COMMIT"
# -f: deja el árbol exactamente en el commit fijado. Descarta los parches aplicados en una
# compilación anterior; esta copia la gestiona solo este script.
git -C "$SRC" checkout -f --detach "$SCUMMVM_COMMIT"

echo "== 2/4 Parches de patches/ =="
shopt -s nullglob
PATCHES=("$PROJECT_DIR"/patches/*.patch)
if [ ${#PATCHES[@]} -eq 0 ]; then
  echo "(ninguno)"
else
  for p in "${PATCHES[@]}"; do
    echo "aplicando $(basename "$p")"
    git -C "$SRC" apply --whitespace=nowarn "$p"
  done
fi

echo "== 3/4 Compilación en el contenedor $IMAGE (JOBS=$JOBS) =="
docker run --rm \
  -u "$(id -u):$(id -g)" \
  -v "$SRC:/src:ro" \
  -v "$BUILD:/build" \
  -v "$CACHE:/data/bshomes/android" \
  -e HOME=/build \
  -w /build \
  --entrypoint /opt/android/setup_wrapper.sh \
  "$IMAGE" \
  bash -c '
    set -e
    export PATH="$PATH:${ANDROID_NDK_ROOT}/toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/bin/aarch64-linux-android/21"
    # monkey4 (Escape from Monkey Island) va apagado por defecto en ScummVM (inestable): se enciende (D-025).
    if [ ! -f config.mk ] || [ /src/configure -nt config.mk ] || ! grep -q "^ENABLE_MONKEY4 = " config.mk; then
      /src/configure --host=android-arm64-v8a --enable-release --disable-debug --enable-engine=monkey4
    fi
    # Solo las librerías (ya sin símbolos de depuración, strip -S) y los datos del motor.
    # Sin Gradle ni APK.
    make -j'"$JOBS"' \
      android_project/lib/'"$ABI"'/libscummvm.so \
      android_project/lib/'"$ABI"'/libloader.so \
      android_project/mainAssets/src/main/assets/MD5SUMS
  '

echo "== 4/4 Copia de resultados al proyecto =="
cp "$BUILD/android_project/lib/$ABI/libscummvm.so" "$OUT_LIBS/"
cp "$BUILD/android_project/lib/$ABI/libloader.so"  "$OUT_LIBS/"
# Código Java, recursos y datos de ScummVM: se reemplazan enteros para que coincidan con el commit.
# Estas carpetas las genera este script; no se editan a mano (los cambios van como parches).
for d in java/org/scummvm res assets; do
  rm -rf "${OUT_GLUE:?}/$d"
done
mkdir -p "$OUT_GLUE/java/org/scummvm" "$OUT_GLUE/res" "$OUT_GLUE/assets"
cp -r "$SRC/backends/platform/android/org/scummvm/scummvm" "$OUT_GLUE/java/org/scummvm/"
cp -r "$SRC/dists/android/res/." "$OUT_GLUE/res/"
cp -r "$BUILD/android_project/mainAssets/src/main/assets/." "$OUT_GLUE/assets/"
# fonts-cjk.dat (36 MB) solo lo usan juegos en chino, japonés o coreano: fuera de la APK. Se deja en
# build-out/extra/ para copiarlo a la carpeta de esos juegos. Se quita también de MD5SUMS para que
# ScummVM vuelva a copiar sus datos y borre la copia vieja de los dispositivos.
mkdir -p "$PROJECT_DIR/build-out/extra"
mv -f "$OUT_GLUE/assets/assets/fonts-cjk.dat" "$PROJECT_DIR/build-out/extra/"
sed -i '/fonts-cjk\.dat/d' "$OUT_GLUE/assets/MD5SUMS"
# Sin tabla de símbolos (unos 33 MB menos); la copia con símbolos queda en build-out/simbolos/.
bash "$PROJECT_DIR/tools/quitar_simbolos.sh"

END=$(date +%s)
{
  echo "Fecha:        $(date -Iseconds)"
  echo "Commit:       $(git -C "$SRC" rev-parse HEAD)"
  echo "Parches:      ${#PATCHES[@]}"
  echo "Imagen:       $IMAGE ($(docker image inspect --format '{{index .RepoDigests 0}}' "$IMAGE" 2>/dev/null || echo 'sin digest'))"
  echo "ABI:          $ABI"
  echo "JOBS:         $JOBS"
  echo "Duración:     $(( (END-START)/60 )) min $(( (END-START)%60 )) s"
  echo "libscummvm:   $(du -h "$OUT_LIBS/libscummvm.so" | cut -f1)"
  echo "libloader:    $(du -h "$OUT_LIBS/libloader.so" | cut -f1)"
  echo "Datos motor:  $(du -sh "$OUT_GLUE/assets" | cut -f1)"
  echo "Java glue:    $(find "$OUT_GLUE/java" -name '*.java' | wc -l) ficheros"
  echo "Motores:"
  grep -E '^ENABLE_[A-Z0-9_]+ = (STATIC_PLUGIN|DYNAMIC_PLUGIN|1)' "$BUILD/config.mk" | sed 's/^ENABLE_/  /;s/ = .*//' | tr '\n' ' '
  echo
} > "$OUT/BUILD_INFO.txt"
cat "$OUT/BUILD_INFO.txt"
echo
echo "Hecho. Librerías en: $OUT_LIBS"
echo "Código y datos de ScummVM en: $OUT_GLUE"
echo "Ahora abre o sincroniza el proyecto en Android Studio."

#!/usr/bin/env bash
# Quita la tabla de símbolos de libscummvm.so (unos 33 MB menos de APK) y guarda antes una copia con
# símbolos en build-out/simbolos/, para poder traducir las direcciones si el motor se cierra de golpe:
#   llvm-addr2line -C -f -e build-out/simbolos/libscummvm.so <dirección>
# Lo llama build_scummvm_android.sh al final; también se puede pasar a mano (dentro de WSL):
#   bash "/mnt/c/Proyecto/Big Whoop/tools/quitar_simbolos.sh"
set -euo pipefail
PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
LIB="$PROJECT_DIR/app/src/main/jniLibs/arm64-v8a/libscummvm.so"
SIMBOLOS="$PROJECT_DIR/build-out/simbolos"
IMAGE="scummvm/dockerized-workers:android"

if file "$LIB" | grep -q ", stripped"; then
  echo "libscummvm.so ya está sin símbolos"; exit 0
fi
mkdir -p "$SIMBOLOS"
cp "$LIB" "$SIMBOLOS/libscummvm.so"
TMP="$HOME/build/strip-tmp"
mkdir -p "$TMP"
cp "$LIB" "$TMP/libscummvm.so"
docker run --rm -u "$(id -u):$(id -g)" -v "$TMP:/w" -e HOME=/w -w /w \
  --entrypoint /opt/android/setup_wrapper.sh "$IMAGE" \
  bash -c '"${ANDROID_NDK_ROOT}/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-strip" --strip-unneeded libscummvm.so'
cp "$TMP/libscummvm.so" "$LIB"
rm -f "$TMP/libscummvm.so"
echo "Antes:   $(du -h "$SIMBOLOS/libscummvm.so" | cut -f1) (copia con símbolos en build-out/simbolos/)"
echo "Ahora:   $(du -h "$LIB" | cut -f1)"
file "$LIB"

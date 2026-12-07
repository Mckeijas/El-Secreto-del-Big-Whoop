#!/usr/bin/env bash
# Comprueba que el proyecto de Android Studio compila (Kotlin, Java, recursos, manifiesto) SIN generar APK.
# Trabaja sobre una copia en ~/build/bw-check para no dejar nada en la carpeta del proyecto.
set -euo pipefail
P="/mnt/c/Proyecto/Big Whoop"
C=~/build/bw-check
mkdir -p "$C"
rsync -a --delete \
  --exclude 'scummvm-glue/src/main/assets' --exclude 'app/src/main/jniLibs' \
  --exclude 'build-out' --exclude '.gradle' --exclude 'build' --exclude '*.md' --exclude 'docs' --exclude 'tools' \
  --exclude 'keystore.properties' --exclude 'screenscraper.properties' \
  "$P/" "$C/"
chmod +x "$C/gradlew"
docker run --rm -u "$(id -u):$(id -g)" \
  -v "$C:/proj" -v ~/build/android-cache:/data/bshomes/android \
  -e HOME=/proj/.home -w /proj \
  --entrypoint /opt/android/setup_wrapper.sh \
  scummvm/dockerized-workers:android \
  bash -c 'set -e
    echo "sdk.dir=$ANDROID_SDK_ROOT" > local.properties
    echo "SDK: $ANDROID_SDK_ROOT  GRADLE_USER_HOME: ${GRADLE_USER_HOME:-}"; java -version 2>&1 | head -1
    ./gradlew --no-daemon --console=plain \
      :scummvm-glue:compileDebugJavaWithJavac \
      :app:processDebugMainManifest :app:processDebugResources :app:compileDebugKotlin \
      :app:processReleaseMainManifest'
grep -E 'targetSdk|minSdk|package=|activity|uses-permission' "$C/app/build/intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml" | head -30 || true

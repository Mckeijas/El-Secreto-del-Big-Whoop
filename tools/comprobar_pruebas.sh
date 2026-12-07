#!/usr/bin/env bash
# Pruebas unitarias del launcher (sin APK), sobre la copia ~/build/bw-check.
set -euo pipefail
P="/mnt/c/Proyecto/Big Whoop"
C=~/build/bw-check
rsync -a --delete \
  --exclude 'scummvm-glue/src/main/assets' --exclude 'app/src/main/jniLibs' \
  --exclude 'build-out' --exclude '.gradle' --exclude 'build' --exclude '*.md' --exclude 'docs' --exclude 'tools' \
  --exclude '.home' --exclude 'local.properties' \
  --exclude 'keystore.properties' --exclude 'screenscraper.properties' \
  "$P/" "$C/"
chmod +x "$C/gradlew"
docker run --rm -u "$(id -u):$(id -g)" \
  -v "$C:/proj" -v ~/build/android-cache:/data/bshomes/android \
  -e HOME=/proj/.home -w /proj \
  --entrypoint /opt/android/setup_wrapper.sh \
  scummvm/dockerized-workers:android \
  bash -c 'echo "sdk.dir=$ANDROID_SDK_ROOT" > local.properties
    ./gradlew --no-daemon --console=plain :app:testDebugUnitTest; r=$?
    for f in app/build/test-results/testDebugUnitTest/*.xml; do grep -o "<testsuite [^>]*>" "$f"; grep -A6 "<failure" "$f" | head -30; done
    exit $r'

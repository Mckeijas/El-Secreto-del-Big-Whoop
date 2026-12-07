#!/usr/bin/env bash
# Prepara Ubuntu (WSL2) para compilar ScummVM para Android.
# Se ejecuta UNA vez, dentro de Ubuntu:
#   bash "/mnt/c/Proyecto/Big Whoop/tools/preparar_wsl.sh"
# Pide la contraseña de Ubuntu (sudo) para instalar paquetes.
set -euo pipefail

IMAGE="scummvm/dockerized-workers:android"

echo "== 1/3 Paquetes: git y docker =="
if command -v git >/dev/null && command -v docker >/dev/null; then
  echo "(ya instalados)"
else
  sudo apt-get update
  sudo apt-get install -y git docker.io ca-certificates
fi

echo "== 2/3 Permiso para usar docker sin sudo =="
if ! id -nG "$USER" | grep -qw docker; then
  sudo usermod -aG docker "$USER"
  echo "Añadido al grupo docker. Cierra Ubuntu (o 'wsl --shutdown' en Windows) y vuelve a abrirlo, y ejecuta este script otra vez."
  exit 0
fi
if ! docker info >/dev/null 2>&1; then
  sudo service docker start || sudo systemctl start docker
fi

echo "== 3/3 Imagen oficial del buildbot de ScummVM (~1 GB comprimida) =="
docker pull "$IMAGE"

echo
echo "Listo. Siguiente paso:"
echo "  bash \"/mnt/c/Proyecto/Big Whoop/tools/build_scummvm_android.sh\""

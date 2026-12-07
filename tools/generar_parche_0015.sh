#!/usr/bin/env bash
# Genera patches/0015: sin el icono de menú de ScummVM (☰, arriba a la derecha) dentro de los juegos (D-029).
set -euo pipefail
P="/mnt/c/Proyecto/Big Whoop"
S=~/build/scummvm
PIN=9398bd8031dd8b0b000ca5e94264c913eab22358
git -C "$S" checkout -f --detach "$PIN"
for p in 0001 0002 0003 0004 0005 0006 0007 0008 0009 0010 0011 0012 0013 0014; do git -C "$S" apply "$P"/patches/$p-*.patch; done
git -C "$S" -c user.name="Big Whoop" -c user.email="bigwhoop@localhost" commit -q -a -m "tmp 0001-0014"
python3 - "$S/backends/platform/android/android.cpp" <<'PY'
import sys
cpp = sys.argv[1]
s = open(cpp, encoding="utf-8").read()
viejo = """	} else if (!_engineRunning) {
		// Don't show the menu icon if the engine is not running
		enableMask &= ~SHOW_ON_SCREEN_MENU;
	}"""
nuevo = """	} else {
		// Big Whoop (D-029): never show the menu icon. In a game, Start opens the launcher's own
		// pause menu; the ScummVM global menu is not offered. The input mode icon stays.
		enableMask &= ~SHOW_ON_SCREEN_MENU;
	}"""
assert s.count(viejo) == 1, "android.cpp: no encuentro updateOnScreenControls"
open(cpp, "w", encoding="utf-8").write(s.replace(viejo, nuevo))
PY
git -C "$S" -c user.name="Big Whoop" -c user.email="bigwhoop@localhost" commit -q -a -F - <<'MSG'
ANDROID: Never show the on-screen menu icon

Big Whoop (D-029): inside a game the top right corner showed the
ScummVM menu icon. The launcher has its own pause menu (Start), so the
icon is never shown now. The input mode icon (touch/mouse) stays, and
onscreen_control=false still hides everything.

To test: start any game: no menu icon in the top right corner; Start
opens the Big Whoop pause menu.
MSG
git -C "$S" format-patch -1 --no-signature --zero-commit -o /tmp/p15 >/dev/null
mv /tmp/p15/0001-*.patch "$P/patches/0015-android-sin-icono-de-menu.patch"
rm -rf /tmp/p15
git -C "$S" checkout -f --detach "$PIN"
for p in "$P"/patches/0*.patch; do git -C "$S" apply --check "$p" && git -C "$S" apply "$p"; done
echo "OK 0015"

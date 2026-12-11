#!/usr/bin/env bash
# Genera patches/0020: la acción "juego" de la capa de mando deja el botón al juego (D-043).
# El launcher la pone en la cruceta de los juegos que se mueven con ella (Crusader), donde el
# perfil Clásico la convertía en ratón y el personaje no andaba.
set -euo pipefail
P="/mnt/c/Proyecto/Big Whoop"
S=~/build/scummvm
PIN=9398bd8031dd8b0b000ca5e94264c913eab22358
git -C "$S" checkout -f --detach "$PIN"
for p in "$P"/patches/00{01..19}-*.patch; do git -C "$S" apply "$p"; done
git -C "$S" -c user.name="Big Whoop" -c user.email="bigwhoop@localhost" commit -q -a -m "tmp 0001-0019"
python3 - "$S/backends/platform/android/events.cpp" <<'PY'
import sys
cpp = sys.argv[1]

def cambiar(fichero, viejo, nuevo):
    s = open(fichero, encoding="utf-8").read()
    assert s.count(viejo) == 1, f"{fichero}: no encuentro {viejo[:70]!r}"
    open(fichero, "w", encoding="utf-8").write(s.replace(viejo, nuevo))

cambiar(cpp, """//           cursor_lento nada   (no key: the button is left to ScummVM)""",
"""//           cursor_lento nada   (no key: the button is left to ScummVM)
//           juego   the button is left to ScummVM too, even if [scummvm] gives it an action: a game
//                   section can hand back one button of the global profile (D-043)""")

cambiar(cpp, """	if (action.empty()) {
		// Left to ScummVM.""", """	if (action.empty() || action == "juego") {
		// Left to ScummVM.""")
PY
git -C "$S" -c user.name="Big Whoop" -c user.email="bigwhoop@localhost" commit -q -a -F - <<'MSG'
ANDROID: Big Whoop gamepad layer: "juego" leaves a button to the game

Big Whoop (D-043): the "Classic" profile sends the D-pad as the virtual
mouse in every game (bw_mando_cruceta=raton, patch 0016). Crusader: No
Remorse and No Regret walk the Silencer with the D-pad (JOY_UP... in the
ultima8 keymap) and do not use the mouse while playing, so the D-pad did
nothing there.

New action "juego": the button is left to ScummVM, as with no key. A
game section can now set bw_mando_cruceta=juego and keep the rest of
the global profile.

To test: Crusader: No Remorse with the Classic profile: the D-pad walks
the Silencer.
MSG
git -C "$S" format-patch -1 --no-signature --zero-commit -o /tmp/p20 >/dev/null
mv /tmp/p20/0001-*.patch "$P/patches/0020-android-mando-accion-juego.patch"
rm -rf /tmp/p20
git -C "$S" checkout -f --detach "$PIN"
for p in "$P"/patches/0*.patch; do git -C "$S" apply --check "$p" && git -C "$S" apply "$p"; done
echo "OK 0020"

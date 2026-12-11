#!/usr/bin/env bash
# Genera patches/0019: las teclas del menú de pausa admiten Ctrl, Alt y Mayús (D-040).
# Para Ctrl+Alt+X, que salta la protección anticopia de los Larry de Sierra.
set -euo pipefail
P="/mnt/c/Proyecto/Big Whoop"
S=~/build/scummvm
PIN=9398bd8031dd8b0b000ca5e94264c913eab22358
git -C "$S" checkout -f --detach "$PIN"
for p in "$P"/patches/00{01..18}-*.patch; do git -C "$S" apply "$p"; done
git -C "$S" -c user.name="Big Whoop" -c user.email="bigwhoop@localhost" commit -q -a -m "tmp 0001-0018"
python3 - "$S/backends/platform/android/events.cpp" <<'PY'
import sys
cpp = sys.argv[1]

def cambiar(fichero, viejo, nuevo):
    s = open(fichero, encoding="utf-8").read()
    assert s.count(viejo) == 1, f"{fichero}: no encuentro {viejo[:70]!r}"
    open(fichero, "w", encoding="utf-8").write(s.replace(viejo, nuevo))

cambiar(cpp, """static bool bigWhoopMenuKeyByName(const Common::String &name, Common::KeyState &kbd) {
	if (name.size() == 1""", """static bool bigWhoopMenuKeyByName(const Common::String &name, Common::KeyState &kbd) {
	// Big Whoop: "ctrl+", "alt+" and "shift+" in front add the modifier (Ctrl+Alt+X skips the copy
	// protection of the Leisure Suit Larry games in SCI)
	static const struct { const char *prefix; byte flag; } modifiers[] = {
		{ "ctrl+", Common::KBD_CTRL }, { "alt+", Common::KBD_ALT }, { "shift+", Common::KBD_SHIFT }
	};
	for (const auto &m : modifiers) {
		if (name.hasPrefix(m.prefix)) {
			if (!bigWhoopMenuKeyByName(name.substr(strlen(m.prefix)), kbd))
				return false;
			kbd.flags |= m.flag;
			return true;
		}
	}
	if (name.size() == 1""")
PY
git -C "$S" -c user.name="Big Whoop" -c user.email="bigwhoop@localhost" commit -q -a -F - <<'MSG'
ANDROID: Big Whoop menu keys: Ctrl, Alt and Shift combinations

Big Whoop (D-040): the "Keys" panel of the launcher's pause menu sends
one key to the game ("key\tNAME" in order.txt, patch 0012). Names can
now start with "ctrl+", "alt+" and "shift+", which add the modifier,
e.g. "ctrl+alt+x".

Ctrl+Alt+X skips the copy protection questions of the Leisure Suit
Larry games (Spanish versions, whose answers are hard to find), and the
handhelds have no keyboard to type it.

To test: Leisure Suit Larry 3, at the copy protection screen: Start,
Keys, Ctrl+Alt+X: the game goes on.
MSG
git -C "$S" format-patch -1 --no-signature --zero-commit -o /tmp/p19 >/dev/null
mv /tmp/p19/0001-*.patch "$P/patches/0019-android-menu-teclas-con-ctrl-alt.patch"
rm -rf /tmp/p19
git -C "$S" checkout -f --detach "$PIN"
for p in "$P"/patches/0*.patch; do git -C "$S" apply --check "$p" && git -C "$S" apply "$p"; done
echo "OK 0019"

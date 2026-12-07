#!/usr/bin/env bash
# Genera patches/0013: en Fascination (CD), la pantalla «F1 Demo / F2 Game» se elige tocando (D-017).
set -euo pipefail
P="/mnt/c/Proyecto/Big Whoop"
S=~/build/scummvm
PIN=9398bd8031dd8b0b000ca5e94264c913eab22358
git -C "$S" checkout -f --detach "$PIN"
for p in 0001 0002 0003 0004 0005 0006 0007 0008 0009 0010 0011 0012; do git -C "$S" apply "$P"/patches/$p-*.patch; done
git -C "$S" -c user.name="Big Whoop" -c user.email="bigwhoop@localhost" commit -q -a -m "tmp 0001-0012"
python3 - "$S/engines/gob/util.cpp" <<'PY'
import sys
cpp = sys.argv[1]

def cambiar(fichero, viejo, nuevo):
    s = open(fichero, encoding="utf-8").read()
    assert s.count(viejo) == 1, f"{fichero}: no encuentro {viejo[:70]!r}"
    open(fichero, "w", encoding="utf-8").write(s.replace(viejo, nuevo))

cambiar(cpp, """		case Common::EVENT_LBUTTONDOWN:
			_mouseButtons = (MouseButtons) (((uint32) _mouseButtons) | ((uint32) kMouseButtonsLeft));
			break;""", """		case Common::EVENT_LBUTTONDOWN:
			_mouseButtons = (MouseButtons) (((uint32) _mouseButtons) | ((uint32) kMouseButtonsLeft));
			fascinationIntroChoice(event, true);
			break;""")

cambiar(cpp, """		case Common::EVENT_LBUTTONUP:
			_mouseButtons = (MouseButtons) (((uint32) _mouseButtons) & ~((uint32) kMouseButtonsLeft));
			break;""", """		case Common::EVENT_LBUTTONUP:
			_mouseButtons = (MouseButtons) (((uint32) _mouseButtons) & ~((uint32) kMouseButtonsLeft));
			fascinationIntroChoice(event, false);
			break;""")

cambiar(cpp, """void Util::processInput(bool scroll) {""", """// Big Whoop (D-017): the CD version of Fascination starts on a screen that only listens to the
// keyboard: "F1 Demo" (top half) and "F2 Game" (bottom half), in INTRO.TOT. A handheld has no
// keyboard, so a click (a tap, or the gamepad's click) on either half presses that key.
void Util::fascinationIntroChoice(const Common::Event &mouse, bool down) {
	if (_vm->getGameType() != kGameTypeFascination || !_vm->isCurrentTot("INTRO.TOT"))
		return;

	Common::Event key;
	key.type = down ? Common::EVENT_KEYDOWN : Common::EVENT_KEYUP;
	if (down) {
		// The screen is 320x200: "F1 Demo" is above the middle, "F2 Game" below it
		const bool top = mouse.mouse.y < 100;
		_fascinationIntroKey = top ? Common::KeyState(Common::KEYCODE_F1, Common::ASCII_F1)
		                           : Common::KeyState(Common::KEYCODE_F2, Common::ASCII_F2);
		key.kbd = _fascinationIntroKey;
		keyDown(key);
		addKeyToBuffer(key.kbd);
	} else if (_fascinationIntroKey.keycode != Common::KEYCODE_INVALID) {
		key.kbd = _fascinationIntroKey;
		keyUp(key);
		_fascinationIntroKey = Common::KeyState();
	}
}

void Util::processInput(bool scroll) {""")

h = cpp.replace("util.cpp", "util.h")
cambiar(h, """	void keyDown(const Common::Event &event);""", """	void keyDown(const Common::Event &event);

	// Big Whoop: Fascination's "F1 Demo / F2 Game" screen by touch (util.cpp)
	Common::KeyState _fascinationIntroKey;
	void fascinationIntroChoice(const Common::Event &mouse, bool down);""")
PY
git -C "$S" -c user.name="Big Whoop" -c user.email="bigwhoop@localhost" commit -q -a -F - <<'MSG'
GOB: Fascination: choose "F1 Demo / F2 Game" with a click

Big Whoop (D-017): the CD version of Fascination starts on a screen
that only listens to the keyboard, "F1 Demo" and "F2 Game" (INTRO.TOT).
On a handheld there is no keyboard, so while INTRO.TOT runs a left
click (a tap, or the gamepad button that clicks) on the top half of
the screen presses F1, and on the bottom half F2. Nothing changes in
any other screen or game.

To test: Fascination CD, at the first screen: tap "F2 Game", the game
starts; tap "F1 Demo", the demo plays.
MSG
git -C "$S" format-patch -1 --no-signature --zero-commit -o /tmp/p13 >/dev/null
mv /tmp/p13/0001-*.patch "$P/patches/0013-gob-fascination-elegir-con-clic.patch"
rm -rf /tmp/p13
git -C "$S" checkout -f --detach "$PIN"
for p in "$P"/patches/0*.patch; do git -C "$S" apply --check "$p" && git -C "$S" apply "$p"; done
echo "OK 0013"

#!/usr/bin/env bash
# Genera patches/0016: con una plantilla de mando, la cruceta mueve el ratón en todos los juegos (D-033).
set -euo pipefail
P="/mnt/c/Proyecto/Big Whoop"
S=~/build/scummvm
PIN=9398bd8031dd8b0b000ca5e94264c913eab22358
git -C "$S" checkout -f --detach "$PIN"
for p in 0001 0002 0003 0004 0005 0006 0007 0008 0009 0010 0011 0012 0013 0014 0015; do git -C "$S" apply "$P"/patches/$p-*.patch; done
git -C "$S" -c user.name="Big Whoop" -c user.email="bigwhoop@localhost" commit -q -a -m "tmp 0001-0015"
python3 - "$S/backends/platform/android/events.cpp" <<'PY'
import sys
cpp = sys.argv[1]

def cambiar(fichero, viejo, nuevo):
    s = open(fichero, encoding="utf-8").read()
    assert s.count(viejo) == 1, f"{fichero}: no encuentro {viejo[:70]!r}"
    open(fichero, "w", encoding="utf-8").write(s.replace(viejo, nuevo))

cambiar(cpp, """//           cursor_lento nada   (no key: the button is left to ScummVM)
// Start, Guide, the D-pad and the sticks are not touched (menu and cursor, as before).""",
"""//           cursor_lento nada   (no key: the button is left to ScummVM)
//   bw_mando_cruceta=raton  the D-pad moves the mouse in every game (D-033). Engines bind the
//           D-pad in their own keymaps (to walk, or as arrow keys), and those win over the global
//           virtual mouse, so without a stick (Retroid Pocket Classic) there was no way to move the
//           cursor. Without the key the D-pad is left to ScummVM (Escape from Monkey Island).
// Start, Guide and the sticks are not touched (menu and cursor, as before).""")

cambiar(cpp, """	case Common::JOYSTICK_BUTTON_RIGHT_STICK: return "bw_mando_r3";
	default: return nullptr;""", """	case Common::JOYSTICK_BUTTON_RIGHT_STICK: return "bw_mando_r3";
	case Common::JOYSTICK_BUTTON_DPAD_UP:
	case Common::JOYSTICK_BUTTON_DPAD_DOWN:
	case Common::JOYSTICK_BUTTON_DPAD_LEFT:
	case Common::JOYSTICK_BUTTON_DPAD_RIGHT: return "bw_mando_cruceta";
	default: return nullptr;""")

cambiar(cpp, """	} else if (action == "cursor_lento") {""", """	} else if (action == "raton") {
		// The events of the global VMOUSEUP/DOWN/LEFT/RIGHT actions (VirtualMouse::kCustomActionVirtualAxis*,
		// private there): full speed while held, L1 (cursor_lento) slows it down.
		out.type = Common::EVENT_CUSTOM_BACKEND_ACTION_AXIS;
		switch (button) {
		case Common::JOYSTICK_BUTTON_DPAD_UP:    out.customType = 10000; break;
		case Common::JOYSTICK_BUTTON_DPAD_DOWN:  out.customType = 10001; break;
		case Common::JOYSTICK_BUTTON_DPAD_LEFT:  out.customType = 10002; break;
		case Common::JOYSTICK_BUTTON_DPAD_RIGHT: out.customType = 10003; break;
		default: return kBigWhoopPadSwallow;
		}
		out.joystick.position = down ? Common::JOYAXIS_MAX : 0;
	} else if (action == "cursor_lento") {""")
PY
git -C "$S" -c user.name="Big Whoop" -c user.email="bigwhoop@localhost" commit -q -a -F - <<'MSG'
ANDROID: Big Whoop gamepad layer: the D-pad can move the mouse

Big Whoop (D-033): engines bind the D-pad in their own keymaps (SCUMM
and SCI walk with it, others use it as arrow keys), and a game keymap
wins over the global virtual mouse. On a handheld without an analog
stick (Retroid Pocket Classic) the cursor could not be moved at all.

New key of the gamepad layer: bw_mando_cruceta=raton. The D-pad is
then sent as the global VMOUSEUP/DOWN/LEFT/RIGHT actions before any
keymap sees it, in every engine. Without the key (profile "original",
used by Escape from Monkey Island) the D-pad is left to ScummVM.

To test: Leisure Suit Larry or Monkey Island with the Classic profile:
the D-pad moves the cursor over the whole screen; L1 slows it down.
MSG
git -C "$S" format-patch -1 --no-signature --zero-commit -o /tmp/p16 >/dev/null
mv /tmp/p16/0001-*.patch "$P/patches/0016-android-cruceta-mueve-el-raton.patch"
rm -rf /tmp/p16
git -C "$S" checkout -f --detach "$PIN"
for p in "$P"/patches/0*.patch; do git -C "$S" apply --check "$p" && git -C "$S" apply "$p"; done
echo "OK 0016"

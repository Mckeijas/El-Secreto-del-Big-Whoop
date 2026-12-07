#!/usr/bin/env bash
# Genera patches/0014: la cruceta que llega como eje HAT (mandos tipo Xbox, Odin 2) también se manda
# como botones de cruceta, para los mapas de mando de ScummVM que usan JOY_UP… (D-028).
set -euo pipefail
P="/mnt/c/Proyecto/Big Whoop"
S=~/build/scummvm
PIN=9398bd8031dd8b0b000ca5e94264c913eab22358
git -C "$S" checkout -f --detach "$PIN"
for p in 0001 0002 0003 0004 0005 0006 0007 0008 0009 0010 0011 0012 0013; do git -C "$S" apply "$P"/patches/$p-*.patch; done
git -C "$S" -c user.name="Big Whoop" -c user.email="bigwhoop@localhost" commit -q -a -m "tmp 0001-0013"
python3 - "$S/backends/platform/android/events.cpp" <<'PY'
import sys
cpp = sys.argv[1]

def cambiar(fichero, viejo, nuevo):
    s = open(fichero, encoding="utf-8").read()
    assert s.count(viejo) == 1, f"{fichero}: no encuentro {viejo[:70]!r}"
    open(fichero, "w", encoding="utf-8").write(s.replace(viejo, nuevo))

cambiar(cpp, """			case JE_JOY_AXIS_HAT_X_bf:
				ev0.joystick.axis = Common::JOYSTICK_AXIS_HAT_X;
				ev0.joystick.position = CLIP<int32>(arg2, Common::JOYAXIS_MIN, Common::JOYAXIS_MAX);
				pushEvent(ev0);
				break;

			case JE_JOY_AXIS_HAT_Y_bf:
				ev0.joystick.axis = Common::JOYSTICK_AXIS_HAT_Y;
				ev0.joystick.position = CLIP<int32>(arg2, Common::JOYAXIS_MIN, Common::JOYAXIS_MAX);
				pushEvent(ev0);
				break;""", """			case JE_JOY_AXIS_HAT_X_bf:
				ev0.joystick.axis = Common::JOYSTICK_AXIS_HAT_X;
				ev0.joystick.position = CLIP<int32>(arg2, Common::JOYAXIS_MIN, Common::JOYAXIS_MAX);
				pushEvent(ev0);
				bigWhoopHatAsDpad(0, ev0);
				break;

			case JE_JOY_AXIS_HAT_Y_bf:
				ev0.joystick.axis = Common::JOYSTICK_AXIS_HAT_Y;
				ev0.joystick.position = CLIP<int32>(arg2, Common::JOYAXIS_MIN, Common::JOYAXIS_MAX);
				pushEvent(ev0);
				bigWhoopHatAsDpad(1, ev0);
				break;""")

cambiar(cpp, """void OSystem_Android::pushEvent(int type, int arg1, int arg2, int arg3,""", """// Big Whoop (D-028): many gamepads (Xbox style, the Odin 2's built-in one) send the D-pad as a hat
// axis, not as D-pad buttons. ScummVM's keymaps (the global virtual mouse, the GUI, and engines like
// Escape from Monkey Island) bind "JOY_UP"... which are buttons, so that D-pad did nothing. Here
// each hat change also becomes D-pad button presses and releases. The axis event is still sent.
static int bigWhoopHatState[2] = { 0, 0 };

void OSystem_Android::bigWhoopHatAsDpad(int hatAxis, const Common::Event &axisEvent) {
	static const Common::JoystickButton buttons[2][2] = {
		{ Common::JOYSTICK_BUTTON_DPAD_LEFT, Common::JOYSTICK_BUTTON_DPAD_RIGHT },
		{ Common::JOYSTICK_BUTTON_DPAD_UP,   Common::JOYSTICK_BUTTON_DPAD_DOWN }
	};
	const int32 position = axisEvent.joystick.position;
	const int now = position > Common::JOYAXIS_MAX / 3 ? 1 : (position < -Common::JOYAXIS_MAX / 3 ? -1 : 0);
	int &before = bigWhoopHatState[hatAxis];
	if (now == before)
		return;

	Common::Event button = axisEvent;
	if (before != 0) {
		button.type = Common::EVENT_JOYBUTTON_UP;
		button.joystick.button = buttons[hatAxis][before > 0 ? 1 : 0];
		pushEvent(button);
	}
	if (now != 0) {
		button.type = Common::EVENT_JOYBUTTON_DOWN;
		button.joystick.button = buttons[hatAxis][now > 0 ? 1 : 0];
		pushEvent(button);
	}
	before = now;
}

void OSystem_Android::pushEvent(int type, int arg1, int arg2, int arg3,""")

h = cpp.replace("events.cpp", "android.h")
s = open(h, encoding="utf-8").read()
viejo = "	void pushEvent(int type, int arg1, int arg2, int arg3, int arg4, int arg5, int arg6);"
assert s.count(viejo) == 1, "android.h: no encuentro pushEvent"
open(h, "w", encoding="utf-8").write(s.replace(viejo, viejo + """
	// Big Whoop: a D-pad sent as a hat axis also becomes D-pad buttons (events.cpp)
	void bigWhoopHatAsDpad(int hatAxis, const Common::Event &axisEvent);"""))
PY
git -C "$S" -c user.name="Big Whoop" -c user.email="bigwhoop@localhost" commit -q -a -F - <<'MSG'
ANDROID: Send a hat-axis D-pad as D-pad buttons too

Big Whoop (D-028): many gamepads (Xbox style, and the Odin 2's
built-in one) report the D-pad as a hat axis (ABS_HAT0X/Y), never as
D-pad buttons. ScummVM's keymaps bind "JOY_UP", "JOY_DOWN"... which
are buttons: the global virtual mouse, the GUI, and engines such as
Escape from Monkey Island, which has no mouse at all and is played
with the arrows. With those gamepads the D-pad did nothing.

Now every change of the hat also sends D-pad button down/up events
(threshold: a third of the axis). The hat axis event is still sent.

To test: Escape from Monkey Island on an Odin 2: the D-pad walks
Guybrush and moves through the menus.
MSG
git -C "$S" format-patch -1 --no-signature --zero-commit -o /tmp/p14 >/dev/null
mv /tmp/p14/0001-*.patch "$P/patches/0014-android-cruceta-hat-como-botones.patch"
rm -rf /tmp/p14
git -C "$S" checkout -f --detach "$PIN"
for p in "$P"/patches/0*.patch; do git -C "$S" apply --check "$p" && git -C "$S" apply "$p"; done
echo "OK 0014"

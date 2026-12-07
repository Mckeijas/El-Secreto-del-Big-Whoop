#!/usr/bin/env bash
# Genera patches/0010: capa de mando de Big Whoop (D-013). El mando se traduce a ratón y teclas
# estándar antes de los mapas de cada motor, según las claves bw_mando_* del ini.
set -euo pipefail
P="/mnt/c/Proyecto/Big Whoop"
S=~/build/scummvm
PIN=9398bd8031dd8b0b000ca5e94264c913eab22358
A="$S/backends/platform/android"
git -C "$S" checkout -f --detach "$PIN"
for p in 0001 0002 0003 0004 0005 0006 0007 0008 0009; do git -C "$S" apply "$P"/patches/$p-*.patch; done
git -C "$S" -c user.name="Big Whoop" -c user.email="bigwhoop@localhost" commit -q -a -m "tmp 0001-0009"
python3 - "$A/events.cpp" <<'PY'
import sys
cpp = sys.argv[1]

def cambiar(fichero, viejo, nuevo):
    s = open(fichero, encoding="utf-8").read()
    assert s.count(viejo) == 1, f"{fichero}: no encuentro {viejo[:70]!r}"
    open(fichero, "w", encoding="utf-8").write(s.replace(viejo, nuevo))

cambiar(cpp, """	JE_TOUCH_HOLD = 0x1101
};""", """	JE_TOUCH_HOLD = 0x1101
};

// Big Whoop: gamepad layer (D-013).
// Every engine defines its own keymaps (about 30 in the collection, each with its own action
// names), and a button in a game keymap wins over the global one. Configuring them one by one
// does not scale and leaves out any engine added later. All the games are mouse driven, so the
// gamepad is translated here into mouse buttons and standard keys before any keymap sees it.
// The launcher writes the profile in the ini:
//   bw_mando=<profile name>  ("original" or empty: no translation, plain ScummVM)
//   bw_mando_<button>=<action>  button: a b x y l1 r1 l2 r2 select l3 r3
//   action: clic_izq clic_der clic_medio esc punto espacio intro f5 rueda_arriba rueda_abajo
//           cursor_lento nada   (no key: the button is left to ScummVM)
// Start, Guide, the D-pad and the sticks are not touched (menu and cursor, as before).
enum {
	kBigWhoopButtonL2 = 100,
	kBigWhoopButtonR2 = 101
};

// VirtualMouse::kCustomActionVirtualMouseSlow (private there): the event of the VMOUSESLOW action
static const Common::CustomEventType kBigWhoopVirtualMouseSlow = 10004;

enum BigWhoopPadResult {
	kBigWhoopPadPass,
	kBigWhoopPadTranslated,
	kBigWhoopPadSwallow
};

static bool s_bigWhoopTriggerDown[2] = { false, false };

static const char *bigWhoopPadKey(int button) {
	switch (button) {
	case Common::JOYSTICK_BUTTON_A: return "bw_mando_a";
	case Common::JOYSTICK_BUTTON_B: return "bw_mando_b";
	case Common::JOYSTICK_BUTTON_X: return "bw_mando_x";
	case Common::JOYSTICK_BUTTON_Y: return "bw_mando_y";
	case Common::JOYSTICK_BUTTON_LEFT_SHOULDER: return "bw_mando_l1";
	case Common::JOYSTICK_BUTTON_RIGHT_SHOULDER: return "bw_mando_r1";
	case kBigWhoopButtonL2: return "bw_mando_l2";
	case kBigWhoopButtonR2: return "bw_mando_r2";
	case Common::JOYSTICK_BUTTON_BACK: return "bw_mando_select";
	case Common::JOYSTICK_BUTTON_LEFT_STICK: return "bw_mando_l3";
	case Common::JOYSTICK_BUTTON_RIGHT_STICK: return "bw_mando_r3";
	default: return nullptr;
	}
}

static bool bigWhoopPadKeyEvent(const Common::String &action, Common::KeyState &kbd) {
	if (action == "esc")
		kbd = Common::KeyState(Common::KEYCODE_ESCAPE, Common::ASCII_ESCAPE);
	else if (action == "punto")
		kbd = Common::KeyState(Common::KEYCODE_PERIOD, '.');
	else if (action == "espacio")
		kbd = Common::KeyState(Common::KEYCODE_SPACE, ' ');
	else if (action == "intro")
		kbd = Common::KeyState(Common::KEYCODE_RETURN, Common::ASCII_RETURN);
	else if (action == "f5")
		kbd = Common::KeyState(Common::KEYCODE_F5, Common::ASCII_F5);
	else
		return false;
	return true;
}

static BigWhoopPadResult bigWhoopTranslatePad(Common::Event &event, const Common::Point &mouse) {
	int button;
	bool down = false;
	bool fromAxis = false;

	if (event.type == Common::EVENT_JOYBUTTON_DOWN || event.type == Common::EVENT_JOYBUTTON_UP) {
		button = event.joystick.button;
		down = event.type == Common::EVENT_JOYBUTTON_DOWN;
	} else if (event.type == Common::EVENT_JOYAXIS_MOTION
	           && (event.joystick.axis == Common::JOYSTICK_AXIS_LEFT_TRIGGER || event.joystick.axis == Common::JOYSTICK_AXIS_RIGHT_TRIGGER)) {
		button = event.joystick.axis == Common::JOYSTICK_AXIS_LEFT_TRIGGER ? kBigWhoopButtonL2 : kBigWhoopButtonR2;
		// Pressed past half way, released below a quarter (so it does not flicker in between)
		down = s_bigWhoopTriggerDown[button - kBigWhoopButtonL2]
		       ? event.joystick.position >= Common::JOYAXIS_MAX / 4
		       : event.joystick.position > Common::JOYAXIS_MAX / 2;
		fromAxis = true;
	} else {
		return kBigWhoopPadPass;
	}

	const bool isTrigger = button == kBigWhoopButtonL2 || button == kBigWhoopButtonR2;
	const bool isTriggerKey = isTrigger && !fromAxis;
	const Common::String profile = g_engine ? ConfMan.get("bw_mando") : Common::String();
	const char *key = bigWhoopPadKey(button);
	const Common::String action = (profile.empty() || profile == "original" || !key) ? Common::String() : ConfMan.get(key);
	if (action.empty()) {
		// Left to ScummVM. L2/R2 as keys were never mapped by this backend.
		return isTriggerKey ? kBigWhoopPadSwallow : kBigWhoopPadPass;
	}

	if (isTrigger) {
		// Some pads report the triggers as keys, others as axes, others as both: one press only,
		// and the axis values in between do not reach the engine.
		const int i = button - kBigWhoopButtonL2;
		if (s_bigWhoopTriggerDown[i] == down)
			return kBigWhoopPadSwallow;
		s_bigWhoopTriggerDown[i] = down;
	}

	Common::Event out;
	out.mouse = mouse;
	if (action == "clic_izq") {
		out.type = down ? Common::EVENT_LBUTTONDOWN : Common::EVENT_LBUTTONUP;
	} else if (action == "clic_der") {
		out.type = down ? Common::EVENT_RBUTTONDOWN : Common::EVENT_RBUTTONUP;
	} else if (action == "clic_medio") {
		out.type = down ? Common::EVENT_MBUTTONDOWN : Common::EVENT_MBUTTONUP;
	} else if (action == "rueda_arriba" || action == "rueda_abajo") {
		if (!down)
			return kBigWhoopPadSwallow;
		out.type = action == "rueda_arriba" ? Common::EVENT_WHEELUP : Common::EVENT_WHEELDOWN;
	} else if (action == "cursor_lento") {
		// Same event the global VMOUSESLOW action sends: the virtual mouse watches for it.
		out.type = Common::EVENT_CUSTOM_BACKEND_ACTION_AXIS;
		out.customType = kBigWhoopVirtualMouseSlow;
		out.joystick.position = down ? Common::JOYAXIS_MAX : 0;
	} else if (bigWhoopPadKeyEvent(action, out.kbd)) {
		out.type = down ? Common::EVENT_KEYDOWN : Common::EVENT_KEYUP;
	} else {
		// "nada" or an unknown action: the button does nothing
		return kBigWhoopPadSwallow;
	}

	event = out;
	return kBigWhoopPadTranslated;
}""")

# L2/R2 as keys: given an id of our own; the layer turns them into its action (or drops them)
cambiar(cpp, """		case AKEYCODE_DPAD_CENTER:
			ev0.joystick.button = Common::JOYSTICK_BUTTON_DPAD_CENTER;
			break;

		default:
			LOGW("unmapped gamepad key: %d", arg2);
			return;
		}
		pushEvent(ev0);
		break;""", """		case AKEYCODE_DPAD_CENTER:
			ev0.joystick.button = Common::JOYSTICK_BUTTON_DPAD_CENTER;
			break;

		case AKEYCODE_BUTTON_L2:
			// Big Whoop: handled by the gamepad layer (bigWhoopTranslatePad)
			ev0.joystick.button = kBigWhoopButtonL2;
			break;

		case AKEYCODE_BUTTON_R2:
			ev0.joystick.button = kBigWhoopButtonR2;
			break;

		default:
			LOGW("unmapped gamepad key: %d", arg2);
			return;
		}
		pushEvent(ev0);
		break;""")

# The translation runs in the main thread, where the ini can be read safely
cambiar(cpp, """	_event_queue_lock->unlock();

	if (Common::isMouseEvent(event)) {
		if (_graphicsManager)""", """	_event_queue_lock->unlock();

	// Big Whoop: gamepad layer (D-013)
	if (pthread_self() == _main_thread) {
		Common::Point mouse;
		if (_graphicsManager)
			mouse = dynamic_cast<AndroidGraphicsManager *>(_graphicsManager)->getMousePosition();
		if (bigWhoopTranslatePad(event, mouse) == kBigWhoopPadSwallow)
			return pollEvent(event);
	}

	if (Common::isMouseEvent(event)) {
		if (_graphicsManager)""")
PY
git -C "$S" -c user.name="Big Whoop" -c user.email="bigwhoop@localhost" commit -q -a -F - <<'MSG'
ANDROID: Gamepad layer: buttons become mouse buttons and keys

Big Whoop (D-013): every engine defines its own keymaps (about 30 in
the collection, each with its own action names), and a button bound in
a game keymap wins over the global one. Configuring them one by one does
not scale and leaves out any engine imported later. All the games are
mouse driven, so the gamepad is now translated into mouse buttons and
standard keys before any keymap sees it.

The launcher writes the profile in scummvm.ini (global or per game):
- bw_mando=<name>: "original" or no key leaves plain ScummVM.
- bw_mando_<button>=<action>, button a b x y l1 r1 l2 r2 select l3 r3;
  action clic_izq clic_der clic_medio esc punto espacio intro f5
  rueda_arriba rueda_abajo cursor_lento nada. A button without a key is
  left to ScummVM.

Press and release are kept, so holding a button holds the mouse button
(patch 0009). L2/R2 work whether the pad reports them as keys, as axes
or as both (one press only). Start, Guide, the D-pad and the sticks are
not touched. The translation runs in pollEvent, in the main thread,
where the ini can be read.

To test: Monkey Island 3 with the Clasico profile: A clicks and held
opens the verb coin, B right clicks, Y skips a cutscene (Esc), X skips
a line (.), Select opens the game menu (F5), L1 slows the cursor.
MSG
git -C "$S" format-patch -1 --no-signature --zero-commit -o /tmp/p10 >/dev/null
mv /tmp/p10/0001-*.patch "$P/patches/0010-android-capa-de-mando.patch"
rm -rf /tmp/p10
git -C "$S" checkout -f --detach "$PIN"
for p in "$P"/patches/0*.patch; do git -C "$S" apply --check "$p" && git -C "$S" apply "$p"; done
echo "OK 0010"

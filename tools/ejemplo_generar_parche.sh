#!/usr/bin/env bash
# Genera patches/0009: mantener A o el dedo = mantener el botón izquierdo (menú de verbos de Monkey 3).
set -euo pipefail
P="/mnt/c/Proyecto/Big Whoop"
S=~/build/scummvm
PIN=9398bd8031dd8b0b000ca5e94264c913eab22358
A="$S/backends/platform/android"
J="$A/org/scummvm/scummvm"
git -C "$S" checkout -f --detach "$PIN"
for p in 0001 0002 0003 0004 0005 0006 0007 0008; do git -C "$S" apply "$P"/patches/$p-*.patch; done
git -C "$S" -c user.name="Big Whoop" -c user.email="bigwhoop@localhost" commit -q -a -m "tmp 0001-0008"
python3 - "$J/ScummVMEvents.java" "$A/events.cpp" <<'PY'
import sys
evs, cpp = sys.argv[1:3]

def cambiar(fichero, viejo, nuevo):
    s = open(fichero, encoding="utf-8").read()
    assert s.count(viejo) == 1, f"{fichero}: no encuentro {viejo[:70]!r}"
    open(fichero, "w", encoding="utf-8").write(s.replace(viejo, nuevo))

# --- ScummVMEvents.java ------------------------------------------------------------------
cambiar(evs, """	public static final int JE_LAUNCHER_MENU = 0x1100;
""", """	public static final int JE_LAUNCHER_MENU = 0x1100;
	public static final int JE_TOUCH_HOLD = 0x1101;
""")

cambiar(evs, """	final static int MSG_REPEAT = 4;
""", """	final static int MSG_REPEAT = 4;
	final static int MSG_TOUCH_HOLD = 5;

	// Big Whoop: a finger held still holds the left mouse button until it is lifted (games like
	// The Curse of Monkey Island open their verb menu while the button is held). A quick tap is
	// still a normal click.
	final static int TOUCH_HOLD_MS = 350;
	private boolean _touchHolding = false;
	private boolean _touchHoldSuppressTap = false;
	private int _touchHoldX = 0;
	private int _touchHoldY = 0;

	private void releaseTouchHold() {
		_handler.removeMessages(MSG_TOUCH_HOLD);
		if (_touchHolding) {
			_touchHolding = false;
			_scummvm.pushEvent(JE_TOUCH_HOLD, 0, _touchHoldX, _touchHoldY, 0, 0, 0);
		}
	}
""")

cambiar(evs, """		} else if (msg.what == MSG_LONG_TOUCH_EVENT) {""", """		} else if (msg.what == MSG_TOUCH_HOLD) {
			if (!_touchHolding && !_multitouchHelper.isMultitouchMode() && getTouchMode() != TOUCH_MODE_GAMEPAD && !_doubleTapMode) {
				_touchHolding = true;
				_touchHoldSuppressTap = true;
				_scummvm.pushEvent(JE_TOUCH_HOLD, 1, _touchHoldX, _touchHoldY, 0, 0, 0);
				if (_currentView != null) {
					_currentView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
				}
			}
		} else if (msg.what == MSG_LONG_TOUCH_EVENT) {""")

cambiar(evs, """			switch (action) {
				case MotionEvent.ACTION_UP:
					_handler.removeMessages(MSG_LONG_TOUCH_EVENT);
					v.performClick();
					break;""", """			switch (action) {
				case MotionEvent.ACTION_UP:
					_handler.removeMessages(MSG_LONG_TOUCH_EVENT);
					releaseTouchHold();
					v.performClick();
					break;
				case MotionEvent.ACTION_CANCEL:
					releaseTouchHold();
					break;""")

cambiar(evs, """			if (_multitouchHelper.handleMotionEvent(event)) {
				_handler.removeMessages(MSG_LONG_TOUCH_EVENT);
				return true;
			}""", """			if (_multitouchHelper.handleMotionEvent(event)) {
				_handler.removeMessages(MSG_LONG_TOUCH_EVENT);
				releaseTouchHold();
				return true;
			}""")

cambiar(evs, """		if (_touchMode != TOUCH_MODE_GAMEPAD) {
			_scummvm.pushEvent(JE_DOWN, (int)e.getX(), (int)e.getY(), 0, 0, 0, 0);
		}
		return true;""", """		if (_touchMode != TOUCH_MODE_GAMEPAD) {
			_scummvm.pushEvent(JE_DOWN, (int)e.getX(), (int)e.getY(), 0, 0, 0, 0);
			// Big Whoop: if the finger stays still, hold the left button
			_touchHoldSuppressTap = false;
			_touchHoldX = (int)e.getX();
			_touchHoldY = (int)e.getY();
			_handler.removeMessages(MSG_TOUCH_HOLD);
			_handler.sendMessageDelayed(_handler.obtainMessage(MSG_TOUCH_HOLD), TOUCH_HOLD_MS);
		}
		return true;""")

cambiar(evs, """		_handler.removeMessages(MSG_LONG_TOUCH_EVENT);
//		Log.d(ScummVM.LOG_TAG, "onScroll");""", """		_handler.removeMessages(MSG_LONG_TOUCH_EVENT);
		// Moving before the hold time means moving the cursor, not holding the button
		_handler.removeMessages(MSG_TOUCH_HOLD);
		if (_touchHolding) {
			_touchHoldX = (int)e2.getX();
			_touchHoldY = (int)e2.getY();
		}
//		Log.d(ScummVM.LOG_TAG, "onScroll");""")

cambiar(evs, """		_handler.removeMessages(MSG_LONG_TOUCH_EVENT);
		if (_touchMode != TOUCH_MODE_GAMEPAD) {
			_scummvm.pushEvent(JE_TAP, (int)e.getX(), (int)e.getY(),""", """		_handler.removeMessages(MSG_LONG_TOUCH_EVENT);
		_handler.removeMessages(MSG_TOUCH_HOLD);
		if (_touchHoldSuppressTap) {
			// The button was already held and released: no extra click
			_touchHoldSuppressTap = false;
			return true;
		}
		if (_touchMode != TOUCH_MODE_GAMEPAD) {
			_scummvm.pushEvent(JE_TAP, (int)e.getX(), (int)e.getY(),""")

cambiar(evs, """		_doubleTapMode = true;
		_handler.removeMessages(MSG_LONG_TOUCH_EVENT);""", """		_doubleTapMode = true;
		_handler.removeMessages(MSG_LONG_TOUCH_EVENT);
		_handler.removeMessages(MSG_TOUCH_HOLD);""")

# --- events.cpp -------------------------------------------------------------------------
cambiar(cpp, """	JE_LAUNCHER_MENU = 0x1100
};""", """	JE_LAUNCHER_MENU = 0x1100,
	JE_TOUCH_HOLD = 0x1101
};""")

cambiar(cpp, """	case JE_GAMEPAD:
		switch (arg1) {""", """	case JE_GAMEPAD:
		// Big Whoop: Android repeats a held button (arg5 is the repeat count) and every repeat
		// became a new press, so holding A was read as many quick clicks (the verb menu of The
		// Curse of Monkey Island opened and closed at once). Repeats are kept for the D-pad only.
		if (arg1 == AKEY_EVENT_ACTION_DOWN && arg5 > 0 && (arg2 < AKEYCODE_DPAD_UP || arg2 > AKEYCODE_DPAD_CENTER))
			return;

		switch (arg1) {""")

cambiar(cpp, """	case JE_LAUNCHER_MENU:
		s_launcherMenuAction = arg1;
		break;
""", """	case JE_LAUNCHER_MENU:
		s_launcherMenuAction = arg1;
		break;

	case JE_TOUCH_HOLD:
		// Big Whoop: a finger held still (arg1 = 1) holds the left button until it is lifted
		// (arg1 = 0). In touchpad mode the click is where the cursor is; otherwise under the finger.
		pushDelayedTouchMouseBtnEvents();
		if (_touch_mode == TOUCH_MODE_TOUCHPAD) {
			ev0.mouse = dynamic_cast<AndroidGraphicsManager *>(_graphicsManager)->getMousePosition();
		} else {
			ev0.mouse.x = arg2;
			ev0.mouse.y = arg3;
			if (arg1) {
				ev0.type = Common::EVENT_MOUSEMOVE;
				pushEvent(ev0);
			}
		}
		ev0.type = arg1 ? Common::EVENT_LBUTTONDOWN : Common::EVENT_LBUTTONUP;
		pushEvent(ev0);
		break;
""")
PY
git -C "$S" -c user.name="Big Whoop" -c user.email="bigwhoop@localhost" commit -q -a -F - <<'MSG'
ANDROID: Holding A or a finger holds the left mouse button

Big Whoop: The Curse of Monkey Island opens its verb menu while the left
button is held. On Android that did not work:
- Gamepad: Android repeats a held button and each repeat became a new
  press, so the game saw many quick clicks and the menu closed at once.
  Repeated presses are now ignored, except for the D-pad.
- Touch: a tap only clicks when the finger is lifted. Now a finger held
  still for 350 ms presses the left button (with haptic feedback) until it
  is lifted; moving it meanwhile moves the cursor. A quick tap is still a
  normal click, and two fingers still give the right click.
MSG
git -C "$S" format-patch -1 --no-signature --zero-commit -o /tmp/p9 >/dev/null
mv /tmp/p9/0001-*.patch "$P/patches/0009-android-mantener-pulsado.patch"
rm -rf /tmp/p9
git -C "$S" checkout -f --detach "$PIN"
for p in "$P"/patches/0*.patch; do git -C "$S" apply --check "$p" && git -C "$S" apply "$p"; done
echo "OK 0009"

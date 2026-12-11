#!/usr/bin/env bash
# Genera patches/0021: acción "teclado" de la capa de mando, que saca o quita el teclado en
# pantalla en cualquier juego (D-045). Sin el icono de ScummVM (parche 0015) no había forma de
# sacarlo cuando el juego no lo pide solo (guardar partida en The Curse of Monkey Island).
set -euo pipefail
P="/mnt/c/Proyecto/Big Whoop"
S=~/build/scummvm
A="$S/backends/platform/android"
PIN=9398bd8031dd8b0b000ca5e94264c913eab22358
git -C "$S" checkout -f --detach "$PIN"
for p in "$P"/patches/00{01..20}-*.patch; do git -C "$S" apply "$p"; done
git -C "$S" -c user.name="Big Whoop" -c user.email="bigwhoop@localhost" commit -q -a -m "tmp 0001-0020"
python3 - "$A" <<'PY'
import sys
a = sys.argv[1]

def cambiar(fichero, viejo, nuevo):
    fichero = f"{a}/{fichero}"
    s = open(fichero, encoding="utf-8").read()
    assert s.count(viejo) == 1, f"{fichero}: no encuentro {viejo[:70]!r}"
    open(fichero, "w", encoding="utf-8").write(s.replace(viejo, nuevo))

# Java: método que saca o quita el teclado aunque Android crea que hay un teclado físico
cambiar("org/scummvm/scummvm/ScummVM.java",
"""	abstract protected void showVirtualKeyboard(boolean enable);
""",
"""	abstract protected void showVirtualKeyboard(boolean enable);

	// Big Whoop (D-045): the gamepad layer's "teclado" action
	abstract protected void toggleVirtualKeyboard();
""")

cambiar("org/scummvm/scummvm/ScummVMActivity.java",
"""		@Override
		protected void showOnScreenControls(final int enableMask) {""",
"""		@Override
		protected void toggleVirtualKeyboard() {
			// Big Whoop (D-045): shown even if Android reports a hardware keyboard (some
			// handhelds report their built-in pad as one)
			runOnUiThread(ScummVMActivity.this::toggleScreenKeyboard);
		}

		@Override
		protected void showOnScreenControls(final int enableMask) {""")

# JNI
cambiar("jni-android.h",
"""	static void showVirtualKeyboard(bool enable);
""",
"""	static void showVirtualKeyboard(bool enable);
	static void toggleVirtualKeyboard();
""")
cambiar("jni-android.h",
"""	static jmethodID _MID_showVirtualKeyboard;
""",
"""	static jmethodID _MID_showVirtualKeyboard;
	static jmethodID _MID_toggleVirtualKeyboard;
""")
cambiar("jni-android.cpp",
"""jmethodID JNI::_MID_showVirtualKeyboard = 0;
""",
"""jmethodID JNI::_MID_showVirtualKeyboard = 0;
jmethodID JNI::_MID_toggleVirtualKeyboard = 0;
""")
cambiar("jni-android.cpp",
"""void JNI::showVirtualKeyboard(bool enable) {""",
"""void JNI::toggleVirtualKeyboard() {
	JNIEnv *env = JNI::getEnv();

	env->CallVoidMethod(_jobj, _MID_toggleVirtualKeyboard);

	if (env->ExceptionCheck()) {
		LOGE("Error trying to toggle virtual keyboard");

		env->ExceptionDescribe();
		env->ExceptionClear();
	}
}

void JNI::showVirtualKeyboard(bool enable) {""")
cambiar("jni-android.cpp",
"""	FIND_METHOD(, showVirtualKeyboard, "(Z)V");
""",
"""	FIND_METHOD(, showVirtualKeyboard, "(Z)V");
	FIND_METHOD(, toggleVirtualKeyboard, "()V");
""")

# Capa de mando
cambiar("events.cpp",
"""//           juego   the button is left to ScummVM too, even if [scummvm] gives it an action: a game
//                   section can hand back one button of the global profile (D-043)""",
"""//           juego   the button is left to ScummVM too, even if [scummvm] gives it an action: a game
//                   section can hand back one button of the global profile (D-043)
//           teclado shows or hides the on-screen keyboard, in any game (D-045)""")
cambiar("events.cpp",
"""	} else if (action == "cursor_lento") {""",
"""	} else if (action == "teclado") {
		// On press only; the game never sees the button
		if (down)
			JNI::toggleVirtualKeyboard();
		return kBigWhoopPadSwallow;
	} else if (action == "cursor_lento") {""")
PY
git -C "$S" -c user.name="Big Whoop" -c user.email="bigwhoop@localhost" commit -q -a -F - <<'MSG'
ANDROID: Big Whoop gamepad layer: "teclado" toggles the keyboard

Big Whoop (D-045): patch 0015 removed ScummVM's on-screen menu and
keyboard icons, so the on-screen keyboard only appeared when a game
asked for it. Some games never ask (naming a saved game in The Curse of
Monkey Island) and there was no way to type.

New action "teclado": each press shows or hides the on-screen keyboard
(toggleScreenKeyboard, as a long press on the old icon did), even if
Android reports a hardware keyboard. The game does not see the button.

To test: The Curse of Monkey Island, save a game, press the button: the
keyboard appears, type a name and Enter; press it again: it hides.
MSG
git -C "$S" format-patch -1 --no-signature --zero-commit -o /tmp/p21 >/dev/null
mv /tmp/p21/0001-*.patch "$P/patches/0021-android-mando-accion-teclado.patch"
rm -rf /tmp/p21
git -C "$S" checkout -f --detach "$PIN"
for p in "$P"/patches/0*.patch; do git -C "$S" apply --check "$p" && git -C "$S" apply "$p"; done
echo "OK 0021"

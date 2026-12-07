#!/usr/bin/env bash
# Genera patches/0012: el menú de pausa manda teclas al juego (F1, F2, Esc, números...) (D-017).
set -euo pipefail
P="/mnt/c/Proyecto/Big Whoop"
S=~/build/scummvm
PIN=9398bd8031dd8b0b000ca5e94264c913eab22358
A="$S/backends/platform/android"
git -C "$S" checkout -f --detach "$PIN"
for p in 0001 0002 0003 0004 0005 0006 0007 0008 0009 0010 0011; do git -C "$S" apply "$P"/patches/$p-*.patch; done
git -C "$S" -c user.name="Big Whoop" -c user.email="bigwhoop@localhost" commit -q -a -m "tmp 0001-0011"
python3 - "$A/events.cpp" <<'PY'
import sys
cpp = sys.argv[1]

def cambiar(fichero, viejo, nuevo):
    s = open(fichero, encoding="utf-8").read()
    assert s.count(viejo) == 1, f"{fichero}: no encuentro {viejo[:70]!r}"
    open(fichero, "w", encoding="utf-8").write(s.replace(viejo, nuevo))

# La tecla pedida y cómo se traduce su nombre
cambiar(cpp, """static void launcherMenuAction(int action);

""", """static void launcherMenuAction(int action);

// Big Whoop: a key asked for by the launcher's pause menu ("key\\tNAME" in order.txt), for the
// screens that only listen to the keyboard (F1/F2 to choose, Esc, a digit, Y/N...). pollEvent()
// presses it and releases it a moment later, so engines that poll the key state see it too.
static Common::KeyState s_bigWhoopMenuKey;
static int s_bigWhoopMenuKeyStage = 0; // 0 nothing, 1 press it, 2 release it
static uint32 s_bigWhoopMenuKeyTime = 0;

// f1..f12, esc, intro, espacio, tab, retroceso, a single letter a-z or digit 0-9
static bool bigWhoopMenuKeyByName(const Common::String &name, Common::KeyState &kbd) {
	if (name.size() == 1 && name[0] >= 'a' && name[0] <= 'z') {
		kbd = Common::KeyState((Common::KeyCode)(Common::KEYCODE_a + (name[0] - 'a')), name[0]);
	} else if (name.size() == 1 && name[0] >= '0' && name[0] <= '9') {
		kbd = Common::KeyState((Common::KeyCode)(Common::KEYCODE_0 + (name[0] - '0')), name[0]);
	} else if (name.size() >= 2 && name.size() <= 3 && name[0] == 'f' && atoi(name.c_str() + 1) >= 1 && atoi(name.c_str() + 1) <= 12) {
		const int n = atoi(name.c_str() + 1) - 1;
		kbd = Common::KeyState((Common::KeyCode)(Common::KEYCODE_F1 + n), Common::ASCII_F1 + n);
	} else if (name == "esc") {
		kbd = Common::KeyState(Common::KEYCODE_ESCAPE, Common::ASCII_ESCAPE);
	} else if (name == "intro") {
		kbd = Common::KeyState(Common::KEYCODE_RETURN, Common::ASCII_RETURN);
	} else if (name == "espacio") {
		kbd = Common::KeyState(Common::KEYCODE_SPACE, ' ');
	} else if (name == "tab") {
		kbd = Common::KeyState(Common::KEYCODE_TAB, Common::ASCII_TAB);
	} else if (name == "retroceso") {
		kbd = Common::KeyState(Common::KEYCODE_BACKSPACE, Common::ASCII_BACKSPACE);
	} else {
		return false;
	}
	return true;
}

""")

# order.txt: "key\\tNAME"
cambiar(cpp, """		} else if (verb == "dialog" && number >= 1 && number <= 3) {""", """		} else if (verb == "key") {
			if (bigWhoopMenuKeyByName(launcherMenuField(command, 1), s_bigWhoopMenuKey))
				s_bigWhoopMenuKeyStage = 1;
		} else if (verb == "dialog" && number >= 1 && number <= 3) {""")

# Pulsarla y soltarla desde pollEvent, en el hilo principal
cambiar(cpp, """		if (s_launcherMenuAction != 0) {
			int menuAction = s_launcherMenuAction;
			s_launcherMenuAction = 0;
			launcherMenuAction(menuAction);
		}
	}

	_event_queue_lock->lock();""", """		if (s_launcherMenuAction != 0) {
			int menuAction = s_launcherMenuAction;
			s_launcherMenuAction = 0;
			launcherMenuAction(menuAction);
		}

		// Big Whoop: the key asked for by the pause menu, pressed now and released 150 ms later
		if (s_bigWhoopMenuKeyStage == 1 || (s_bigWhoopMenuKeyStage == 2 && getMillis(true) - s_bigWhoopMenuKeyTime >= 150)) {
			event = Common::Event();
			event.type = s_bigWhoopMenuKeyStage == 1 ? Common::EVENT_KEYDOWN : Common::EVENT_KEYUP;
			event.kbd = s_bigWhoopMenuKey;
			s_bigWhoopMenuKeyTime = getMillis(true);
			s_bigWhoopMenuKeyStage = s_bigWhoopMenuKeyStage == 1 ? 2 : 0;
			return true;
		}
	}

	_event_queue_lock->lock();""")
PY
python3 - "$A/org/scummvm/scummvm/ScummVMActivity.java" <<'PY'
import sys
f = sys.argv[1]
s = open(f, encoding="utf-8").read()
viejo = """then "save\\tSLOT\\tDESCRIPTION", "load\\tSLOT" or "dialog\\tACTION"."""
assert s.count(viejo) == 1, "no encuentro el comentario de MENU_ACTION_ORDER"
s = s.replace(viejo, """then "save\\tSLOT\\tDESCRIPTION", "load\\tSLOT", "dialog\\tACTION" or "key\\tNAME"
	 * (a key for the game: f1..f12, esc, intro, espacio, tab, retroceso, a-z, 0-9).""")
open(f, "w", encoding="utf-8").write(s)
PY
git -C "$S" -c user.name="Big Whoop" -c user.email="bigwhoop@localhost" commit -q -a -F - <<'MSG'
ANDROID: Let the launcher's menu send a key to the game

Big Whoop (D-017): some games stop on screens that only listen to the
keyboard, like Fascination asking for F1 or F2 at the start, and the
handheld has no keyboard. The pause menu now has a keys screen, and a
"key\tNAME" line in order.txt (f1..f12, esc, intro, espacio, tab,
retroceso, a-z, 0-9) is pressed by pollEvent() as soon as the game
resumes and released 150 ms later, so engines that read the key buffer
and engines that poll the key state both see it.

To test: Fascination, at the F1/F2 screen: Start, Teclas, F1: the game
goes on as if F1 had been pressed.
MSG
git -C "$S" format-patch -1 --no-signature --zero-commit -o /tmp/p12 >/dev/null
mv /tmp/p12/0001-*.patch "$P/patches/0012-android-menu-propio-teclas.patch"
rm -rf /tmp/p12
git -C "$S" checkout -f --detach "$PIN"
for p in "$P"/patches/0*.patch; do git -C "$S" apply --check "$p" && git -C "$S" apply "$p"; done
echo "OK 0012"

#!/usr/bin/env bash
# Genera patches/0017: el menú de pausa y el panel de la segunda pantalla no preguntan al motor
# mientras el juego aún está arrancando (D-038). Antes, en la Thor, los juegos SCI, Discworld,
# Crusader o Broken Sword 2 se cerraban nada más entrar.
set -euo pipefail
P="/mnt/c/Proyecto/Big Whoop"
S=~/build/scummvm
PIN=9398bd8031dd8b0b000ca5e94264c913eab22358
git -C "$S" checkout -f --detach "$PIN"
for p in 0001 0002 0003 0004 0005 0006 0007 0008 0009 0010 0011 0012 0013 0014 0015 0016; do git -C "$S" apply "$P"/patches/$p-*.patch; done
git -C "$S" -c user.name="Big Whoop" -c user.email="bigwhoop@localhost" commit -q -a -m "tmp 0001-0016"
python3 - "$S/backends/platform/android/events.cpp" "$S/backends/platform/android/android.cpp" <<'PY'
import sys
cpp, android = sys.argv[1], sys.argv[2]

def cambiar(fichero, viejo, nuevo, veces=1):
    s = open(fichero, encoding="utf-8").read()
    assert s.count(viejo) == veces, f"{fichero}: {s.count(viejo)} veces {viejo[:70]!r}"
    open(fichero, "w", encoding="utf-8").write(s.replace(viejo, nuevo))

cambiar(cpp, """static volatile int s_launcherMenuAction = 0;
""", """static volatile int s_launcherMenuAction = 0;

// Big Whoop: the launcher's pause menu and the panel on a second screen may ask for the engine
// state while a game is still starting. g_engine exists from createInstance() on, but engines
// finish setting up only inside run() (SCI sets its version there, Tinsel creates its movie
// player), and canSaveGameStateCurrently()/canLoadGameStateCurrently() crashed them. Actions
// now wait until the engine has been running for a while; with no engine they are dropped.
static const uint32 kLauncherMenuSettleMs = 3000;
static uint32 s_launcherMenuEngineSince = 0;

// Called from OSystem_Android::engineInit()
void launcherMenuEngineStarted(uint32 now) {
	s_launcherMenuEngineSince = now;
}

static int launcherMenuTakeAction(bool engineRunning, uint32 now) {
	if (s_launcherMenuAction == 0)
		return 0;
	if (!engineRunning) {
		s_launcherMenuAction = 0;
		return 0;
	}
	if (now - s_launcherMenuEngineSince < kLauncherMenuSettleMs)
		return 0; // kept for later
	int action = s_launcherMenuAction;
	s_launcherMenuAction = 0;
	return action;
}
""")

cambiar(cpp, """		if (s_launcherMenuAction != 0) {
			int menuAction = s_launcherMenuAction;
			s_launcherMenuAction = 0;
			launcherMenuAction(menuAction);
		}
""", """		if (int menuAction = launcherMenuTakeAction(_engineRunning, getMillis(true)))
			launcherMenuAction(menuAction);
""", veces=2)

cambiar(android, """void OSystem_Android::engineInit() {
	_engineRunning = true;
""", """void launcherMenuEngineStarted(uint32 now); // events.cpp (Big Whoop)

void OSystem_Android::engineInit() {
	_engineRunning = true;
	launcherMenuEngineStarted(getMillis(true));
""")
PY
git -C "$S" -c user.name="Big Whoop" -c user.email="bigwhoop@localhost" commit -q -a -F - <<'MSG'
ANDROID: Big Whoop menu: do not ask a game that is still starting

Big Whoop (D-038): the panel on the second screen of the AYN Thor asks
the engine for its saves (MENU_ACTION_PREPARE) right after a game is
launched. g_engine exists from createInstance() on, but engines only
finish setting up inside run(): SCI asserted in getSciVersion() and
crashed in canLoadGameStateCurrently(), so SCI games (and others) closed
as soon as they started, only on devices with a second screen.

Launcher menu actions are now kept until the engine has been running
for 3 seconds (engineInit() starts the clock); with no engine running
they are dropped.

To test: on the Thor, Larry 3 or Laura Bow 2 with the panel on the
second screen: the game starts and the panel lists its saves.
MSG
git -C "$S" format-patch -1 --no-signature --zero-commit -o /tmp/p17 >/dev/null
mv /tmp/p17/0001-*.patch "$P/patches/0017-android-menu-no-preguntar-al-arrancar.patch"
rm -rf /tmp/p17
git -C "$S" checkout -f --detach "$PIN"
for p in "$P"/patches/0*.patch; do git -C "$S" apply --check "$p" && git -C "$S" apply "$p"; done
echo "OK 0017"

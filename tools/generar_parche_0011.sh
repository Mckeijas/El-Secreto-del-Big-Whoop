#!/usr/bin/env bash
# Genera patches/0011: el menú de pausa cambia el shader en directo (D-014), ampliando lo del 0008.
set -euo pipefail
P="/mnt/c/Proyecto/Big Whoop"
S=~/build/scummvm
PIN=9398bd8031dd8b0b000ca5e94264c913eab22358
A="$S/backends/platform/android"
git -C "$S" checkout -f --detach "$PIN"
for p in 0001 0002 0003 0004 0005 0006 0007 0008 0009 0010; do git -C "$S" apply "$P"/patches/$p-*.patch; done
git -C "$S" -c user.name="Big Whoop" -c user.email="bigwhoop@localhost" commit -q -a -m "tmp 0001-0010"
python3 - "$A/events.cpp" <<'PY'
import sys
cpp = sys.argv[1]

def cambiar(fichero, viejo, nuevo):
    s = open(fichero, encoding="utf-8").read()
    assert s.count(viejo) == 1, f"{fichero}: no encuentro {viejo[:70]!r}"
    open(fichero, "w", encoding="utf-8").write(s.replace(viejo, nuevo))

# Aplicar: el shader va en la misma transacción que el resto de la imagen
cambiar(cpp, """	if (ConfMan.hasKey("filtering"))
		g_system->setFeatureState(OSystem::kFeatureFilteringMode, ConfMan.getBool("filtering"));
	g_system->endGFXTransaction();""", """	if (ConfMan.hasKey("filtering"))
		g_system->setFeatureState(OSystem::kFeatureFilteringMode, ConfMan.getBool("filtering"));
	// Big Whoop: shader from shaders.dat ("default" = none), as base/main.cpp and
	// Engine::initCommonGFX() set it when a game starts
	if (ConfMan.hasKey("shader"))
		g_system->setShader(ConfMan.getPath("shader"));
	g_system->endGFXTransaction();""")

# Contarlo en state.txt
cambiar(cpp, """	if (ConfMan.hasKey("stretch_mode"))
		out += Common::String::format("stretch_mode\\t%s\\n", launcherMenuClean(ConfMan.get("stretch_mode")).c_str());
""", """	if (ConfMan.hasKey("stretch_mode"))
		out += Common::String::format("stretch_mode\\t%s\\n", launcherMenuClean(ConfMan.get("stretch_mode")).c_str());
	if (ConfMan.hasKey("shader"))
		out += Common::String::format("shader\\t%s\\n", launcherMenuClean(ConfMan.get("shader")).c_str());
""")

# Aceptar "set shader" en order.txt
cambiar(cpp, """		if (key == "stretch_mode" && !value.empty()) {
			ConfMan.set(key, value);
			graphicsChanged = true;
		}""", """		if ((key == "stretch_mode" || key == "shader") && !value.empty()) {
			ConfMan.set(key, value);
			graphicsChanged = true;
		}""")
PY
git -C "$S" -c user.name="Big Whoop" -c user.email="bigwhoop@localhost" commit -q -a -F - <<'MSG'
ANDROID: Let the launcher's menu change the shader

Big Whoop (D-014): the picture screen of the pause menu can now change
the shader too, and the change is seen as soon as the game resumes.
state.txt has a "shader" line (a path inside shaders.dat, or "default"
for none), and a "set shader" line in order.txt is saved to the game's
domain and applied with setShader() in the same graphics transaction as
the other picture options (patch 0008), like base/main.cpp and
Engine::initCommonGFX() do when a game starts.

To test: Start, Imagen, Shader: CRT curvo, back to the game: the CRT
is shown at once. Ninguno takes it away.
MSG
git -C "$S" format-patch -1 --no-signature --zero-commit -o /tmp/p11 >/dev/null
mv /tmp/p11/0001-*.patch "$P/patches/0011-android-menu-propio-shader.patch"
rm -rf /tmp/p11
git -C "$S" checkout -f --detach "$PIN"
for p in "$P"/patches/0*.patch; do git -C "$S" apply --check "$p" && git -C "$S" apply "$p"; done
echo "OK 0011"

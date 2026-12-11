#!/usr/bin/env bash
# Genera patches/0018: sin el aviso de «aspect ratio correction» en los juegos SCUMM de FM-Towns (D-039).
set -euo pipefail
P="/mnt/c/Proyecto/Big Whoop"
S=~/build/scummvm
PIN=9398bd8031dd8b0b000ca5e94264c913eab22358
git -C "$S" checkout -f --detach "$PIN"
for p in "$P"/patches/00{01..17}-*.patch; do git -C "$S" apply "$p"; done
git -C "$S" -c user.name="Big Whoop" -c user.email="bigwhoop@localhost" commit -q -a -m "tmp 0001-0017"
python3 - "$S/engines/scumm/scumm.cpp" <<'PY'
import sys
cpp = sys.argv[1]

def cambiar(fichero, viejo, nuevo):
    s = open(fichero, encoding="utf-8").read()
    assert s.count(viejo) == 1, f"{fichero}: no encuentro {viejo[:70]!r}"
    open(fichero, "w", encoding="utf-8").write(s.replace(viejo, nuevo))

cambiar(cpp, """	if (_game.platform == Common::kPlatformFMTowns && _game.id != GID_LOOM && _game.version == 3)
		if (ConfMan.getBool("aspect_ratio") && !ConfMan.getBool("trim_fmtowns_to_200_pixels")) {
			GUI::MessageDialog dialog(
				_("You have enabled 'aspect ratio correction'. However, FM-TOWNS' natural resolution is 320x240, which doesn't allow aspect ratio correction.\\n"
				  "Aspect ratio correction can be achieved by trimming the resolution to 320x200, under 'engine' tab."));
			dialog.runModal();
		}
""", """	// Big Whoop: no dialog about 'aspect ratio correction' in FM-TOWNS games. The launcher turns it
	// on for every game (most are 320x200); at 320x240 the backend just does not apply it, so the
	// dialog only stopped the game at every start with a question the player cannot act on.
""")
PY
git -C "$S" -c user.name="Big Whoop" -c user.email="bigwhoop@localhost" commit -q -a -F - <<'MSG'
SCUMM: Big Whoop: no aspect ratio dialog in FM-TOWNS games

Big Whoop (D-039): the launcher enables aspect ratio correction for
every game, since most of them are 320x200. The v3 FM-TOWNS games
(Zak McKracken, Indiana Jones and the Last Crusade) run at 320x240,
where the correction is not applied anyway, and showed a dialog at
every start telling the player to change an option in the ScummVM
launcher, which Big Whoop does not show.

The dialog is removed. The picture does not change.

To test: Zak McKracken (FM-TOWNS): the game starts with no dialog.
MSG
git -C "$S" format-patch -1 --no-signature --zero-commit -o /tmp/p18 >/dev/null
mv /tmp/p18/0001-*.patch "$P/patches/0018-scumm-sin-aviso-proporcion-fm-towns.patch"
rm -rf /tmp/p18
git -C "$S" checkout -f --detach "$PIN"
for p in "$P"/patches/0*.patch; do git -C "$S" apply --check "$p" && git -C "$S" apply "$p"; done
echo "OK 0018"

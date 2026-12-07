# Colección de juegos: inventario y compatibilidad

**Detección real con ScummVM 2026.4.0 (Windows x64, el mismo detector que usará la APK) el 2-dic-2026** sobre `C:\Proyecto\roms`.
Comando, por carpeta: `scummvm.exe --config=<ini aislado> --detect --path="<carpeta>"`.
Ejecutable de referencia: `C:\Proyecto\herramientas\scummvm-2026.4.0\` (SHA-256 del zip verificado contra el oficial).

## Resumen

| | Carpetas |
|---|---|
| Carpetas en `roms` | 100 (99 de juegos + `snaps`) |
| ✅ Reconocidas por ScummVM con su nombre | **97** |
| ⚠️ Reconocida solo como "juego Director genérico" | **1**: Hollywood Monsters |
| ❌ No reconocida | **1**: MyF: El Sulfato Atómico |
| ⚪ Duplicados entre las reconocidas | **4** |
| **Títulos distintos reconocidos** | **93** (+ Hollywood Monsters pendiente) |

---

## Hallazgos importantes

1. **Hollywood Monsters: el motor `hollywood` NO está en el tag 2026.4.0, solo en `master`** (comprobado en el código fuente el 2-dic-2026).
   - Con 2026.4.0, lo único que detecta es `TraFX.exe`, el lanzador "Trailers FX" de FX Interactive hecho en Director 8.5. Arrancado, solo muestra una pantalla pidiendo el CD. **No es el juego.**
   - Tu copia es **exactamente** la entrada *"Spanish Windows first edition full game"* de `engines/hollywood/monsters/detection_tables.h` en `master`. Coinciden los MD5 de los primeros 5000 bytes, que es lo que compara ScummVM:
     `Monsters.exe` 1129cea40124683fc4aabaeaf6478f5a (1167360 B) · `RESOURCE.000` b16a8300ca1af75a0322e443a8971159 · `RESOURCE.003` 352126965c51832ce970faece65cc2f8 · `RESOURCE.004` a79d937879665b899c255957c7310d42.
   - El motor está marcado `ADGF_TESTING` y recibe commits a diario (los últimos son del 1-dic-2026, sobre *Runaway*, que también usa este motor).
   - **Probado con la daily build de `master`** (`2026.4.1git35616-g9398bd8031d`, 2-dic-2026): se detecta como `hollywood:hollywood` *(1st edition/Windows/Spanish)*, muestra el aviso de "juego en pruebas" y **arranca**: se ven la intro y la primera escena, con texto en español.
   → **Decisión que hay que tomar:** si Hollywood Monsters sigue siendo obligatorio en la 0.1, la build del motor tiene que fijarse a un **commit de `master`**, no al tag 2026.4.0, y anotarse como excepción en `DECISIONES.md`. La otra opción es esperar a la próxima versión trimestral (2027.1.0, previsiblemente en enero).
2. **"MyF - La Sexta Secta": la carpeta solo contiene la primera parte, *Operación Moscú*. Funciona si se arregla la estructura.**
   - *La Sexta Secta* es un recopilatorio de dos juegos: **Operación Moscú** (`Mapas/mapa1.emc`) y **El Escarabajo de Cleopatra** (`Mapas/mapa2.emc`), igual que *La Banda de Corvino* junta Balones y Mamelucos. ScummVM solo detecta `alcachofa:secta` si existen los dos mapas. Tu carpeta solo tiene `mapa1.emc`, así que la detección `alcachofa:moscu` es **correcta**. *El Escarabajo de Cleopatra* no está en la colección.
   - Tal como está, arranca pero **no es jugable**: faltan 63 animaciones comunes (cursor, fuentes, inventario, personajes). En tu copia están en la carpeta aparte `Animaciones Globales` (149 ficheros, 17 MB). El motor las busca en `Animaciones`, que es donde están en las carpetas de Corvino.
   - **Probado sobre una copia en la carpeta temporal** (sin tocar `roms`): tras copiar el contenido de `Animaciones Globales` dentro de `Animaciones` (no se pisa ningún nombre), arranca con 0 avisos y se ve a Mortadelo y Filemón hablando, con subtítulos en español. Funciona igual con 2026.4.0 que con `master`.
   → **Arreglo aplicado el 2-dic-2026, con permiso del usuario:** copiados los 149 ficheros de `Animaciones Globales` a `Animaciones` en `C:\Proyecto\roms\MyF - La Sexta Secta`. La carpeta `Animaciones` pasa de 108 a 257 ficheros; no se ha borrado ni sobrescrito nada. Comprobado: arranca desde `roms` con 0 avisos de animación. **Para la APK:** el importador debe detectar este caso (existe `Animaciones Globales` en un juego `alcachofa` V2) y avisar o resolverlo en su copia privada, sin tocar la carpeta del usuario.
3. **El Sulfato Atómico no es compatible.** No es del motor `alcachofa`. El detector lo confunde parcialmente con Drascula por un fichero y lo descarta. Candidato para §11.
4. **Varias carpetas devuelven varias variantes** (idiomas o plataformas). El importador **no puede quedarse con la primera línea**: tiene que elegir la variante en español, o la que corresponda por plataforma. Ver la tabla "Elección de variante".
5. **Muchos juegos de Sierra salen como "English"** aunque estén traducidos: son traducciones de fans en ficheros sueltos (`.msg`, `.scr`, `.tex`, `.hep`), que ScummVM carga igualmente. El idioma detectado no siempre es el que se ve en pantalla. Se confirma jugando.

---

## Resultado por carpeta

### ✅ Detección única y en español (49)

| Carpeta | ID ScummVM | Variante detectada |
|---|---|---|
| 3 Skulls of the Toltecs | `toltecs:toltecs` | DOS/Spanish |
| Amazon_Guardians_of_Eden | `access:amazon` | DOS/Spanish |
| Bargon_Attack | `gob:bargon` | DOS/Spanish |
| Broken Sword 1 | `sword1:sword1` | Steam/Windows/Spanish |
| Broken Sword 2 | `sword2:sword2` | Windows/Spanish |
| Castle_of_Dr_Brain | `sci:castlebrain` | DOS/Spanish |
| Crusader II - No Regret | `ultima:regret` | DOS/Spanish |
| Cruise_for_a_Corpse | `cruise:cruise` | 256 colores/DOS/Spanish |
| Day Of The Tentacle | `scumm:tentacle` | CD/Spanish |
| Discworld 2 | `tinsel:dw2` | CD/DOS/Spanish |
| Dreamweb | `dreamweb:dreamweb` | CD/DOS/Spanish |
| EcoQuest_2 | `sci:ecoquest2` | Floppy/DOS/Spanish |
| Elvira I | `agos:elvira1` | Floppy/DOS/Spanish |
| Elvira II | `agos:elvira2` | Floppy/DOS/Spanish |
| Eye of the Beholder I | `kyra:eob` | DOS/Spanish |
| Eye of the Beholder II | `kyra:eob2` | DOS/Spanish |
| Flight_of_the_Amazon_Queen | `queen:queen` | CD/DOS/Spanish |
| Full Throttle | `scumm:ft` | Spanish |
| Gabriel_Knight_1 | `sci:gk1` | CD/DOS/Spanish |
| Grim Fandango (CD Spanish) | `grim:grim` | Windows/Spanish |
| I_Have_No_Mouth | `saga:ihnm` | DOS/Spanish |
| Kings_Quest_5 | `sci:kq5` | DOS/Spanish |
| La Pantera Rosa - Abracadabra Rosa | `pink:pokus` | Windows/Spanish |
| La Pantera Rosa - Misión Peligrosa | `pink:peril` | Windows/Spanish |
| Leisure_Suit_Larry_1 | `sci:lsl1sci` | SCI/DOS/Spanish |
| Leisure_Suit_Larry_5 | `sci:lsl5` | DOS/Spanish |
| Leisure_Suit_Larry_6_es | `sci:lsl6` | DOS/Spanish |
| Lure_of_the_Temptress | `lure:lure` | DOS/Spanish |
| Maniac_Mansion_1 | `scumm:maniac` | V2/DOS/Spanish |
| Monkey Island 3 | `scumm:comi` | Windows/Spanish |
| MyF - Una Aventura de Cine (Ed. Especial) | `alcachofa:aventuradecine` | Windows/Spanish |
| MyF 1 - Balones y Patadones | `alcachofa:balones` | Windows/Spanish |
| MyF 2 - Mamelucos a la Romana | `alcachofa:mamelucos` | Windows/Spanish |
| Myst | `mohawk:myst` | **Masterpiece Edition**/Windows/Spanish |
| Police_Quest_3 | `sci:pq3` | DOS/Spanish |
| Sam and Max | `scumm:samnmax` | CD/Spanish |
| Sherlock Holmes: Rose Tattoo | `sherlock:rosetattoo` | CD/DOS/Spanish |
| Simon the Sorcerer 1 | `agos:simon1` | CD/DOS/Spanish |
| Simon the Sorcerer 2 | `agos:simon2` | CD/DOS/Spanish |
| Space_Quest_1_es | `sci:sq1sci` | SCI/DOS/Spanish |
| Space_Quest_2 | `agi:sq2` | DOS/Spanish |
| Space_Quest_5 | `sci:sq5` | DOS/Spanish |
| The Dig | `scumm:dig` | Spanish |
| The Longest Journey | `stark:tlj` | 4 CD/Windows/Spanish |
| Kyrandia 1 | `kyra:kyra1` | Extracted/DOS/Spanish |
| Toonstruck | `toon:toon` | DOS/Spanish |
| Touché | `touche:touche` | DOS/Spanish |
| Urban_Runner | `gob:urban` | Windows/Spanish |
| Ween | `gob:ween` | DOS/Spanish |

### ✅ Varias variantes: el importador tiene que elegir (17)

| Carpeta | ID | Variantes devueltas | Elegir |
|---|---|---|---|
| Blade Runner | `bladerunner:bladerunner` / `bladerunner-final` | original y "con contenido restaurado" | La restaurada (`bladerunner-final`), como ya usabas |
| Broken Sword 2.5 | `sword25:sword25` | 8 idiomas | Spanish |
| Discworld | `tinsel:dw` | FR/DE/IT/ES | Spanish |
| Drascula | `drascula:drascula` | EN/FR/DE/IT/ES | Spanish |
| Fascination | `gob:fascination` | CD censurado, 5 idiomas | Spanish |
| Geisha | `gob:geisha` | ES/IT | Spanish |
| Gobliiins 1 | `gob:gob1` | CD v1.02, 5 idiomas | Spanish |
| Gobliins 2 | `gob:gob2` | CD v2.01, 5 idiomas | Spanish |
| Goblins 3 (CD DOS) | `gob:gob3` | CD v1.02, 5 idiomas | Spanish |
| Kyrandia 3 | `kyra:kyra3` | ES/DE/FR | Spanish |
| Indiana Jones 4 (Atlantis) | `scumm:atlantis` | 7 variantes (MD5 no catalogado) | CD (talkie). Comprobar que el texto sale en español |
| Indiana Jones 3 | `scumm:indy3` | VGA/DOS, Steam, FM-Towns | FM-Towns (carpeta de FM-Towns con pistas `.fla`) |
| Loom | `scumm:loom` | PC-Engine, FM-Towns | FM-Towns |
| Monkey Island 1 | `scumm:monkey` | CD, SE, Mac, FM-Towns, SegaCD, **SE Talkie** | SE Talkie |
| Monkey Island 2 | `scumm:monkey2` | normal, SE, demo, Amiga, Mac, FM-Towns, **SE Talkie** | SE Talkie |
| Sherlock: Serrated Scalpel | `sherlock:scalpel` | 2× DOS/Spanish | Cualquiera (son iguales) |
| Kyrandia 2 | `kyra:kyra2` | CD: EN/DE/FR/CZ | **No hay español en el CD**: se jugará en inglés salvo que haya traducción de fans |

### ✅ Detectados como inglés (u otra plataforma), probablemente traducidos por fans (20)

ScummVM identifica la edición por los ficheros de datos principales. Las traducciones de fans van en ficheros sueltos que el motor carga igualmente, así que **el idioma real se confirma jugando**.

| Carpeta | ID | Variante detectada | Señal de traducción |
|---|---|---|---|
| Conquests of Camelot | `sci:camelot` | DOS/English | ficheros `Text.*` y `Script.*` sueltos |
| Crusader - No Remorse | `ultima:remorse` | DOS/English | — (carpeta marcada "Spanish") |
| EcoQuest_1 | `sci:ecoquest` | CD/DOS y CD/Windows English | 56 `.msg` sueltos, `leeme.htm` |
| Future_Wars | `cine:fw` | Sony CD/DOS/English (US) | — |
| Gabriel_Knight_2 | `sci:gk2` | DOS/English | 100 `.MSG` sueltos |
| Inherit the Earth | `saga:ite` | DOS CD v1/English | — |
| Kings_Quest_1 | `sci:kq1sci` | SCI/DOS/English | `text.*` y `script.*` sueltos |
| Kings_Quest_2 | `agi:kq2` | 2.1/DOS/English | — |
| Kings_Quest_3 | `agi:kq3` | 2.14/DOS/English | — |
| Kings_Quest_6 | `sci:kq6` | CD/DOS y CD/Windows English | 90 `.msg` sueltos |
| Laura_Bow_1 | `sci:laurabow` | DOS/English | `TEXT.*` sueltos |
| Laura_Bow_2 | `sci:laurabow2` | CD/DOS y CD/Windows English | 106 `.msg` sueltos |
| Police_Quest_1 | `sci:pq1sci` | SCI/DOS/English | 65 `.msg` sueltos |
| Police_Quest_2 | `sci:pq2` | **Amiga**/English | — |
| Quest_for_Glory_1 | `sci:qfg1vga` | VGA/DOS/English | 106 `.msg` sueltos |
| Quest_for_Glory_2 | `sci:qfg2` | DOS/English | `Text.*` sueltos, `leeme.txt` |
| Space_Quest_3 | `sci:sq3` | **Amiga**/English | `text.994` suelto |
| Space_Quest_4 | `sci:sq4` | CD/DOS y CD/Windows English | 105 `.msg` sueltos, `leeme.htm` |
| The_7th_Guest | `groovie:t7g` | DOS/English | — |
| Zak_McKracken | `scumm:zak` | FM-Towns/English | — |

### ✅ Detectados por "respaldo" (variante desconocida, pero funcionan) (4)

ScummVM no tiene su MD5 exacto en la tabla, pero los reconoce por estructura. Suele bastar para jugar.

| Carpeta | ID | Variante |
|---|---|---|
| Kings_Quest_4 | `sci:kq4sci` | SCI/DOS (respaldo `kq4sci-fallback`) |
| Leisure_Suit_Larry_2 | `sci:lsl2` | DOS (respaldo) |
| Leisure_Suit_Larry_3 | `sci:lsl3` | DOS (respaldo; el ID antiguo decía Amiga) |
| Quest_for_Glory_3 | `sci:qfg3` | DOS/**Spanish** (respaldo `qfg3-es-fallback`) |

### ✅ Otros (2)

| Carpeta | ID | Nota |
|---|---|---|
| Maniac Mansion Deluxe (AGS) | `ags:maniacmansiondeluxe` | Reconocido. Lleva `Spanish.tra`: elegir el español en las opciones de AGS |
| Beneath_Steel_Sky | `sky:sky` | v0.0372 CD/DOS. El aviso sobre `sky.dsk` es de otro motor que prueba el fichero y no afecta |

### ⚠️ / ❌ Problemas (3)

| Carpeta | Resultado | Acción |
|---|---|---|
| Hollywood Monsters | 2026.4.0: solo `director:director` (lanzador FX). `master`: `hollywood:hollywood` 1st edition, **arranca** | Ver hallazgo 1 |
| MyF - La Sexta Secta | `alcachofa:moscu`: es solo *Operación Moscú*. **Arreglada** (animaciones copiadas); funciona | Ver hallazgo 2 |
| MyF - El Sulfato Atómico | No detectado | No compatible (§11) |

### ⚪ Duplicados (4)

| Carpeta | Igual que | Se queda con |
|---|---|---|
| `Maniac_Mansion_2` | `scumm:tentacle` CD/Spanish | `Day Of The Tentacle (CD DOS Spanish)` |
| `The_Dig` | `scumm:dig` Spanish | `The Dig (CD DOS Spanish)` |
| `Grim Fandango` | `grim:grim` Windows/Spanish | Cualquiera. `Grim Fandango` está más limpia (sin instalador ni DirectX) |
| `Goblins_3` | `gob:gob3` CD v1.02 | `Goblins 3 (CD DOS)` |

`DOTT\MANIAC` (Maniac Mansion dentro de DOTT) es el mismo juego que `Maniac_Mansion_1`. El launcher debe mostrar un único Maniac Mansion.

---

## Lo que no es un juego (recursos para importar después)

- **`snaps/`**: 76 vídeos `.mp4` y 77 imágenes. Se importan como recursos externos (A3, punto 8).
- **`gamelist.xml`**: 102 entradas, para metadatos y estadísticas (A3, puntos 5 y 9).
- **Manuales, soluciones, mapas y claves anticopia** dentro de las carpetas de los juegos (`Manual.pdf`, `Walkthrough.txt`, `Map.png`, `Claves.jpg`, `Protecciones *.jpg`…). Los recogerá el importador de recursos.
- **ROMs MT-32** en DOTT, Fascination, Indy 4, Monkey 2, Sam & Max, SQ2 y SQ4 (Indy 3 solo tiene `MT32_PCM.ROM`). Se importan una vez como recurso compartido.
- **Audio `.m4a`** en Loom y Zak: el ScummVM de Windows lleva AAC. Hay que **comprobar que la build de Android también lo lleve**; si no, se convierte a `.ogg`.

---

## Requisitos que esto impone al launcher (A3)

1. **Elegir variante:** cuando `--detect` devuelve varias líneas, se prefiere idioma `es`, luego la plataforma que indique la carpeta y, por último, se pregunta al usuario **una sola vez**.
2. **No forzar el idioma** en los juegos detectados como inglés: el `language` del `scummvm.ini` se deja vacío si la variante elegida no es `es`, para no romper las traducciones de fans.
3. **Avisar de "variante desconocida"** solo en Ajustes > Avanzado, nunca en el flujo normal: KQ4, LSL2, LSL3 y QFG3 funcionan igual.
4. **Deduplicar** por ID + variante + MD5 de los ficheros principales, no por nombre de carpeta.

## Impacto en el plan

- **Lote 0.1:** BASS, Monkey 1 (SE Talkie), DOTT, BS1 y KQ6 están confirmados. **Mortadelo: Una Aventura de Cine** está confirmado. **Hollywood Monsters solo funciona con `master`** (hallazgo 1): hay que decidir si fijamos un commit de `master`.
- **Mortadelo:** confirmados Aventura de Cine (Ed. Especial), Balones y Patadones y Mamelucos a la Romana. **Operación Moscú** (carpeta "La Sexta Secta") funciona tras el arreglo de animaciones (hallazgo 2). *El Escarabajo de Cleopatra* no está en la colección.
- **Lista de regresión del §3:** los 8 juegos se detectan con 2026.4.0.

## Herramientas en el PC

- `C:\Proyecto\herramientas\scummvm-2026.4.0\`: versión estable (zip verificado con el SHA-256 oficial).
- `C:\Proyecto\herramientas\scummvm-daily\windows-x86-64-master-ed86657b\`: daily build de `master` del 2-dic-2026 (`2026.4.1git35616-g9398bd8031d`), de buildbot.scummvm.org. No tiene SHA-256 publicado.

## Siguiente paso

1. Decidir si la build se fija a un commit de `master` por Hollywood Monsters.
2. ~~Arreglo de animaciones de La Sexta Secta~~ (hecho el 2-dic-2026).

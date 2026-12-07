"""
Genera el gamelist.xml que lleva la APK (D-022) a partir del de la colección completada con fichas_es.py:
añade las entradas que falten, pone los años que faltaban y quita contadores y favoritos (son de quien
hizo la lista).

Uso: python3 -I gamelist_apk.py <gamelist.xml> "app/src/main/assets/bigwhoop/gamelist.xml"
"""
import sys, xml.etree.ElementTree as ET

A = "Aventura gráfica"
# Juegos que no estaban en el gamelist de la colección: carpeta → ficha
NUEVAS = {
    "La Sexta Secta": dict(
        name="Mortadelo y Filemón: La Sexta Secta", developer="Alcachofa Soft", publisher="Zeta Multimedia", genre=A,
        desc="Las dos aventuras de La Sexta Secta en un solo juego: Operación Moscú y El escarabajo de Cleopatra. Mortadelo y Filemón siguen la pista de una secta desde Rusia hasta el antiguo Egipto, con el humor de Ibáñez y de Alcachofa Soft."),
    "La Fuga de Monkey Island": dict(
        name="La Fuga de Monkey Island", developer="LucasArts", publisher="LucasArts", genre=A, releasedate="20001101T000000",
        desc="Cuarta entrega de Monkey Island y la primera en 3D. Guybrush y Elaine vuelven de su luna de miel y se encuentran con que Elaine ha sido dada por muerta, su mansión va a ser derribada y un tal Ozzie Mandrill quiere acabar con la piratería en el Caribe con la ayuda del Último Insulto. Se maneja con el mando y conserva el humor de la saga."),
    "La Banda de Corvino": dict(
        name="Mortadelo y Filemón: La Banda de Corvino", developer="Alcachofa Soft", publisher="Zeta Multimedia", genre=A,
        desc="Las dos aventuras de La Banda de Corvino en un solo juego: Balones y Patadones y Mamelucos a la Romana. Mortadelo y Filemón persiguen a la banda de Corvino del mundo del fútbol hasta la antigua Roma, con el humor de Ibáñez y de Alcachofa Soft."),
}

# Años que faltaban (EmulationStation pone 1970 cuando no sabe la fecha)
ANIOS = {
    "3_Skulls_of_the_Toltecs": 1996, "Bargon_Attack": 1992, "Future_Wars": 1989, "Gabriel_Knight_1": 1993,
    "Amazon_Guardians_of_Eden": 1992, "Kings_Quest_6": 1992, "Laura_Bow_2": 1992,
    "Inherit_the_Earth_Quest_for_the_Orb": 1994, "Myst": 1993, "Sherlock_Holmes_The_Case_of_the_Rose_Tattoo": 1996,
    "Sherlock_Holmes_The_Case_of_the_Serrated_Scalpel": 1992, "Space_Quest_5": 1993,
    "Touche_The_Adventures_of_the_Fifth_Musketeer": 1995, "Urban_Runner": 1996, "Ween_The_Prophecy": 1992,
    "Gobliins_2": 1992, "Quest_for_Glory_2": 1990,
}

origen, salida = sys.argv[1], sys.argv[2]
arbol = ET.parse(origen)
raiz = arbol.getroot()

rutas = {g.findtext("path") for g in raiz.iter("game")}
for carpeta, ficha in NUEVAS.items():
    if "./" + carpeta in rutas:
        continue
    g = ET.SubElement(raiz, "game")
    ET.SubElement(g, "path").text = "./" + carpeta
    for campo in ("name", "desc", "developer", "publisher", "genre"):
        ET.SubElement(g, campo).text = ficha[campo]
    if "releasedate" in ficha:
        ET.SubElement(g, "releasedate").text = ficha["releasedate"]

for g in raiz.iter("game"):
    carpeta = (g.findtext("path") or "").removeprefix("./").split("/")[0]
    fecha = g.find("releasedate")
    if fecha is not None and (fecha.text or "").startswith("1970"):
        if carpeta in ANIOS:
            fecha.text = f"{ANIOS[carpeta]}0101T000000"
        else:
            g.remove(fecha)

quitados = 0
for g in raiz.iter("game"):
    for c in ("playcount", "lastplayed", "gametime", "timeplayed", "favorite"):
        for e in g.findall(c):
            g.remove(e)
            quitados += 1

ET.indent(arbol, space="\t")
arbol.write(salida, encoding="utf-8", xml_declaration=True)
print("juegos:", len(list(raiz.iter("game"))), "quitados:", quitados)

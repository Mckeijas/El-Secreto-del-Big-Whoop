"""
Completa gamelist.xml en español: crea entradas para los juegos que no tienen, pone historia en
español donde falta o está en inglés, traduce los géneros y quita los contadores de uso
(playcount, lastplayed, gametime), para que cada instalación empiece de cero.

Uso: python3 -I fichas_es.py <carpeta con gamelist.xml y scummvm.ini> <salida.xml>
"""
import configparser, re, sys
import xml.etree.ElementTree as ET
from pathlib import PurePosixPath

A = "Aventura gráfica"
FICHAS = {
    "toltecs": dict(nombre="3 Skulls of the Toltecs", anio="1996", dev="Revistronic", pub="Warner Interactive", genero=A,
        desc="Aventura del oeste creada en España por Revistronic. El torpe Fenimore Fillmore llega a un pueblo del Lejano Oeste y se ve metido en la búsqueda de las tres calaveras de oro de los toltecas, un tesoro que también persiguen bandidos, soldados y algún que otro listillo. Humor, dibujos animados y muchos personajes estrafalarios."),
    "amazon": dict(nombre="Amazon: Guardians of Eden", anio="1992", dev="Access Software", pub="Access Software", genero=A,
        desc="Homenaje a los seriales de aventuras de los años 50. El científico Jason Roberts viaja a la selva amazónica para averiguar qué le ha pasado a su hermano, desaparecido durante una expedición, y acaba buscando las esmeraldas perdidas de una ciudad legendaria mientras se enfrenta a mercenarios, hormigas gigantes y tribus hostiles."),
    "bargon": dict(nombre="Bargon Attack", anio="1992", dev="Coktel Vision", pub="Coktel Vision", genero=A,
        desc="Aventura de humor de Coktel Vision. Los Bargon, unos extraterrestres de aspecto ridículo, invaden París y el protagonista, un joven aficionado a los videojuegos, descubre que la clave para detenerlos está en un juego de ordenador. Le toca recorrer la ciudad ocupada para acabar con la invasión."),
    "bladerunner": dict(nombre="Blade Runner", anio="1997", dev="Westwood Studios", pub="Virgin Interactive", genero=A,
        desc="Aventura de Westwood ambientada en el Los Ángeles de 2019 de la película. El agente Ray McCoy investiga una matanza de animales y la pista lo lleva a un grupo de replicantes fugados. Los personajes actúan por su cuenta, las pistas cambian en cada partida y la historia tiene varios finales según las decisiones del jugador."),
    "sword25": dict(nombre="Broken Sword 2.5: El Regreso de los Templarios", anio="2008", dev="mindFactory", pub="mindFactory (gratuito)", genero=A,
        desc="Juego gratuito hecho por aficionados alemanes con permiso de Revolution, situado entre Broken Sword 2 y 3. George Stobbart vuelve a París y se reencuentra con Nico Collard, que investiga una nueva conspiración templaria. Retoma el estilo dibujado a mano de los dos primeros juegos."),
    "camelot": dict(nombre="Conquests of Camelot: The Search for the Grail", anio="1990", dev="Sierra On-Line", pub="Sierra On-Line", genero=A,
        desc="Aventura de Sierra escrita por Christy Marx. Camelot sufre una plaga y el rey Arturo debe partir en busca del Santo Grial y de sus caballeros desaparecidos, Gawain, Lancelot y Galahad. Mezcla leyenda artúrica y mitología, con combates y acertijos inspirados en las fuentes medievales."),
    "remorse": dict(nombre="Crusader: No Remorse", anio="1995", dev="Origin Systems", pub="Electronic Arts", genero="Acción",
        desc="Juego de acción en vista isométrica. En el siglo XXII el Consorcio Económico Mundial gobierna la Tierra con mano de hierro. Un Silencer, soldado de élite del Consorcio, se une a la Resistencia tras negarse a disparar contra civiles, y debe infiltrarse en sus instalaciones con un arsenal enorme y escenarios que se pueden destruir."),
    "regret": dict(nombre="Crusader: No Regret", anio="1996", dev="Origin Systems", pub="Electronic Arts", genero="Acción",
        desc="Continuación de No Remorse. El capitán Silencer, ya del lado de la Resistencia, llega a una colonia minera de la Luna donde el Consorcio Económico Mundial explota a los trabajadores y prepara algo peligroso. Más acción isométrica, nuevas armas y escenarios llenos de trampas."),
    "tentacle": dict(nombre="Day of the Tentacle", anio="1993", dev="LucasArts", pub="LucasArts", genero=A,
        desc="Secuela de Maniac Mansion. El Tentáculo Púrpura bebe residuos tóxicos, le salen brazos y decide conquistar el mundo. Bernard, Hoagie y Laverne viajan en el tiempo en los Chron-O-Johns del Dr. Fred para impedirlo, pero acaban repartidos entre el pasado, el presente y el futuro, y tienen que ayudarse pasándose objetos entre épocas."),
    "drascula": dict(nombre="Drascula: The Vampire Strikes Back", anio="1996", dev="Alcachofa Soft", pub="Alcachofa Soft", genero=A,
        desc="Aventura española de humor de Alcachofa Soft. John Hacker, un agente inmobiliario británico, viaja a Transilvania para comprar unos terrenos y se encuentra con que el conde Drascula ha secuestrado a B.J., una chica del pueblo. Parodia de las películas de vampiros. Desde 2008 es gratuito para jugar con ScummVM."),
    "elvira1": dict(nombre="Elvira: Mistress of the Dark", anio="1990", dev="Horror Soft", pub="Accolade", genero="Aventura / Rol",
        desc="Elvira hereda un castillo y descubre que su antepasada, la bruja Emelda, quiere volver a la vida. El jugador recorre el castillo en primera persona, combate a sus criaturas y reúne ingredientes para que Elvira prepare hechizos. Mezcla de aventura, rol y terror de serie B, con bastante sangre."),
    "elvira2": dict(nombre="Elvira II: The Jaws of Cerberus", anio="1991", dev="Horror Soft", pub="Accolade", genero="Aventura / Rol",
        desc="El demonio Cerbero ha secuestrado a Elvira en los estudios de cine Black Widow, y el jugador debe rescatarla recorriendo los decorados de tres películas de terror convertidos en mundos reales. Más grande que el primero, con combates, hechizos y mucho humor negro."),
    "eob": dict(nombre="Eye of the Beholder", anio="1991", dev="Westwood Associates", pub="SSI", genero="Rol",
        desc="Juego de rol en primera persona basado en Dungeons & Dragons (Reinos Olvidados). Un grupo de aventureros es contratado para descubrir el mal que acecha bajo la ciudad de Waterdeep y acaba atrapado en las alcantarillas. Mazmorras en tiempo real, combates por casillas y un temible contemplador esperando al final."),
    "eob2": dict(nombre="Eye of the Beholder II: The Legend of Darkmoon", anio="1991", dev="Westwood Associates", pub="SSI", genero="Rol",
        desc="Segunda parte de la saga. El archimago Khelben Arunsun envía al grupo a investigar el templo de Darkmoon, donde algo siniestro está ocurriendo. Más grande y con más historia que el primero, con mazmorras, torres y combates en tiempo real."),
    "fascination": dict(nombre="Fascination", anio="1991", dev="Coktel Vision", pub="Tomahawk", genero=A,
        desc="Aventura de Coktel Vision para público adulto. Doralice, piloto de avión, recibe en Miami un frasco de manos de un hombre moribundo que contiene una fórmula muy codiciada. Pronto se ve perseguida por quienes la quieren, y debe descubrir de qué se trata antes que ellos."),
    "fw": dict(nombre="Future Wars", anio="1989", dev="Delphine Software", pub="Interplay", genero=A,
        desc="Primera aventura de Delphine Software (Les Voyageurs du Temps). Un limpiacristales curioso encuentra una máquina del tiempo en su oficina y acaba en medio de una guerra entre la humanidad y los Crughons, unos extraterrestres que quieren conquistar la Tierra cambiando su historia. Viajes a la Edad Media, al futuro y al presente."),
    "gk1": dict(nombre="Gabriel Knight: Sins of the Fathers", anio="1993", dev="Sierra On-Line", pub="Sierra On-Line", genero=A,
        desc="Aventura de Jane Jensen. Gabriel Knight, escritor y librero en Nueva Orleans, investiga una serie de asesinatos ligados al vudú para su nueva novela y descubre que su familia tiene una relación antigua y peligrosa con ese mundo. Historia madura, de misterio y de terror; la versión en CD tiene voces de actores conocidos."),
    "geisha": dict(nombre="Geisha", anio="1990", dev="Coktel Vision", pub="Tomahawk", genero=A,
        desc="Aventura de humor para adultos de Coktel Vision ambientada en Japón. El protagonista viaja allí para rescatar a su novia, raptada por una organización siniestra, y se enfrenta a situaciones disparatadas y a minijuegos. Contiene escenas eróticas."),
    "gob2": dict(nombre="Gobliins 2: The Prince Buffoon", anio="1992", dev="Coktel Vision", pub="Coktel Vision", genero="Aventura / Puzle",
        desc="El hijo del rey Angoulafre ha sido secuestrado por el demonio Amoniak, y dos duendes muy distintos, Fingus y Winkle, van a rescatarlo. Hay que usar a los dos a la vez: uno es educado y el otro un gamberro, y cada uno resuelve cosas que el otro no puede. Puzles absurdos y muy divertidos."),
    "gob3": dict(nombre="Goblins Quest 3", anio="1993", dev="Coktel Vision", pub="Sierra On-Line", genero="Aventura / Puzle",
        desc="Tercera aventura de los goblins. Blount, un goblin periodista, viaja al reino de Foliandre para cubrir la guerra entre la reina Xina y el rey Bodd por un laberinto, y acaba metido en ella hasta las orejas. Puzles disparatados en escenarios muy variados."),
    "hollywood": dict(nombre="Hollywood Monsters", anio="1997", dev="Pendulo Studios", pub="Dinamic Multimedia", genero=A,
        desc="Aventura de Pendulo Studios. Los periodistas Sue Bergman y Ron Ashman van a cubrir una fiesta de los monstruos clásicos del cine en Hollywood, pero Ron desaparece y empiezan a faltar monstruos. Sue tendrá que viajar por medio mundo para resolver el misterio. Humor, dibujos animados y muchos guiños al cine de terror clásico."),
    "ite": dict(nombre="Inherit the Earth: Quest for the Orb", anio="1994", dev="The Dreamers Guild", pub="New World Computing", genero=A,
        desc="En un mundo en el que los humanos han desaparecido y los animales hablan y forman sociedades, alguien roba el Orbe de las Tormentas, el objeto más preciado de la región. Rif, un zorro acusado del robo, tiene que encontrarlo para limpiar su nombre, acompañado por un jabalí y un alce."),
    "kq1sci": dict(nombre="King's Quest I: Quest for the Crown", anio="1990", dev="Sierra On-Line", pub="Sierra On-Line", genero=A,
        desc="Nueva versión con gráficos mejorados del primer King's Quest. El rey Edward de Daventry encarga al caballero Graham recuperar los tres tesoros perdidos del reino: un espejo mágico, un escudo y un cofre que nunca se vacía. Si lo consigue, será el próximo rey."),
    "kq6": dict(nombre="King's Quest VI: Heir Today, Gone Tomorrow", anio="1992", dev="Sierra On-Line", pub="Sierra On-Line", genero=A,
        desc="Una de las mejores aventuras de Sierra, diseñada por Roberta Williams y Jane Jensen. El príncipe Alexander viaja al Reino de las Islas Verdes en busca de la princesa Cassima y descubre que el visir Abdul Alhazred trama quedarse con el trono. Varias islas, mitología y caminos alternativos hasta distintos finales."),
    "peril": dict(nombre="La Pantera Rosa: Misión Peligrosa", anio="1996", dev="Wanderlust Interactive", pub="Wanderlust Interactive", genero=A,
        desc="La Pantera Rosa se hace cargo, como agente secreto, de un grupo de niños de un campamento que viajan por todo el mundo. Visita varios países, aprende curiosidades de cada lugar y se mete en líos siguiendo el humor de los dibujos animados."),
    "pokus": dict(nombre="La Pantera Rosa: Abracadabra Rosa", anio="1997", dev="Wanderlust Interactive", pub="Wanderlust Interactive", genero=A,
        desc="Segunda aventura de la Pantera Rosa. Para ayudar a un niño, la Pantera tiene que viajar por distintos lugares y épocas del mundo en busca de los objetos de un hechizo. Humor de los dibujos animados y muchos datos curiosos sobre cada destino."),
    "laurabow2": dict(nombre="Laura Bow II: The Dagger of Amon Ra", anio="1992", dev="Sierra On-Line", pub="Sierra On-Line", genero=A,
        desc="Nueva York, 1926. La periodista Laura Bow cubre el robo de una daga egipcia en el museo Leyendecker, y durante una fiesta en el museo empiezan los asesinatos. Una aventura de misterio en la que hay que hacer de detective, interrogar a los sospechosos y responder bien al final."),
    "lsl3": dict(nombre="Leisure Suit Larry 3: Passionate Patti in Pursuit of the Pulsating Pectorals", anio="1989", dev="Sierra On-Line", pub="Sierra On-Line", genero=A,
        desc="Tercera aventura de humor para adultos de Al Lowe. Larry, abandonado y sin trabajo en la isla de Nontoonyt, intenta empezar de nuevo y conoce a Patti, la pianista, con la que compartirá protagonismo en la segunda mitad del juego. Chistes picantes y situaciones absurdas."),
    "loom": dict(nombre="Loom", anio="1990", dev="Lucasfilm Games", pub="Lucasfilm Games", genero=A,
        desc="Aventura de Brian Moriarty. Bobbin Threadbare, un joven del Gremio de Tejedores, descubre que puede tejer hechizos tocando melodías con su rueca. El mundo está a punto de desmoronarse y Bobbin recorre los distintos gremios para impedirlo. Sin inventario: todo se hace con música."),
    "maniacmansiondeluxe": dict(nombre="Maniac Mansion Deluxe", anio="2004", dev="LucasFan Games", pub="Gratuito", genero=A,
        desc="Nueva versión hecha por aficionados de Maniac Mansion, con gráficos mejorados e interfaz de Day of the Tentacle. Dave y sus amigos entran en la mansión del Dr. Fred para rescatar a Sandy, secuestrada por el científico loco y su meteorito. Varios personajes que elegir y muchos finales posibles."),
    "moscu": dict(nombre="Mortadelo y Filemón: Operación Moscú", dev="Alcachofa Soft", pub="Zeta Multimedia", genero=A,
        desc="Aventura de los agentes de la T.I.A. creada por Alcachofa Soft. El Súper envía a Mortadelo y Filemón a Moscú para una misión secreta, que, como siempre, se les irá de las manos. Gags, disfraces y el humor de Ibáñez."),
    "escarabajo": dict(nombre="Mortadelo y Filemón: El escarabajo de Cleopatra", dev="Alcachofa Soft", pub="Zeta Multimedia", genero=A,
        desc="Aventura corta de humor de Alcachofa Soft con los agentes de la T.I.A. Mortadelo y Filemón se ven envueltos en un caso en torno al escarabajo de Cleopatra, con los disfraces y el desastre de siempre. Salió junto a Operación Moscú en el recopilatorio La Sexta Secta."),
    "balones": dict(nombre="Mortadelo y Filemón: Balones y Patadones", dev="Alcachofa Soft", pub="Zeta Multimedia", genero=A,
        desc="Mortadelo y Filemón se meten en el mundo del fútbol en esta aventura corta de humor de Alcachofa Soft con los personajes de Ibáñez."),
    "mamelucos": dict(nombre="Mortadelo y Filemón: Mamelucos a la Romana", dev="Alcachofa Soft", pub="Zeta Multimedia", genero=A,
        desc="Segunda parte de La Banda de Corvino. Mortadelo y Filemón viajan a la antigua Roma persiguiendo a la banda de Corvino. Aventura de humor de Alcachofa Soft con los personajes de Ibáñez."),
    "aventuradecine": dict(nombre="Mortadelo y Filemón: Una Aventura de Cine (Edición Especial)", dev="Alcachofa Soft", pub="Alcachofa Soft", genero=A,
        desc="Mortadelo y Filemón se meten en el mundo del cine y recorren parodias de películas famosas en una misión de la T.I.A. Aventura de humor de Alcachofa Soft, en edición especial."),
    "myst": dict(nombre="Myst", anio="1993", dev="Cyan", pub="Brøderbund", genero="Aventura / Puzle",
        desc="El jugador aparece en una isla desierta tras tocar un libro misterioso. En la biblioteca encuentra dos libros donde están atrapados Sirrus y Achenar, los hijos de Atrus, y cada uno acusa al otro. Explorando las Eras (mundos a los que se viaja a través de libros) y resolviendo puzles hay que averiguar la verdad. La Masterpiece Edition tiene mejores gráficos y sonido."),
    "pq3": dict(nombre="Police Quest III: The Kindred", anio="1991", dev="Sierra On-Line", pub="Sierra On-Line", genero=A,
        desc="El sargento Sonny Bonds vuelve a patrullar Lytton, pero un caso se vuelve personal cuando apuñalan a su mujer, Marie. Una serie de asesinatos con rasgos de secta lleva a Sonny a una investigación peligrosa. Aventura policial de Jim Walls, con procedimientos reales."),
    "qfg1": dict(nombre="Quest for Glory I: So You Want to Be a Hero", anio="1992", dev="Sierra On-Line", pub="Sierra On-Line", genero="Aventura / Rol",
        desc="Mezcla de aventura y rol de Lori y Corey Cole. El jugador elige ser guerrero, mago o ladrón y llega al valle de Spielburg con la intención de convertirse en héroe. El barón ha perdido a sus hijos, los bandidos asaltan los caminos y una bruja amenaza el valle. Muchos puzles se resuelven de forma distinta según la clase. Versión VGA con gráficos rehechos."),
    "qfg2": dict(nombre="Quest for Glory II: Trial by Fire", anio="1990", dev="Sierra On-Line", pub="Sierra On-Line", genero="Aventura / Rol",
        desc="El héroe de Spielburg viaja a Shapeir, una ciudad del desierto inspirada en Las mil y una noches, amenazada por elementales que destruyen la ciudad. Un hechicero está detrás de todo. Combates, magia y un desierto lleno de peligros, con soluciones distintas según la clase del héroe."),
    "rosetattoo": dict(nombre="Sherlock Holmes: El Caso del Tatuaje de la Rosa", anio="1996", dev="Mythos Software", pub="Electronic Arts", genero=A,
        desc="Una explosión en el Club Diógenes hiere a Mycroft, el hermano de Sherlock Holmes, y lo que parecía un accidente esconde un caso enrevesado. Holmes y Watson recorren el Londres victoriano interrogando sospechosos y examinando pistas en el laboratorio de Baker Street."),
    "scalpel": dict(nombre="Sherlock Holmes: El Caso del Bisturí Dentado", anio="1992", dev="Mythos Software", pub="Electronic Arts", genero=A,
        desc="Londres, 1888. Una actriz aparece asesinada y todo apunta a Jack el Destripador, pero Sherlock Holmes no está convencido. Con Watson, investiga en teatros, tiendas y callejones para descubrir al verdadero culpable."),
    "dreamweb": dict(nombre="DreamWeb", anio="1994", dev="Creative Reality", pub="Empire Interactive", genero=A,
        desc="Aventura oscura en una ciudad futurista lluviosa y decadente. Ryan, un camarero, sueña que la DreamWeb, una red que mantiene el equilibrio del mundo, está en peligro, y que debe matar a siete personas para salvarla. Para público adulto: violencia, escenas explícitas y un tono muy sombrío."),
    "sq2": dict(nombre="Space Quest II: Vohaul's Revenge", anio="1987", dev="Sierra On-Line", pub="Sierra On-Line", genero=A,
        desc="Roger Wilco, el conserje espacial que salvó Xenon, es secuestrado por Sludge Vohaul, el villano detrás de los Sarien, que quiere invadir Xenon con vendedores de seguros clonados. Roger escapa en el planeta Labion y tiene que llegar al asteroide de Vohaul para detenerlo. Humor de ciencia ficción de los Two Guys from Andromeda."),
    "sq4": dict(nombre="Space Quest IV: Roger Wilco and the Time Rippers", anio="1991", dev="Sierra On-Line", pub="Sierra On-Line", genero=A,
        desc="Roger Wilco es atacado por la Policía de las Secuelas, enviada desde el futuro por un Vohaul convertido en programa informático. Roger escapa saltando entre episodios de Space Quest, pasados y futuros, incluido uno que nunca existió. Parodia de la ciencia ficción y de los propios juegos de Sierra."),
    "tlj": dict(nombre="The Longest Journey", anio="1999", dev="Funcom", pub="Funcom", genero=A,
        desc="April Ryan, una estudiante de arte de 18 años, vive en Stark, una ciudad futurista, y sueña con un mundo de magia llamado Arcadia. Descubre que puede viajar entre los dos mundos y que el Equilibrio que los separa está a punto de romperse. Una historia larga y madura, con mucho diálogo y personajes memorables."),
    "touche": dict(nombre="Touché: The Adventures of the Fifth Musketeer", anio="1995", dev="Clipper Software", pub="U.S. Gold", genero=A,
        desc="Francia, siglo XVII. Geoffroi Le Brun, un joven que quiere ser mosquetero, presencia la muerte de un mosquetero que le confía un mensaje, y con su sirviente Henri se lanza a resolver la conspiración que hay detrás. Aventura de humor con espadas, disfraces y mucha picaresca."),
    "urban": dict(nombre="Urban Runner", anio="1996", dev="Coktel Vision", pub="Sierra On-Line", genero=A,
        desc="Aventura con actores reales de Coktel Vision. Max, un periodista que investiga a la mafia, es acusado de un asesinato que no ha cometido y tiene que huir mientras intenta demostrar su inocencia. Se juega a contrarreloj: muchas decisiones hay que tomarlas antes de que lo atrapen."),
    "ween": dict(nombre="Ween: The Prophecy", anio="1992", dev="Coktel Vision", pub="Coktel Vision", genero="Aventura / Puzle",
        desc="Según una antigua profecía, el malvado hechicero Kraal se hará con el poder si nadie lo impide en tres días. El joven Ween, nieto del mago Orbeus, debe reunir tres granos de arena mágicos para el reloj de la profecía. Aventura de puzles con estilo fantástico."),
}
# Juegos que usan el mismo texto con otro ID de ScummVM.
ALIAS = {"bladerunner-final": "bladerunner", "qfg1vga": "qfg1"}
GENEROS = {"Adventure": "Aventura", "Aventura / Point and Click": A, "Point and Click": A}
CONTADORES = ("playcount", "lastplayed", "gametime", "timeplayed")

carpeta, salida = sys.argv[1], sys.argv[2]
ini = configparser.RawConfigParser(strict=False, interpolation=None)
ini.optionxform = str
ini.read_string(open(f"{carpeta}/scummvm.ini", encoding="utf-8-sig").read())
arbol = ET.parse(f"{carpeta}/gamelist.xml")
raiz = arbol.getroot()

def indexar():
    indice = {}
    for g in raiz.iter("game"):
        for c in ["path", "image", "video", "thumbnail_", "thumbnail", "marquee", "titleshot"]:
            e = g.find(c)
            if e is not None and e.text:
                indice.setdefault(e.text.rsplit("/", 1)[-1].split(".", 1)[0].lower(), g)
    return indice

ES = set("el la los las de del que y en un una por con para es su al se lo como más sus".split())
EN = set("the of and to in a is his her with for as an on that by from their this".split())
def en_ingles(t):
    p = re.findall(r"[a-záéíóúñü]+", (t or "").lower())
    return sum(w in EN for w in p) > sum(w in ES for w in p)

def poner(g, campo, valor):
    e = g.find(campo)
    if e is None:
        e = ET.SubElement(g, campo)
    e.text = valor

hechos, creados, sin_ficha = [], [], set()
indice = indexar()
for s in ini.sections():
    if s in ("scummvm", "cloud", "keymapper") or not ini.has_option(s, "gameid"):
        continue
    gid = ini.get(s, "gameid").split(":")[-1]
    clave = ALIAS.get(gid, gid)
    carpeta_juego = PurePosixPath(ini.get(s, "path", fallback="")).name
    claves = [gid, s, s.split("-")[0], carpeta_juego]
    g = next((indice[k.lower()] for k in claves if k and k.lower() in indice), None)
    desc = g.findtext("desc") if g is not None else None
    if g is not None and desc and desc.strip() and not en_ingles(desc):
        continue  # ya tiene historia en español
    f = FICHAS.get(clave)
    if f is None:
        sin_ficha.add(f"{gid} ({s})")
        continue
    if g is None:
        g = ET.SubElement(raiz, "game")
        poner(g, "path", f"./{carpeta_juego}")
        creados.append(f["nombre"])
        indice = indexar()
    else:
        hechos.append(f["nombre"])
    poner(g, "name", f["nombre"])
    poner(g, "desc", f["desc"])
    if f.get("anio") and not (g.findtext("releasedate") or "").strip():
        poner(g, "releasedate", f'{f["anio"]}0101T000000')
    if not (g.findtext("developer") or "").strip():
        poner(g, "developer", f["dev"])
    if not (g.findtext("publisher") or "").strip():
        poner(g, "publisher", f["pub"])
    poner(g, "genre", f["genero"])

contadores = 0
for g in raiz.iter("game"):
    for c in CONTADORES:
        for e in g.findall(c):
            g.remove(e); contadores += 1
    e = g.find("genre")
    if e is not None and e.text in GENEROS:
        e.text = GENEROS[e.text]

ET.indent(arbol, space="\t")
arbol.write(salida, encoding="utf-8", xml_declaration=True)
print("historia puesta en español:", len(set(hechos)), sorted(set(hechos)))
print("entradas nuevas:", len(creados), creados)
print("contadores quitados:", contadores)
print("sin ficha (se dejan):", sorted(sin_ficha))

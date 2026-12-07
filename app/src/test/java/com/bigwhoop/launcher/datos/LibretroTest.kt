package com.bigwhoop.launcher.datos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LibretroTest {

    private val arbol = """
        {"sha":"x","tree":[
         {"path":"Named_Snaps/Curse of Monkey Island, The (Windows).png","type":"blob"},
         {"path":"Named_Snaps/Curse of Monkey Island, The.png","type":"blob"},
         {"path":"Named_Snaps/Monkey Island 2_ LeChuck's Revenge (DOS).png","type":"blob"},
         {"path":"Named_Snaps/Sam _ Max Hit the Road.png","type":"blob"},
         {"path":"Named_Snaps/Touche_ The Adventures of the Fifth Musketeer.png","type":"blob"},
         {"path":"Named_Snaps/Say \"Hi\".png","type":"blob"},
         {"path":"Named_Titles/Loom.png","type":"blob"},
         {"path":"Named_Boxarts/Loom.png","type":"blob"}
        ],"truncated":false}
    """.trimIndent()

    @Test
    fun leeLosNombresDeUnaCarpeta() {
        assertEquals(
            listOf(
                "Curse of Monkey Island, The (Windows)",
                "Curse of Monkey Island, The",
                "Monkey Island 2_ LeChuck's Revenge (DOS)",
                "Sam _ Max Hit the Road",
                "Touche_ The Adventures of the Fifth Musketeer",
                "Say \"Hi\"",
            ),
            Libretro.nombres(arbol, "Named_Snaps"),
        )
        assertEquals(listOf("Loom"), Libretro.nombres(arbol, "Named_Titles"))
    }

    @Test
    fun emparejaNombresDeScummVM() {
        val indice = Libretro.indice(Libretro.nombres(arbol, "Named_Snaps"))
        // El genérico (sin etiquetas) gana a las ediciones.
        assertEquals("Curse of Monkey Island, The", Libretro.buscar(indice, listOf("The Curse of Monkey Island (Windows/Spanish)")))
        assertEquals("Monkey Island 2_ LeChuck's Revenge (DOS)", Libretro.buscar(indice, listOf("Monkey Island 2: LeChuck's Revenge")))
        assertEquals("Sam _ Max Hit the Road", Libretro.buscar(indice, listOf("Sam & Max Hit the Road (CD/Spanish)")))
        assertEquals("Touche_ The Adventures of the Fifth Musketeer", Libretro.buscar(indice, listOf("Touché: The Adventures of the Fifth Musketeer (DOS/Spanish)")))
        // Se prueba con cada título por orden.
        assertEquals("Curse of Monkey Island, The", Libretro.buscar(indice, listOf("", "La maldición", "The Curse of Monkey Island")))
        assertNull(Libretro.buscar(indice, listOf("Mortadelo y Filemón: Operación Moscú (Windows/Spanish)")))
    }

    @Test
    fun urlCodificada() {
        assertEquals(
            "https://raw.githubusercontent.com/libretro-thumbnails/ScummVM/master/Named_Snaps/Monkey%20Island%202_%20LeChuck%27s%20Revenge%20%28DOS%29.png",
            Libretro.url("Named_Snaps", "Monkey Island 2_ LeChuck's Revenge (DOS)"),
        )
    }
}

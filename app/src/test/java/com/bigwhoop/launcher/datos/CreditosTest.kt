package com.bigwhoop.launcher.datos

import org.junit.Assert.assertEquals
import org.junit.Test

class CreditosTest {

    @Test
    fun juntaVariantesDelMismoNombre() {
        val nombres = listOf(
            "Sierra", "Sierra", "Sierra On-Line", "Sierra On-Line, Inc.", "Sierra On-Line Ltd.",
            "Lucasfilm Games", "Lucasfilm Games LLC", "LucasFan Games",
            "Coktel Vision", "Coktel Vision", "Cocktel Vision",
            "Virgin", "Virgin", "Virgin Interactive",
            "Westwood Studios", "Westwood Studios, Inc.", "Westwood Associates",
            "mindFactory (gratuito)", "Gratuito", null, "",
            "Revolution Software", "Revolution Software Ltd.",
        )
        assertEquals(
            listOf(
                "Coktel Vision", "LucasFan Games", "Lucasfilm Games", "mindFactory", "Revolution Software",
                "Sierra On-Line", "Virgin", "Westwood Associates", "Westwood Studios",
            ),
            Creditos.companias(nombres),
        )
    }

    @Test
    fun sinFichasNoHayCompanias() {
        assertEquals(emptyList<String>(), Creditos.companias(listOf(null, " ", "Gratuito")))
    }
}

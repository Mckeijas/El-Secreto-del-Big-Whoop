package com.bigwhoop.launcher.datos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

class RutaCarpetaTest {

    private val volumenes = mapOf(
        "primary" to File("/storage/emulated/0"),
        "1234-ABCD" to File("/storage/1234-ABCD"),
        "0123456789ABCDEF" to File("/storage/0123456789ABCDEF"),
    )
    private val raiz: (String) -> File? = { volumenes[it] }

    @Test
    fun memoriaInterna() {
        assertEquals(File("/storage/emulated/0/roms/scummvm"), RutaCarpeta.desdeDocumento("primary:roms/scummvm", raiz))
        assertEquals(File("/storage/emulated/0"), RutaCarpeta.desdeDocumento("primary:", raiz))
    }

    @Test
    fun tarjetaSdYDiscoExterno() {
        assertEquals(File("/storage/1234-ABCD/ROMs"), RutaCarpeta.desdeDocumento("1234-ABCD:ROMs", raiz))
        assertEquals(File("/storage/0123456789ABCDEF/roms/scummvm"), RutaCarpeta.desdeDocumento("0123456789ABCDEF:roms/scummvm", raiz))
    }

    @Test
    fun identificadorDesconocido() {
        assertNull(RutaCarpeta.desdeDocumento("raw:/algo", raiz))
        assertNull(RutaCarpeta.desdeDocumento("sinVolumen", raiz))
    }
}

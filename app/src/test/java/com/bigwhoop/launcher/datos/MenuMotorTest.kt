package com.bigwhoop.launcher.datos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class MenuMotorTest {

    private val estado = listOf(
        "can_save\t1",
        "can_load\t1",
        "autosave_slot\t0",
        "max_slot\t5",
        "music_volume\t128",
        "sfx_volume\t256",
        "speech_volume\t64",
        "talkspeed\t60",
        "subtitles\t1",
        "speech_mute\t1",
        "save\t0\t1\t1\t04.12.2026\t18:01\t00:42\tAutosave",
        "save\t2\t0\t0\t04.12.2026\t17:30\t00:20\tEn el barco",
        "save\t1\t0\t1\t\t\t\tPrimera",
        "end",
    ).joinToString("\n")

    @Test
    fun leeElEstadoDelMotor() {
        val e = MenuMotor.leer(estado)!!
        assertTrue(e.puedeGuardar)
        assertTrue(e.puedeCargar)
        assertEquals(0, e.ranuraAutoguardado)
        assertEquals(5, e.ranuraMaxima)
        assertEquals(128, e.opciones.musica)
        assertEquals(256, e.opciones.efectos)
        assertEquals(64, e.opciones.voces)
        assertFalse(e.opciones.silencio) // no viene: valor por defecto
        assertEquals(OpcionesJuego.Dialogos.SOLO_SUBTITULOS, e.opciones.dialogos)
        assertEquals(listOf(0, 1, 2), e.partidas.map { it.ranura })
        val barco = e.partidas.first { it.ranura == 2 }
        assertEquals("En el barco", barco.descripcion)
        assertFalse(barco.conMiniatura)
        assertEquals("00:20", barco.tiempoJugado)
        assertTrue(e.partidas.first().protegida)
    }

    @Test
    fun sinLineaFinalElEstadoEstaIncompleto() {
        assertNull(MenuMotor.leer(estado.substringBefore("end")))
    }

    @Test
    fun laPartidaNuevaVaALaPrimeraRanuraLibreQueNoEsElAutoguardado() {
        val e = MenuMotor.leer(estado)!!
        assertEquals(3, MenuMotor.ranuraNueva(e))
        val llena = e.copy(ranuraMaxima = 2)
        assertNull(MenuMotor.ranuraNueva(llena))
        val sinAutoguardado = e.copy(ranuraAutoguardado = -1, partidas = emptyList())
        assertEquals(1, MenuMotor.ranuraNueva(sinAutoguardado))
        val unaSola = e.copy(ranuraAutoguardado = -1, ranuraMaxima = 0, partidas = emptyList())
        assertEquals(0, MenuMotor.ranuraNueva(unaSola))
    }

    @Test
    fun laOrdenLlevaSoloLasOpcionesCambiadasYLuegoLaAccion() {
        val antes = OpcionesJuego(musica = 128)
        val despues = antes.copy(musica = 205).conDialogos(OpcionesJuego.Dialogos.SOLO_VOCES)
        val orden = MenuMotor.orden(antes, despues, MenuMotor.Accion.Guardar(3, "Partida\tdel 4 dic"))
        assertEquals(
            "set\tmusic_volume\t205\nset\tsubtitles\tfalse\nsave\t3\tPartida del 4 dic\n",
            orden,
        )
    }

    @Test
    fun opcionesDeImagen() {
        val e = MenuMotor.leer("stretch_mode\tpixel-perfect\nfiltering\t1\naspect_ratio\t0\nend\n")!!
        assertEquals("pixel-perfect", e.opciones.estirado)
        assertTrue(e.opciones.suave)
        assertFalse(e.opciones.proporcion)
        val orden = MenuMotor.orden(e.opciones, e.opciones.copy(estirado = "stretch", suave = false), null)
        assertEquals("set\tstretch_mode\tstretch\nset\tfiltering\tfalse\n", orden)
    }

    @Test
    fun shaderDesdeElMenu() {
        // Sin línea "shader": ninguno
        assertEquals("default", MenuMotor.leer("end\n")!!.opciones.shader)
        val e = MenuMotor.leer("shader\tcrt/zfast-crt.glslp\nend\n")!!
        assertEquals("crt/zfast-crt.glslp", e.opciones.shader)
        val orden = MenuMotor.orden(e.opciones, e.opciones.copy(shader = "crt/crt-geom.glslp"), null)
        assertEquals("set\tshader\tcrt/crt-geom.glslp\n", orden)
        assertEquals("set\tshader\tdefault\n", MenuMotor.orden(e.opciones, e.opciones.copy(shader = "default"), null))
    }

    @Test
    fun sinCambiosNiAccionNoHayOrden() {
        val o = OpcionesJuego()
        assertEquals("", MenuMotor.orden(o, o, null))
        assertEquals("", MenuMotor.orden(null, null, null))
        assertEquals("load\t2\n", MenuMotor.orden(o, o, MenuMotor.Accion.Cargar(2)))
        assertEquals("dialog\t3\n", MenuMotor.orden(null, null, MenuMotor.Accion.Dialogo(3)))
    }

    @Test
    fun teclasParaElJuego() {
        assertEquals("key\tf1\n", MenuMotor.orden(null, null, MenuMotor.Accion.Tecla("f1")))
        // Los nombres son los que entiende el parche 0012, con ctrl+/alt+/shift+ delante (parche 0019)
        val validos = Regex("((ctrl|alt|shift)\\+)*(f([1-9]|1[0-2])|esc|intro|espacio|tab|retroceso|[a-z0-9])")
        assertTrue(MenuMotor.TECLAS.any { it.nombre == "ctrl+alt+x" })
        MenuMotor.TECLAS.forEach { assertTrue(it.nombre, validos.matches(it.nombre)) }
        assertEquals(MenuMotor.TECLAS.size, MenuMotor.TECLAS.map { it.nombre }.toSet().size)
    }

    @Test
    fun descripcionDeUnaPartidaNueva() {
        val c = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 4, 18, 20) }
        val d = MenuMotor.descripcionNueva(c.time)
        assertNotNull(d)
        assertEquals("Partida del 4 dic, 18:20", d)
    }
}

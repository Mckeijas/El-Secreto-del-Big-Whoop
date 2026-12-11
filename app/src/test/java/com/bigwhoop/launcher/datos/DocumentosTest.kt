package com.bigwhoop.launcher.datos

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class DocumentosTest {

    @get:Rule
    val tmp = TemporaryFolder()

    // PNG de 1×1
    private val png = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
    )

    private fun docx(documento: String, rels: String? = null, media: Map<String, ByteArray> = emptyMap()): File {
        val f = tmp.newFile("guia.docx")
        ZipOutputStream(f.outputStream()).use { z ->
            fun poner(nombre: String, bytes: ByteArray) { z.putNextEntry(ZipEntry(nombre)); z.write(bytes); z.closeEntry() }
            poner("word/document.xml", documento.toByteArray())
            rels?.let { poner("word/_rels/document.xml.rels", it.toByteArray()) }
            media.forEach { (n, b) -> poner(n, b) }
        }
        return f
    }

    @Test
    fun wordConTitulosNegritaEImagen() {
        val f = docx(
            """<?xml version="1.0" encoding="UTF-8"?>
            <w:document xmlns:w="w" xmlns:a="a" xmlns:r="r"><w:body>
              <w:p><w:pPr><w:pStyle w:val="Heading1"/></w:pPr><w:r><w:t>Capítulo 1</w:t></w:r></w:p>
              <w:p><w:r><w:rPr><w:b/></w:rPr><w:t>Coge</w:t></w:r><w:r><w:t xml:space="preserve"> la llave &amp; sal</w:t></w:r></w:p>
              <w:p><w:r><w:drawing><a:blip r:embed="rId5"/></w:drawing></w:r></w:p>
            </w:body></w:document>""",
            """<Relationships><Relationship Id="rId5" Target="media/image1.png"/></Relationships>""",
            mapOf("word/media/image1.png" to png),
        )
        val html = Documentos.aHtml(f, Guias.Tipo.WORD)!!
        assertTrue(html, html.contains("<h2>Capítulo 1</h2>"))
        assertTrue(html, html.contains("<p><b>Coge</b> la llave &amp; sal</p>"))
        assertTrue(html, html.contains("<img src=\"data:image/png;base64,"))
    }

    @Test
    fun rtfConAcentosNegritaEImagen() {
        val rtf = """{\rtf1\ansi\ansicpg1252{\fonttbl{\f0 Arial;}}{\colortbl;\red0\green0\blue0;}
            \f0 Soluci\'f3n: {\b abre} la puerta\par Segunda l\u237?nea\par
            {\*\shppict{\pict\pngblip\picw1\pich1 89504e470d0a1a0a}}{\nonshppict{\pict\wmetafile8 0102}}}"""
        val html = Documentos.rtf(rtf.toByteArray(Charsets.ISO_8859_1))
        val texto = Documentos.sinEtiquetas(html)
        assertTrue(texto, texto.contains("Solución: abre la puerta"))
        assertTrue(texto, texto.contains("Segunda línea"))
        assertTrue(html, html.contains("<b>abre</b>"))
        assertTrue(html, html.contains("data:image/png;base64,iVBORw0KGgo="))
        // Ni la tabla de fuentes ni la imagen WMF de reserva
        assertTrue(texto, !texto.contains("Arial"))
        assertEquals(1, Regex("<img").findAll(html).count())
    }

    @Test
    fun imagenSuelta() {
        val f = tmp.newFile("Códigos.png").apply { writeBytes(png) }
        assertTrue(Documentos.aHtml(f, Guias.Tipo.IMAGEN)!!.contains("data:image/png;base64,"))
        assertNull(Documentos.mimeImagen("dibujo.emf"))
    }

    @Test
    fun guiasEnWordRtfEImagen() {
        assertEquals(Guias.Tipo.WORD, Guias.tipo("Loom.docx"))
        assertEquals(Guias.Tipo.RTF, Guias.tipo("Bargon Attack.rtf"))
        assertEquals(Guias.Tipo.IMAGEN, Guias.tipo("Bargon_Attack_-_Codigos.png"))
        // Un Word o un RTF cuentan siempre; una imagen solo si su nombre dice qué es
        assertEquals(Guias.Clase.OTRO, Guias.clase("Loom.docx"))
        assertEquals(Guias.Clase.GUIA, Guias.clase("Bargon_Attack_-_Codigos.png"))
        assertEquals(Guias.Clase.GUIA, Guias.clase("Contraseñas.png"))
        assertNull(Guias.clase("cover.jpg"))
    }
}

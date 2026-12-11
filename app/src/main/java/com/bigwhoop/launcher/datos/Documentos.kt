package com.bigwhoop.launcher.datos

import org.xml.sax.Attributes
import org.xml.sax.helpers.DefaultHandler
import java.io.File
import java.util.Base64
import java.util.zip.ZipFile
import javax.xml.parsers.SAXParserFactory

/**
 * Guías en Word (.docx), RTF o imagen, pasadas a HTML para el lector de «Pistas» (D-041). Así las
 * guías se dejan tal cual las tiene el usuario, con sus fotos, sin pasarlas antes a PDF.
 *
 * Se queda con lo que importa para leer: párrafos, títulos, negrita, cursiva, tablas sencillas e
 * imágenes (PNG, JPEG, GIF, BMP o WebP, dentro del HTML como data:). Lo demás (fuentes, colores,
 * márgenes, imágenes EMF/WMF) se ignora. Genérico: vale para cualquier documento.
 */
object Documentos {

    /** HTML de [fichero] según su [tipo]; null si no se puede leer. */
    fun aHtml(fichero: File, tipo: Guias.Tipo): String? = runCatching {
        when (tipo) {
            Guias.Tipo.WORD -> pagina(docx(fichero))
            Guias.Tipo.RTF -> pagina(rtf(fichero.readBytes()))
            Guias.Tipo.IMAGEN -> pagina(imagen(fichero.name, fichero.readBytes()) ?: return@runCatching null)
            else -> null
        }
    }.getOrNull()

    private fun pagina(cuerpo: String) =
        "<!DOCTYPE html><html><head><meta charset=\"utf-8\">" +
            "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\"><style>" +
            "body{font-family:sans-serif;font-size:17px;line-height:1.45;margin:14px 18px;color:#111;background:#fff}" +
            "img{max-width:100%;height:auto;display:block;margin:8px auto}" +
            "table{border-collapse:collapse;margin:8px 0}td{border:1px solid #bbb;padding:4px 6px;vertical-align:top}" +
            "p{margin:0 0 .6em}h2{font-size:1.25em;margin:1em 0 .4em}" +
            "</style></head><body>$cuerpo</body></html>"

    fun escapar(s: String): String = buildString(s.length) {
        for (c in s) when (c) {
            '<' -> append("&lt;")
            '>' -> append("&gt;")
            '&' -> append("&amp;")
            '"' -> append("&quot;")
            else -> append(c)
        }
    }

    /** Tipo MIME de una imagen por su extensión; null si el WebView no la sabe pintar (EMF, WMF…). */
    fun mimeImagen(nombre: String): String? = when (nombre.substringAfterLast('.', "").lowercase()) {
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "gif" -> "image/gif"
        "bmp" -> "image/bmp"
        "webp" -> "image/webp"
        else -> null
    }

    private fun imagen(nombre: String, bytes: ByteArray): String? {
        val mime = mimeImagen(nombre) ?: return null
        return "<img src=\"data:$mime;base64,${Base64.getEncoder().encodeToString(bytes)}\">"
    }

    // ---------------------------------------------------------------- Word (.docx)

    /** Cuerpo HTML de un .docx: word/document.xml y las imágenes de word/media que enlaza. */
    fun docx(fichero: File): String = ZipFile(fichero).use { zip ->
        fun leer(nombre: String): ByteArray? = zip.getEntry(nombre)?.let { e -> zip.getInputStream(e).use { it.readBytes() } }

        // Enlaces r:id -> fichero (word/media/image1.png)
        val enlaces = HashMap<String, String>()
        leer("word/_rels/document.xml.rels")?.let { rels ->
            parsear(rels, object : DefaultHandler() {
                override fun startElement(uri: String?, local: String?, qName: String, a: Attributes) {
                    if (nombreLocal(qName) == "Relationship") {
                        val id = a.getValue("Id") ?: return
                        val destino = a.getValue("Target") ?: return
                        enlaces[id] = if (destino.startsWith("/")) destino.removePrefix("/") else "word/" + destino.removePrefix("./")
                    }
                }
            })
        }
        val documento = leer("word/document.xml") ?: return@use ""
        val lector = LectorDocx { id ->
            val ruta = enlaces[id] ?: return@LectorDocx null
            val bytes = leer(ruta) ?: return@LectorDocx null
            imagen(ruta, bytes)
        }
        parsear(documento, lector)
        lector.html.toString()
    }

    private fun parsear(xml: ByteArray, h: DefaultHandler) {
        val f = SAXParserFactory.newInstance()
        f.isNamespaceAware = false
        runCatching { f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        f.newSAXParser().parse(xml.inputStream(), h)
    }

    private fun nombreLocal(qName: String) = qName.substringAfter(':')

    /** Recorre word/document.xml y va escribiendo el HTML. */
    private class LectorDocx(val imagenDe: (String) -> String?) : DefaultHandler() {
        val html = StringBuilder()
        private val parrafo = StringBuilder()
        private var titulo = false
        private var negrita = false
        private var cursiva = false
        private var enTexto = false
        private var enPropiedades = false
        private var enPropiedadesParrafo = false
        private var enTabla = 0

        override fun startElement(uri: String?, local: String?, qName: String, a: Attributes) {
            when (nombreLocal(qName)) {
                "p" -> { parrafo.setLength(0); titulo = false }
                "pStyle" -> {
                    val estilo = a.getValue("w:val").orEmpty().lowercase()
                    titulo = estilo.startsWith("heading") || estilo.startsWith("titulo") || estilo.startsWith("ttulo") || estilo == "title"
                }
                "r" -> { negrita = false; cursiva = false }
                "rPr" -> enPropiedades = true
                "pPr" -> enPropiedadesParrafo = true
                "b" -> if (enPropiedades) negrita = a.getValue("w:val").let { it == null || it == "1" || it == "true" }
                "i" -> if (enPropiedades) cursiva = a.getValue("w:val").let { it == null || it == "1" || it == "true" }
                "t" -> enTexto = true
                // w:tab dentro de w:pPr/w:tabs son posiciones de tabulador, no tabuladores
                "tab" -> if (!enPropiedades && !enPropiedadesParrafo) parrafo.append("&emsp;")
                "br", "cr" -> parrafo.append("<br>")
                // Imagen de Word moderna (a:blip r:embed) o antigua (v:imagedata r:id)
                "blip" -> a.getValue("r:embed")?.let(imagenDe)?.let { parrafo.append(it) }
                "imagedata" -> a.getValue("r:id")?.let(imagenDe)?.let { parrafo.append(it) }
                "tbl" -> { html.append("<table>"); enTabla++ }
                "tr" -> if (enTabla > 0) html.append("<tr>")
                "tc" -> if (enTabla > 0) html.append("<td>")
            }
        }

        override fun endElement(uri: String?, local: String?, qName: String) {
            when (nombreLocal(qName)) {
                "rPr" -> enPropiedades = false
                "pPr" -> enPropiedadesParrafo = false
                "t" -> enTexto = false
                "p" -> {
                    val contenido = parrafo.toString()
                    when {
                        contenido.isBlank() -> if (enTabla == 0) html.append("<p>&nbsp;</p>")
                        titulo -> html.append("<h2>").append(contenido).append("</h2>")
                        else -> html.append("<p>").append(contenido).append("</p>")
                    }
                    parrafo.setLength(0)
                }
                "tc" -> if (enTabla > 0) html.append("</td>")
                "tr" -> if (enTabla > 0) html.append("</tr>")
                "tbl" -> if (enTabla > 0) { html.append("</table>"); enTabla-- }
            }
        }

        override fun characters(ch: CharArray, start: Int, length: Int) {
            if (!enTexto) return
            var s = escapar(String(ch, start, length))
            if (cursiva) s = "<i>$s</i>"
            if (negrita) s = "<b>$s</b>"
            parrafo.append(s)
        }
    }

    // ---------------------------------------------------------------- RTF

    /**
     * Cuerpo HTML de un RTF: texto (Windows-1252 con \'hh y \uN), \par, \line, \tab, \b, \i e
     * imágenes \pict en PNG o JPEG. Las tablas de fuentes, colores, estilos e información se saltan.
     */
    fun rtf(bytes: ByteArray): String {
        val s = String(bytes, Charsets.ISO_8859_1)
        val html = StringBuilder()
        val cp1252 = charset("windows-1252")

        data class Grupo(var saltar: Boolean, var negrita: Boolean, var cursiva: Boolean, var uc: Int, var pict: Boolean)
        val pila = ArrayDeque<Grupo>()
        var g = Grupo(saltar = false, negrita = false, cursiva = false, uc = 1, pict = false)
        var pictMime: String? = null
        val pictHex = StringBuilder()
        var saltarCaracteres = 0
        var negritaAbierta = false
        var cursivaAbierta = false
        val destinosQueSeSaltan = setOf(
            "fonttbl", "colortbl", "stylesheet", "info", "header", "footer", "headerl", "headerr", "footerl",
            "footerr", "listtable", "listoverridetable", "rsidtbl", "generator", "xmlnstbl", "themedata",
            "colorschememapping", "datastore", "latentstyles", "pgdsctbl", "filetbl", "revtbl", "nonshppict",
        )

        fun formato() {
            if (negritaAbierta != g.negrita) { html.append(if (g.negrita) "<b>" else "</b>"); negritaAbierta = g.negrita }
            if (cursivaAbierta != g.cursiva) { html.append(if (g.cursiva) "<i>" else "</i>"); cursivaAbierta = g.cursiva }
        }
        fun texto(t: String) {
            if (g.saltar || g.pict) return
            if (saltarCaracteres > 0) { saltarCaracteres--; return }
            formato()
            html.append(escapar(t))
        }

        var i = 0
        while (i < s.length) {
            val c = s[i]
            when {
                c == '{' -> { pila.addLast(g.copy()); i++ }
                c == '}' -> {
                    if (g.pict && !(pila.lastOrNull()?.pict ?: false)) {
                        val mime = pictMime
                        if (mime != null && pictHex.length >= 2) {
                            val datos = ByteArray(pictHex.length / 2) { k -> pictHex.substring(2 * k, 2 * k + 2).toInt(16).toByte() }
                            html.append("<img src=\"data:$mime;base64,").append(Base64.getEncoder().encodeToString(datos)).append("\">")
                        }
                        pictHex.setLength(0)
                        pictMime = null
                    }
                    g = pila.removeLastOrNull() ?: g
                    i++
                }
                c == '\\' && i + 1 < s.length -> {
                    val n = s[i + 1]
                    when {
                        n == '\'' && i + 3 < s.length -> {
                            val b = s.substring(i + 2, i + 4).toIntOrNull(16)
                            if (b != null) texto(String(byteArrayOf(b.toByte()), cp1252))
                            i += 4
                        }
                        n == '*' -> { g.saltar = true; i += 2 }
                        n == '\\' || n == '{' || n == '}' -> { texto(n.toString()); i += 2 }
                        n == '~' -> { texto(" "); i += 2 }
                        n == '\n' || n == '\r' -> { if (!g.saltar && !g.pict) html.append("<br>"); i += 2 }
                        n.isLetter() -> {
                            var j = i + 1
                            while (j < s.length && s[j].isLetter()) j++
                            val palabra = s.substring(i + 1, j)
                            var k = j
                            if (k < s.length && (s[k] == '-' || s[k].isDigit())) {
                                k++
                                while (k < s.length && s[k].isDigit()) k++
                            }
                            val numero = s.substring(j, k).toIntOrNull()
                            if (k < s.length && s[k] == ' ') k++
                            i = k
                            when (palabra) {
                                in destinosQueSeSaltan -> g.saltar = true
                                "pict" -> { g.pict = true; pictMime = null; pictHex.setLength(0) }
                                "pngblip" -> if (g.pict) pictMime = "image/png"
                                "jpegblip" -> if (g.pict) pictMime = "image/jpeg"
                                "par", "sect", "page" -> if (!g.saltar && !g.pict) html.append("<br>")
                                "line" -> if (!g.saltar && !g.pict) html.append("<br>")
                                "tab" -> texto(" ")
                                "cell" -> texto(" | ")
                                "row" -> if (!g.saltar && !g.pict) html.append("<br>")
                                "b" -> g.negrita = numero != 0
                                "i" -> g.cursiva = numero != 0
                                "plain" -> { g.negrita = false; g.cursiva = false }
                                "uc" -> g.uc = numero ?: 1
                                "u" -> if (numero != null) {
                                    val cp = if (numero < 0) numero + 65536 else numero
                                    texto(String(Character.toChars(cp)))
                                    saltarCaracteres = g.uc
                                }
                                "emdash" -> texto("—")
                                "endash" -> texto("–")
                                "bullet" -> texto("•")
                                "lquote" -> texto("‘")
                                "rquote" -> texto("’")
                                "ldblquote" -> texto("“")
                                "rdblquote" -> texto("”")
                            }
                        }
                        else -> i += 2
                    }
                }
                c == '\r' || c == '\n' -> i++
                else -> {
                    if (g.pict) {
                        if (c in '0'..'9' || c.lowercaseChar() in 'a'..'f') pictHex.append(c)
                    } else {
                        texto(c.toString())
                    }
                    i++
                }
            }
        }
        if (negritaAbierta) html.append("</b>")
        if (cursivaAbierta) html.append("</i>")
        return html.toString()
    }

    /** El texto de un HTML sin etiquetas (para las pruebas). */
    fun sinEtiquetas(html: String): String = html.replace(Regex("<[^>]+>"), "")
}

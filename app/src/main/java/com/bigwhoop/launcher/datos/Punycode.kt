package com.bigwhoop.launcher.datos

/**
 * Rutas de scummvm.ini con nombres codificados. ScummVM guarda en Punycode (RFC 3492, con prefijo
 * "xn--") cada parte de una ruta que tenga caracteres no ASCII o prohibidos en nombres de fichero,
 * y la descodifica al leerla (common/punycode.cpp, Path::fromConfig). El launcher tiene que hacer
 * lo mismo para encontrar la carpeta: "xn--MyF - Una Aventura de Cine - edicin especial-t5b94e" es
 * en disco "MyF - Una Aventura de Cine - edición especial".
 *
 * Detalles de ScummVM:
 * - codifica los bytes UTF-8 del nombre, no las letras: lo descodificado se vuelve a leer como UTF-8;
 * - los símbolos prohibidos van escapados con 0x81 (0x81 0xXX = 0xXX − 0x80; 0x81 0x79 = 0x81);
 * - una extensión ASCII puede ir detrás de las inserciones ("xn--…-abc.txt").
 */
object Punycode {

    private const val BASE = 36
    private const val TMIN = 1
    private const val TMAX = 26
    private const val SKEW = 38
    private const val DAMP = 700
    private const val BIAS_INICIAL = 72
    private const val N_INICIAL = 128

    /** Descodifica cada parte "xn--…" de una ruta; las demás quedan igual. */
    fun ruta(ruta: String): String =
        if (!ruta.contains("xn--")) ruta else ruta.split('/').joinToString("/") { nombre(it) }

    /** Un nombre de fichero o carpeta. Si no se puede descodificar, se devuelve tal cual. */
    fun nombre(nombre: String): String {
        if (!nombre.startsWith("xn--")) return nombre
        val cuerpo = nombre.substring(4)
        if (cuerpo.isEmpty() || cuerpo.any { it.code >= 0x80 }) return nombre

        // Inserciones: tras el último '-', solo [0-9a-z]; lo que vaya detrás de un '.' es la extensión.
        val guion = cuerpo.lastIndexOf('-')
        var inserciones = if (guion >= 0) cuerpo.substring(guion + 1) else cuerpo
        val basicos = if (guion >= 0) cuerpo.substring(0, guion) else ""
        var extension = ""
        val punto = inserciones.indexOf('.')
        if (punto >= 0) {
            extension = inserciones.substring(punto)
            inserciones = inserciones.substring(0, punto)
        }
        if (inserciones.any { !(it in '0'..'9' || it in 'a'..'z') }) return nombre

        val puntos = decodificar(basicos, inserciones) ?: return nombre
        return quitarEscapes(comoUtf8(puntos)) + extension
    }

    /** RFC 3492, sección 6.2. Devuelve los puntos de código, o null si la entrada está mal. */
    private fun decodificar(basicos: String, inserciones: String): MutableList<Int>? {
        val salida = basicos.map { it.code }.toMutableList()
        var n = N_INICIAL
        var i = 0
        var bias = BIAS_INICIAL
        var pos = 0
        while (pos < inserciones.length) {
            val iAnterior = i
            var w = 1
            var k = BASE
            while (true) {
                if (pos >= inserciones.length) return null
                val c = inserciones[pos++]
                val digito = if (c in '0'..'9') c - '0' + 26 else c - 'a'
                i += digito * w
                if (i < 0) return null
                val t = when {
                    k <= bias -> TMIN
                    k >= bias + TMAX -> TMAX
                    else -> k - bias
                }
                if (digito < t) break
                w *= BASE - t
                k += BASE
            }
            bias = adaptar(i - iAnterior, salida.size + 1, iAnterior == 0)
            n += i / (salida.size + 1)
            i %= salida.size + 1
            salida.add(i, n)
            i++
        }
        return salida
    }

    private fun adaptar(delta0: Int, puntos: Int, primero: Boolean): Int {
        var delta = if (primero) delta0 / DAMP else delta0 / 2
        delta += delta / puntos
        var k = 0
        while (delta > ((BASE - TMIN) * TMAX) / 2) {
            delta /= BASE - TMIN
            k += BASE
        }
        return k + ((BASE - TMIN + 1) * delta) / (delta + SKEW)
    }

    /** Si todos los puntos son bytes y forman UTF-8 válido, se leen como UTF-8 (así lo guarda ScummVM). */
    private fun comoUtf8(puntos: List<Int>): String {
        val texto = String(puntos.toIntArray(), 0, puntos.size)
        if (puntos.any { it > 0xFF }) return texto
        val bytes = ByteArray(puntos.size) { puntos[it].toByte() }
        val decodificador = Charsets.UTF_8.newDecoder()
        return runCatching { decodificador.decode(java.nio.ByteBuffer.wrap(bytes)).toString() }.getOrDefault(texto)
    }

    private fun quitarEscapes(s: String): String {
        if (!s.contains('\u0081')) return s
        val sb = StringBuilder()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '\u0081' && i + 1 < s.length) {
                val sig = s[i + 1]
                sb.append(if (sig == 'y') '\u0081' else (sig.code - 0x80).toChar())
                i += 2
            } else {
                sb.append(c)
                i++
            }
        }
        return sb.toString()
    }
}

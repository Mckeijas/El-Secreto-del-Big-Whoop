package com.bigwhoop.launcher.datos

import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import java.io.File

/**
 * El selector de carpetas de Android devuelve un identificador como "primary:roms/scummvm",
 * "1234-ABCD:ROMs" (tarjeta SD) o "0123456789ABCDEF:roms/scummvm" (disco externo NTFS/exFAT).
 * ScummVM y la ruleta trabajan con rutas normales (hay permiso de acceso a todos los archivos),
 * así que se convierte a "/storage/emulated/0/roms/scummvm", "/storage/1234-ABCD/ROMs", etc.
 */
object RutaCarpeta {

    /**
     * [idDocumento]: DocumentsContract.getTreeDocumentId(uri).
     * [raizVolumen]: dado el identificador del volumen ("primary", "1234-ABCD"…), su carpeta raíz.
     * Null si no se entiende el identificador.
     */
    fun desdeDocumento(idDocumento: String, raizVolumen: (String) -> File?): File? {
        val volumen = idDocumento.substringBefore(':', missingDelimiterValue = "")
        if (volumen.isEmpty()) return null
        val ruta = idDocumento.substringAfter(':').trim('/')
        val raiz = raizVolumen(volumen) ?: return null
        return if (ruta.isEmpty()) raiz else File(raiz, ruta)
    }

    /** Raíz de un volumen en este dispositivo: memoria interna, tarjeta SD o disco USB. */
    fun raizVolumen(contexto: Context, volumen: String): File? {
        val interna = Environment.getExternalStorageDirectory()
        if (volumen.equals("primary", ignoreCase = true)) return interna
        if (volumen.equals("home", ignoreCase = true)) return File(interna, "Documents")
        // Android 11+: el sistema dice dónde está montado cada volumen.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val sm = contexto.getSystemService(Context.STORAGE_SERVICE) as StorageManager
            sm.storageVolumes.firstOrNull { it.uuid.equals(volumen, ignoreCase = true) }?.directory?.let { return it }
        }
        // Si no, suele estar en /storage/<identificador>.
        return File("/storage", volumen).takeIf { it.isDirectory }
            ?: File("/mnt/media_rw", volumen).takeIf { it.isDirectory }
    }
}

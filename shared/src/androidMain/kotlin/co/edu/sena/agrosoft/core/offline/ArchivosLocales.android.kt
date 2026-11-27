package co.edu.sena.agrosoft.core.offline

import android.content.Context
import co.edu.sena.agrosoft.core.seguridad.PuenteAndroid
import java.io.File

private var contexto: Context? = null

private fun carpeta(): File? {
    val app = contexto ?: PuenteAndroid.actividad?.applicationContext?.also { contexto = it } ?: return null
    return File(app.filesDir, "pendientes").apply { if (!exists()) mkdirs() }
}

actual fun guardarArchivoLocal(nombre: String, datos: ByteArray): Boolean {
    val destino = carpeta() ?: return false
    return runCatching {
        File(destino, nombre).writeBytes(datos)
        true
    }.getOrDefault(false)
}

actual fun leerArchivoLocal(nombre: String): ByteArray? {
    val origen = carpeta() ?: return null
    val archivo = File(origen, nombre)
    if (!archivo.exists()) return null
    return runCatching { archivo.readBytes() }.getOrNull()
}

actual fun borrarArchivoLocal(nombre: String) {
    val origen = carpeta() ?: return
    runCatching { File(origen, nombre).delete() }
}

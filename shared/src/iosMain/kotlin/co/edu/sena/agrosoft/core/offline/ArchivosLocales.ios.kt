@file:OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)

package co.edu.sena.agrosoft.core.offline

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.Foundation.create
import platform.posix.memcpy

private fun carpeta(): String? {
    val gestor = NSFileManager.defaultManager
    val base = (gestor.URLsForDirectory(NSDocumentDirectory, NSUserDomainMask).firstOrNull() as? NSURL)?.path ?: return null
    val ruta = "$base/pendientes"
    if (!gestor.fileExistsAtPath(ruta)) {
        gestor.createDirectoryAtPath(ruta, withIntermediateDirectories = true, attributes = null, error = null)
    }
    return ruta
}

actual fun guardarArchivoLocal(nombre: String, datos: ByteArray): Boolean {
    val ruta = carpeta() ?: return false
    if (datos.isEmpty()) return false
    val data = datos.usePinned { NSData.create(bytes = it.addressOf(0), length = datos.size.toULong()) }
    return NSFileManager.defaultManager.createFileAtPath("$ruta/$nombre", contents = data, attributes = null)
}

actual fun leerArchivoLocal(nombre: String): ByteArray? {
    val ruta = carpeta() ?: return null
    val data = NSFileManager.defaultManager.contentsAtPath("$ruta/$nombre") ?: return null
    val tamano = data.length.toInt()
    if (tamano == 0) return null
    val bytes = ByteArray(tamano)
    bytes.usePinned { memcpy(it.addressOf(0), data.bytes, data.length) }
    return bytes
}

actual fun borrarArchivoLocal(nombre: String) {
    val ruta = carpeta() ?: return
    NSFileManager.defaultManager.removeItemAtPath("$ruta/$nombre", error = null)
}

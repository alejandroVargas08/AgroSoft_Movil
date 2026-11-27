package co.edu.sena.agrosoft.core.offline

expect fun guardarArchivoLocal(nombre: String, datos: ByteArray): Boolean

expect fun leerArchivoLocal(nombre: String): ByteArray?

expect fun borrarArchivoLocal(nombre: String)

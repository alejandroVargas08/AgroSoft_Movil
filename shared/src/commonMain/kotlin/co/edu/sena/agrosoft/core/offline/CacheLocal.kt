package co.edu.sena.agrosoft.core.offline

import co.edu.sena.agrosoft.core.session.AlmacenSesion
import co.edu.sena.agrosoft.features.tareas.data.Resultado
import com.russhwolf.settings.Settings
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object CacheLocal {

    @PublishedApi
    internal val ajustes = Settings()

    @PublishedApi
    internal val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        explicitNulls = false
    }

    @PublishedApi
    internal fun clave(nombre: String): String = "cache:${AlmacenSesion.sesion()?.id ?: 0}:$nombre"

    inline fun <reified T> guardar(nombre: String, valor: T) {
        runCatching { ajustes.putString(clave(nombre), json.encodeToString(valor)) }
    }

    inline fun <reified T> leer(nombre: String): T? =
        ajustes.getStringOrNull(clave(nombre))?.let { texto ->
            runCatching { json.decodeFromString<T>(texto) }.getOrNull()
        }

    suspend inline fun <reified T> conCache(nombre: String, llamada: suspend () -> Resultado<T>): Resultado<T> {
        val r = llamada()
        if (r is Resultado.Ok) {
            guardar(nombre, r.dato)
            return r
        }
        if (r is Resultado.Falla && (r.sinConexion || !Red.enLinea.value)) {
            val guardado = leer<T>(nombre)
            if (guardado != null) return Resultado.Ok(guardado)
        }
        return r
    }

    suspend inline fun <reified T> opcionalConCache(nombre: String, llamada: suspend () -> T?): T? {
        val v = llamada()
        if (v != null) {
            guardar(nombre, v)
            return v
        }
        return if (!Red.enLinea.value) leer<T>(nombre) else null
    }
}

package co.edu.sena.agrosoft.features.novedades.data

import co.edu.sena.agrosoft.core.network.ApiCliente
import co.edu.sena.agrosoft.core.offline.CacheLocal
import co.edu.sena.agrosoft.features.tareas.data.Resultado
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlin.coroutines.cancellation.CancellationException

@Serializable
data class PersonaNovedad(val id: Int, val nombre: String = "", val apellido: String = "") {
    val completo: String get() = "$nombre $apellido".trim()
}

@Serializable
data class Novedad(
    val id: Int,
    val tipo: String = "otro",
    val urgencia: String = "medium",
    val estado: String = "pendiente",
    val descripcion: String = "",
    val actividadId: Int? = null,
    val insumoId: Int? = null,
    val nombreHerramienta: String? = null,
    val respuestaInstructor: String? = null,
    val respondidaEn: String? = null,
    val creadoEn: String? = null,
    val reportadaPor: PersonaNovedad? = null,
)

@Serializable
data class InsumoNovedad(
    val id: Int,
    val nombre: String = "",
    val unidadUso: String? = null,
    val tipoInsumo: String? = null,
    val stockDisponible: JsonElement? = null,
    val stockMinimo: JsonElement? = null,
) {
    val esHerramienta: Boolean get() = tipoInsumo == "herramienta"
    val disponible: String get() = (stockDisponible as? JsonPrimitive)?.contentOrNull ?: "0"
    val minimo: String get() = (stockMinimo as? JsonPrimitive)?.contentOrNull ?: "0"
}

@Serializable
data class ReportarNovedad(
    val tipo: String,
    val urgencia: String,
    val descripcion: String,
    val actividadId: Int? = null,
    val insumoId: Int? = null,
    val nombreHerramienta: String? = null,
)

@Serializable
private data class RespuestaNovedad(val respuesta: String? = null)

class NovedadesRepositorio(private val http: HttpClient = ApiCliente.http) {

    suspend fun mias(): Resultado<List<Novedad>> =
        CacheLocal.conCache<List<Novedad>>("mis-novedades") { llamar { http.get("mis-novedades") } }

    suspend fun bandeja(): Resultado<List<Novedad>> =
        CacheLocal.conCache<List<Novedad>>("novedades") { llamar { http.get("novedades") } }

    suspend fun insumos(): Resultado<List<InsumoNovedad>> =
        CacheLocal.conCache<List<InsumoNovedad>>("insumos-novedad") { llamar { http.get("inventario/insumos") } }

    suspend fun reportar(datos: ReportarNovedad): Resultado<Novedad> =
        llamar { http.post("mis-novedades") { setBody(datos) } }

    suspend fun atender(id: Int, respuesta: String): Resultado<Novedad> =
        llamar { http.patch("novedades/$id/atender") { setBody(RespuestaNovedad(respuesta.ifBlank { null })) } }

    suspend fun descartar(id: Int, respuesta: String): Resultado<Novedad> =
        llamar { http.patch("novedades/$id/descartar") { setBody(RespuestaNovedad(respuesta)) } }

    private suspend inline fun <reified T> llamar(bloque: suspend () -> HttpResponse): Resultado<T> = try {
        val r = bloque()
        when {
            r.status.isSuccess() -> Resultado.Ok(r.body<T>())
            r.status == HttpStatusCode.Forbidden -> Resultado.Falla("No tienes permiso para esta acción.")
            r.status.value in 502..504 -> Resultado.Falla("El servidor no responde. Revisa tu conexión.", sinConexion = true)
            else -> Resultado.Falla(mensajeDe(r))
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Resultado.Falla("No se pudo conectar con el servidor. Revisa tu conexión.", sinConexion = true)
    }

    private suspend fun mensajeDe(respuesta: HttpResponse): String {
        val cuerpo = runCatching { respuesta.body<JsonObject>() }.getOrNull()
        return when (val m = cuerpo?.get("message")) {
            is JsonArray -> m.firstOrNull()?.jsonPrimitive?.contentOrNull
            null -> null
            else -> m.jsonPrimitive.contentOrNull
        } ?: "No se pudo completar la acción."
    }
}

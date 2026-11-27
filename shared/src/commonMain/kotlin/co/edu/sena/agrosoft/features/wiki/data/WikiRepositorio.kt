package co.edu.sena.agrosoft.features.wiki.data

import co.edu.sena.agrosoft.core.network.ApiCliente
import co.edu.sena.agrosoft.core.network.ApiConfig
import co.edu.sena.agrosoft.core.offline.CacheLocal
import co.edu.sena.agrosoft.features.tareas.data.Resultado
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable
import kotlin.coroutines.cancellation.CancellationException

@Serializable
data class CultivoSusceptible(val id: Int, val nombre: String = "")

@Serializable
data class Epa(
    val id: Int,
    val nombre: String = "",
    val tipoEpa: String = "ENFERMEDAD",
    val descripcion: String = "",
    val sintomas: String = "",
    val manejoYControl: String = "",
    val mesesProbables: List<Int> = emptyList(),
    val temporadas: List<String> = emptyList(),
    val notasEstacionalidad: String? = null,
    val fotosSintomas: List<String> = emptyList(),
    val fotosGenerales: List<String> = emptyList(),
    val etiquetas: List<String> = emptyList(),
    val cultivosSusceptibles: List<CultivoSusceptible> = emptyList(),
) {
    val etiquetasVisibles: List<String> get() = etiquetas.filterNot { it.startsWith("agrovision:") }
    val fotos: List<String> get() = (fotosSintomas + fotosGenerales).filter { it.isNotBlank() }.distinct().map(::urlImagen)
}

fun urlImagen(ruta: String): String {
    val limpia = ruta.trim()
    if (limpia.startsWith("http://") || limpia.startsWith("https://") || limpia.startsWith("data:")) return limpia
    val origen = Regex("^https?://[^/]+").find(ApiConfig.BASE_URL)?.value ?: ApiConfig.BASE_URL.trimEnd('/')
    return "$origen/${limpia.trimStart('/')}"
}

class WikiRepositorio(private val http: HttpClient = ApiCliente.http) {

    suspend fun listar(): Resultado<List<Epa>> = CacheLocal.conCache<List<Epa>>("wiki-epa") { llamar() }

    private suspend fun llamar(): Resultado<List<Epa>> = try {
        val r: HttpResponse = http.get("epas")
        when {
            r.status.isSuccess() -> Resultado.Ok(r.body())
            r.status == HttpStatusCode.Forbidden -> Resultado.Falla("No tienes permiso para ver la wiki.")
            r.status.value in 502..504 -> Resultado.Falla("El servidor no responde. Revisa tu conexión.", sinConexion = true)
            else -> Resultado.Falla("No se pudo cargar la wiki.")
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Resultado.Falla("No se pudo conectar con el servidor. Revisa tu conexión.", sinConexion = true)
    }
}

@file:OptIn(ExperimentalTime::class)

package co.edu.sena.agrosoft.core.offline

import co.edu.sena.agrosoft.core.session.AlmacenSesion
import com.russhwolf.settings.Settings
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlin.random.Random
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

enum class TipoOperacion {
    INICIAR,
    FOTO,
    ENTREGAR,
    APROBAR_ENTREGA,
    DEVOLVER_ENTREGA,
    APROBAR_SOLICITUD,
    RECHAZAR_SOLICITUD,
    REPORTAR_NOVEDAD,
    ATENDER_NOVEDAD,
    DESCARTAR_NOVEDAD,
}

@Serializable
data class Operacion(
    val id: String,
    val tipo: TipoOperacion,
    val tareaId: Int? = null,
    val actividadId: Int? = null,
    val archivo: String? = null,
    val horas: Double? = null,
    val comentario: String? = null,
    val objetivoId: Int? = null,
    val tipoNovedad: String? = null,
    val urgencia: String? = null,
    val insumoId: Int? = null,
    val nombreHerramienta: String? = null,
    val creadaEn: Long = 0L,
)

object ColaPendientes {
    private val ajustes = Settings()
    private val json = Json { ignoreUnknownKeys = true }
    private val serializador = ListSerializer(Operacion.serializer())

    private fun clave(): String? = AlmacenSesion.sesion()?.id?.let { "cola-pendientes:$it" }

    fun nuevoId(): String = "${Clock.System.now().toEpochMilliseconds()}-${Random.nextInt(100_000, 999_999)}"

    fun todas(): List<Operacion> {
        val c = clave() ?: return emptyList()
        val texto = ajustes.getStringOrNull(c) ?: return emptyList()
        return runCatching { json.decodeFromString(serializador, texto) }.getOrDefault(emptyList())
    }

    fun agregar(operacion: Operacion) {
        guardar(todas() + operacion.copy(creadaEn = Clock.System.now().toEpochMilliseconds()))
    }

    fun quitar(id: String) {
        guardar(todas().filterNot { it.id == id })
    }

    fun cantidad(): Int = todas().size

    fun objetivosDe(vararg tipos: TipoOperacion): Set<Int> =
        todas().filter { it.tipo in tipos }.mapNotNull { it.objetivoId }.toSet()

    private fun guardar(lista: List<Operacion>) {
        val c = clave() ?: return
        if (lista.isEmpty()) ajustes.remove(c) else ajustes.putString(c, json.encodeToString(serializador, lista))
    }
}

package co.edu.sena.agrosoft.features.revision.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.edu.sena.agrosoft.core.offline.ColaPendientes
import co.edu.sena.agrosoft.core.offline.Operacion
import co.edu.sena.agrosoft.core.offline.Sincronizador
import co.edu.sena.agrosoft.core.offline.TipoOperacion
import co.edu.sena.agrosoft.core.util.Fechas
import co.edu.sena.agrosoft.features.revision.data.Entrega
import co.edu.sena.agrosoft.features.revision.data.RevisionRepositorio
import co.edu.sena.agrosoft.features.tareas.data.EvidenciasRepositorio
import co.edu.sena.agrosoft.features.tareas.data.Resultado
import kotlinx.coroutines.launch

enum class Decision { APROBAR, DEVOLVER }

data class RevisionEstado(
    val cargando: Boolean = true,
    val error: String? = null,
    val entregas: List<Entrega> = emptyList(),
    val abierta: Int? = null,
    val decision: Decision? = null,
    val comentario: String = "",
    val procesando: Boolean = false,
    val aviso: String? = null,
    val avisoSinSenal: Boolean = false,
    val errorAccion: String? = null,
    val errorSincronizacion: String? = null,
    val fotos: Map<Int, List<String>> = emptyMap(),
)

class RevisionViewModel(
    private val repositorio: RevisionRepositorio = RevisionRepositorio(),
    private val evidencias: EvidenciasRepositorio = EvidenciasRepositorio(),
) : ViewModel() {

    var estado by mutableStateOf(RevisionEstado())
        private set

    init {
        viewModelScope.launch {
            Sincronizador.completado.collect { refrescar() }
        }
        viewModelScope.launch {
            Sincronizador.errores.collect { mensaje ->
                estado = estado.copy(aviso = null, errorSincronizacion = mensaje)
            }
        }
    }

    private fun sinDecididas(lista: List<Entrega>): List<Entrega> {
        val decididas = ColaPendientes.objetivosDe(TipoOperacion.APROBAR_ENTREGA, TipoOperacion.DEVOLVER_ENTREGA)
        return lista.filterNot { it.id in decididas }
            .sortedBy { Fechas.instante(it.entregadaEn)?.toEpochMilliseconds() ?: 0L }
    }

    fun cargar() {
        estado = estado.copy(cargando = estado.entregas.isEmpty(), error = null)
        viewModelScope.launch {
            estado = when (val r = repositorio.porRevisar()) {
                is Resultado.Ok -> estado.copy(cargando = false, error = null, entregas = sinDecididas(r.dato))
                is Resultado.Falla -> estado.copy(cargando = false, error = r.mensaje)
            }
        }
    }

    fun refrescar() {
        if (estado.procesando || estado.decision != null) return
        viewModelScope.launch {
            val r = repositorio.porRevisar()
            if (r is Resultado.Ok) {
                val lista = sinDecididas(r.dato)
                val ids = lista.map { it.id }.toSet()
                estado = estado.copy(
                    cargando = false,
                    error = null,
                    entregas = lista,
                    abierta = estado.abierta?.takeIf { it in ids },
                )
            }
        }
    }

    fun alternar(id: Int) {
        val abriendo = estado.abierta != id
        estado = estado.copy(
            abierta = if (abriendo) id else null,
            decision = null,
            comentario = "",
            aviso = null,
            errorAccion = null,
            errorSincronizacion = null,
        )
        if (abriendo) {
            estado.entregas.firstOrNull { it.id == id }?.actividad?.id?.let(::cargarFotos)
        }
    }

    fun elegir(decision: Decision) {
        estado = estado.copy(decision = decision, comentario = "", errorAccion = null)
    }

    fun cancelar() {
        estado = estado.copy(decision = null, comentario = "", errorAccion = null)
    }

    fun cambiarComentario(valor: String) {
        estado = estado.copy(comentario = valor.take(1000), errorAccion = null)
    }

    fun confirmar(entrega: Entrega) {
        val decision = estado.decision ?: return
        if (estado.procesando) return
        val comentario = estado.comentario.trim()
        if (decision == Decision.DEVOLVER && comentario.length < 3) {
            estado = estado.copy(errorAccion = "Escribe qué debe corregir el aprendiz (mínimo 3 caracteres).")
            return
        }
        estado = estado.copy(procesando = true, errorAccion = null)
        val nombre = entrega.aprendiz?.nombre ?: "el aprendiz"
        viewModelScope.launch {
            if (ColaPendientes.cantidad() > 0) {
                guardarSinSenal(entrega, decision, comentario, nombre)
                return@launch
            }
            val r = when (decision) {
                Decision.APROBAR -> repositorio.aprobar(entrega.id, comentario)
                Decision.DEVOLVER -> repositorio.devolver(entrega.id, comentario)
            }
            when (r) {
                is Resultado.Ok -> {
                    estado = estado.copy(
                        procesando = false,
                        entregas = estado.entregas.filterNot { it.id == entrega.id },
                        abierta = null,
                        decision = null,
                        comentario = "",
                        aviso = if (decision == Decision.APROBAR) "Tarea de $nombre aprobada." else "Tarea devuelta a $nombre.",
                        avisoSinSenal = false,
                    )
                }
                is Resultado.Falla -> if (r.sinConexion) guardarSinSenal(entrega, decision, comentario, nombre) else {
                    estado = estado.copy(procesando = false, errorAccion = r.mensaje)
                }
            }
        }
    }

    private fun guardarSinSenal(entrega: Entrega, decision: Decision, comentario: String, nombre: String) {
        ColaPendientes.agregar(
            Operacion(
                id = ColaPendientes.nuevoId(),
                tipo = if (decision == Decision.APROBAR) TipoOperacion.APROBAR_ENTREGA else TipoOperacion.DEVOLVER_ENTREGA,
                objetivoId = entrega.id,
                comentario = comentario.ifBlank { null },
            )
        )
        val accion = if (decision == Decision.APROBAR) "aprobación" else "devolución"
        estado = estado.copy(
            procesando = false,
            entregas = estado.entregas.filterNot { it.id == entrega.id },
            abierta = null,
            decision = null,
            comentario = "",
            aviso = "Sin señal: la $accion de la tarea de $nombre quedó guardada. Se enviará sola cuando vuelva el internet.",
            avisoSinSenal = true,
        )
        Sincronizador.avisar()
    }

    private fun cargarFotos(actividadId: Int) {
        viewModelScope.launch {
            val r = evidencias.listar(actividadId)
            if (r is Resultado.Ok) {
                estado = estado.copy(fotos = estado.fotos + (actividadId to r.dato.flatMap { it.imagenes }))
            }
        }
    }
}
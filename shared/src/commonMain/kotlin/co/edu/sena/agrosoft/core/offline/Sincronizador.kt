package co.edu.sena.agrosoft.core.offline

import co.edu.sena.agrosoft.core.network.ApiCliente
import co.edu.sena.agrosoft.features.admin.data.AdminRepositorio
import co.edu.sena.agrosoft.features.novedades.data.NovedadesRepositorio
import co.edu.sena.agrosoft.features.novedades.data.ReportarNovedad
import co.edu.sena.agrosoft.features.revision.data.RevisionRepositorio
import co.edu.sena.agrosoft.features.tareas.data.EvidenciasRepositorio
import co.edu.sena.agrosoft.features.tareas.data.Resultado
import co.edu.sena.agrosoft.features.tareas.data.TareasRepositorio
import io.ktor.client.request.get
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlin.coroutines.cancellation.CancellationException

object Sincronizador {
    private val alcance = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val candado = Mutex()
    private val tareas = TareasRepositorio()
    private val evidencias = EvidenciasRepositorio()
    private val revision = RevisionRepositorio()
    private val admin = AdminRepositorio()
    private val novedades = NovedadesRepositorio()
    private var trabajo: Job? = null

    private val _pendientes = MutableStateFlow(0)
    val pendientes: StateFlow<Int> = _pendientes

    private val _sincronizando = MutableStateFlow(false)
    val sincronizando: StateFlow<Boolean> = _sincronizando

    private val _completado = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val completado: SharedFlow<Unit> = _completado

    private val _errores = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val errores: SharedFlow<String> = _errores

    fun iniciar() {
        actualizarConteo()
        if (trabajo?.isActive == true) return
        trabajo = alcance.launch {
            while (isActive) {
                if (!Red.enLinea.value) comprobarConexion()
                if (Red.enLinea.value) sincronizar()
                delay(if (Red.enLinea.value) 10_000 else 8_000)
            }
        }
    }

    fun detener() {
        trabajo?.cancel()
        trabajo = null
    }

    fun avisar() {
        actualizarConteo()
        alcance.launch { sincronizar() }
    }

    fun actualizarConteo() {
        _pendientes.value = ColaPendientes.cantidad()
    }

    private suspend fun comprobarConexion() {
        if (ApiCliente.token == null) return
        try {
            ApiCliente.http.get("mi-acceso")
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    private suspend fun sincronizar() {
        if (!candado.tryLock()) return
        try {
            val cola = ColaPendientes.todas()
            if (cola.isEmpty()) return
            _sincronizando.value = true
            var huboCambios = false
            for (op in cola) {
                when (val r = ejecutar(op)) {
                    is Resultado.Ok -> {
                        ColaPendientes.quitar(op.id)
                        op.archivo?.let(::borrarArchivoLocal)
                        huboCambios = true
                    }
                    is Resultado.Falla -> {
                        if (r.sinConexion) break
                        ColaPendientes.quitar(op.id)
                        op.archivo?.let(::borrarArchivoLocal)
                        huboCambios = true
                        _errores.tryEmit("${descripcion(op)}: ${r.mensaje}")
                    }
                }
                actualizarConteo()
            }
            if (huboCambios) _completado.tryEmit(Unit)
        } finally {
            _sincronizando.value = false
            actualizarConteo()
            candado.unlock()
        }
    }

    private suspend fun ejecutar(op: Operacion): Resultado<Any> = when (op.tipo) {
        TipoOperacion.INICIAR -> op.tareaId?.let { tareas.iniciar(it) } ?: Resultado.Falla("Datos incompletos")
        TipoOperacion.ENTREGAR -> op.tareaId?.let { tareas.entregar(it, op.horas ?: 0.0, op.comentario.orEmpty()) }
            ?: Resultado.Falla("Datos incompletos")
        TipoOperacion.FOTO -> {
            val actividad = op.actividadId
            val bytes = op.archivo?.let(::leerArchivoLocal)
            if (actividad == null || bytes == null) Resultado.Falla("La foto ya no está en el celular")
            else evidencias.subirFoto(actividad, bytes)
        }
        TipoOperacion.APROBAR_ENTREGA -> op.objetivoId?.let { revision.aprobar(it, op.comentario.orEmpty()) }
            ?: Resultado.Falla("Datos incompletos")
        TipoOperacion.DEVOLVER_ENTREGA -> op.objetivoId?.let { revision.devolver(it, op.comentario.orEmpty()) }
            ?: Resultado.Falla("Datos incompletos")
        TipoOperacion.APROBAR_SOLICITUD -> op.objetivoId?.let { admin.aprobar(it) } ?: Resultado.Falla("Datos incompletos")
        TipoOperacion.RECHAZAR_SOLICITUD -> op.objetivoId?.let { admin.rechazar(it, op.comentario.orEmpty()) }
            ?: Resultado.Falla("Datos incompletos")
        TipoOperacion.REPORTAR_NOVEDAD -> novedades.reportar(
            ReportarNovedad(
                tipo = op.tipoNovedad ?: "otro",
                urgencia = op.urgencia ?: "medium",
                descripcion = op.comentario.orEmpty(),
                actividadId = op.actividadId,
                insumoId = op.insumoId,
                nombreHerramienta = op.nombreHerramienta,
            )
        )
        TipoOperacion.ATENDER_NOVEDAD -> op.objetivoId?.let { novedades.atender(it, op.comentario.orEmpty()) }
            ?: Resultado.Falla("Datos incompletos")
        TipoOperacion.DESCARTAR_NOVEDAD -> op.objetivoId?.let { novedades.descartar(it, op.comentario.orEmpty()) }
            ?: Resultado.Falla("Datos incompletos")
    }

    private fun descripcion(op: Operacion): String = when (op.tipo) {
        TipoOperacion.INICIAR -> "No se pudo iniciar una tarea"
        TipoOperacion.FOTO -> "No se pudo subir una foto"
        TipoOperacion.ENTREGAR -> "No se pudo enviar una entrega"
        TipoOperacion.APROBAR_ENTREGA -> "No se pudo aprobar una entrega"
        TipoOperacion.DEVOLVER_ENTREGA -> "No se pudo devolver una entrega"
        TipoOperacion.APROBAR_SOLICITUD -> "No se pudo aprobar una solicitud"
        TipoOperacion.RECHAZAR_SOLICITUD -> "No se pudo rechazar una solicitud"
        TipoOperacion.REPORTAR_NOVEDAD -> "No se pudo enviar una novedad"
        TipoOperacion.ATENDER_NOVEDAD -> "No se pudo atender una novedad"
        TipoOperacion.DESCARTAR_NOVEDAD -> "No se pudo descartar una novedad"
    }
}

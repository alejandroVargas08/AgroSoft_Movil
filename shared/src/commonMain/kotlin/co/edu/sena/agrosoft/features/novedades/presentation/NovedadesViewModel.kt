@file:OptIn(ExperimentalTime::class)

package co.edu.sena.agrosoft.features.novedades.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.edu.sena.agrosoft.core.navigation.Rol
import co.edu.sena.agrosoft.core.offline.ColaPendientes
import co.edu.sena.agrosoft.core.offline.Operacion
import co.edu.sena.agrosoft.core.offline.Sincronizador
import co.edu.sena.agrosoft.core.offline.TipoOperacion
import co.edu.sena.agrosoft.core.util.Fechas
import co.edu.sena.agrosoft.features.novedades.data.InsumoNovedad
import co.edu.sena.agrosoft.features.novedades.data.Novedad
import co.edu.sena.agrosoft.features.novedades.data.NovedadesRepositorio
import co.edu.sena.agrosoft.features.novedades.data.ReportarNovedad
import co.edu.sena.agrosoft.features.tareas.data.Resultado
import co.edu.sena.agrosoft.features.tareas.data.TareasRepositorio
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

enum class PestanaNovedad(val etiqueta: String, val estado: String) {
    PENDIENTES("Pendientes", "pendiente"),
    ATENDIDAS("Atendidas", "atendida"),
    DESCARTADAS("Descartadas", "descartada"),
}

enum class AccionNovedad { ATENDER, DESCARTAR }

data class TareaAbierta(val actividadId: Int, val nombre: String)

data class NovedadesEstado(
    val cargando: Boolean = true,
    val error: String? = null,
    val novedades: List<Novedad> = emptyList(),
    val sinEnviar: Set<Int> = emptySet(),
    val pestana: PestanaNovedad = PestanaNovedad.PENDIENTES,
    val aviso: String? = null,
    val avisoSinSenal: Boolean = false,
    val errorAccion: String? = null,
    val insumos: List<InsumoNovedad> = emptyList(),
    val tareas: List<TareaAbierta> = emptyList(),
    val formularioAbierto: Boolean = false,
    val tipo: String? = null,
    val urgencia: String = "medium",
    val descripcion: String = "",
    val insumoId: Int? = null,
    val herramientaId: Int? = null,
    val tareaId: Int? = null,
    val enviando: Boolean = false,
    val accionId: Int? = null,
    val accion: AccionNovedad? = null,
    val respuesta: String = "",
    val procesando: Boolean = false,
) {
    val consumibles: List<InsumoNovedad> get() = insumos.filterNot { it.esHerramienta }
    val herramientas: List<InsumoNovedad> get() = insumos.filter { it.esHerramienta }

    fun de(p: PestanaNovedad): List<Novedad> = novedades.filter { it.estado == p.estado }

    val formularioCompleto: Boolean
        get() = tipo != null &&
                descripcion.trim().length >= 10 &&
                (tipo != "insumo_bajo" || insumoId != null) &&
                (tipo != "herramienta_danada" || herramientaId != null)
}

class NovedadesViewModel(
    private val rol: Rol,
    private val repositorio: NovedadesRepositorio = NovedadesRepositorio(),
    private val tareasRepositorio: TareasRepositorio = TareasRepositorio(),
) : ViewModel() {

    var estado by mutableStateOf(NovedadesEstado())
        private set

    private var cargandoAhora = false
    private val esAprendiz get() = rol == Rol.APRENDIZ

    init {
        viewModelScope.launch { Sincronizador.completado.collect { cargar() } }
        viewModelScope.launch {
            Sincronizador.errores.collect { mensaje -> estado = estado.copy(aviso = null, errorAccion = mensaje) }
        }
    }

    fun cargar() {
        if (cargandoAhora || estado.enviando || estado.procesando) return
        cargandoAhora = true
        estado = estado.copy(cargando = estado.novedades.isEmpty(), error = null)
        viewModelScope.launch {
            try {
                val r = if (esAprendiz) repositorio.mias() else repositorio.bandeja()
                estado = when (r) {
                    is Resultado.Ok -> {
                        val (lista, sinEnviar) = conPendientes(r.dato)
                        estado.copy(cargando = false, error = null, novedades = lista, sinEnviar = sinEnviar)
                    }
                    is Resultado.Falla -> estado.copy(cargando = false, error = r.mensaje)
                }
                if (!esAprendiz && estado.insumos.isEmpty()) cargarInsumos()
            } finally {
                cargandoAhora = false
            }
        }
    }

    private fun conPendientes(origen: List<Novedad>): Pair<List<Novedad>, Set<Int>> {
        val cola = ColaPendientes.todas()
        val sinEnviar = mutableSetOf<Int>()
        val decididas = cola.filter { it.tipo == TipoOperacion.ATENDER_NOVEDAD || it.tipo == TipoOperacion.DESCARTAR_NOVEDAD }
        var lista = origen.map { n ->
            val op = decididas.lastOrNull { it.objetivoId == n.id } ?: return@map n
            sinEnviar += n.id
            n.copy(
                estado = if (op.tipo == TipoOperacion.ATENDER_NOVEDAD) "atendida" else "descartada",
                respuestaInstructor = op.comentario ?: n.respuestaInstructor,
            )
        }
        if (esAprendiz) {
            val locales = cola.filter { it.tipo == TipoOperacion.REPORTAR_NOVEDAD }.map { op ->
                val idLocal = -(op.id.hashCode().let { if (it == Int.MIN_VALUE) 1 else kotlin.math.abs(it) })
                sinEnviar += idLocal
                Novedad(
                    id = idLocal,
                    tipo = op.tipoNovedad ?: "otro",
                    urgencia = op.urgencia ?: "medium",
                    descripcion = op.comentario.orEmpty(),
                    actividadId = op.actividadId,
                    insumoId = op.insumoId,
                    nombreHerramienta = op.nombreHerramienta,
                    creadoEn = Clock.System.now().toString(),
                )
            }
            lista = locales + lista
        }
        val ordenada = lista.sortedByDescending { Fechas.instante(it.creadoEn)?.toEpochMilliseconds() ?: Long.MAX_VALUE }
        return ordenada to sinEnviar
    }

    private fun cargarInsumos() {
        viewModelScope.launch {
            val r = repositorio.insumos()
            if (r is Resultado.Ok) estado = estado.copy(insumos = r.dato)
        }
    }

    fun cambiarPestana(p: PestanaNovedad) {
        estado = estado.copy(pestana = p, aviso = null, errorAccion = null, accionId = null, accion = null, respuesta = "")
    }

    fun abrirFormulario() {
        estado = estado.copy(
            formularioAbierto = true,
            tipo = null,
            urgencia = "medium",
            descripcion = "",
            insumoId = null,
            herramientaId = null,
            tareaId = null,
            aviso = null,
            errorAccion = null,
        )
        cargarInsumos()
        viewModelScope.launch {
            val r = tareasRepositorio.listar()
            if (r is Resultado.Ok) {
                estado = estado.copy(
                    tareas = r.dato
                        .filter { it.estado in setOf("ASIGNADA", "EN_PROGRESO", "DEVUELTA") }
                        .mapNotNull { t -> t.actividad?.let { TareaAbierta(it.id, it.nombre) } }
                        .distinctBy { it.actividadId },
                )
            }
        }
    }

    fun cerrarFormulario() {
        estado = estado.copy(formularioAbierto = false, errorAccion = null)
    }

    fun elegirTipo(tipo: String) {
        estado = estado.copy(tipo = tipo, insumoId = null, herramientaId = null, errorAccion = null)
    }

    fun elegirUrgencia(urgencia: String) {
        estado = estado.copy(urgencia = urgencia)
    }

    fun cambiarDescripcion(texto: String) {
        estado = estado.copy(descripcion = texto.take(1000), errorAccion = null)
    }

    fun elegirInsumo(id: Int?) {
        estado = estado.copy(insumoId = id)
    }

    fun elegirHerramienta(id: Int?) {
        estado = estado.copy(herramientaId = id)
    }

    fun elegirTarea(id: Int?) {
        estado = estado.copy(tareaId = id)
    }

    fun enviar() {
        val e = estado
        val tipo = e.tipo ?: return
        if (!e.formularioCompleto || e.enviando) {
            if (!e.formularioCompleto) estado = estado.copy(errorAccion = "Elige el tipo y describe la novedad (mínimo 10 caracteres).")
            return
        }
        val herramienta = e.herramientas.firstOrNull { it.id == e.herramientaId }?.nombre
        val datos = ReportarNovedad(
            tipo = tipo,
            urgencia = e.urgencia,
            descripcion = e.descripcion.trim(),
            actividadId = e.tareaId,
            insumoId = if (tipo == "insumo_bajo") e.insumoId else null,
            nombreHerramienta = if (tipo == "herramienta_danada") herramienta else null,
        )
        estado = estado.copy(enviando = true, errorAccion = null)
        viewModelScope.launch {
            if (ColaPendientes.cantidad() > 0) {
                guardarReporte(datos)
                return@launch
            }
            when (val r = repositorio.reportar(datos)) {
                is Resultado.Ok -> {
                    estado = estado.copy(
                        enviando = false,
                        formularioAbierto = false,
                        novedades = listOf(r.dato) + estado.novedades,
                        aviso = "Tu instructor recibió la novedad.",
                        avisoSinSenal = false,
                    )
                }
                is Resultado.Falla -> if (r.sinConexion) guardarReporte(datos) else {
                    estado = estado.copy(enviando = false, errorAccion = r.mensaje)
                }
            }
        }
    }

    private fun guardarReporte(datos: ReportarNovedad) {
        ColaPendientes.agregar(
            Operacion(
                id = ColaPendientes.nuevoId(),
                tipo = TipoOperacion.REPORTAR_NOVEDAD,
                tipoNovedad = datos.tipo,
                urgencia = datos.urgencia,
                comentario = datos.descripcion,
                actividadId = datos.actividadId,
                insumoId = datos.insumoId,
                nombreHerramienta = datos.nombreHerramienta,
            )
        )
        val (lista, sinEnviar) = conPendientes(estado.novedades.filter { it.id > 0 })
        estado = estado.copy(
            enviando = false,
            formularioAbierto = false,
            novedades = lista,
            sinEnviar = sinEnviar,
            aviso = "Sin señal: la novedad quedó guardada en el celular. Se enviará sola cuando vuelva el internet.",
            avisoSinSenal = true,
        )
        Sincronizador.avisar()
    }

    fun pedirAccion(n: Novedad, accion: AccionNovedad) {
        estado = estado.copy(accionId = n.id, accion = accion, respuesta = "", errorAccion = null, aviso = null)
    }

    fun cancelarAccion() {
        estado = estado.copy(accionId = null, accion = null, respuesta = "", errorAccion = null)
    }

    fun cambiarRespuesta(texto: String) {
        estado = estado.copy(respuesta = texto.take(500), errorAccion = null)
    }

    fun confirmarAccion() {
        val id = estado.accionId ?: return
        val accion = estado.accion ?: return
        if (estado.procesando) return
        val respuesta = estado.respuesta.trim()
        if (accion == AccionNovedad.DESCARTAR && respuesta.length < 3) {
            estado = estado.copy(errorAccion = "Explica por qué la descartas (mínimo 3 caracteres).")
            return
        }
        estado = estado.copy(procesando = true, errorAccion = null)
        viewModelScope.launch {
            if (ColaPendientes.cantidad() > 0) {
                guardarDecision(id, accion, respuesta)
                return@launch
            }
            val r = if (accion == AccionNovedad.ATENDER) repositorio.atender(id, respuesta) else repositorio.descartar(id, respuesta)
            when (r) {
                is Resultado.Ok -> {
                    estado = estado.copy(
                        procesando = false,
                        accionId = null,
                        accion = null,
                        respuesta = "",
                        novedades = estado.novedades.map { if (it.id == id) r.dato.copy(reportadaPor = r.dato.reportadaPor ?: it.reportadaPor) else it },
                        aviso = if (accion == AccionNovedad.ATENDER) "Novedad marcada como atendida." else "Novedad descartada.",
                        avisoSinSenal = false,
                    )
                }
                is Resultado.Falla -> if (r.sinConexion) guardarDecision(id, accion, respuesta) else {
                    estado = estado.copy(procesando = false, errorAccion = r.mensaje)
                }
            }
        }
    }

    private fun guardarDecision(id: Int, accion: AccionNovedad, respuesta: String) {
        ColaPendientes.agregar(
            Operacion(
                id = ColaPendientes.nuevoId(),
                tipo = if (accion == AccionNovedad.ATENDER) TipoOperacion.ATENDER_NOVEDAD else TipoOperacion.DESCARTAR_NOVEDAD,
                objetivoId = id,
                comentario = respuesta.ifBlank { null },
            )
        )
        val (lista, sinEnviar) = conPendientes(estado.novedades)
        estado = estado.copy(
            procesando = false,
            accionId = null,
            accion = null,
            respuesta = "",
            novedades = lista,
            sinEnviar = sinEnviar,
            aviso = "Sin señal: tu respuesta quedó guardada. Se enviará sola cuando vuelva el internet.",
            avisoSinSenal = true,
        )
        Sincronizador.avisar()
    }
}

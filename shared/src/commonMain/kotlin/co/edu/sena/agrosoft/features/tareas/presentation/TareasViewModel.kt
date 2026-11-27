package co.edu.sena.agrosoft.features.tareas.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.edu.sena.agrosoft.core.offline.ColaPendientes
import co.edu.sena.agrosoft.core.offline.Operacion
import co.edu.sena.agrosoft.core.offline.Sincronizador
import co.edu.sena.agrosoft.core.offline.TipoOperacion
import co.edu.sena.agrosoft.core.offline.guardarArchivoLocal
import co.edu.sena.agrosoft.core.util.Fechas
import co.edu.sena.agrosoft.features.tareas.data.Evidencia
import co.edu.sena.agrosoft.features.tareas.data.EvidenciasRepositorio
import co.edu.sena.agrosoft.features.tareas.data.Resultado
import co.edu.sena.agrosoft.features.tareas.data.Tarea
import co.edu.sena.agrosoft.features.tareas.data.TareasRepositorio
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.ImageFormat
import io.github.vinceglb.filekit.compressImage
import kotlinx.coroutines.launch

enum class FiltroTareas(val etiqueta: String) {
    PENDIENTES("Pendientes"),
    ENTREGADAS("Entregadas"),
    APROBADAS("Aprobadas"),
}

private val ESTADOS_PENDIENTES = setOf("ASIGNADA", "EN_PROGRESO", "DEVUELTA")

private const val SIN_SENAL_INICIO = "Sin señal: la tarea quedó iniciada en tu celular. Se enviará sola cuando vuelva el internet."
private const val SIN_SENAL_FOTO = "Sin señal: la foto quedó guardada en tu celular. Se subirá sola cuando vuelva el internet."
private const val SIN_SENAL_ENTREGA = "Sin señal: tu entrega quedó guardada en el celular. Se enviará sola cuando vuelva el internet."

data class TareasEstado(
    val cargando: Boolean = true,
    val error: String? = null,
    val tareas: List<Tarea> = emptyList(),
    val filtro: FiltroTareas = FiltroTareas.PENDIENTES,
    val abierta: Int? = null,
    val entregando: Int? = null,
    val horas: String = "",
    val comentario: String = "",
    val procesando: Boolean = false,
    val aviso: String? = null,
    val avisoSinSenal: Boolean = false,
    val errorAccion: String? = null,
    val errorSincronizacion: String? = null,
    val evidencias: Map<Int, List<Evidencia>> = emptyMap(),
    val fotosLocales: Map<Int, List<ByteArray>> = emptyMap(),
    val fotosPendientes: Map<Int, List<String>> = emptyMap(),
    val tareasSinEnviar: Set<Int> = emptySet(),
    val subiendoFoto: Boolean = false,
    val errorFoto: String? = null,
) {
    fun de(filtro: FiltroTareas): List<Tarea> = when (filtro) {
        FiltroTareas.PENDIENTES -> tareas
            .filter { it.estado in ESTADOS_PENDIENTES }
            .sortedWith(
                compareByDescending<Tarea> { it.estado == "DEVUELTA" }
                    .thenBy(nullsLast()) { Fechas.instante(it.fechaLimite)?.toEpochMilliseconds() }
            )
        FiltroTareas.ENTREGADAS -> tareas
            .filter { it.estado == "ENTREGADA" }
            .sortedByDescending { Fechas.instante(it.entregadaEn)?.toEpochMilliseconds() ?: 0L }
        FiltroTareas.APROBADAS -> tareas
            .filter { it.estado == "APROBADA" }
            .sortedByDescending { Fechas.instante(it.revisadaEn)?.toEpochMilliseconds() ?: 0L }
    }

    fun fotosGuardadas(actividadId: Int?): Int =
        actividadId?.let { id -> (evidencias[id]?.sumOf { it.imagenes.size } ?: 0) + fotosPendientes[id].orEmpty().size } ?: 0

    fun fotosSubidas(actividadId: Int?): Int =
        actividadId?.let { id -> evidencias[id]?.sumOf { it.imagenes.size } } ?: 0
}

class TareasViewModel(
    private val repositorio: TareasRepositorio = TareasRepositorio(),
    private val evidenciasRepositorio: EvidenciasRepositorio = EvidenciasRepositorio(),
) : ViewModel() {

    var estado by mutableStateOf(TareasEstado())
        private set

    private var trayendo = false

    init {
        viewModelScope.launch {
            Sincronizador.completado.collect {
                estado = estado.copy(fotosLocales = emptyMap())
                refrescar()
                estado.abierta?.let { id -> actividadDe(id)?.let(::cargarEvidencias) }
            }
        }
        viewModelScope.launch {
            Sincronizador.errores.collect { mensaje ->
                estado = estado.copy(aviso = null, errorSincronizacion = mensaje)
            }
        }
    }

    fun cargar() {
        estado = estado.copy(cargando = estado.tareas.isEmpty(), error = null)
        viewModelScope.launch { traer(mostrarError = true) }
    }

    fun refrescar() {
        if (estado.procesando || estado.entregando != null) return
        viewModelScope.launch { traer(mostrarError = false) }
    }

    private suspend fun traer(mostrarError: Boolean) {
        if (trayendo) return
        trayendo = true
        try {
            when (val r = repositorio.listar()) {
                is Resultado.Ok -> {
                    val lista = conPendientes(r.dato)
                    val ids = lista.map { it.id }.toSet()
                    estado = estado.copy(
                        cargando = false,
                        error = null,
                        tareas = lista,
                        abierta = estado.abierta?.takeIf { it in ids },
                    )
                }
                is Resultado.Falla -> {
                    estado = if (mostrarError || estado.tareas.isEmpty()) estado.copy(cargando = false, error = r.mensaje)
                    else estado.copy(cargando = false)
                }
            }
            estado.abierta?.let { id -> actividadDe(id)?.let(::cargarEvidencias) }
        } finally {
            trayendo = false
        }
    }

    private fun conPendientes(lista: List<Tarea>): List<Tarea> {
        val cola = ColaPendientes.todas()
        val fotos = cola.filter { it.tipo == TipoOperacion.FOTO && it.actividadId != null && it.archivo != null }
            .groupBy({ it.actividadId!! }, { it.archivo!! })
        val sinEnviar = cola.mapNotNull { it.tareaId }.toMutableSet()
        cola.filter { it.tipo == TipoOperacion.FOTO }.forEach { op ->
            lista.firstOrNull { it.actividad?.id == op.actividadId }?.let { sinEnviar += it.id }
        }
        estado = estado.copy(fotosPendientes = fotos, tareasSinEnviar = sinEnviar)
        if (cola.isEmpty()) return lista
        return lista.map { t ->
            var nueva = t
            cola.filter { it.tareaId == t.id }.forEach { op ->
                nueva = when (op.tipo) {
                    TipoOperacion.INICIAR -> if (nueva.estado == "ASIGNADA") nueva.copy(estado = "EN_PROGRESO") else nueva
                    TipoOperacion.ENTREGAR -> if (nueva.estado in ESTADOS_PENDIENTES) {
                        nueva.copy(estado = "ENTREGADA", horasTrabajadas = op.horas, comentarioAprendiz = op.comentario)
                    } else nueva
                    else -> nueva
                }
            }
            nueva
        }
    }

    fun cambiarFiltro(filtro: FiltroTareas) {
        estado = estado.copy(filtro = filtro, abierta = null, entregando = null, aviso = null, errorAccion = null, errorFoto = null, errorSincronizacion = null)
    }

    fun alternar(id: Int) {
        val abriendo = estado.abierta != id
        estado = estado.copy(
            abierta = if (abriendo) id else null,
            entregando = null,
            aviso = null,
            errorAccion = null,
            errorFoto = null,
        )
        if (abriendo) actividadDe(id)?.let(::cargarEvidencias)
    }

    fun iniciar(id: Int) {
        if (estado.procesando) return
        estado = estado.copy(procesando = true, errorAccion = null, aviso = null)
        viewModelScope.launch {
            if (hayPendientes()) {
                encolarInicio(id)
                return@launch
            }
            when (val r = repositorio.iniciar(id)) {
                is Resultado.Ok -> aplicarTarea(r.dato, "Tarea iniciada.")
                is Resultado.Falla -> if (r.sinConexion) encolarInicio(id) else {
                    estado = estado.copy(procesando = false, errorAccion = r.mensaje)
                }
            }
        }
    }

    private fun encolarInicio(id: Int) {
        ColaPendientes.agregar(Operacion(id = ColaPendientes.nuevoId(), tipo = TipoOperacion.INICIAR, tareaId = id))
        estado = estado.copy(
            procesando = false,
            aviso = SIN_SENAL_INICIO,
            avisoSinSenal = true,
            tareas = estado.tareas.map { if (it.id == id && it.estado == "ASIGNADA") it.copy(estado = "EN_PROGRESO") else it },
            tareasSinEnviar = estado.tareasSinEnviar + id,
        )
        Sincronizador.avisar()
    }

    fun empezarEntrega(id: Int) {
        estado = estado.copy(entregando = id, horas = "", comentario = "", errorAccion = null, aviso = null)
    }

    fun cancelarEntrega() {
        estado = estado.copy(entregando = null, errorAccion = null)
    }

    fun cambiarHoras(valor: String) {
        estado = estado.copy(
            horas = valor.filter { it.isDigit() || it == ',' || it == '.' }.take(5),
            errorAccion = null,
        )
    }

    fun cambiarComentario(valor: String) {
        estado = estado.copy(comentario = valor.take(1000))
    }

    fun entregar(id: Int) {
        val horas = estado.horas.replace(',', '.').toDoubleOrNull()
        if (horas == null || horas < 0.1) {
            estado = estado.copy(errorAccion = "Escribe las horas que trabajaste (mínimo 0,1).")
            return
        }
        if (estado.procesando) return
        val comentario = estado.comentario.trim()
        estado = estado.copy(procesando = true, errorAccion = null)
        viewModelScope.launch {
            if (hayPendientes()) {
                encolarEntrega(id, horas, comentario)
                return@launch
            }
            when (val r = repositorio.entregar(id, horas, comentario)) {
                is Resultado.Ok -> aplicarTarea(r.dato, "Tarea entregada. Tu instructor la revisará.")
                is Resultado.Falla -> if (r.sinConexion) encolarEntrega(id, horas, comentario) else {
                    estado = estado.copy(procesando = false, errorAccion = r.mensaje)
                }
            }
        }
    }

    private fun encolarEntrega(id: Int, horas: Double, comentario: String) {
        ColaPendientes.agregar(
            Operacion(
                id = ColaPendientes.nuevoId(),
                tipo = TipoOperacion.ENTREGAR,
                tareaId = id,
                horas = horas,
                comentario = comentario.ifBlank { null },
            )
        )
        estado = estado.copy(
            procesando = false,
            entregando = null,
            aviso = SIN_SENAL_ENTREGA,
            avisoSinSenal = true,
            tareas = estado.tareas.map {
                if (it.id == id) it.copy(estado = "ENTREGADA", horasTrabajadas = horas, comentarioAprendiz = comentario.ifBlank { null }) else it
            },
            tareasSinEnviar = estado.tareasSinEnviar + id,
        )
        Sincronizador.avisar()
    }

    fun subirFoto(actividadId: Int, original: ByteArray) {
        if (estado.subiendoFoto) return
        estado = estado.copy(subiendoFoto = true, errorFoto = null, aviso = null)
        viewModelScope.launch {
            val jpeg = runCatching {
                FileKit.compressImage(
                    bytes = original,
                    quality = 80,
                    maxWidth = 1600,
                    maxHeight = 1600,
                    imageFormat = ImageFormat.JPEG,
                )
            }.getOrDefault(original)

            if (hayPendientes()) {
                encolarFoto(actividadId, jpeg)
                return@launch
            }
            when (val r = evidenciasRepositorio.subirFoto(actividadId, jpeg)) {
                is Resultado.Ok -> {
                    estado = estado.copy(
                        subiendoFoto = false,
                        aviso = "Foto guardada como evidencia.",
                        avisoSinSenal = false,
                        fotosLocales = estado.fotosLocales + (actividadId to estado.fotosLocales[actividadId].orEmpty() + jpeg),
                        evidencias = estado.evidencias + (actividadId to estado.evidencias[actividadId].orEmpty() + r.dato),
                    )
                }
                is Resultado.Falla -> if (r.sinConexion) encolarFoto(actividadId, jpeg) else {
                    estado = estado.copy(subiendoFoto = false, errorFoto = r.mensaje)
                }
            }
        }
    }

    private fun encolarFoto(actividadId: Int, jpeg: ByteArray) {
        val opId = ColaPendientes.nuevoId()
        val archivo = "foto-$opId.jpg"
        if (!guardarArchivoLocal(archivo, jpeg)) {
            estado = estado.copy(subiendoFoto = false, errorFoto = "No se pudo guardar la foto en el celular. Revisa el espacio disponible.")
            return
        }
        ColaPendientes.agregar(Operacion(id = opId, tipo = TipoOperacion.FOTO, actividadId = actividadId, archivo = archivo))
        val tareaId = estado.tareas.firstOrNull { it.actividad?.id == actividadId }?.id
        estado = estado.copy(
            subiendoFoto = false,
            aviso = SIN_SENAL_FOTO,
            avisoSinSenal = true,
            fotosPendientes = estado.fotosPendientes + (actividadId to estado.fotosPendientes[actividadId].orEmpty() + archivo),
            tareasSinEnviar = if (tareaId != null) estado.tareasSinEnviar + tareaId else estado.tareasSinEnviar,
        )
        Sincronizador.avisar()
    }

    fun avisarErrorFoto(mensaje: String) {
        estado = estado.copy(errorFoto = mensaje)
    }

    private fun hayPendientes(): Boolean = ColaPendientes.cantidad() > 0

    private fun aplicarTarea(nueva: Tarea, mensaje: String) {
        estado = estado.copy(
            procesando = false,
            entregando = null,
            aviso = mensaje,
            avisoSinSenal = false,
            tareas = estado.tareas.map { vieja ->
                if (vieja.id != nueva.id) vieja
                else nueva.copy(
                    actividad = nueva.actividad ?: vieja.actividad,
                    asignadoPor = nueva.asignadoPor ?: vieja.asignadoPor,
                )
            },
        )
    }

    private fun actividadDe(tareaId: Int): Int? =
        estado.tareas.firstOrNull { it.id == tareaId }?.actividad?.id

    private fun cargarEvidencias(actividadId: Int) {
        viewModelScope.launch {
            val r = evidenciasRepositorio.listar(actividadId)
            if (r is Resultado.Ok) {
                estado = estado.copy(evidencias = estado.evidencias + (actividadId to r.dato))
            }
        }
    }
}

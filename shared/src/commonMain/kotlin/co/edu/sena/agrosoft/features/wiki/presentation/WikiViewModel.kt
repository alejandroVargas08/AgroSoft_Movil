package co.edu.sena.agrosoft.features.wiki.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.edu.sena.agrosoft.features.tareas.data.Resultado
import co.edu.sena.agrosoft.features.wiki.data.Epa
import co.edu.sena.agrosoft.features.wiki.data.WikiRepositorio
import kotlinx.coroutines.launch

enum class FiltroWiki(val etiqueta: String, val tipo: String?) {
    TODOS("Todos", null),
    ENFERMEDADES("Enfermedades", "ENFERMEDAD"),
    PLAGAS("Plagas", "PLAGA"),
    ARVENSES("Arvenses", "ARVENSE"),
}

data class WikiEstado(
    val cargando: Boolean = true,
    val error: String? = null,
    val entradas: List<Epa> = emptyList(),
    val busqueda: String = "",
    val filtro: FiltroWiki = FiltroWiki.TODOS,
    val seleccionada: Epa? = null,
) {
    val visibles: List<Epa>
        get() {
            val texto = busqueda.trim().lowercase()
            return entradas.filter { epa ->
                val coincideTipo = filtro.tipo == null || epa.tipoEpa == filtro.tipo
                val coincideTexto = texto.isEmpty() ||
                        epa.nombre.lowercase().contains(texto) ||
                        epa.descripcion.lowercase().contains(texto) ||
                        epa.sintomas.lowercase().contains(texto) ||
                        epa.etiquetas.any { it.lowercase().contains(texto) }
                coincideTipo && coincideTexto
            }
        }
}

class WikiViewModel(private val repositorio: WikiRepositorio = WikiRepositorio()) : ViewModel() {

    var estado by mutableStateOf(WikiEstado())
        private set

    private var cargandoAhora = false

    fun cargar() {
        if (cargandoAhora) return
        cargandoAhora = true
        estado = estado.copy(cargando = estado.entradas.isEmpty(), error = null)
        viewModelScope.launch {
            try {
                estado = when (val r = repositorio.listar()) {
                    is Resultado.Ok -> estado.copy(
                        cargando = false,
                        entradas = r.dato.sortedBy { it.nombre.lowercase() },
                        seleccionada = estado.seleccionada?.let { s -> r.dato.firstOrNull { it.id == s.id } ?: s },
                    )
                    is Resultado.Falla -> estado.copy(cargando = false, error = r.mensaje)
                }
            } finally {
                cargandoAhora = false
            }
        }
    }

    fun buscar(texto: String) {
        estado = estado.copy(busqueda = texto.take(80))
    }

    fun filtrar(filtro: FiltroWiki) {
        estado = estado.copy(filtro = filtro)
    }

    fun abrir(epa: Epa) {
        estado = estado.copy(seleccionada = epa)
    }
}

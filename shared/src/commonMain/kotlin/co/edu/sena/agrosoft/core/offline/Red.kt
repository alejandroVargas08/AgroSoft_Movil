package co.edu.sena.agrosoft.core.offline

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object Red {
    private val _enLinea = MutableStateFlow(true)
    val enLinea: StateFlow<Boolean> = _enLinea

    fun marcar(conectado: Boolean) {
        if (_enLinea.value != conectado) _enLinea.value = conectado
    }
}

package co.edu.sena.agrosoft.core.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.russhwolf.settings.Settings

enum class PreferenciaTema(val etiqueta: String) {
    SISTEMA("Sistema"),
    CLARO("Claro"),
    OSCURO("Oscuro"),
}

object AjusteTema {
    private const val CLAVE = "tema"
    private val ajustes = Settings()

    var preferencia by mutableStateOf(leer())
        private set

    fun cambiar(nueva: PreferenciaTema) {
        preferencia = nueva
        ajustes.putString(CLAVE, nueva.name)
    }

    private fun leer(): PreferenciaTema =
        PreferenciaTema.entries.firstOrNull { it.name == ajustes.getStringOrNull(CLAVE) } ?: PreferenciaTema.SISTEMA
}

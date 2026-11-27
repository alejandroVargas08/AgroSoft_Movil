package co.edu.sena.agrosoft.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector

data class OpcionMenu(
    val texto: String,
    val icono: ImageVector? = null,
    val simboloIos: String? = null,
    val marcada: Boolean = false,
    val peligrosa: Boolean = false,
    val alElegir: () -> Unit,
)

@Composable
expect fun MenuDesplegable(
    opciones: List<OpcionMenu>,
    modifier: Modifier = Modifier,
    habilitado: Boolean = true,
    forma: Shape = RectangleShape,
    contenido: @Composable () -> Unit,
)

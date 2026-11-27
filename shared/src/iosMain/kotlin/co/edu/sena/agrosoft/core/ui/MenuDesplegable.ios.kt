package co.edu.sena.agrosoft.core.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.viewinterop.UIKitInteropProperties
import androidx.compose.ui.viewinterop.UIKitView
import platform.UIKit.UIAction
import platform.UIKit.UIButton
import platform.UIKit.UIButtonTypeCustom
import platform.UIKit.UIColor
import platform.UIKit.UIContextMenuConfigurationElementOrderFixed
import platform.UIKit.UIImage
import platform.UIKit.UIMenu
import platform.UIKit.UIMenuElementAttributesDestructive

@OptIn(ExperimentalComposeUiApi::class)
@Composable
actual fun MenuDesplegable(
    opciones: List<OpcionMenu>,
    modifier: Modifier,
    habilitado: Boolean,
    forma: Shape,
    contenido: @Composable () -> Unit,
) {
    val actuales = remember { mutableStateOf(opciones) }
    SideEffect { actuales.value = opciones }
    val activo = habilitado && opciones.isNotEmpty()

    Box(modifier) {
        contenido()
        if (activo) {
            UIKitView(
                factory = {
                    val boton = UIButton.buttonWithType(UIButtonTypeCustom)
                    boton.backgroundColor = UIColor.clearColor
                    boton.showsMenuAsPrimaryAction = true
                    boton.preferredMenuElementOrder = UIContextMenuConfigurationElementOrderFixed
                    boton
                },
                modifier = Modifier.matchParentSize(),
                update = { boton -> boton.menu = crearMenu(actuales.value) },
                properties = UIKitInteropProperties(placedAsOverlay = true),
            )
        }
    }
}

private fun crearMenu(opciones: List<OpcionMenu>): UIMenu {
    val acciones = opciones.map { o ->
        val simbolo = if (o.marcada) "checkmark" else o.simboloIos
        val accion = UIAction.actionWithTitle(
            title = o.texto,
            image = simbolo?.let { UIImage.systemImageNamed(it) },
            identifier = null,
            handler = { _ -> o.alElegir() },
        )
        if (o.peligrosa) accion.attributes = UIMenuElementAttributesDestructive
        accion
    }
    return UIMenu.menuWithTitle(title = "", children = acciones)
}

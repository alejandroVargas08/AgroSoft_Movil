package co.edu.sena.agrosoft.core.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Lucide

private val Texto = Color(0xFF1D1B20)
private val TextoSuave = Color(0xFF49454F)
private val Peligro = Color(0xFFB3261E)

@Composable
actual fun MenuDesplegable(
    opciones: List<OpcionMenu>,
    modifier: Modifier,
    habilitado: Boolean,
    forma: Shape,
    contenido: @Composable () -> Unit,
) {
    var abierto by remember { mutableStateOf(false) }
    Box(modifier) {
        Box(Modifier.clip(forma).clickable(enabled = habilitado && opciones.isNotEmpty()) { abierto = true }) {
            contenido()
        }
        DropdownMenu(
            expanded = abierto,
            onDismissRequest = { abierto = false },
            shape = RoundedCornerShape(16.dp),
            containerColor = Color.White,
            shadowElevation = 8.dp,
        ) {
            opciones.forEach { o ->
                val color = if (o.peligrosa) Peligro else Texto
                DropdownMenuItem(
                    text = { Text(o.texto, fontSize = 15.sp, color = color) },
                    leadingIcon = if (o.icono != null) {
                        { Icon(o.icono, contentDescription = null, tint = if (o.peligrosa) Peligro else TextoSuave, modifier = Modifier.size(20.dp)) }
                    } else null,
                    trailingIcon = if (o.marcada) {
                        { Icon(Lucide.Check, contentDescription = null, tint = TextoSuave, modifier = Modifier.size(20.dp)) }
                    } else null,
                    contentPadding = MenuDefaults.DropdownMenuItemContentPadding,
                    onClick = {
                        abierto = false
                        o.alElegir()
                    },
                )
            }
        }
    }
}

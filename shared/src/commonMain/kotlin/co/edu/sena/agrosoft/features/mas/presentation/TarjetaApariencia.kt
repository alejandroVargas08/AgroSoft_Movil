package co.edu.sena.agrosoft.features.mas.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import co.edu.sena.agrosoft.core.theme.AgroColors
import co.edu.sena.agrosoft.core.theme.AjusteTema
import co.edu.sena.agrosoft.core.theme.PreferenciaTema
import co.edu.sena.agrosoft.core.ui.Tarjeta
import com.composables.icons.lucide.*

@Composable
fun TarjetaApariencia() {
    Tarjeta(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text("Apariencia", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AgroColors.Title)
            Text("Elige cómo se ve la aplicación", fontSize = 11.sp, color = AgroColors.TextMuted)
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(AgroColors.VerdeFondo)
                    .padding(4.dp)
                    .selectableGroup(),
            ) {
                PreferenciaTema.entries.forEach { opcion ->
                    val activa = AjusteTema.preferencia == opcion
                    val color = if (activa) Color.White else AgroColors.TextSecondary
                    Row(
                        Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (activa) AgroColors.Primary else Color.Transparent)
                            .selectable(selected = activa, role = Role.RadioButton) { AjusteTema.cambiar(opcion) },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val icono = when (opcion) {
                            PreferenciaTema.SISTEMA -> Lucide.Smartphone
                            PreferenciaTema.CLARO -> Lucide.Sun
                            PreferenciaTema.OSCURO -> Lucide.Moon
                        }
                        Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(opcion.etiqueta, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = color, maxLines = 1)
                    }
                }
            }
        }
    }
}

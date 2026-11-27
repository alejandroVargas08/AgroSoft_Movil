package co.edu.sena.agrosoft.core.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import co.edu.sena.agrosoft.core.theme.AgroColors
import com.composables.icons.lucide.CloudUpload
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.WifiOff

@Composable
fun BannerConexion(enLinea: Boolean, porEnviar: Int, enviando: Boolean) {
    val visible = !enLinea || porEnviar > 0
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
    ) {
        val cambios = if (porEnviar == 1) "1 cambio" else "$porEnviar cambios"
        val (texto, color, fondo) = when {
            !enLinea && porEnviar > 0 -> Triple(
                "Sin internet. Puedes seguir trabajando: $cambios se enviarán solos cuando vuelva la señal.",
                AgroColors.Warning,
                AgroColors.WarningSoft,
            )
            !enLinea -> Triple(
                "Sin internet. Estás viendo la información guardada en el celular.",
                AgroColors.Warning,
                AgroColors.WarningSoft,
            )
            else -> Triple(
                if (enviando) "Volvió la señal. Enviando $cambios..." else "$cambios por enviar. Se enviarán en unos segundos.",
                AgroColors.PrimaryDark,
                AgroColors.SuccessSoft,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 8.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(fondo)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (enLinea && enviando) {
                CircularProgressIndicator(Modifier.size(14.dp), strokeWidth = 2.dp, color = color)
            } else {
                Icon(if (enLinea) Lucide.CloudUpload else Lucide.WifiOff, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(8.dp))
            Text(texto, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = color, lineHeight = 16.sp)
        }
    }
}

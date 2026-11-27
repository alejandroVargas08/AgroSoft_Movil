package co.edu.sena.agrosoft.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import co.edu.sena.agrosoft.Entorno
import co.edu.sena.agrosoft.core.theme.AgroColors
import com.composables.icons.lucide.ExternalLink
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Smartphone

@Composable
fun SoloWeb(ruta: String = "") {
    val abrir = LocalUriHandler.current
    var error by remember { mutableStateOf<String?>(null) }
    val direccion = Entorno.WEB_URL + ruta.trimStart('/')

    Box(
        modifier = Modifier.fillMaxWidth().padding(top = 72.dp, start = 4.dp, end = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Tarjeta(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(AgroColors.PrimarySoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Lucide.Smartphone, contentDescription = null, tint = AgroColors.Primary, modifier = Modifier.size(29.dp))
                }
                Spacer(Modifier.height(20.dp))
                Text(
                    "Disponible en la versión web",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = AgroColors.Title,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Esta función está disponible en la versión web de AgroSoft para ofrecerte todas sus herramientas.",
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    color = AgroColors.TextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 260.dp),
                )
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = {
                        error = try {
                            abrir.openUri(direccion)
                            null
                        } catch (e: Exception) {
                            "No se pudo abrir el navegador. Entra desde tu computador a $direccion"
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AgroColors.Primary, contentColor = AgroColors.Surface),
                ) {
                    Icon(Lucide.ExternalLink, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(8.dp))
                    Text("Abrir en el navegador", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                error?.let {
                    Spacer(Modifier.height(10.dp))
                    Text(it, fontSize = 11.sp, color = AgroColors.Error, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

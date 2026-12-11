package co.edu.sena.agrosoft.features.wiki.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import co.edu.sena.agrosoft.core.theme.AgroColors
import co.edu.sena.agrosoft.core.ui.Tarjeta
import co.edu.sena.agrosoft.features.wiki.data.Epa
import coil3.compose.SubcomposeAsyncImage
import com.composables.icons.lucide.*

private val INICIALES_MESES = listOf("E", "F", "M", "A", "M", "J", "J", "A", "S", "O", "N", "D")

private data class EstiloTipo(val etiqueta: String, val icono: ImageVector, val fondo: Color, val tinta: Color)

private fun estiloDe(tipo: String): EstiloTipo = when (tipo) {
    "PLAGA" -> EstiloTipo("Plaga", Lucide.TriangleAlert, AgroColors.AccentSoft, AgroColors.Accent)
    "ARVENSE" -> EstiloTipo("Arvense", Lucide.Leaf, AgroColors.SuccessSoft, AgroColors.Chip)
    else -> EstiloTipo("Enfermedad", Lucide.Bug, AgroColors.RojoClaro, AgroColors.TextoRojo)
}

@Composable
fun WikiEpaScreen(vm: WikiViewModel, onAbrir: (Epa) -> Unit) {
    val e = vm.estado
    LaunchedEffect(Unit) { vm.cargar() }

    Column(Modifier.fillMaxWidth().padding(top = 16.dp)) {
        OutlinedTextField(
            value = e.busqueda,
            onValueChange = vm::buscar,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            textStyle = TextStyle(fontSize = 14.sp, color = AgroColors.Text),
            placeholder = { Text("Buscar en la wiki...", fontSize = 14.sp, color = AgroColors.Placeholder) },
            leadingIcon = { Icon(Lucide.Search, contentDescription = null, tint = AgroColors.TextMuted, modifier = Modifier.size(18.dp)) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AgroColors.Primary,
                unfocusedBorderColor = AgroColors.Border,
                focusedContainerColor = AgroColors.Surface,
                unfocusedContainerColor = AgroColors.Surface,
                cursorColor = AgroColors.Primary,
            ),
        )

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FiltroWiki.entries.forEach { f -> Chip(f.etiqueta, activo = f == e.filtro) { vm.filtrar(f) } }
        }

        Spacer(Modifier.height(16.dp))
        val lista = e.visibles
        when {
            e.cargando && e.entradas.isEmpty() -> Box(Modifier.fillMaxWidth().padding(top = 48.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = AgroColors.Primary, strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
            }
            e.error != null && e.entradas.isEmpty() -> Vacio(Lucide.WifiOff, e.error)
            lista.isEmpty() -> Vacio(Lucide.BookOpen, "No hay entradas que coincidan con la búsqueda o el filtro.")
            else -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                lista.forEach { epa -> TarjetaEpa(epa) { onAbrir(epa) } }
            }
        }
    }
}

@Composable
private fun TarjetaEpa(epa: Epa, onClick: () -> Unit) {
    val estilo = estiloDe(epa.tipoEpa)
    Tarjeta(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        epa.fotos.firstOrNull()?.let { url ->
            Foto(url, epa.nombre, estilo, Modifier.fillMaxWidth().height(170.dp))
        }
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(estilo.fondo),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(estilo.icono, contentDescription = null, tint = estilo.tinta, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    epa.nombre,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = AgroColors.Title,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Insignia(estilo.etiqueta, estilo.fondo, estilo.tinta)
            }
            if (epa.sintomas.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(epa.sintomas, fontSize = 12.sp, color = AgroColors.TextMuted, maxLines = 2, overflow = TextOverflow.Ellipsis, lineHeight = 17.sp)
            }
            val etiquetas = epa.etiquetasVisibles.take(3)
            val cultivos = epa.cultivosSusceptibles
            if (etiquetas.isNotEmpty() || cultivos.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    etiquetas.forEach { Etiqueta("#$it") }
                    cultivos.take(2).forEach { Insignia(it.nombre, AgroColors.WarningSoft, AgroColors.Warning) }
                    if (cultivos.size > 2) Text("+${cultivos.size - 2}", fontSize = 11.sp, color = AgroColors.TextMuted)
                }
            }
        }
    }
}

@Composable
fun DetalleEpaScreen(vm: WikiViewModel) {
    val epa = vm.estado.seleccionada
    if (epa == null) {
        Vacio(Lucide.BookOpen, "Elige una entrada de la wiki para ver su detalle.")
        return
    }
    val estilo = estiloDe(epa.tipoEpa)

    Column(Modifier.fillMaxWidth().padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val fotos = epa.fotos
        if (fotos.size == 1) {
            Foto(
                fotos.first(),
                epa.nombre,
                estilo,
                Modifier.fillMaxWidth().height(240.dp).clip(RoundedCornerShape(16.dp)),
            )
        } else if (fotos.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                fotos.forEach { url ->
                    Foto(url, epa.nombre, estilo, Modifier.width(300.dp).height(230.dp).clip(RoundedCornerShape(16.dp)))
                }
            }
        }

        Tarjeta(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(estilo.fondo),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(estilo.icono, contentDescription = null, tint = estilo.tinta, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(epa.nombre, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AgroColors.Title)
                        Spacer(Modifier.height(4.dp))
                        Insignia(estilo.etiqueta, estilo.fondo, estilo.tinta)
                    }
                }
                if (epa.descripcion.isNotBlank()) {
                    Spacer(Modifier.height(14.dp))
                    Text("Descripción", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AgroColors.Title)
                    Spacer(Modifier.height(6.dp))
                    Text(epa.descripcion, fontSize = 13.sp, color = AgroColors.Text, lineHeight = 19.sp)
                }
            }
        }

        if (epa.sintomas.isNotBlank()) Seccion("Síntomas", Lucide.CircleAlert, AgroColors.Accent, epa.sintomas)
        if (epa.manejoYControl.isNotBlank()) Seccion("Manejo y control", Lucide.CircleCheck, AgroColors.Success, epa.manejoYControl)

        Tarjeta(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text("Estacionalidad", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AgroColors.Title)
                Spacer(Modifier.height(10.dp))
                INICIALES_MESES.chunked(6).forEachIndexed { fila, meses ->
                    if (fila > 0) Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        meses.forEachIndexed { i, inicial ->
                            val mes = fila * 6 + i + 1
                            val activo = mes in epa.mesesProbables
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (activo) AgroColors.Primary else AgroColors.SurfaceSoft),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(inicial, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (activo) Color.White else AgroColors.TextMuted)
                            }
                        }
                    }
                }
                if (epa.temporadas.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        epa.temporadas.forEach { Insignia(it, AgroColors.AzulClaro, AgroColors.TextoAzul) }
                    }
                }
                epa.notasEstacionalidad?.takeIf { it.isNotBlank() }?.let {
                    Spacer(Modifier.height(10.dp))
                    Text(it, fontSize = 12.sp, color = AgroColors.TextMuted, lineHeight = 17.sp)
                }
            }
        }

        if (epa.cultivosSusceptibles.isNotEmpty()) {
            Tarjeta(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("Cultivos susceptibles", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AgroColors.Title)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        epa.cultivosSusceptibles.forEach { Insignia(it.nombre, AgroColors.WarningSoft, AgroColors.Warning) }
                    }
                }
            }
        }

        if (epa.etiquetasVisibles.isNotEmpty()) {
            Tarjeta(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Text("Etiquetas", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AgroColors.Title)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        epa.etiquetasVisibles.forEach { Etiqueta("#$it") }
                    }
                }
            }
        }

        if ("AgroVisión" in epa.etiquetas) {
            Text(
                "Fuente: AgroVisión — SENA, Análisis y Desarrollo de Software, ficha 3225853." +
                        if ("Sin avalar" in epa.etiquetas) " Esta ficha aún no la revisa un agrónomo: tómala como información de apoyo." else "",
                fontSize = 11.sp,
                color = AgroColors.TextMuted,
                lineHeight = 16.sp,
            )
        }
    }
}

@Composable
private fun Foto(url: String, descripcion: String, estilo: EstiloTipo, modifier: Modifier) {
    SubcomposeAsyncImage(
        model = url,
        contentDescription = descripcion,
        contentScale = ContentScale.Crop,
        modifier = modifier.background(estilo.fondo),
        loading = {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = estilo.tinta, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
            }
        },
        error = {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(estilo.icono, contentDescription = null, tint = estilo.tinta, modifier = Modifier.size(36.dp))
            }
        },
    )
}

@Composable
private fun Seccion(titulo: String, icono: ImageVector, color: Color, texto: String) {
    Tarjeta(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(titulo, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AgroColors.Title)
            }
            Spacer(Modifier.height(6.dp))
            Text(texto, fontSize = 13.sp, color = AgroColors.Text, lineHeight = 19.sp)
        }
    }
}

@Composable
private fun Insignia(texto: String, fondo: Color, tinta: Color) {
    Text(
        texto,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = tinta,
        modifier = Modifier.clip(CircleShape).background(fondo).padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
private fun Etiqueta(texto: String) {
    Text(
        texto,
        fontSize = 11.sp,
        color = AgroColors.TextMuted,
        modifier = Modifier.clip(CircleShape).background(AgroColors.SurfaceSoft).padding(horizontal = 8.dp, vertical = 3.dp),
    )
}

@Composable
private fun Chip(texto: String, activo: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(36.dp)
            .clip(CircleShape)
            .background(if (activo) AgroColors.Primary else AgroColors.Surface.copy(alpha = 0.65f))
            .border(1.dp, if (activo) AgroColors.Primary else AgroColors.Border, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(texto, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (activo) Color.White else AgroColors.TextoFiltro)
    }
}

@Composable
private fun Vacio(icono: ImageVector, texto: String) {
    Tarjeta(modifier = Modifier.fillMaxWidth().padding(top = 16.dp)) {
        Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icono, contentDescription = null, tint = AgroColors.TextMuted, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(10.dp))
            Text(texto, fontSize = 13.sp, color = AgroColors.TextMuted, textAlign = TextAlign.Center)
        }
    }
}

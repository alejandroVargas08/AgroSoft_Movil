package co.edu.sena.agrosoft.features.novedades.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import co.edu.sena.agrosoft.core.navigation.Rol
import co.edu.sena.agrosoft.core.offline.Red
import co.edu.sena.agrosoft.core.push.RegistroPush
import co.edu.sena.agrosoft.core.theme.AgroColors
import co.edu.sena.agrosoft.core.ui.Tarjeta
import co.edu.sena.agrosoft.core.util.Fechas
import co.edu.sena.agrosoft.features.novedades.data.Novedad
import com.composables.icons.lucide.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

private data class TipoInfo(val valor: String, val etiqueta: String, val descripcion: String, val icono: ImageVector)

private val TIPOS = listOf(
    TipoInfo("insumo_bajo", "Insumo por acabarse", "Producto próximo a agotarse", Lucide.Package),
    TipoInfo("herramienta_danada", "Herramienta dañada", "Equipo dañado o perdido", Lucide.Wrench),
    TipoInfo("problema_cultivo", "Problema en el cultivo", "Enfermedad, plaga u otro", Lucide.Leaf),
    TipoInfo("otro", "Otro", "Cualquier otra novedad", Lucide.CircleAlert),
)

private val URGENCIAS = listOf("low" to "Baja", "medium" to "Media", "high" to "Alta")

private fun tipoDe(valor: String): TipoInfo = TIPOS.firstOrNull { it.valor == valor } ?: TIPOS.last()

private fun urgenciaTexto(valor: String): String = URGENCIAS.firstOrNull { it.first == valor }?.second ?: "Media"

private fun hace(valor: String?): String {
    val texto = Fechas.haceCuanto(valor) ?: return ""
    return if (texto == "Ahora") "Hace un momento" else texto
}

@Composable
fun NovedadesScreen(sesionId: Int, rol: Rol) {
    val vm = viewModel(key = "novedades-$sesionId") { NovedadesViewModel(rol) }
    val e = vm.estado
    LaunchedEffect(Unit) {
        vm.cargar()
        launch { RegistroPush.llegadas.collect { vm.cargar() } }
        launch { Red.enLinea.drop(1).collect { if (it) vm.cargar() } }
        while (true) {
            delay(5_000)
            vm.cargar()
        }
    }

    Column(Modifier.fillMaxWidth().padding(top = 16.dp)) {
        e.aviso?.let {
            if (e.avisoSinSenal) Mensaje(it, AgroColors.Warning, AgroColors.WarningSoft, Lucide.WifiOff)
            else Mensaje(it, AgroColors.PrimaryDark, AgroColors.SuccessSoft, Lucide.CircleCheck)
            Spacer(Modifier.height(12.dp))
        }
        if (e.accionId == null && !e.formularioAbierto) {
            e.errorAccion?.let {
                Mensaje(it, AgroColors.Error, AgroColors.ErrorSoft, Lucide.CircleAlert)
                Spacer(Modifier.height(12.dp))
            }
        }

        if (rol == Rol.APRENDIZ) ContenidoAprendiz(e, vm) else ContenidoInstructor(e, vm)
    }
}

@Composable
private fun ContenidoAprendiz(e: NovedadesEstado, vm: NovedadesViewModel) {
    if (e.formularioAbierto) {
        Formulario(e, vm)
        Spacer(Modifier.height(16.dp))
    } else {
        Boton("Reportar novedad", primario = true, icono = Lucide.Plus) { vm.abrirFormulario() }
        Spacer(Modifier.height(16.dp))
    }

    when {
        e.cargando && e.novedades.isEmpty() -> Cargando()
        e.error != null && e.novedades.isEmpty() -> Vacio(Lucide.WifiOff, e.error)
        e.novedades.isEmpty() -> Vacio(Lucide.CircleAlert, "Aquí aparecerán las novedades que reportes a tu instructor.")
        else -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            e.novedades.forEach { n -> TarjetaAprendiz(n, sinEnviar = n.id in e.sinEnviar) }
        }
    }
}

@Composable
private fun TarjetaAprendiz(n: Novedad, sinEnviar: Boolean) {
    val tipo = tipoDe(n.tipo)
    Tarjeta(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                IconoCaja(tipo.icono, AgroColors.PrimarySoft, AgroColors.Primary)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(tipo.etiqueta, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AgroColors.Title)
                    Text(hace(n.creadoEn), fontSize = 11.sp, color = AgroColors.TextMuted)
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    InsigniaEstado(n.estado)
                    InsigniaUrgencia(n.urgencia)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(n.descripcion, fontSize = 13.sp, color = AgroColors.TextSecondary, lineHeight = 18.sp)
            if (sinEnviar) {
                Spacer(Modifier.height(8.dp))
                SinEnviar()
            }
            n.respuestaInstructor?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(10.dp))
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(AgroColors.SuccessSoft).padding(12.dp),
                ) {
                    Text("Respuesta del instructor:", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = AgroColors.PrimaryDark)
                    Spacer(Modifier.height(2.dp))
                    Text(it, fontSize = 12.sp, color = AgroColors.Primary)
                    n.respondidaEn?.let { r ->
                        Spacer(Modifier.height(4.dp))
                        Text(hace(r), fontSize = 10.sp, color = AgroColors.TextMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun Formulario(e: NovedadesEstado, vm: NovedadesViewModel) {
    Tarjeta(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Reportar novedad", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AgroColors.Title, modifier = Modifier.weight(1f))
                Icon(
                    Lucide.X,
                    contentDescription = "Cerrar",
                    tint = AgroColors.TextMuted,
                    modifier = Modifier.size(22.dp).clip(CircleShape).clickable(enabled = !e.enviando) { vm.cerrarFormulario() },
                )
            }

            Spacer(Modifier.height(14.dp))
            Etiqueta("Tipo de novedad")
            TIPOS.chunked(2).forEachIndexed { i, fila ->
                if (i > 0) Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    fila.forEach { t ->
                        val activo = e.tipo == t.valor
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (activo) AgroColors.PrimarySoft else Color.White)
                                .border(1.dp, if (activo) AgroColors.Primary else AgroColors.Border, RoundedCornerShape(12.dp))
                                .clickable { vm.elegirTipo(t.valor) }
                                .padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(t.icono, contentDescription = null, tint = if (activo) AgroColors.Primary else AgroColors.TextMuted, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.height(6.dp))
                            Text(t.etiqueta, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = AgroColors.Text, textAlign = TextAlign.Center)
                            Text(t.descripcion, fontSize = 9.sp, color = AgroColors.TextMuted, textAlign = TextAlign.Center)
                        }
                    }
                }
            }

            if (e.tipo == "insumo_bajo") {
                Spacer(Modifier.height(14.dp))
                Etiqueta("Insumo")
                Selector(
                    texto = e.consumibles.firstOrNull { it.id == e.insumoId }?.let { "${it.nombre} · ${it.disponible} ${it.unidadUso.orEmpty()}" }
                        ?: if (e.consumibles.isEmpty()) "No hay insumos disponibles" else "Seleccionar insumo...",
                    opciones = e.consumibles.map { it.id to "${it.nombre} · ${it.disponible} ${it.unidadUso.orEmpty()} disponibles" },
                    onElegir = vm::elegirInsumo,
                )
            }
            if (e.tipo == "herramienta_danada") {
                Spacer(Modifier.height(14.dp))
                Etiqueta("Herramienta")
                Selector(
                    texto = e.herramientas.firstOrNull { it.id == e.herramientaId }?.nombre
                        ?: if (e.herramientas.isEmpty()) "No hay herramientas disponibles" else "Seleccionar herramienta...",
                    opciones = e.herramientas.map { it.id to it.nombre },
                    onElegir = vm::elegirHerramienta,
                )
            }

            Spacer(Modifier.height(14.dp))
            Etiqueta("Descripción")
            Campo(e.descripcion, vm::cambiarDescripcion, "Describe la novedad con el mayor detalle posible...")

            Spacer(Modifier.height(14.dp))
            Etiqueta("Urgencia")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                URGENCIAS.forEach { (valor, texto) ->
                    val activo = e.urgencia == valor
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (activo) AgroColors.Primary else Color.White)
                            .border(1.dp, if (activo) AgroColors.Primary else AgroColors.Border, RoundedCornerShape(10.dp))
                            .clickable { vm.elegirUrgencia(valor) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(texto, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (activo) Color.White else AgroColors.Text)
                    }
                }
            }

            if (e.tareas.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Etiqueta("Tarea relacionada (opcional)")
                Selector(
                    texto = e.tareas.firstOrNull { it.actividadId == e.tareaId }?.nombre ?: "Ninguna",
                    opciones = listOf(-1 to "Ninguna") + e.tareas.map { it.actividadId to it.nombre },
                    onElegir = { vm.elegirTarea(it?.takeIf { id -> id > 0 }) },
                )
            }

            e.errorAccion?.let {
                Spacer(Modifier.height(12.dp))
                Mensaje(it, AgroColors.Error, AgroColors.ErrorSoft, Lucide.CircleAlert)
            }

            Spacer(Modifier.height(16.dp))
            Boton(
                if (e.enviando) "Enviando..." else "Enviar novedad",
                primario = true,
                habilitado = e.formularioCompleto,
                cargando = e.enviando,
            ) { vm.enviar() }
        }
    }
}

@Composable
private fun ContenidoInstructor(e: NovedadesEstado, vm: NovedadesViewModel) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PestanaNovedad.entries.forEach { p ->
            Chip("${p.etiqueta} ${e.de(p).size}", activo = p == e.pestana) { vm.cambiarPestana(p) }
        }
    }
    Spacer(Modifier.height(16.dp))

    val lista = e.de(e.pestana)
    when {
        e.cargando && e.novedades.isEmpty() -> Cargando()
        e.error != null && e.novedades.isEmpty() -> Vacio(Lucide.WifiOff, e.error)
        lista.isEmpty() -> Vacio(Lucide.CircleAlert, "Aquí aparecerán las novedades reportadas por tus aprendices.")
        else -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            lista.forEach { n -> TarjetaInstructor(n, e, vm) }
        }
    }
}

@Composable
private fun TarjetaInstructor(n: Novedad, e: NovedadesEstado, vm: NovedadesViewModel) {
    val tipo = tipoDe(n.tipo)
    val alta = n.urgencia == "high"
    val insumo = if (n.tipo == "insumo_bajo") e.insumos.firstOrNull { it.id == n.insumoId } else null
    val enAccion = e.accionId == n.id

    Tarjeta(modifier = Modifier.fillMaxWidth(), borde = if (alta) Color(0xFFFECACA) else AgroColors.Border) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                IconoCaja(
                    tipo.icono,
                    if (alta) Color(0xFFFEE2E2) else AgroColors.PrimarySoft,
                    if (alta) AgroColors.Error else AgroColors.Primary,
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(tipo.etiqueta, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AgroColors.Title)
                    Text(
                        n.reportadaPor?.completo?.ifBlank { null } ?: "Aprendiz",
                        fontSize = 11.sp,
                        color = AgroColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                InsigniaUrgencia(n.urgencia)
            }
            Spacer(Modifier.height(10.dp))
            Text(n.descripcion, fontSize = 13.sp, color = AgroColors.TextSecondary, lineHeight = 18.sp)
            n.nombreHerramienta?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(6.dp))
                Text("Herramienta: $it", fontSize = 12.sp, color = AgroColors.Text)
            }
            insumo?.let {
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(AgroColors.SurfaceSoft).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Lucide.Package, contentDescription = null, tint = AgroColors.TextMuted, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Stock actual: ${it.disponible} ${it.unidadUso.orEmpty()} / Mínimo: ${it.minimo} ${it.unidadUso.orEmpty()}",
                        fontSize = 11.sp,
                        color = AgroColors.Text,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(hace(n.creadoEn), fontSize = 11.sp, color = AgroColors.TextMuted)
            if (n.id in e.sinEnviar) {
                Spacer(Modifier.height(8.dp))
                SinEnviar()
            }

            if (n.estado == "pendiente") {
                Spacer(Modifier.height(12.dp))
                if (enAccion) {
                    val descartar = e.accion == AccionNovedad.DESCARTAR
                    Etiqueta(if (descartar) "¿Por qué la descartas?" else "Respuesta para el aprendiz (opcional)")
                    Campo(e.respuesta, vm::cambiarRespuesta, if (descartar) "Explica el motivo..." else "Ej: Ya se repuso el insumo")
                    e.errorAccion?.let {
                        Spacer(Modifier.height(10.dp))
                        Mensaje(it, AgroColors.Error, AgroColors.ErrorSoft, Lucide.CircleAlert)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Boton("Cancelar", primario = false, modifier = Modifier.weight(1f), habilitado = !e.procesando) { vm.cancelarAccion() }
                        Boton(
                            if (descartar) "Descartar" else "Marcar atendida",
                            primario = true,
                            modifier = Modifier.weight(1f),
                            cargando = e.procesando,
                        ) { vm.confirmarAccion() }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Boton("Marcar atendida", primario = true, modifier = Modifier.weight(1f)) { vm.pedirAccion(n, AccionNovedad.ATENDER) }
                        Boton("Descartar", primario = false, modifier = Modifier.weight(1f)) { vm.pedirAccion(n, AccionNovedad.DESCARTAR) }
                    }
                }
            }

            n.respuestaInstructor?.takeIf { it.isNotBlank() }?.let {
                Spacer(Modifier.height(10.dp))
                Text(
                    it,
                    fontSize = 12.sp,
                    color = AgroColors.Primary,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(AgroColors.SuccessSoft).padding(10.dp),
                )
            }
        }
    }
}

@Composable
private fun Selector(texto: String, opciones: List<Pair<Int, String>>, onElegir: (Int?) -> Unit) {
    var abierto by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White)
                .border(1.dp, AgroColors.Border, RoundedCornerShape(12.dp))
                .clickable(enabled = opciones.isNotEmpty()) { abierto = true }
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(texto, fontSize = 13.sp, color = AgroColors.Text, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Icon(Lucide.ChevronDown, contentDescription = null, tint = AgroColors.TextMuted, modifier = Modifier.size(16.dp))
        }
        DropdownMenu(expanded = abierto, onDismissRequest = { abierto = false }) {
            opciones.forEach { (id, etiqueta) ->
                DropdownMenuItem(
                    text = { Text(etiqueta, fontSize = 13.sp) },
                    onClick = {
                        abierto = false
                        onElegir(id)
                    },
                )
            }
        }
    }
}

@Composable
private fun Campo(valor: String, onCambio: (String) -> Unit, marcador: String) {
    OutlinedTextField(
        value = valor,
        onValueChange = onCambio,
        modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp),
        shape = RoundedCornerShape(12.dp),
        textStyle = TextStyle(fontSize = 14.sp, color = AgroColors.Text),
        placeholder = { Text(marcador, fontSize = 14.sp, color = AgroColors.Placeholder) },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = AgroColors.Primary,
            unfocusedBorderColor = AgroColors.Border,
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            cursorColor = AgroColors.Primary,
        ),
    )
}

@Composable
private fun Etiqueta(texto: String) {
    Text(texto, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AgroColors.Text, modifier = Modifier.padding(bottom = 6.dp))
}

@Composable
private fun IconoCaja(icono: ImageVector, fondo: Color, tinta: Color) {
    Box(
        modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(fondo),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icono, contentDescription = null, tint = tinta, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun InsigniaEstado(estado: String) {
    val (texto, fondo, tinta) = when (estado) {
        "atendida" -> Triple("Atendida", AgroColors.SuccessSoft, AgroColors.Primary)
        "descartada" -> Triple("Descartada", AgroColors.SurfaceSoft, AgroColors.TextMuted)
        else -> Triple("Pendiente", AgroColors.WarningSoft, AgroColors.Warning)
    }
    Insignia(texto, fondo, tinta)
}

@Composable
private fun InsigniaUrgencia(urgencia: String) {
    val (fondo, tinta) = when (urgencia) {
        "high" -> Color(0xFFFEE2E2) to AgroColors.Error
        "low" -> AgroColors.SurfaceSoft to AgroColors.TextMuted
        else -> Color(0xFFDBEAFE) to Color(0xFF1D4ED8)
    }
    Insignia(urgenciaTexto(urgencia), fondo, tinta)
}

@Composable
private fun Insignia(texto: String, fondo: Color, tinta: Color) {
    Text(
        texto,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        color = tinta,
        modifier = Modifier.clip(CircleShape).background(fondo).padding(horizontal = 10.dp, vertical = 3.dp),
    )
}

@Composable
private fun SinEnviar() {
    Row(
        modifier = Modifier.clip(CircleShape).background(AgroColors.WarningSoft).padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Lucide.CloudUpload, contentDescription = null, tint = AgroColors.Warning, modifier = Modifier.size(12.dp))
        Spacer(Modifier.width(4.dp))
        Text("Guardado sin enviar", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = AgroColors.Warning)
    }
}

@Composable
private fun Chip(texto: String, activo: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(40.dp)
            .clip(CircleShape)
            .background(if (activo) AgroColors.Primary else Color.White.copy(alpha = 0.65f))
            .border(1.dp, if (activo) AgroColors.Primary else Color.White, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(texto, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (activo) Color.White else Color(0xFF607366))
    }
}

@Composable
private fun Boton(
    texto: String,
    primario: Boolean,
    modifier: Modifier = Modifier.fillMaxWidth(),
    habilitado: Boolean = true,
    cargando: Boolean = false,
    icono: ImageVector? = null,
    onClick: () -> Unit,
) {
    val activo = habilitado && !cargando
    Row(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (primario) AgroColors.Primary.copy(alpha = if (activo) 1f else 0.6f) else Color.White)
            .border(1.dp, if (primario) Color.Transparent else Color(0xFFCFE2D0), RoundedCornerShape(12.dp))
            .clickable(enabled = activo, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (cargando) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = if (primario) Color.White else AgroColors.Primary)
        } else {
            icono?.let {
                Icon(it, contentDescription = null, tint = if (primario) Color.White else AgroColors.Primary, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(texto, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (primario) Color.White else AgroColors.Primary)
        }
    }
}

@Composable
private fun Mensaje(texto: String, color: Color, fondo: Color, icono: ImageVector) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(fondo).padding(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(icono, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(8.dp))
        Text(texto, fontSize = 12.sp, color = color, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun Cargando() {
    Box(Modifier.fillMaxWidth().padding(top = 48.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = AgroColors.Primary, strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
    }
}

@Composable
private fun Vacio(icono: ImageVector, texto: String) {
    Tarjeta(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icono, contentDescription = null, tint = AgroColors.TextMuted, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(10.dp))
            Text(texto, fontSize = 13.sp, color = AgroColors.TextMuted, textAlign = TextAlign.Center)
        }
    }
}

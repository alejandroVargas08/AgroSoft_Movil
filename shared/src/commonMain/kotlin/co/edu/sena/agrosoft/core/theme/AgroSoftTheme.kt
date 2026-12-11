package co.edu.sena.agrosoft.core.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

object AgroColors {
    var oscuro by mutableStateOf(false) // indica si está activo el modo oscuro
        internal set

    private fun tono(claro: Long, noche: Long) = Color(if (oscuro) noche else claro) // tono(color modo claro, color modo oscuro)

    // Verdes
    val Primary get() = tono(0xFF2D7A3E, 0xFF16A34A) // botones principales, opción seleccionada, íconos activos y cargadores
    val PrimaryDark get() = tono(0xFF1A4D2E, 0xFF86EFAC) // texto verde de mensajes de éxito y pestaña activa en Android
    val Title get() = tono(0xFF173F29, 0xFFF3F4F6) // títulos de pantallas, secciones y tarjetas
    val PrimarySoft get() = tono(0xFFEBF3ED, 0xFF052E16) // fondo de los íconos y de elementos destacados en verde
    val VerdeProfundo get() = tono(0xFF1A4D2E, 0xFF14532D) // final del degradado de la tarjeta de próxima tarea
    val Chip get() = tono(0xFF569058, 0xFF4ADE80) // etiquetas pequeñas verdes, como arvense y vuelo analizado
    val SuccessSoft get() = tono(0xFFE8F5E9, 0xFF052E16) // fondo de mensajes y estados de éxito

    // Fondos
    val Background get() = tono(0xFFF9FAF7, 0xFF030712) // fondo general de las pantallas
    val Surface get() = tono(0xFFFFFFFF, 0xFF111827) // fondo de tarjetas, diálogos, menús, campos y barra inferior
    val SurfaceSoft get() = tono(0xFFF5F8F4, 0xFF1F2937) // casillas internas dentro de las tarjetas, como el clima
    val Elevado get() = tono(0xFFFFFFFF, 0xFF374151) // pestaña seleccionada en Terreno y Registro

    // Textos
    val Text get() = tono(0xFF111827, 0xFFF3F4F6) // texto principal
    val TextSecondary get() = tono(0xFF6B7280, 0xFF9CA3AF) // descripciones y texto secundario
    val TextMuted get() = tono(0xFF627668, 0xFF9CA3AF) // subtítulos y texto tenue verdoso
    val Placeholder get() = tono(0xFF9CA3AF, 0xFF6B7280) // texto de ayuda dentro de los campos vacíos

    // Bordes
    val Border get() = tono(0xFFE5E7EB, 0xFF1F2937) // bordes de campos, tarjetas y líneas divisorias
    val BorderCard get() = tono(0xFFE5E7EB, 0xFF1F2937) // borde de las tarjetas de inicio, alertas y sensores

    // Estados
    val Accent get() = tono(0xFFF16C07, 0xFFFB923C) // avisos, contadores de notificaciones y tareas urgentes
    val AccentSoft get() = tono(0xFFFFF3E0, 0xFF431407) // fondo de avisos y estados pendientes en naranja
    val Error get() = tono(0xFFDC2626, 0xFFF87171) // errores, botones de peligro y cerrar sesión
    val ErrorSoft get() = tono(0xFFFEF2F2, 0xFF450A0A) // fondo de mensajes de error
    val Warning get() = tono(0xFFB45309, 0xFFFBBF24) // texto e íconos de advertencia, como sin internet
    val WarningSoft get() = tono(0xFFFFFBEB, 0xFF451A03) // fondo de las advertencias
    val Info get() = tono(0xFF3B82F6, 0xFF60A5FA) // información, humedad, progreso y por revisar
    val Success get() = tono(0xFF10B981, 0xFF34D399) // punto de estación conectada y sección de manejo y control

    // Fondos de etiquetas
    val GrisSuave get() = tono(0xFFF1F5F9, 0xFF1F2937) // etiquetas inactivo, sin asignar, cancelada y sin datos
    val VerdeClaro get() = tono(0xFFDCFCE7, 0xFF052E16) // fondo del nivel UV bajo
    val AmarilloClaro get() = tono(0xFFFEF9C3, 0xFF422006) // fondo del nivel UV moderado
    val NaranjaClaro get() = tono(0xFFFFEDD5, 0xFF431407) // fondo del nivel UV alto
    val RojoClaro get() = tono(0xFFFEE2E2, 0xFF450A0A) // fondo de prioridad alta, enfermedad y UV muy alto
    val MoradoClaro get() = tono(0xFFF3E8FF, 0xFF3B0764) // fondo del nivel UV extremo
    val AzulClaro get() = tono(0xFFDBEAFE, 0xFF172554) // etiquetas en progreso, analizando y temporadas
    val MentaClaro get() = tono(0xFFD1FAE5, 0xFF022C22) // etiquetas analizado y saludable
    val AmbarClaro get() = tono(0xFFFEF3C7, 0xFF451A03) // estrés moderado y sublote seleccionado

    // Elementos varios
    val VerdeFondo get() = tono(0xFFE8F0EA, 0xFF1F2937) // fondo de los selectores de pestañas e imágenes cargando
    val Pista get() = tono(0xFFE2EAE1, 0xFF374151) // fondo de las barras de progreso
    val Separador get() = tono(0xFFE0E9DF, 0xFF1F2937) // líneas separadoras dentro de las tarjetas
    val BordeVerde get() = tono(0xFFCFE2D0, 0xFF14532D) // borde de botones secundarios y notificaciones sin leer
    val NoLeido get() = tono(0xFFF3F8F3, 0xFF052E16) // fondo de las notificaciones sin leer
    val BordeRojo get() = tono(0xFFFECACA, 0xFF991B1B) // borde de alertas críticas y prioridad alta
    val BordeRojoSuave get() = tono(0xFFF5C2C2, 0xFF991B1B) // borde de las tareas devueltas
    val BordeNaranja get() = tono(0xFFFED7AA, 0xFF9A3412) // borde de la casilla resaltada del administrador
    val BordeDestacado get() = tono(0xFFBCD7C0, 0xFF166534) // borde de la sugerencia destacada de AgroBot
    val FondoImagen get() = tono(0xFFD7E6D2, 0xFF1F2937) // fondo de la imagen del vuelo en el inicio del aprendiz
    val FondoMapa get() = tono(0xFFCADDC6, 0xFF1F2937) // fondo del mapa en el detalle del vuelo
    val Apagado get() = tono(0xFFD1D5DB, 0xFF4B5563) // interruptor de biometría desactivado

    // Textos de etiquetas y detalles
    val TextoVerde get() = tono(0xFF15803D, 0xFF86EFAC) // texto del nivel UV bajo
    val TextoAmarillo get() = tono(0xFFA16207, 0xFFFDE047) // texto del nivel UV moderado
    val TextoNaranja get() = tono(0xFFC2410C, 0xFFFDBA74) // texto del nivel UV alto
    val TextoRojo get() = tono(0xFFB91C1C, 0xFFFCA5A5) // texto de enfermedad y UV muy alto
    val TextoMorado get() = tono(0xFF7E22CE, 0xFFD8B4FE) // texto del nivel UV extremo
    val TextoAzul get() = tono(0xFF1D4ED8, 0xFF93C5FD) // texto de en progreso, analizando y temporadas
    val TextoMenta get() = tono(0xFF047857, 0xFF6EE7B7) // texto de estación conectada, analizado y saludable
    val TextoAmbar get() = tono(0xFFB45309, 0xFFFCD34D) // texto de estrés moderado
    val TextoEstado get() = tono(0xFFE65100, 0xFFFB923C) // texto de actividades en curso o pendientes
    val TextoAviso get() = tono(0xFFA54400, 0xFFFDBA74) // etiqueta de la tarjeta de próxima tarea
    val TextoClima get() = tono(0xFF8B3C05, 0xFFFDBA74) // recomendaciones del clima y del vuelo
    val TextoDetalle get() = tono(0xFF6A7D6D, 0xFF9CA3AF) // fechas y detalles pequeños de tareas y clima
    val IconoSuave get() = tono(0xFF718176, 0xFF9CA3AF) // flechas para desplegar tareas y entregas
    val TextoVerdoso get() = tono(0xFF5F7565, 0xFF9CA3AF) // texto de detalle en las tareas del aprendiz
    val TextoFiltro get() = tono(0xFF607366, 0xFFD1D5DB) // texto de los filtros no seleccionados
    val TextoSugerencia get() = tono(0xFF264B32, 0xFFBBF7D0) // texto de las sugerencias de AgroBot
    val TextoBot get() = tono(0xFF304B37, 0xFFE5E7EB) // texto de las respuestas de AgroBot
    val TextoNota get() = tono(0xFF77867B, 0xFF6B7280) // nota "AgroBot puede equivocarse"
    val TextoBarra get() = tono(0xFF1F2937, 0xFFD1D5DB) // opciones no seleccionadas de la barra inferior en iOS
}

private fun esquema() = (if (AgroColors.oscuro) darkColorScheme() else lightColorScheme()).copy(
    primary = AgroColors.Primary,
    onPrimary = Color.White,
    primaryContainer = AgroColors.PrimarySoft,
    onPrimaryContainer = AgroColors.PrimaryDark,
    secondary = AgroColors.Accent,
    onSecondary = Color.White,
    background = AgroColors.Background,
    onBackground = AgroColors.Text,
    surface = AgroColors.Surface,
    onSurface = AgroColors.Text,
    onSurfaceVariant = AgroColors.TextSecondary,
    outline = AgroColors.Border,
    error = AgroColors.Error,
    onError = Color.White,
)

@Composable
fun AgroSoftTheme(content: @Composable () -> Unit) {
    val preferencia = AjusteTema.preferencia
    val oscuro = when (preferencia) {
        PreferenciaTema.SISTEMA -> isSystemInDarkTheme()
        PreferenciaTema.CLARO -> false
        PreferenciaTema.OSCURO -> true
    }
    AgroColors.oscuro = oscuro
    AparienciaSistema(preferencia, oscuro)
    MaterialTheme(colorScheme = esquema()) {
        CompositionLocalProvider(LocalContentColor provides AgroColors.Text, content = content)
    }
}

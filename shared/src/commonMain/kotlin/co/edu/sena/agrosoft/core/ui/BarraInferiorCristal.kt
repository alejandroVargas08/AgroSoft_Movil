package co.edu.sena.agrosoft.core.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import co.edu.sena.agrosoft.core.navigation.Pantalla
import co.edu.sena.agrosoft.core.navigation.Rol
import co.edu.sena.agrosoft.core.theme.AgroColors
import com.composables.icons.lucide.*
import dev.chrisbanes.haze.*
import dev.chrisbanes.haze.glass.*
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private data class PestanaCristal(val pantalla: Pantalla, val etiqueta: String, val icono: ImageVector)

private fun pestanasCristalDe(rol: Rol): List<PestanaCristal> = listOf(
    PestanaCristal(Pantalla.INICIO, "Inicio", Lucide.House),
    when (rol) {
        Rol.APRENDIZ -> PestanaCristal(Pantalla.TRABAJO, "Tareas", Lucide.ClipboardCheck)
        Rol.INSTRUCTOR -> PestanaCristal(Pantalla.TRABAJO, "Revisar", Lucide.ClipboardCheck)
        Rol.ADMINISTRADOR -> PestanaCristal(Pantalla.TRABAJO, "Solicitudes", Lucide.Users)
    },
    PestanaCristal(Pantalla.AGROBOT, "AgroBot", Lucide.Bot),
    if (rol == Rol.ADMINISTRADOR) PestanaCristal(Pantalla.ALERTAS, "Alertas", Lucide.TriangleAlert)
    else PestanaCristal(Pantalla.TERRENO, "Terreno", Lucide.Map),
    PestanaCristal(Pantalla.MAS, "Más", Lucide.Menu),
)

@Composable
fun BarraInferiorCristal(
    rol: Rol,
    actual: Pantalla,
    insignias: Map<Pantalla, Int>,
    hazeState: HazeState,
    onCambiar: (Pantalla) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (esIos) {
        BarraIos(
            rol,
            actual,
            insignias,
            hazeState,
            onCambiar,
            modifier
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(bottom = 12.dp),
        )
    } else {
        BarraAndroid(rol, actual, insignias, onCambiar, modifier)
    }
}

@Composable
private fun BarraAndroid(
    rol: Rol,
    actual: Pantalla,
    insignias: Map<Pantalla, Int>,
    onCambiar: (Pantalla) -> Unit,
    modifier: Modifier,
) {
    val pestanas = remember(rol) { pestanasCristalDe(rol) }
    val gris = AgroColors.TextSecondary
    Column(modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = 0.5.dp, color = AgroColors.Border)
        NavigationBar(containerColor = AgroColors.Surface, tonalElevation = 0.dp) {
            pestanas.forEach { p ->
                val seleccionada = p.pantalla == actual
                val numero = insignias[p.pantalla] ?: 0
                NavigationBarItem(
                    selected = seleccionada,
                    onClick = { if (!seleccionada) onCambiar(p.pantalla) },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (numero > 0) {
                                    Badge(containerColor = AgroColors.Accent, contentColor = Color.White) {
                                        Text(if (numero > 99) "99+" else numero.toString())
                                    }
                                }
                            },
                        ) {
                            Icon(p.icono, contentDescription = p.etiqueta, modifier = Modifier.size(22.dp))
                        }
                    },
                    label = {
                        Text(
                            p.etiqueta,
                            fontSize = 12.sp,
                            fontWeight = if (seleccionada) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = AgroColors.PrimaryDark,
                        selectedTextColor = AgroColors.PrimaryDark,
                        indicatorColor = AgroColors.PrimarySoft,
                        unselectedIconColor = gris,
                        unselectedTextColor = gris,
                    ),
                )
            }
        }
    }
}

@Composable
private fun BarraIos(
    rol: Rol,
    actual: Pantalla,
    insignias: Map<Pantalla, Int>,
    hazeState: HazeState,
    onCambiar: (Pantalla) -> Unit,
    modifier: Modifier,
) {
    val pestanas = remember(rol) { pestanasCristalDe(rol) }
    val indice = pestanas.indexOfFirst { it.pantalla == actual }.coerceAtLeast(0)
    val haptica = LocalHapticFeedback.current
    val alcance = rememberCoroutineScope()
    val actualVigente by rememberUpdatedState(actual)
    val cambiar by rememberUpdatedState(onCambiar)
    var tocando by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .height(64.dp)
            .hazeGlass(
                input = HazeInput.Backdrop(hazeState),
                style = GlassStyle {
                    tint(AgroColors.Surface.copy(alpha = 0.72f))
                    shape(CircleShape)
                    surfaceProfile(SurfaceProfile.Squircle)
                    specularIntensity(0.25f)
                    ambientResponse(0f)
                    edgeSoftness(1.dp)
                },
            )
            .border(0.5.dp, AgroColors.Text.copy(alpha = 0.08f), CircleShape)
            .padding(4.dp),
    ) {
        val anchoBarra = maxWidth
        val altoBarra = maxHeight
        val totalPx = constraints.maxWidth.toFloat()
        val anchoPx = totalPx / pestanas.size
        val ancho = anchoBarra / pestanas.size
        val maximoPx = anchoPx * pestanas.lastIndex
        val anchoLente = ancho * 1.45f
        val anchoLentePx = anchoPx * 1.45f

        val posicion = remember { Animatable(anchoPx * indice) }
        val seguir = remember { spring<Float>(dampingRatio = 1f, stiffness = 2200f) }
        val asentar = remember { spring<Float>(dampingRatio = 0.7f, stiffness = 520f) }

        LaunchedEffect(indice, anchoPx) {
            if (!tocando) posicion.animateTo(anchoPx * indice, asentar)
        }

        val indiceLente by remember(anchoPx) {
            derivedStateOf { ((posicion.value + anchoPx / 2f) / anchoPx).toInt().coerceIn(0, pestanas.lastIndex) }
        }
        val indiceVisual = if (tocando) indiceLente else indice

        LaunchedEffect(indiceLente) {
            if (tocando) haptica.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }

        val lente by animateFloatAsState(
            targetValue = if (tocando) 1f else 0f,
            animationSpec = spring(dampingRatio = 0.75f, stiffness = 700f),
            label = "lente",
        )

        Box(
            Modifier
                .offset { IntOffset(posicion.value.roundToInt(), 0) }
                .width(ancho)
                .fillMaxHeight()
                .graphicsLayer { alpha = 1f - lente }
                .clip(CircleShape)
                .background(AgroColors.Text.copy(alpha = 0.08f)),
        )

        Row(
            Modifier
                .fillMaxSize()
                .pointerInput(pestanas, anchoPx) {
                    awaitEachGesture {
                        val abajo = awaitFirstDown()
                        val inicial = (abajo.position.x / anchoPx).toInt().coerceIn(0, pestanas.lastIndex)
                        tocando = true
                        alcance.launch { posicion.animateTo(anchoPx * inicial, asentar) }

                        var arrastrando = false
                        var ultimoX = abajo.position.x
                        while (true) {
                            val evento = awaitPointerEvent()
                            val cambio = evento.changes.firstOrNull { it.id == abajo.id } ?: break
                            if (!cambio.pressed) break
                            ultimoX = cambio.position.x
                            if (!arrastrando && abs(ultimoX - abajo.position.x) > viewConfiguration.touchSlop) {
                                arrastrando = true
                            }
                            if (arrastrando) {
                                cambio.consume()
                                val destino = (ultimoX - anchoPx / 2f).coerceIn(0f, maximoPx)
                                alcance.launch { posicion.animateTo(destino, seguir) }
                            }
                        }

                        val final = (ultimoX / anchoPx).toInt().coerceIn(0, pestanas.lastIndex)
                        tocando = false
                        alcance.launch { posicion.animateTo(anchoPx * final, asentar) }
                        val elegida = pestanas[final].pantalla
                        if (!arrastrando) haptica.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (elegida != actualVigente) cambiar(elegida)
                    }
                },
        ) {
            pestanas.forEachIndexed { i, p ->
                ItemCristal(
                    pestana = p,
                    resaltada = i == indiceVisual,
                    insignia = insignias[p.pantalla] ?: 0,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (lente > 0.01f) {
            Box(
                Modifier
                    .offset { IntOffset((posicion.value + anchoPx / 2f - anchoLentePx / 2f).roundToInt(), 0) }
                    .requiredWidth(anchoLente)
                    .requiredHeight(altoBarra * 1.3f)
                    .graphicsLayer {
                        val rapidez = if (posicion.value >= 0f) abs(posicion.velocity) else 0f
                        val estiramiento = (rapidez / anchoPx * 0.012f).coerceAtMost(0.15f)
                        val aparicion = 0.75f + 0.25f * lente
                        alpha = lente
                        scaleX = aparicion * (1f + estiramiento)
                        scaleY = aparicion * (1f - estiramiento * 0.3f)
                    }
                    .shadow(12.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.08f), spotColor = Color.Black.copy(alpha = 0.12f))
                    .hazeGlass(
                        input = HazeInput.Backdrop(hazeState),
                        style = GlassStyle {
                            tint(AgroColors.Surface.copy(alpha = 0.10f))
                            shape(CircleShape)
                            surfaceProfile(SurfaceProfile.Squircle)
                            specularIntensity(1f)
                            ambientResponse(0f)
                            edgeSoftness(1.dp)
                        },
                    )
                    .clip(CircleShape),
                contentAlignment = Alignment.CenterStart,
            ) {
                Row(
                    Modifier
                        .wrapContentWidth(Alignment.Start, unbounded = true)
                        .width(anchoBarra)
                        .height(altoBarra)
                        .offset { IntOffset(-(posicion.value + anchoPx / 2f - anchoLentePx / 2f).roundToInt(), 0) }
                        .graphicsLayer {
                            val centro = posicion.value + anchoPx / 2f
                            scaleX = 1.35f
                            scaleY = 1.35f
                            transformOrigin = TransformOrigin((centro / totalPx).coerceIn(0f, 1f), 0.5f)
                        },
                ) {
                    pestanas.forEachIndexed { i, p ->
                        ItemCristal(
                            pestana = p,
                            resaltada = i == indiceVisual,
                            insignia = insignias[p.pantalla] ?: 0,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                Box(
                    Modifier
                        .matchParentSize()
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = if (AgroColors.oscuro) 0.22f else 1f),
                                    Color.White.copy(alpha = if (AgroColors.oscuro) 0.08f else 0.4f),
                                    Color.Black.copy(alpha = 0.10f),
                                ),
                            ),
                            shape = CircleShape,
                        ),
                )
            }
        }
    }
}

@Composable
private fun ItemCristal(
    pestana: PestanaCristal,
    resaltada: Boolean,
    insignia: Int,
    modifier: Modifier,
) {
    val color by animateColorAsState(
        if (resaltada) AgroColors.Primary else AgroColors.TextoBarra,
        label = "color",
    )
    Column(
        modifier.fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box {
            Icon(pestana.icono, contentDescription = pestana.etiqueta, tint = color, modifier = Modifier.size(23.dp))
            if (insignia > 0) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 12.dp, y = (-7).dp)
                        .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                        .clip(CircleShape)
                        .background(AgroColors.Accent)
                        .padding(horizontal = 5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (insignia > 99) "99+" else insignia.toString(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                }
            }
        }
        Spacer(Modifier.height(3.dp))
        Text(
            pestana.etiqueta,
            fontSize = 10.5.sp,
            fontWeight = if (resaltada) FontWeight.SemiBold else FontWeight.Medium,
            color = color,
            maxLines = 1,
        )
    }
}

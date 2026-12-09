package co.edu.sena.agrosoft.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import co.edu.sena.agrosoft.core.theme.AgroColors
import kotlin.math.abs

@Composable
fun rememberOcultarTeclado(): () -> Unit {
    val foco = LocalFocusManager.current
    val teclado = LocalSoftwareKeyboardController.current
    return remember(foco, teclado) {
        {
            teclado?.hide()
            foco.clearFocus(force = true)
        }
    }
}

fun Modifier.ocultarTecladoAlTocar(ocultar: () -> Unit): Modifier =
    pointerInput(ocultar) { detectTapGestures(onTap = { ocultar() }) }

fun Modifier.ocultarTecladoAlDeslizar(activo: () -> Boolean, ocultar: () -> Unit): Modifier =
    pointerInput(ocultar) {
        awaitEachGesture {
            val inicio = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (!activo()) return@awaitEachGesture
            var dx = 0f
            var dy = 0f
            while (true) {
                val evento = awaitPointerEvent(PointerEventPass.Initial)
                val cambio = evento.changes.firstOrNull { it.id == inicio.id } ?: break
                if (!cambio.pressed) break
                dx += cambio.position.x - cambio.previousPosition.x
                dy += cambio.position.y - cambio.previousPosition.y
                if (dy > viewConfiguration.touchSlop && dy > abs(dx)) {
                    ocultar()
                    break
                }
            }
        }
    }

@Composable
fun CapaTeclado(content: @Composable () -> Unit) {
    val ocultar = rememberOcultarTeclado()
    val tecladoAbierto = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val abierto by rememberUpdatedState(tecladoAbierto)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AgroColors.Background)
            .imePadding()
            .ocultarTecladoAlDeslizar(activo = { abierto }, ocultar = ocultar)
            .ocultarTecladoAlTocar(ocultar),
    ) {
        content()
    }
}

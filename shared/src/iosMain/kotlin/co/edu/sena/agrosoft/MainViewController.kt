package co.edu.sena.agrosoft

import androidx.compose.ui.uikit.OnFocusBehavior
import androidx.compose.ui.window.ComposeUIViewController
import co.edu.sena.agrosoft.core.ui.CapaTeclado

fun MainViewController() = ComposeUIViewController(
    configure = { onFocusBehavior = OnFocusBehavior.DoNothing },
) { CapaTeclado { App() } }

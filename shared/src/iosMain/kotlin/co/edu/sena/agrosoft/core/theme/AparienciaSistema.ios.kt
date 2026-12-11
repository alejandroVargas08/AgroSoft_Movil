package co.edu.sena.agrosoft.core.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import platform.UIKit.UIApplication
import platform.UIKit.UIUserInterfaceStyle
import platform.UIKit.UIWindow

@Composable
actual fun AparienciaSistema(preferencia: PreferenciaTema, oscuro: Boolean) {
    SideEffect {
        val estilo = when (preferencia) {
            PreferenciaTema.SISTEMA -> UIUserInterfaceStyle.UIUserInterfaceStyleUnspecified
            PreferenciaTema.CLARO -> UIUserInterfaceStyle.UIUserInterfaceStyleLight
            PreferenciaTema.OSCURO -> UIUserInterfaceStyle.UIUserInterfaceStyleDark
        }
        UIApplication.sharedApplication.windows.forEach { (it as? UIWindow)?.overrideUserInterfaceStyle = estilo }
    }
}

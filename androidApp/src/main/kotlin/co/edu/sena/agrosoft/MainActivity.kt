package co.edu.sena.agrosoft

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.fragment.app.FragmentActivity
import co.edu.sena.agrosoft.core.seguridad.PuenteAndroid
import co.edu.sena.agrosoft.core.ui.CapaTeclado

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        PuenteAndroid.registrar(this)
        setContent {
            CapaTeclado { App() }
        }
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}

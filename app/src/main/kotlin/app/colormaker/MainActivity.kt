package app.colormaker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.colormaker.ui.navigation.AppNavigation
import app.colormaker.ui.theme.ColorMakerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as ColorMakerApplication).container
        setContent {
            ColorMakerTheme {
                AppNavigation(container)
            }
        }
    }
}

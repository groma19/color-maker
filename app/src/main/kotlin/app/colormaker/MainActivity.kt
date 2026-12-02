package app.colormaker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.colormaker.ui.home.HomeScreen
import app.colormaker.ui.theme.ColorMakerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ColorMakerTheme {
                HomeScreen()
            }
        }
    }
}

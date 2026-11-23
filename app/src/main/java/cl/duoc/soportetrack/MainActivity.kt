package cl.duoc.soportetrack

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import cl.duoc.soportetrack.view.AppNavigation
import cl.duoc.soportetrack.view.theme.SoporteTrackTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SoporteTrackTheme {
                AppNavigation()
            }
        }
    }
}

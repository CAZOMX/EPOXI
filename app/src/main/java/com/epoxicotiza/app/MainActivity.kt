
package com.epoxicotiza.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.epoxicotiza.app.data.firebase.FirebaseEmulatorConfig
import com.epoxicotiza.app.ui.navigation.AppNavigation
import com.epoxicotiza.app.ui.theme.EpoxiCotizaTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configurar Firebase antes de utilizar sus servicios
        FirebaseEmulatorConfig.configure()

        enableEdgeToEdge()

        setContent {
            EpoxiCotizaTheme {
                AppNavigation()
            }
        }
    }
}

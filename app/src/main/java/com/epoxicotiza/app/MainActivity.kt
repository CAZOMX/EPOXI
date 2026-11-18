
package com.epoxicotiza.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.epoxicotiza.app.ui.navigation.AppNavigation
import com.epoxicotiza.app.ui.theme.EpoxiCotizaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        setContent {
            EpoxiCotizaTheme {
                AppNavigation()
            }
        }
    }
}

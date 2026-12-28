package com.opticpro.suite

import android.os.Bundle
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.opticpro.suite.navigation.AppNavGraph
import com.opticpro.suite.ui.theme.OpticProSuiteTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // App sempre scura: barre di sistema nere anche se il telefono e in tema chiaro.
        val nera = SystemBarStyle.dark(Color.BLACK)
        enableEdgeToEdge(statusBarStyle = nera, navigationBarStyle = nera)
        setContent {
            OpticProSuiteTheme {
                AppNavGraph()
            }
        }
    }
}

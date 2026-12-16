// Parly — Speak English. Every day. © Roberto Di Flumeri
package com.parly.app

import com.parly.app.i18n.L10n
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.parly.app.ui.Radice
import com.parly.app.ui.TemaParly

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        L10n.init(applicationContext)
        enableEdgeToEdge()
        setContent { TemaParly { Radice() } }
    }
}

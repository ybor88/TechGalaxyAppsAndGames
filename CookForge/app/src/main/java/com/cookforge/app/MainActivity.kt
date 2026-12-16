// CookForge — Scan. Cook. Share. © Roberto Di Flumeri
package com.cookforge.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.cookforge.app.i18n.L10n
import com.cookforge.app.ui.Radice
import com.cookforge.app.ui.TemaCookForge

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        L10n.init(applicationContext)
        enableEdgeToEdge()
        setContent { TemaCookForge { Radice() } }
    }
}

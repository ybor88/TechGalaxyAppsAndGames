// LifeHub AI — attività principale. © Roberto Di Flumeri
package com.lifehub.ai

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.content.ContextCompat
import com.lifehub.ai.ui.AppViewModel
import com.lifehub.ai.ui.Radice
import com.lifehub.ai.ui.TemaLifeHub

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()
    private val permesso = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(0xFF0F1538.toInt()))
        setContent { TemaLifeHub { Radice(vm, chiediNotifiche = ::chiediNotifiche) } }
    }

    override fun onResume() {
        super.onResume()
        vm.aggiornaGiorno()
    }

    private fun chiediNotifiche() {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
            permesso.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}

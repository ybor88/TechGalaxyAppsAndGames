package com.example.sentinelai.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.sentinelai.ui.components.FeatureTile
import com.example.sentinelai.ui.components.ScreenHeader
import com.example.sentinelai.ui.components.SectionTitle
import com.example.sentinelai.ui.components.ShieldStatusCard
import com.example.sentinelai.ui.components.StatCard
import com.example.sentinelai.ui.theme.SentinelBlue
import com.example.sentinelai.ui.theme.SentinelTextDim
import com.example.sentinelai.viewmodel.SentinelViewModel
import com.example.sentinelai.i18n.tr

private data class Tile(val icon: String, val title: String, val subtitle: String, val route: String)

private val TILES get() = listOf(
    Tile("🧠", tr("Advanced AI Detection", "Rilevamento AI Avanzato"), tr("Heuristic analysis with risk score", "Analisi euristica con punteggio di rischio"), "scan"),
    Tile("⚡", tr("Real-Time Protection", "Protezione in Tempo Reale"), tr("Live monitoring of the protected folder", "Monitoraggio live della cartella protetta"), "realtime"),
    Tile("🎯", tr("Predictive Defense", "Difesa Predittiva"), tr("Automatic blocking above the risk threshold", "Blocco automatico oltre la soglia di rischio"), "settings"),
    Tile("👁", tr("Privacy & Control", "Privacy e Controllo"), tr("Permission audit of installed apps", "Audit permessi delle app installate"), "privacy"),
    Tile("☁", tr("Cloud & Offline Protection", "Protezione Cloud e Offline"), tr("Local signatures always on, optional cloud check", "Firme locali sempre attive, verifica cloud opzionale"), "cloud"),
    Tile("📱", tr("Cross-Platform Security", "Sicurezza Multipiattaforma"), tr("Sync settings with the desktop", "Sincronizza impostazioni con il desktop"), "settings")
)

@Composable
fun DashboardScreen(viewModel: SentinelViewModel, onNavigate: (String) -> Unit) {
    val dashboard by viewModel.dashboard.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { ScreenHeader("Dashboard", tr("Overview of the system protection status", "Panoramica dello stato di protezione del sistema")) }

        item {
            ShieldStatusCard(
                protected = dashboard.realtimeActive,
                subtitle = if (dashboard.realtimeActive) tr("Real-time protection active", "Protezione in tempo reale attiva")
                else tr("Turn on real-time protection in its section", "Attiva la protezione in tempo reale nella sezione dedicata")
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatCard(tr("Files scanned today", "File scansionati oggi"), dashboard.filesScannedToday.toString(), Modifier.weight(1f))
                StatCard(tr("Threats today", "Minacce oggi"), dashboard.threatsToday.toString(), Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                StatCard(tr("Quarantined", "In quarantena"), dashboard.quarantineCount.toString(), Modifier.weight(1f))
                StatCard(tr("DB version", "Versione DB"), dashboard.signatureVersion, Modifier.weight(1f))
            }
        }

        item { SectionTitle(tr("Protection features", "Funzionalità di protezione")) }

        items(TILES.chunked(2)) { rowTiles ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                for (tile in rowTiles) {
                    FeatureTile(
                        icon = tile.icon,
                        title = tile.title,
                        subtitle = tile.subtitle,
                        onClick = { onNavigate(tile.route) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            Button(
                onClick = {
                    viewModel.quickScanProtectedFolder()
                    onNavigate("scan")
                },
                colors = ButtonDefaults.buttonColors(containerColor = SentinelBlue),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(tr("Quick scan", "Scansione rapida"))
            }
        }

        item {
            Text(
                "© Roberto Di Flumeri",
                color = SentinelTextDim,
                fontSize = 11.sp,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

package com.example.sentinelai.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.sentinelai.ui.components.ScreenHeader
import com.example.sentinelai.ui.components.verdictColorFor
import com.example.sentinelai.ui.theme.SentinelBlue
import com.example.sentinelai.ui.theme.SentinelDanger
import com.example.sentinelai.ui.theme.SentinelOk
import com.example.sentinelai.ui.theme.SentinelPanel
import com.example.sentinelai.ui.theme.SentinelPanelBorder
import com.example.sentinelai.ui.theme.SentinelText
import com.example.sentinelai.ui.theme.SentinelTextDim
import com.example.sentinelai.viewmodel.SentinelViewModel
import com.example.sentinelai.i18n.tr

@Composable
fun ScanScreen(viewModel: SentinelViewModel) {
    val scanState by viewModel.scanState.collectAsState()
    val lastScanTreeUri by viewModel.lastScanTreeUri.collectAsState()
    var quarantinedPaths by remember { mutableStateOf(setOf<String>()) }
    val context = LocalContext.current

    var hasFullAccess by remember { mutableStateOf(viewModel.hasFullStorageAccess()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        // The permission is granted in a system Settings screen, not a
        // dialog with a result code, so re-check whenever this screen
        // comes back into the foreground.
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasFullAccess = viewModel.hasFullStorageAccess()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val pickFolderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            viewModel.scanTree(uri)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScreenHeader(tr("Scan", "Scansione"), tr("Advanced AI Detection: signatures and risk heuristics", "Rilevamento AI Avanzato: firme e euristiche di rischio"))
        }

        if (hasFullAccess) {
            item {
                Button(
                    onClick = { viewModel.scanEntireDevice() },
                    colors = ButtonDefaults.buttonColors(containerColor = SentinelBlue),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(tr("Scan the whole device", "Scansiona tutto il dispositivo"))
                }
            }
            item {
                Text(tr("✓ Full access granted", "✓ Accesso completo concesso"), color = SentinelOk, fontSize = 12.sp)
            }
        } else {
            item {
                Text(
                    tr("Grant access to all files to scan the whole device in one tap, ", "Concedi l'accesso a tutti i file per scansionare l'intero dispositivo in un tocco, ") +
                        tr("without picking one folder at a time — just like the desktop version.", "senza scegliere una cartella alla volta — come nella versione desktop."),
                    color = SentinelTextDim,
                    fontSize = 12.sp
                )
            }
            item {
                OutlinedButton(onClick = {
                    val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                        data = Uri.parse("package:${context.packageName}")
                    }
                    context.startActivity(intent)
                }) {
                    Text(tr("Allow full scan", "Consenti scansione completa"))
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = { pickFolderLauncher.launch(null) }) {
                    Text(tr("Choose folder", "Scegli cartella"))
                }
                if (scanState.isScanning) {
                    CircularProgressIndicator(modifier = Modifier.padding(start = 8.dp), color = SentinelBlue)
                }
            }
        }

        item {
            Text(scanState.statusText, color = SentinelTextDim, fontSize = 12.sp)
        }

        if (scanState.results.isEmpty() && !scanState.isScanning) {
            item {
                Text(
                    tr("No threats detected so far.", "Nessuna minaccia rilevata finora."),
                    color = SentinelTextDim,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
        }

        items(scanState.results) { result ->
            Card(
                colors = CardDefaults.cardColors(containerColor = SentinelPanel),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(result.path, color = SentinelText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.padding(top = 6.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            viewModel.verdictLabel(result.verdict),
                            color = verdictColorFor(result.verdict),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text("${result.riskScore}/100", color = SentinelTextDim, fontSize = 13.sp)
                    }
                    val alreadyQuarantined = result.path in quarantinedPaths
                    Button(
                        onClick = {
                            val treeUri = lastScanTreeUri
                            if (treeUri != null) {
                                viewModel.quarantineScanResult(result, treeUri)
                            } else {
                                viewModel.quarantineLocalFile(result)
                            }
                            quarantinedPaths = quarantinedPaths + result.path
                        },
                        enabled = !alreadyQuarantined,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SentinelDanger,
                            disabledContainerColor = SentinelPanelBorder
                        ),
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                    ) {
                        Text(if (alreadyQuarantined) tr("Quarantined", "In quarantena") else tr("Quarantine", "Metti in quarantena"))
                    }
                }
            }
        }
    }
}

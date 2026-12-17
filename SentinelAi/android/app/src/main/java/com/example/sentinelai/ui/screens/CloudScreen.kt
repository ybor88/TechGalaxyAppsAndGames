package com.example.sentinelai.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sentinelai.core.Signatures
import com.example.sentinelai.ui.components.ScreenHeader
import com.example.sentinelai.ui.components.SectionTitle
import com.example.sentinelai.ui.components.StatCard
import com.example.sentinelai.ui.theme.SentinelOk
import com.example.sentinelai.ui.theme.SentinelTeal
import com.example.sentinelai.ui.theme.SentinelText
import com.example.sentinelai.ui.theme.SentinelTextDim
import com.example.sentinelai.viewmodel.SentinelViewModel
import com.example.sentinelai.i18n.tr

@Composable
fun CloudScreen(viewModel: SentinelViewModel) {
    val cloudState by viewModel.cloudState.collectAsState()
    var keyInput by remember(cloudState.apiKey) { mutableStateOf(cloudState.apiKey) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ScreenHeader(tr("Cloud & Offline Protection", "Protezione Cloud e Offline"), tr("The local signature database is always active. Cloud verification is optional.", "Il database delle firme locali è sempre attivo. La verifica cloud è opzionale."))
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(tr("Offline signatures", "Firme offline"), Signatures.count().toString(), Modifier.weight(1f))
                StatCard(tr("DB version", "Versione DB"), Signatures.VERSION, Modifier.weight(1f))
            }
        }

        item {
            Text(
                tr("The offline scan compares each file's SHA-256 hash with the local database of known signatures, without ever needing a connection.", "La scansione offline confronta l'hash SHA-256 di ogni file con il database locale delle firme note, senza mai richiedere una connessione."),
                color = SentinelTextDim,
                fontSize = 12.sp
            )
        }

        item { SectionTitle(tr("Cloud verification (VirusTotal)", "Verifica cloud (VirusTotal)")) }
        item {
            Text(
                tr("Enter your personal VirusTotal API key to check the hash of a suspicious file. Without a key, SentinelAI stays fully offline.", "Inserisci la tua chiave API personale VirusTotal per verificare l'hash di un file sospetto. Senza chiave, SentinelAI resta esclusivamente offline."),
                color = SentinelTextDim,
                fontSize = 12.sp
            )
        }

        item {
            OutlinedTextField(
                value = keyInput,
                onValueChange = { keyInput = it },
                label = { Text(tr("VirusTotal API key", "Chiave API VirusTotal")) },
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = SentinelText,
                    unfocusedTextColor = SentinelText,
                    focusedBorderColor = SentinelTeal
                )
            )
        }
        item {
            Button(onClick = { viewModel.saveApiKey(keyInput) }) { Text(tr("Save", "Salva")) }
        }

        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.toggleable(
                    value = cloudState.cloudEnabled,
                    onValueChange = { viewModel.setCloudEnabled(it) }
                )
            ) {
                Checkbox(
                    checked = cloudState.cloudEnabled,
                    onCheckedChange = null,
                    colors = CheckboxDefaults.colors(checkedColor = SentinelTeal)
                )
                Text(tr("Enable cloud verification for suspicious files", "Abilita verifica cloud per i file sospetti"), color = SentinelText, fontSize = 13.sp)
            }
        }

        item {
            val statusText = if (cloudState.apiKey.isNotBlank() && cloudState.cloudEnabled)
                tr("☁ Cloud: configured and active", "☁ Cloud: configurato e attivo") else tr("○ Cloud: not configured — offline mode", "○ Cloud: non configurato — modalità offline")
            val color = if (cloudState.apiKey.isNotBlank() && cloudState.cloudEnabled) SentinelOk else SentinelTextDim
            Text(statusText, color = color, fontSize = 13.sp)
        }

        item {
            Button(onClick = {
                viewModel.testCloudLookup("275a021bbfb6489e54d471899f7db9d1663fc695ec2fe2a2c4538aabf651fd0f")
            }) { Text(tr("Check EICAR hash in the cloud", "Verifica hash EICAR nel cloud")) }
        }
        item {
            Text(cloudState.testResult, color = SentinelTextDim, fontSize = 12.sp)
        }
    }
}

// Parly — profilo: statistiche, livello, voce, obiettivo, chiave IA. © Roberto Di Flumeri
package com.parly.app.ui.schermate

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parly.app.dati.Accento
import com.parly.app.dominio.Abitudine
import com.parly.app.dominio.Livello
import com.parly.app.ui.Colori
import com.parly.app.ui.ParlyViewModel
import com.parly.app.ui.UiStato
import com.parly.app.ui.componenti.Copyright
import com.parly.app.ui.componenti.GraficoSettimana
import com.parly.app.ui.componenti.Scheda
import com.parly.app.ui.componenti.TitoloSezione
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun SchermataProfilo(stato: UiStato, vm: ParlyViewModel) {
    val imp = stato.impostazioni
    var nome by remember(imp.nome) { mutableStateOf(imp.nome) }
    var chiave by remember(imp.chiaveApi) { mutableStateOf(imp.chiaveApi) }
    var conferma by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Text("Profilo", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(top = 14.dp, bottom = 12.dp))

        // statistiche
        val totale = stato.diario.values.sum()
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Statistica("🔥 ${stato.serie}", "serie attuale", Modifier.weight(1f))
            Statistica("🏆 ${Abitudine.record(stato.diario)}", "record giorni", Modifier.weight(1f))
            Statistica("⏱ ${totale / 60}", "minuti totali", Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Scheda(Modifier.fillMaxWidth()) {
            Column {
                Text("Ultimi 7 giorni (minuti)", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 10.dp))
                GraficoSettimana(
                    Abitudine.settimana(stato.diario, stato.oggi).map { (g, m) ->
                        g.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ITALIAN).take(3) to m
                    },
                    imp.obiettivoMinuti,
                )
            }
        }

        TitoloSezione("Il tuo nome", Modifier.padding(top = 10.dp))
        OutlinedTextField(
            nome, { nome = it }, Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp),
            trailingIcon = {
                if (nome != imp.nome) TextButton(onClick = { vm.salvaImpostazioni(imp.copy(nome = nome)) }) { Text("Salva") }
            },
        )

        TitoloSezione("Livello", Modifier.padding(top = 10.dp))
        Livello.entries.forEach { l ->
            SceltaLivello(l, l == imp.livello) { vm.salvaImpostazioni(imp.copy(livello = l)) }
            Spacer(Modifier.height(8.dp))
        }

        TitoloSezione("Voce del robot", Modifier.padding(top = 6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Accento.entries.forEach { a ->
                Chip(a.etichetta, a == imp.accento) { vm.salvaImpostazioni(imp.copy(accento = a)) }
            }
        }

        TitoloSezione("Obiettivo giornaliero", Modifier.padding(top = 10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(5, 10, 15, 20).forEach { m ->
                Chip("$m min", m == imp.obiettivoMinuti) { vm.salvaImpostazioni(imp.copy(obiettivoMinuti = m)) }
            }
        }

        TitoloSezione("Promemoria", Modifier.padding(top = 10.dp))
        Scheda(Modifier.fillMaxWidth(), padding = 14.dp) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Ricordami di parlare", style = MaterialTheme.typography.titleMedium)
                        Text("Solo se non hai ancora raggiunto l'obiettivo", color = Colori.TestoSoft, fontSize = 13.sp)
                    }
                    Switch(imp.promemoria, { vm.salvaImpostazioni(imp.copy(promemoria = it)) })
                }
                if (imp.promemoria) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                        listOf(8, 13, 19, 21).forEach { h ->
                            Chip("%02d:00".format(h), h == imp.oraPromemoria) { vm.salvaImpostazioni(imp.copy(oraPromemoria = h)) }
                        }
                    }
                }
            }
        }

        TitoloSezione("Intelligenza artificiale", Modifier.padding(top = 10.dp))
        Text(
            if (imp.demo) "Stai usando Parly gratis (circa 3–4 sessioni al giorno, poi dialoghi preparati fino al giorno dopo). Vuoi usarlo senza limiti? Inserisci la tua chiave API di Anthropic (console.anthropic.com → API Keys)."
            else "Collegato a Claude (modello ${com.parly.app.dati.MotoreClaude.MODELLO}). La chiave resta solo su questo telefono.",
            color = Colori.TestoSoft, fontSize = 13.sp, modifier = Modifier.padding(bottom = 8.dp),
        )
        OutlinedTextField(
            chiave, { chiave = it.trim() }, Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp),
            placeholder = { Text("sk-ant-...") }, visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, autoCorrectEnabled = false),
            trailingIcon = {
                if (chiave != imp.chiaveApi) TextButton(onClick = { vm.salvaImpostazioni(imp.copy(chiaveApi = chiave)) }) { Text("Salva") }
            },
        )

        TextButton(onClick = { conferma = true }, modifier = Modifier.padding(top = 18.dp)) {
            Text("Cancella tutti i dati", color = Colori.Rosso, fontWeight = FontWeight.Bold)
        }
        Copyright()
    }

    if (conferma) {
        AlertDialog(
            onDismissRequest = { conferma = false },
            title = { Text("Cancellare tutto?") },
            text = { Text("Minuti, serie, parole, sessioni e chiave API verranno eliminati da questo telefono.") },
            confirmButton = { TextButton(onClick = { conferma = false; vm.cancellaTutto() }) { Text("Cancella", color = Colori.Rosso) } },
            dismissButton = { TextButton(onClick = { conferma = false }) { Text("Annulla") } },
        )
    }
}

@Composable
private fun Statistica(valore: String, etichetta: String, modifier: Modifier) {
    Scheda(modifier, padding = 12.dp) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(valore, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Colori.Testo)
            Text(etichetta, fontSize = 12.sp, color = Colori.TestoSoft)
        }
    }
}

@Composable
private fun Chip(testo: String, scelto: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = scelto, onClick = onClick, label = { Text(testo, fontWeight = FontWeight.Bold) },
        shape = RoundedCornerShape(14.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = Colori.Blu, selectedLabelColor = Color.White, containerColor = Color.White,
        ),
    )
}

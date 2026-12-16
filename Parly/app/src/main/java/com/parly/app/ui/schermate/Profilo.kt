// Parly — profilo: statistiche, livello, voce, obiettivo, chiave IA. © Roberto Di Flumeri
package com.parly.app.ui.schermate

import com.parly.app.i18n.L10n
import com.parly.app.i18n.LanguageSwitch
import com.parly.app.i18n.tr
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
    var conferma by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Profile", "Profilo"), style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            LanguageSwitch(accent = Colori.Blu, onAccent = Color.White, textColor = Colori.Testo, background = Colori.Celeste)
        }

        // statistiche
        val totale = stato.diario.values.sum()
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Statistica("🔥 ${stato.serie}", tr("current streak", "serie attuale"), Modifier.weight(1f))
            Statistica("🏆 ${Abitudine.record(stato.diario)}", tr("best streak", "record giorni"), Modifier.weight(1f))
            Statistica("⏱ ${totale / 60}", tr("total minutes", "minuti totali"), Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Scheda(Modifier.fillMaxWidth()) {
            Column {
                Text(tr("Last 7 days (minutes)", "Ultimi 7 giorni (minuti)"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 10.dp))
                GraficoSettimana(
                    Abitudine.settimana(stato.diario, stato.oggi).map { (g, m) ->
                        g.dayOfWeek.getDisplayName(TextStyle.SHORT, if (L10n.isIt) Locale.ITALIAN else Locale.ENGLISH).take(3) to m
                    },
                    imp.obiettivoMinuti,
                )
            }
        }

        TitoloSezione(tr("Your name", "Il tuo nome"), Modifier.padding(top = 10.dp))
        OutlinedTextField(
            nome, { nome = it }, Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(16.dp),
            trailingIcon = {
                if (nome != imp.nome) TextButton(onClick = { vm.salvaImpostazioni(imp.copy(nome = nome)) }) { Text(tr("Save", "Salva")) }
            },
        )

        TitoloSezione(tr("Level", "Livello"), Modifier.padding(top = 10.dp))
        Livello.entries.forEach { l ->
            SceltaLivello(l, l == imp.livello) { vm.salvaImpostazioni(imp.copy(livello = l)) }
            Spacer(Modifier.height(8.dp))
        }

        TitoloSezione(tr("Robot voice", "Voce del robot"), Modifier.padding(top = 6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Accento.entries.forEach { a ->
                Chip(a.etichetta, a == imp.accento) { vm.salvaImpostazioni(imp.copy(accento = a)) }
            }
        }

        TitoloSezione(tr("Daily goal", "Obiettivo giornaliero"), Modifier.padding(top = 10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(5, 10, 15, 20).forEach { m ->
                Chip("$m min", m == imp.obiettivoMinuti) { vm.salvaImpostazioni(imp.copy(obiettivoMinuti = m)) }
            }
        }

        TitoloSezione(tr("Reminder", "Promemoria"), Modifier.padding(top = 10.dp))
        Scheda(Modifier.fillMaxWidth(), padding = 14.dp) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(tr("Remind me to talk", "Ricordami di parlare"), style = MaterialTheme.typography.titleMedium)
                        Text(tr("Only if you haven't reached your goal yet", "Solo se non hai ancora raggiunto l'obiettivo"), color = Colori.TestoSoft, fontSize = 13.sp)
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

        TitoloSezione(tr("Artificial intelligence", "Intelligenza artificiale"), Modifier.padding(top = 10.dp))
        Text(
            tr("Parly is free: the AI runs through the AIForge server, with no account or keys. Every day you get about 3–4 AI sessions; after that you continue with prepared dialogues until the next day.", "Parly è gratis: l'IA funziona tramite il server AIForge, senza account né chiavi. Ogni giorno hai circa 3–4 sessioni con l'IA; dopo continui con dialoghi preparati fino al giorno dopo."),
            color = Colori.TestoSoft, fontSize = 13.sp, modifier = Modifier.padding(bottom = 8.dp),
        )

        TextButton(onClick = { conferma = true }, modifier = Modifier.padding(top = 18.dp)) {
            Text(tr("Delete all data", "Cancella tutti i dati"), color = Colori.Rosso, fontWeight = FontWeight.Bold)
        }
        Copyright()
    }

    if (conferma) {
        AlertDialog(
            onDismissRequest = { conferma = false },
            title = { Text(tr("Delete everything?", "Cancellare tutto?")) },
            text = { Text(tr("Minutes, streaks, words and sessions will be deleted from this phone.", "Minuti, serie, parole e sessioni verranno eliminati da questo telefono.")) },
            confirmButton = { TextButton(onClick = { conferma = false; vm.cancellaTutto() }) { Text(tr("Delete", "Cancella"), color = Colori.Rosso) } },
            dismissButton = { TextButton(onClick = { conferma = false }) { Text(tr("Cancel", "Annulla")) } },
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

// Copyright © Roberto Di Flumeri
package com.scouttable.app.ui.generate

import com.scouttable.app.i18n.tr

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.scouttable.app.data.Sport
import com.scouttable.app.data.rememberPlayerRepository
import com.scouttable.app.ui.common.PasteListScreen
import com.scouttable.app.ui.review.playerChanges

@Composable
fun GenerateListScreen(sport: Sport, padding: PaddingValues) {
    val repository = rememberPlayerRepository()

    PasteListScreen(
        sport = sport,
        padding = padding,
        title = tr("Generate new list", "Genera nuova lista"),
        description = tr("Paste the players' links (one per line: ", "Incolla i link dei giocatori (uno per riga: ") +
            (if (sport == Sport.BASKET_REGIONALE) tr("the playbasket.it player page", "la scheda giocatore di playbasket.it") else tr("Wikipedia or FBref for football, Proballers, Wikipedia, Wikipedia + Proballers or RealGM for basketball", "Wikipedia o FBref per il calcio, Proballers, Wikipedia, Wikipedia + Proballers o RealGM per il basket")) + "): " +
            tr("the app works out the player from the link ", "l'app ricava il giocatore dal link ") +
            tr("and automatically fetches year, best career, status, country and club crest. ", "e recupera automaticamente anno, carriera migliore, stato, nazione e stemma del club. ") +
            tr("Players found are added to the ${sport.label} list; if a player is already there ", "I giocatori trovati si aggiungono alla lista di ${sport.label}; se un giocatore è già presente ") +
            tr("(same name and country) they are updated instead of duplicated.", "(stesso nome e nazione) viene aggiornato invece di duplicarlo."),
        buttonLabel = tr("Generate list", "Genera lista"),
        onFound = { rows -> if (rows.isNotEmpty()) repository.generateList(sport, rows) },
        findExisting = { row -> repository.findExisting(sport, row) },
        previewChanges = { row ->
            val (existing, updated) = repository.previewUpdate(sport, row)
            existing?.let { playerChanges(it, updated, sport) }.orEmpty()
        },
        // Stemma che verrebbe salvato (rete, stemma già salvato o preso da un altro giocatore
        // dello stesso club): se non c'è, la schermata chiede di caricarlo prima di salvare.
        resolvedLogo = { row -> repository.previewUpdate(sport, row).second.logoPath },
        footer = { GenerateFromImage(sport) },
    )
}

/**
 * "Genera da immagine": un nuovo giocatore con le statistiche lette da un'immagine (screenshot di
 * una tabella di carriera, scheda di un sito…). Si apre il dialogo di inserimento con il selettore
 * dell'immagine già aperto: l'OCR riempie le statistiche, l'utente controlla, scrive il nome e salva.
 */
@Composable
private fun GenerateFromImage(sport: Sport) {
    var open by remember { mutableStateOf(false) }
    if (open) {
        com.scouttable.app.ui.common.EditPlayerDialog(sport = sport, player = null, onDismiss = { open = false }, scanImageOnOpen = true)
    
    }
    Column(modifier = Modifier.fillMaxWidth().padding(top = 32.dp)) {
        HorizontalDivider()
        Text(tr("Generate from image", "Genera da immagine"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
        Text(
            tr("Upload a screenshot or photo with statistics (career table, a site's page, box score): ", "Carica uno screenshot o una foto con le statistiche (tabella di carriera, scheda di un sito, tabellino): ") +
                tr("the app reads the text on the device and fills in the ${sport.label} statistics. Check the numbers, ", "l'app legge il testo sul dispositivo e riempie le statistiche di ${sport.label}. Controlla i numeri, ") +
                tr("add the name and save. The same button is also in each player's edit screen.", "aggiungi il nome e salva. Lo stesso pulsante c'è anche nella modifica di ogni giocatore."),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
        )
        Button(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) { Text(tr("New player from image", "Nuovo giocatore da immagine")) }
    }
}

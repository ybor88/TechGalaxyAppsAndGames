// Copyright © Roberto Di Flumeri
package com.scouttable.app.ui.generate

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

    if (sport.isAthlete) {
        val word = com.scouttable.app.data.athlete.AthleteScoring.athleteWord(sport, plural = true)
        PasteListScreen(
            sport = sport,
            padding = padding,
            title = "Genera nuova lista",
            description = "Incolla i link Wikipedia dei $word (uno per riga" +
                (when {
                    sport.isCombat -> "; it.wikipedia.org, oppure en.wikipedia.org per chi non ha la voce italiana"
                    sport == Sport.HOCKEY -> "; it.wikipedia.org e/o en.wikipedia.org sulla stessa riga, separati da \" | \": vengono memorizzati entrambi"
                    sport == Sport.BASEBALL -> "; it.wikipedia.org o en.wikipedia.org"
                    else -> "; it.wikipedia.org"
                }) +
                "): l'app legge dalla scheda " +
                when (sport) {
                    Sport.WRESTLING -> "(o da cagematch.net) incontri totali, vittorie, sconfitte, pareggi, anni di attività, sesso, "
                    Sport.PUGILATO, Sport.MMA, Sport.KICKBOXING, Sport.SUMO ->
                        "disciplina, incontri disputati, vittorie e sconfitte (con i KO), pareggi, titoli, categoria, sesso, "
                    Sport.MOTOGP -> "le sole statistiche del Motomondiale (mondiali, gare, vittorie, podi, punti, pole, giri veloci), "
                    Sport.FOOTBALL -> "ruolo, squadre e stagioni, Super Bowl, Pro Bowl, All-Pro, MVP e (dalla voce inglese) yard, " +
                        "touchdown, tackle, sack e intercetti, "
                    Sport.RUGBY -> "ruolo, presenze e punti nei club e in Nazionale, squadra principale, "
                    Sport.HOCKEY -> "ruolo, partite, gol e assist nei club e in Nazionale, titoli, squadra principale, "
                    Sport.BASEBALL -> "ruolo, squadre e stagioni, fuoricampo, RBI, valide, vittorie e strikeout, All-Star, World Series, "
                    Sport.CALCIO_A_5, Sport.BEACH_SOCCER -> "ruolo, presenze e gol nei club e in Nazionale, titoli, squadra principale, "
                    Sport.BASKET_3X3 -> "ruolo, presenze e punti nelle squadre e in Nazionale, titoli, squadra principale, "
                    Sport.PALLAVOLO -> "ruolo, squadre e stagioni, presenze in Nazionale, titoli, squadra principale, "
                    Sport.CICLISMO -> "squadre e stagioni, vittorie, tappe e Grandi Giri vinti, classiche monumento, mondiali, "
                    else -> "le sole statistiche di Formula 1 (mondiali, GP disputati e vinti, podi, punti, pole, giri veloci, scuderia), "
                } +
                "anno di nascita, nazione e foto. Se un atleta è già in lista viene aggiornato, mostrandoti prima cosa cambia. " +
                "Le statistiche che Wikipedia non riporta puoi leggerle da un'immagine (\"Genera da immagine\" qui sotto).",
            buttonLabel = "Genera lista",
            onFound = { rows -> if (rows.isNotEmpty()) repository.generateList(sport, rows) },
            findExisting = { row -> repository.findExisting(sport, row) },
            previewChanges = { row ->
                val (existing, updated) = repository.previewUpdate(sport, row)
                existing?.let { playerChanges(it, updated, sport) }.orEmpty()
            },
            // Nessuna richiesta di stemma: per gli atleti l'immagine è la foto della voce.
            resolvedLogo = null,
            footer = { GenerateFromImage(sport) },
        )
        return
    }
    PasteListScreen(
        sport = sport,
        padding = padding,
        title = "Genera nuova lista",
        description = "Incolla i link dei giocatori (uno per riga: " +
            (if (sport == Sport.BASKET_REGIONALE) "la scheda giocatore di playbasket.it" else "Wikipedia o FBref per il calcio, Proballers, Wikipedia, Wikipedia + Proballers o RealGM per il basket") + "): " +
            "l'app ricava il giocatore dal link " +
            "e recupera automaticamente anno, carriera migliore, stato, nazione e stemma del club. " +
            "I giocatori trovati si aggiungono alla lista di ${sport.label}; se un giocatore è già presente " +
            "(stesso nome e nazione) viene aggiornato invece di duplicarlo.",
        buttonLabel = "Genera lista",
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
        if (sport.isAthlete) {
            com.scouttable.app.ui.athlete.AthleteEditDialog(sport = sport, player = null, onDismiss = { open = false }, scanImageOnOpen = true)
        } else {
            com.scouttable.app.ui.common.EditPlayerDialog(sport = sport, player = null, onDismiss = { open = false }, scanImageOnOpen = true)
        }
    }
    Column(modifier = Modifier.fillMaxWidth().padding(top = 32.dp)) {
        HorizontalDivider()
        Text("Genera da immagine", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
        Text(
            "Carica uno screenshot o una foto con le statistiche (tabella di carriera, scheda di un sito, tabellino): " +
                "l'app legge il testo sul dispositivo e riempie le statistiche di ${sport.label}. Controlla i numeri, " +
                "aggiungi il nome e salva. Lo stesso pulsante c'è anche nella modifica di ogni giocatore.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
        )
        Button(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) { Text("Nuovo giocatore da immagine") }
    }
}

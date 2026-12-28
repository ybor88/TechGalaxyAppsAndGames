// Copyright © Roberto Di Flumeri
package com.scouttable.app.ui.common

import com.scouttable.app.i18n.tr

import com.scouttable.app.data.Sport
import com.scouttable.app.data.importexport.PlayerImportRow

/**
 * Tra i giocatori appena trovati, elenca quelli con dati automatici incompleti (statistiche di
 * carriera, nazionalità o ruolo mancanti): capita spesso nel basket quando l'infobox Wikipedia del
 * giocatore non riporta i totali di carriera (comune per giocatori europei più datati, es. Dino
 * Meneghin, Carlton Myers) — in quel caso l'unica fonte più precisa è incollare l'URL Proballers
 * del giocatore (in "Modifica giocatore", o rilanciando la ricerca con "Nome | URL").
 */
fun incompleteDataNote(rows: List<PlayerImportRow>, sport: Sport): String? {
    val entries = rows.mapNotNull { row ->
        val gaps = mutableListOf<String>()
        val noStats = row.presenze == 0 && row.punteggio == 0 && (sport == Sport.CALCIO || row.assist == 0)
        if (noStats) gaps += tr("statistics", "statistiche")
        if (row.nazione.isBlank()) gaps += tr("nationality", "nazionalità")
        if (row.ruolo.isBlank()) gaps += tr("position", "ruolo")
        if (gaps.isEmpty()) null else tr("${row.nome} (missing: ${gaps.joinToString(", ")})", "${row.nome} (manca: ${gaps.joinToString(", ")})")
    }
    if (entries.isEmpty()) return null

    val suggestion = if (sport.isBasket) {
        tr(" For the missing statistics paste the player's Proballers URL, or failing that their ", " Per le statistiche mancanti incolla l'URL Proballers del giocatore, o in mancanza la sua voce ") +
            tr("Wikipedia article (in \"Edit player\", or by running the search again with that link).", "Wikipedia (in \"Modifica giocatore\", o rilanciando la ricerca con quel link).")
    } else ""
    return tr("Incomplete data (automatic sources without this information):\n${entries.joinToString("\n")}.$suggestion", "Dati incompleti (fonti automatiche senza queste informazioni):\n${entries.joinToString("\n")}.$suggestion")
}

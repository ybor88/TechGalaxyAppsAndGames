// Copyright © Roberto Di Flumeri
package com.scouttable.app.ui.common

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.scouttable.app.data.lookup.AppContext
import com.scouttable.app.data.lookup.ClubNames
import java.text.Normalizer

/**
 * Paese di una squadra, per la bandierina accanto al nome. La tabella è l'asset avatar/club.txt, la stessa della web app
 * (dati Wikidata, CC0): prima si cerca il nome intero ("Barcelona SC" è dell'Ecuador), poi quello senza sigle societarie
 * ("FC Barcelona" → "barcelona"). Un nome ambiguo ("Nacional", "Racing") o sconosciuto non ha nessuna bandiera.
 */
object PaeseClub {
    private class Tabella(val calcio: Map<String, String>, val basket: Map<String, String>)

    // Stato di Compose: quando la tabella è pronta le schermate aperte si aggiornano da sole.
    private var tabella by mutableStateOf<Tabella?>(null)
    private var avviata = false

    private val segni = Regex("\\p{Mn}+")
    private val altro = Regex("[^a-z0-9]+")
    private val anno = Regex("(1[89]|20)\\d\\d")
    private val lettere = mapOf('ø' to "o", 'ł' to "l", 'ß' to "ss", 'đ' to "d", 'ı' to "i", 'æ' to "ae", 'œ' to "oe", 'ð' to "d", 'þ' to "th")
    private val sigle = ("fc cf ac afc sc ssc as ss us cd ud sd rc rcd sv vfb vfl bc bk kk sk fk nk hk cb cp ca ad ec se club clube calcio " +
        "football futbol futebol fussball basketball basket basquet baloncesto pallacanestro de the e women femminile w").split(' ').toSet()

    private fun chiave(s: String): String {
        val piano = buildString { for (c in s.lowercase(java.util.Locale.ROOT)) append(lettere[c] ?: c) }
        return Normalizer.normalize(piano, Normalizer.Form.NFD).replace(segni, "").replace(altro, " ").trim()
    }

    private fun corta(k: String) = k.split(' ').filter { it !in sigle && !anno.matches(it) }.joinToString(" ").ifBlank { k }

    fun leggi(righe: Sequence<String>) {
        val calcio = HashMap<String, String>(24000)
        val basket = HashMap<String, String>(6000)
        for (r in righe) {
            val i = r.indexOf(':')
            if (r.startsWith("#") || i < 2) continue
            val mappa = if (r[0] == 'B') basket else calcio
            val codice = r.substring(1, i).takeIf { it != "-" }.orEmpty()
            r.substring(i + 1).trim().split('|').forEach { mappa[it] = codice }
        }
        tabella = Tabella(calcio, basket)
    }

    /** Legge la tabella fuori dal thread della schermata; chiamata all'avvio dell'app. */
    fun carica() {
        if (avviata) return
        avviata = true
        kotlin.concurrent.thread(name = "paese-club", priority = Thread.MIN_PRIORITY) {
            runCatching { AppContext.contextOrNull!!.assets.open("avatar/club.txt").bufferedReader().useLines { leggi(it) } }
        }
    }

    /** Codice ISO del Paese della squadra, vuoto se non è certo. */
    fun codice(club: String, basket: Boolean): String {
        val t = tabella ?: return ""
        val k = chiave(ClubNames.clean(club)).ifBlank { return "" }
        val m = if (basket) t.basket else t.calcio
        return m["=$k"] ?: m[corta(k)].orEmpty()
    }

    /** "🇮🇹 Milan": il nome della squadra con la bandiera davanti, o solo il nome se il Paese non è certo. */
    fun conBandiera(club: String, basket: Boolean): String {
        val c = codice(club, basket)
        return if (c.isEmpty()) club else flagFromCode(c) + " " + club
    }
}

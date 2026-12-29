// Copyright © Roberto Di Flumeri
package com.scouttable.app.data.importexport

import com.scouttable.app.data.Player
import com.scouttable.app.data.Sport
import com.scouttable.app.i18n.tr
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Esporta l'intera lista di uno sport in CSV (pulsante "Esporta CSV" in "Mostra lista").
 * Separatore ";" e BOM UTF-8: Excel in italiano apre il file direttamente in colonne, con accenti
 * corretti. Le colonne seguono lo sport: punti/rimbalzi/% tiri nel basket, gol/gol subiti nel calcio.
 */
object PlayerCsvExport {

    const val MIME_TYPE = "text/csv"

    fun fileName(sport: Sport): String {
        val day = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())
        val name = when (sport) {
            Sport.BASKET -> "basket"
            Sport.BASKET_REGIONALE -> "basket_regionale"
            Sport.CALCIO -> "calcio"
        }
        return "scouttable_${name}_$day.csv"
    }

    private class Col(val header: String, val value: (Player) -> Any?)

    private fun columns(sport: Sport): List<Col> {
        val basket = sport.isBasket
        fun yesNo(b: Boolean) = if (b) tr("yes", "sì") else tr("no", "no")
        return buildList {
            add(Col(tr("Name", "Nome")) { it.nome })
            add(Col(tr("Year", "Anno")) { it.anno.takeIf { a -> a != 0 } })
            add(Col(tr("Country", "Nazione")) { it.nazione })
            add(Col(tr("Position", "Ruolo")) { it.ruolo })
            add(Col(tr("Status", "Stato")) { it.stato })
            add(Col(tr("Women's", "Femminile")) { yesNo(it.femminile) })
            add(Col(tr("Best career", "Carriera migliore")) { it.carrieraMigliore })
            add(Col(tr("Competition", "Competizione")) { it.competizione })
            add(Col(tr("Appearances", "Presenze")) { it.presenze })
            add(Col(if (basket) tr("Points", "Punti") else tr("Goals", "Gol")) { it.punteggio })
            add(Col("Assist") { it.assist })
            if (basket) {
                add(Col(tr("Rebounds", "Rimbalzi")) { it.rimbalzi })
                add(Col(tr("Steals", "Palle recuperate")) { it.palleRecuperate })
                add(Col(tr("2-pt %", "% tiri da 2")) { it.percentualeTiriDaDue })
                add(Col(tr("3-pt %", "% tiri da 3")) { it.percentualeTiriDaTre })
                add(Col(tr("Average Eff", "Eff medio")) { it.effMedio })
                add(Col("College") { it.college })
            } else {
                add(Col(tr("Goals conceded", "Gol subiti")) { it.golSubiti })
                add(Col("Tackle") { it.tackle })
                add(Col(tr("Goals prevented", "Gol evitati")) { it.golEvitati })
            }
            add(Col(tr("Career minutes", "Minuti carriera")) { it.minutiCarriera })
            add(Col(tr("National team caps", "Presenze Nazionale")) { it.presenzeNazionale })
            add(Col(if (basket) tr("National team points", "Punti Nazionale") else tr("National team goals", "Gol Nazionale")) { it.punteggioNazionale })
            add(Col(tr("National team assists", "Assist Nazionale")) { it.assistNazionale })
            if (basket) {
                add(Col(tr("National team rebounds", "Rimbalzi Nazionale")) { it.rimbalziNazionale })
            } else {
                add(Col(tr("National team goals conceded", "Gol subiti Nazionale")) { it.golSubitiNazionale })
            }
            add(Col(tr("Second club", "Secondo club")) { it.secondLogoClub })
            add(Col(tr("Youth clubs", "Giovanili")) { it.giovanili })
            add(Col(tr("Seen live", "Visionato")) { yesNo(it.visionato) })
            add(Col(tr("Seen on video", "Visionato in video")) { yesNo(it.visionatoVideo) })
            add(Col(tr("Star", "Stella")) { yesNo(it.star) })
            add(Col("Scouting") { yesNo(it.scouting) })
            add(Col(tr("Source link", "Link fonte")) { it.proballersUrl })
        }
    }

    private fun cell(v: Any?): String {
        val s = (v ?: "").toString().replace("\r", " ").replace("\n", " ").trim()
        // Testo che Excel scambierebbe per una formula: apostrofo davanti, come fa Excel stesso.
        val safe = if (s.isNotEmpty() && s[0] in "=+-@" && s.toDoubleOrNull() == null) "'$s" else s
        return if (safe.any { it == ';' || it == '"' || it == ',' }) "\"" + safe.replace("\"", "\"\"") + "\"" else safe
    }

    /** Il testo CSV (con BOM) di tutti i [players] dello [sport], in ordine di nome. */
    fun build(sport: Sport, players: List<Player>): String {
        val cols = columns(sport)
        val sb = StringBuilder("﻿")
        sb.append(cols.joinToString(";") { cell(it.header) }).append("\r\n")
        players.sortedBy { it.nome.lowercase() }.forEach { p ->
            sb.append(cols.joinToString(";") { cell(it.value(p)) }).append("\r\n")
        }
        return sb.toString()
    }
}

// Copyright © Roberto Di Flumeri
package com.scouttable.app.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Card tolte dalla schermata iniziale (es. chi segue solo il basket toglie Calcio). È solo una scelta
 * di visualizzazione salvata sul telefono: giocatori, allenatori e statistiche restano nel database e
 * ricompaiono quando la card viene ripristinata. Per gli sport nascosti non partono notifiche.
 */
object HiddenSports {
    private const val PREFS = "scouttable_cards"
    private const val KEY = "hidden"

    var hidden by mutableStateOf(emptySet<Sport>())
        private set

    fun init(context: Context) {
        hidden = parse(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null))
    }

    fun hide(context: Context, sport: Sport) = save(context, hidden + sport)

    fun restore(context: Context, sport: Sport) = save(context, hidden - sport)

    private fun save(context: Context, value: Set<Sport>) {
        hidden = value
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, format(value)).apply()
    }

    internal fun format(value: Set<Sport>): String = value.joinToString(",") { it.name }

    /** I nomi sconosciuti (es. sport tolto in una versione futura) vengono ignorati. */
    internal fun parse(text: String?): Set<Sport> =
        text.orEmpty().split(',').mapNotNull { name -> Sport.entries.firstOrNull { it.name == name.trim() } }.toSet()
}

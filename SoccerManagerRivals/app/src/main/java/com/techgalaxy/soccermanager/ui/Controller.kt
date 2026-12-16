// Copyright © Roberto Di Flumeri
package com.techgalaxy.soccermanager.ui

import com.techgalaxy.soccermanager.i18n.tr
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.techgalaxy.soccermanager.data.Career
import com.techgalaxy.soccermanager.data.Store
import com.techgalaxy.soccermanager.game.Game
import com.techgalaxy.soccermanager.game.Outcome
import java.time.LocalDate
import java.time.temporal.IsoFields

enum class Tab(private val labelEn: String, private val labelIt: String, val icon: String) {
    HOME("Home", "Home", "🏠"), SQUAD("Team", "Squadra", "👕"), TACTICS("Tactics", "Tattiche", "📋"), TABLES("Tables", "Classifiche", "🏆"), MORE("More", "Altro", "☰");

    val label: String get() = tr(labelEn, labelIt)
}

enum class Page { MAIN, MARKET, TRAINING, MATCH, RIVALS, EVENTS, MISSIONS, HOWTO, PLAYER }

/** Stato dell'app: la carriera è mutabile, `tick` forza il ridisegno dopo ogni modifica. */
class Controller(private val store: Store) {
    var career by mutableStateOf<Career?>(store.load())
        private set
    var tick by mutableIntStateOf(0)
        private set
    var tab by mutableStateOf(Tab.HOME)
    var page by mutableStateOf(Page.MAIN)
    var outcome by mutableStateOf<Outcome?>(null)
    var selectedPlayer by mutableStateOf(-1)
    var toast by mutableStateOf<String?>(null)

    init { career?.let { refreshDay(it) } }

    fun today(): String = LocalDate.now().toString()
    private fun week(): String = LocalDate.now().let { "${it.get(IsoFields.WEEK_BASED_YEAR)}-W${it.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)}" }

    fun refreshDay(c: Career) {
        Game.dailyReset(c, today(), week())
        store.save(c)
    }

    fun create(name: String, short: String, primary: Long, secondary: Long, badge: Int) {
        val c = Game.newCareer(name, short, primary, secondary, badge)
        Game.dailyReset(c, today(), week())
        store.save(c)
        tab = Tab.HOME; page = Page.MAIN
        career = c
        tick++
    }

    /** Esegue un'azione sulla carriera, salva e ridisegna. */
    fun <T> act(block: (Career) -> T): T? {
        val c = career ?: return null
        val r = block(c)
        store.save(c)
        tick++
        return r
    }

    fun message(text: String?) { if (text != null) toast = text }

    fun showMatch(o: Outcome?) {
        if (o == null) return
        outcome = o
        page = Page.MATCH
    }

    fun reset() {
        store.delete()
        career = null
        outcome = null
        page = Page.MAIN
        tab = Tab.HOME
        tick++
    }

    fun back(): Boolean = when {
        page == Page.PLAYER -> { page = Page.MAIN; true }
        page != Page.MAIN -> { page = Page.MAIN; true }
        tab != Tab.HOME -> { tab = Tab.HOME; true }
        else -> false
    }
}

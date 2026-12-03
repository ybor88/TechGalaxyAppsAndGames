// Copyright © Roberto Di Flumeri
package com.techgalaxy.tilefusion.data

import android.content.Context
import com.techgalaxy.tilefusion.game.GameState
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/** Un punteggio in classifica. */
data class ScoreEntry(val score: Long, val maxTile: Long, val date: String, val daily: Boolean)

/**
 * Tutto resta sul telefono (il gioco funziona offline): record, classifica dei 10 migliori
 * punteggi, partita in corso, sfide del giorno vinte e aiuti extra guadagnati.
 */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("tile_fusion", Context.MODE_PRIVATE)

    var best: Long
        get() = prefs.getLong("best", 0)
        private set(v) = prefs.edit().putLong("best", v).apply()

    /** Aiuti extra (per tipo) vinti con le sfide del giorno: si aggiungono alla partita successiva. */
    var bonus: Int
        get() = prefs.getInt("bonus", 0)
        set(v) = prefs.edit().putInt("bonus", v).apply()

    fun saveGame(state: GameState?) {
        val key = if (state?.daily == true) "game_daily" else "game_classic"
        if (state == null) return
        prefs.edit().putString(key, toJson(state).toString()).apply()
    }

    fun clearGame(daily: Boolean) = prefs.edit().remove(if (daily) "game_daily" else "game_classic").apply()

    fun loadGame(daily: Boolean): GameState? = runCatching {
        val raw = prefs.getString(if (daily) "game_daily" else "game_classic", null) ?: return null
        val state = fromJson(JSONObject(raw))
        // La sfida salvata vale solo per il giorno in cui è iniziata.
        if (daily && state.seed != todaySeed()) null else state
    }.getOrNull()

    fun leaderboard(): List<ScoreEntry> = runCatching {
        val arr = JSONArray(prefs.getString("leaderboard", "[]"))
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            ScoreEntry(o.getLong("score"), o.getLong("max"), o.getString("date"), o.optBoolean("daily"))
        }
    }.getOrDefault(emptyList())

    /** Registra il punteggio di fine partita. Restituisce la posizione in classifica (1..10) o 0. */
    fun addScore(state: GameState): Int {
        if (state.score <= 0) return 0
        if (state.score > best) best = state.score
        val entry = ScoreEntry(state.score, state.maxTile, LocalDate.now().toString(), state.daily)
        val list = (leaderboard() + entry).sortedByDescending { it.score }.take(10)
        val arr = JSONArray()
        list.forEach {
            arr.put(JSONObject().put("score", it.score).put("max", it.maxTile).put("date", it.date).put("daily", it.daily))
        }
        prefs.edit().putString("leaderboard", arr.toString()).apply()
        return list.indexOf(entry) + 1
    }

    /** Aggiorna il record durante la partita (il riquadro "Migliore" sale insieme al punteggio). */
    fun updateBest(score: Long) {
        if (score > best) best = score
    }

    fun dailyDone(): Boolean = prefs.getString("daily_done", "") == LocalDate.now().toString()

    /** Sfida vinta oggi: +1 aiuto di ogni tipo per la prossima partita e serie di giorni consecutivi. */
    fun completeDaily() {
        if (dailyDone()) return
        val today = LocalDate.now()
        val last = prefs.getString("daily_done", "")
        val streak = if (last == today.minusDays(1).toString()) dailyStreak() + 1 else 1
        prefs.edit().putString("daily_done", today.toString()).putInt("streak", streak).apply()
        bonus += 1
    }

    fun dailyStreak(): Int {
        val last = prefs.getString("daily_done", "") ?: ""
        val today = LocalDate.now()
        return if (last == today.toString() || last == today.minusDays(1).toString()) prefs.getInt("streak", 0) else 0
    }

    companion object {
        fun todaySeed(): Long = LocalDate.now().let { it.year * 10_000L + it.monthValue * 100 + it.dayOfMonth }

        /** Tile da raggiungere oggi: cambia con il giorno della settimana. */
        fun todayTarget(): Long = listOf(256L, 512L, 1024L, 512L, 256L, 1024L, 2048L)[LocalDate.now().dayOfWeek.value - 1]

        private fun toJson(s: GameState) = JSONObject()
            .put("cells", JSONArray(s.cells))
            .put("score", s.score).put("moves", s.moves).put("seed", s.seed)
            .put("bombs", s.bombs).put("shuffles", s.shuffles).put("hammers", s.hammers)
            .put("daily", s.daily).put("target", s.target).put("reached", s.targetReached)

        private fun fromJson(o: JSONObject): GameState {
            val arr = o.getJSONArray("cells")
            return GameState(
                cells = (0 until arr.length()).map { arr.getLong(it) },
                score = o.getLong("score"), moves = o.getInt("moves"), seed = o.getLong("seed"),
                bombs = o.getInt("bombs"), shuffles = o.getInt("shuffles"), hammers = o.getInt("hammers"),
                daily = o.getBoolean("daily"), target = o.getLong("target"), targetReached = o.getBoolean("reached"),
            )
        }
    }
}

// Copyright © Roberto Di Flumeri
package com.scouttable.app.data

import android.content.Context
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.reviewDataStore by preferencesDataStore(name = "scouttable_review_prefs")

/** Traccia quando è stato eseguito l'ultimo controllo delle revisioni, per sport. */
class ReviewPrefs(private val context: Context) {

    private fun keyFor(sport: Sport) = longPreferencesKey("last_review_${sport.name}")

    suspend fun lastRunMillis(sport: Sport): Long =
        context.reviewDataStore.data.first()[keyFor(sport)] ?: 0L

    suspend fun markRunNow(sport: Sport) {
        context.reviewDataStore.edit { it[keyFor(sport)] = System.currentTimeMillis() }
    }

    /** Ultimo controllo delle revisioni degli allenatori di [sport] (0 se mai): la notifica
     *  segnala solo chi è scaduto dopo quel momento, non ogni giorno gli stessi. */
    suspend fun lastCoachCheckMillis(sport: Sport): Long =
        context.reviewDataStore.data.first()[longPreferencesKey("last_coach_review_${sport.name}")] ?: 0L

    suspend fun markCoachCheck(sport: Sport, at: Long) {
        context.reviewDataStore.edit { it[longPreferencesKey("last_coach_review_${sport.name}")] = at }
    }

    /** Anno dell'ultimo avviso di fine stagione mandato per [key] ("BASKET"/"CALCIO"), 0 se mai. */
    suspend fun seasonEndNotifiedYear(key: String): Long =
        context.reviewDataStore.data.first()[longPreferencesKey("season_end_$key")] ?: 0L

    suspend fun markSeasonEndNotified(key: String, year: Int) {
        context.reviewDataStore.edit { it[longPreferencesKey("season_end_$key")] = year.toLong() }
    }

    companion object {
        const val REVIEW_INTERVAL_MILLIS = 30L * 24 * 60 * 60 * 1000 // 30 giorni

        /** Giocatori al massimo in "Revisione" contemporaneamente, per sport: gli altri già
         *  scaduti aspettano in coda ed entrano man mano che questi vengono revisionati. */
        const val REVIEW_BATCH_SIZE = 10

        /** Dopo questi giorni in Revisione senza aggiornamento il giocatore cede il posto a chi aspetta. */
        const val REVIEW_TURN_MILLIS = 7L * 24 * 60 * 60 * 1000 // 7 giorni

        /**
         * Da quando [player] può essere segnalato per revisione (vedi [PlayerDao.flagActiveForReview]):
         * 30 giorni dopo la sua ultima revisione, subito se non è mai stato revisionato. Con la coda
         * a blocchi ([REVIEW_BATCH_SIZE]) può entrare in Revisione anche qualche giorno dopo.
         * Null se è "Ritirato" (non verrà mai segnalato) o se è già in attesa di revisione.
         */
        fun nextReviewAt(player: Player, now: Long = System.currentTimeMillis()): Long? {
            if (player.stato !in PlayerStatus.inReview) return null
            if (player.needsReview) return null
            return if (player.lastReviewedAt == 0L) now else player.lastReviewedAt + REVIEW_INTERVAL_MILLIS
        }
    }
}

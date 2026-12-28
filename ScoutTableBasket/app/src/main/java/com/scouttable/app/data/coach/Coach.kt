// Copyright © Roberto Di Flumeri
package com.scouttable.app.data.coach

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import com.scouttable.app.data.Sport
import kotlinx.coroutines.flow.Flow

/**
 * Scheda di un allenatore (calcio e basket): partite allenate, vinte, pareggiate (solo calcio) e
 * perse in carriera, lette da Wikipedia (vedi [CoachStats]). [dettaglio] tiene il bilancio per
 * squadra o competizione, una riga per voce: "etichetta|G|V|N|P".
 */
@Entity(tableName = "coaches")
data class Coach(
    @PrimaryKey val id: String,
    val sport: Sport,
    val nome: String,
    val anno: Int = 0,
    val nazione: String = "",
    val squadra: String = "",
    val fotoUrl: String? = null,
    val partite: Int = 0,
    val vinte: Int = 0,
    val pareggiate: Int = 0,
    val perse: Int = 0,
    val dettaglio: String = "",
    val sourceUrl: String = "",
    val updatedAt: Long = 0,
) {
    /** Percentuale di vittorie sulle partite allenate (0 se nessuna partita). */
    val percentualeVinte: Double get() = if (partite > 0) vinte * 100.0 / partite else 0.0
    val percentualePerse: Double get() = if (partite > 0) perse * 100.0 / partite else 0.0
    val percentualePareggi: Double get() = if (partite > 0) pareggiate * 100.0 / partite else 0.0

    val righeDettaglio: List<CoachRecord> get() = CoachRecord.decode(dettaglio)

    /** Quando la scheda va revisionata (riletta da Wikipedia): [REVIEW_INTERVAL_MILLIS] dopo
     *  l'ultima lettura ([updatedAt]), subito se non è mai stata letta. */
    val nextReviewAt: Long get() = if (updatedAt == 0L) 0L else updatedAt + REVIEW_INTERVAL_MILLIS

    fun isDueForReview(now: Long = System.currentTimeMillis()): Boolean = nextReviewAt <= now

    companion object {
        /** Ogni quanto rivedere il bilancio di un allenatore: 30 giorni, come i giocatori. */
        const val REVIEW_INTERVAL_MILLIS = 30L * 24 * 60 * 60 * 1000
    }
}

/** Bilancio di una squadra o di una competizione: partite, vinte, pareggiate, perse. */
data class CoachRecord(val label: String, val partite: Int, val vinte: Int, val pareggiate: Int, val perse: Int) {
    operator fun plus(o: CoachRecord) = CoachRecord(label, partite + o.partite, vinte + o.vinte, pareggiate + o.pareggiate, perse + o.perse)

    companion object {
        fun encode(list: List<CoachRecord>): String =
            list.joinToString("\n") { "${it.label.replace('|', '/').replace('\n', ' ')}|${it.partite}|${it.vinte}|${it.pareggiate}|${it.perse}" }

        fun decode(text: String): List<CoachRecord> = text.lines().mapNotNull { line ->
            val p = line.split('|')
            if (p.size < 5) null
            else CoachRecord(p[0], p[1].toIntOrNull() ?: 0, p[2].toIntOrNull() ?: 0, p[3].toIntOrNull() ?: 0, p[4].toIntOrNull() ?: 0)
        }
    }
}

@Dao
interface CoachDao {
    @Query("SELECT * FROM coaches WHERE sport = :sport ORDER BY nome ASC")
    fun observeBySport(sport: Sport): Flow<List<Coach>>

    @Query("SELECT * FROM coaches WHERE sport = :sport")
    suspend fun getAllBySport(sport: Sport): List<Coach>

    @Query("SELECT * FROM coaches WHERE sport = :sport AND (updatedAt = 0 OR updatedAt + :intervalMillis <= :now) ORDER BY nome ASC")
    suspend fun getDueForReview(sport: Sport, now: Long, intervalMillis: Long = Coach.REVIEW_INTERVAL_MILLIS): List<Coach>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(coach: Coach)

    @Query("DELETE FROM coaches WHERE id = :id")
    suspend fun deleteById(id: String)
}

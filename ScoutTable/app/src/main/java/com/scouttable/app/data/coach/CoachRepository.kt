// Copyright © Roberto Di Flumeri
package com.scouttable.app.data.coach

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.scouttable.app.data.PlayerDuplicates
import com.scouttable.app.data.ScoutTableDatabase
import com.scouttable.app.data.Sport
import kotlinx.coroutines.flow.Flow

class CoachRepository(private val dao: CoachDao) {

    fun observe(sport: Sport): Flow<List<Coach>> = dao.observeBySport(sport)

    /** Allenatore già in lista con la stessa voce Wikipedia o lo stesso nome (senza accenti). */
    suspend fun findExisting(sport: Sport, sourceUrl: String, nome: String): Coach? {
        val url = PlayerDuplicates.normalizeUrl(sourceUrl)
        val key = PlayerDuplicates.normalizeName(nome)
        return dao.getAllBySport(sport).firstOrNull {
            (url != null && PlayerDuplicates.normalizeUrl(it.sourceUrl) == url) ||
                (key.isNotEmpty() && PlayerDuplicates.normalizeName(it.nome) == key)
        }
    }

    /** Salva [coach]; se c'è già (stessa voce o stesso nome) lo aggiorna invece di duplicarlo.
     *  Restituisce la scheda com'era prima (null se è nuova), per mostrare cosa è cambiato. */
    suspend fun save(coach: Coach): Coach? {
        val existing = findExisting(coach.sport, coach.sourceUrl, coach.nome)
        dao.upsert(if (existing != null) coach.copy(id = existing.id) else coach)
        return existing
    }

    /** Stati USA salvati al posto della nazione ("Texas" -> "United States"): eseguita all'avvio. */
    suspend fun cleanCountries() = Sport.entries.forEach { sport ->
        dao.getAllBySport(sport).forEach { c ->
            val nazione = com.scouttable.app.data.lookup.normalizeBirthCountry(c.nazione)
            if (nazione != c.nazione) dao.upsert(c.copy(nazione = nazione))
        }
    }

    /** Allenatori la cui ultima lettura da Wikipedia risale ad almeno 30 giorni fa. */
    suspend fun dueForReview(sport: Sport, now: Long = System.currentTimeMillis()): List<Coach> =
        dao.getDueForReview(sport, now)

    suspend fun delete(id: String) = dao.deleteById(id)
}

fun buildCoachRepository(context: Context) = CoachRepository(ScoutTableDatabase.get(context).coachDao())

@Composable
fun rememberCoachRepository(): CoachRepository {
    val context = LocalContext.current.applicationContext
    return remember { buildCoachRepository(context) }
}

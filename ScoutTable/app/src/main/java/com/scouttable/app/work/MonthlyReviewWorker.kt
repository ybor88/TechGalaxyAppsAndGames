// Copyright © Roberto Di Flumeri
package com.scouttable.app.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.scouttable.app.data.HiddenSports
import com.scouttable.app.data.ReviewPrefs
import com.scouttable.app.data.Sport
import com.scouttable.app.data.buildRepository
import com.scouttable.app.data.coach.buildCoachRepository
import java.util.concurrent.TimeUnit

/**
 * Gira ogni giorno e segnala i giocatori attivi la cui ultima revisione risale ad almeno 30 giorni
 * fa: la scadenza è per giocatore, non un giro mensile globale, e a blocchi di al massimo
 * ReviewPrefs.REVIEW_BATCH_SIZE in coda alla volta (vedi PlayerRepository.flagDueForReview).
 * Se ne segnala di nuovi, manda una notifica con l'elenco (vedi [ReviewNotifier]); lo stesso per gli
 * allenatori di calcio e basket, la cui scheda va riletta da Wikipedia ogni 30 giorni. Controlla anche
 * la fine dell'anno sportivo (vedi [SeasonEndNotifier]).
 */
class MonthlyReviewWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val repository = buildRepository(applicationContext)
        val coaches = buildCoachRepository(applicationContext)
        val prefs = ReviewPrefs(applicationContext)
        val now = System.currentTimeMillis()
        // Card tolte dalla schermata iniziale: nessun controllo né notifica finché non si ripristinano.
        Sport.entries.filter { it !in HiddenSports.hidden }.forEach { sport ->
            // Allenatori: scadono 30 giorni dopo l'ultima lettura da Wikipedia. Si notifica solo se
            // qualcuno è scaduto dopo il controllo precedente, con l'elenco completo dei da rivedere.
            val dueCoaches = coaches.dueForReview(sport, now)
            val lastCheck = prefs.lastCoachCheckMillis(sport)
            if (dueCoaches.any { it.nextReviewAt > lastCheck }) {
                ReviewNotifier.notifyCoaches(applicationContext, sport, dueCoaches)
            }
            prefs.markCoachCheck(sport, now)
            // Notifica solo quando entrano giocatori nuovi (non ogni giorno finché la coda non si
            // svuota), ma con l'elenco completo di chi è ancora da revisionare.
            if (repository.flagDueForReview(sport) > 0) {
                ReviewNotifier.notify(applicationContext, sport, repository.getFlaggedForReview(sport))
            }
        }
        // Fine anno sportivo (calcio e basket): promemoria per Bacheca, Detentori e Game.
        SeasonEndNotifier.checkAndNotify(applicationContext, prefs)
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "monthly_review_check"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<MonthlyReviewWorker>(1, TimeUnit.DAYS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }
}

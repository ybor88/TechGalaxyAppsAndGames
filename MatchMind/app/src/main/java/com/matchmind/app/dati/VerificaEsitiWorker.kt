package com.matchmind.app.dati

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.matchmind.app.MatchMindApp
import java.util.concurrent.TimeUnit

/**
 * Controllo dei risultati ogni 15 minuti (il minimo concesso da Android), anche ad app chiusa: se hai bollette
 * aperte le verifica sui risultati reali e, appena una si chiude, arriva la notifica verde o rossa con il nuovo
 * saldo ([AvvisiEsito]). Senza bollette aperte non fa nessuna richiesta di rete.
 *
 * © Roberto Di Flumeri
 */
class VerificaEsitiWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val repo = (applicationContext as MatchMindApp).repository
        return try {
            if (repo.haBolletteAperte()) repo.verifica()
            Result.success()
        } catch (e: Exception) {
            Result.success() // riprova al prossimo giro tra 15 minuti
        }
    }

    companion object {
        private const val NOME = "verifica_esiti"

        fun programma(context: Context) {
            val richiesta = PeriodicWorkRequestBuilder<VerificaEsitiWorker>(15, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(NOME, ExistingPeriodicWorkPolicy.KEEP, richiesta)
        }
    }
}

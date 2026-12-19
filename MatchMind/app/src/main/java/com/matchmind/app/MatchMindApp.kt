package com.matchmind.app

import android.app.Application
import com.matchmind.app.dati.EspnClient
import com.matchmind.app.dati.Impostazioni
import com.matchmind.app.dati.MatchMindDb
import com.matchmind.app.dati.Repository

// Punto d'ingresso dell'applicazione: archivio, rete e preferenze. © Roberto Di Flumeri
class MatchMindApp : Application() {
    val db by lazy { MatchMindDb.crea(this) }
    val repository by lazy {
        Repository(db, EspnClient()) { chiuse, saldo -> com.matchmind.app.dati.AvvisiEsito.notifica(this, chiuse, saldo) }
    }
    val impostazioni by lazy { Impostazioni(this) }

    override fun onCreate() {
        super.onCreate()
        com.matchmind.app.i18n.L10n.init(this)
        // gli avvisi cashout non esistono più: via i loro canali di notifica dalle versioni precedenti
        getSystemService(android.app.NotificationManager::class.java)?.let { nm ->
            listOf("cashout", "monitoraggio").forEach { runCatching { nm.deleteNotificationChannel(it) } }
        }
        // il cervello che impara da tutte le partite, anche se non giochi
        com.matchmind.app.dati.MotoreEsperienzaWorker.programma(this)
        // esito delle tue bollette: notifica verde/rossa con il nuovo saldo appena finiscono le partite
        com.matchmind.app.dati.AvvisiEsito.creaCanale(this)
        com.matchmind.app.dati.VerificaEsitiWorker.programma(this)
    }
}

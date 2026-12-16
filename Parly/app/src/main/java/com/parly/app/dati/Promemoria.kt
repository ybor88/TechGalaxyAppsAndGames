// Parly — promemoria quotidiano per i 10 minuti di inglese. © Roberto Di Flumeri
package com.parly.app.dati

import com.parly.app.i18n.L10n
import com.parly.app.i18n.tr
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.parly.app.MainActivity
import com.parly.app.R
import com.parly.app.dominio.Abitudine
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

object Promemoria {
    private const val CANALE = "promemoria"

    fun aggiorna(context: Context, imp: Impostazioni) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = intento(context)
        am.cancel(pi)
        if (!imp.promemoria || !imp.configurato) return
        var quando = LocalDate.now().atTime(imp.oraPromemoria, 0)
        if (!quando.isAfter(LocalDateTime.now())) quando = quando.plusDays(1)
        val millis = quando.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        am.setInexactRepeating(AlarmManager.RTC_WAKEUP, millis, AlarmManager.INTERVAL_DAY, pi)
    }

    private fun intento(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context, 1, Intent(context, RicevitorePromemoria::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    fun notifica(context: Context) {
        val archivio = Archivio(context)
        val imp = archivio.impostazioni()
        val diario = archivio.diario()
        val oggi = LocalDate.now()
        val secondi = diario[oggi] ?: 0
        if (secondi >= imp.obiettivoMinuti * 60) return
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CANALE, tr("Daily reminder", "Promemoria quotidiano"), NotificationManager.IMPORTANCE_DEFAULT))
        val serie = Abitudine.serie(diario, oggi)
        val testo = when {
            serie > 0 && secondi == 0 -> tr("You're on a $serie-day streak: don't lose it! ${imp.obiettivoMinuti} minutes is enough.", "Hai una serie di $serie giorni: non perderla! Bastano ${imp.obiettivoMinuti} minuti.")
            secondi > 0 -> tr("${imp.obiettivoMinuti - secondi / 60} minutes left to reach today's goal.", "Ti mancano ${imp.obiettivoMinuti - secondi / 60} minuti per l'obiettivo di oggi.")
            else -> tr("Let's talk! ${imp.obiettivoMinuti} minutes of English with Parly.", "Let's talk! ${imp.obiettivoMinuti} minuti di inglese con Parly.")
        }
        val apri = PendingIntent.getActivity(
            context, 2, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(context, CANALE)
            .setSmallIcon(R.drawable.ic_notifica)
            .setContentTitle(tr("Parly is waiting for you", "Parly ti aspetta"))
            .setContentText(testo)
            .setStyle(NotificationCompat.BigTextStyle().bigText(testo))
            .setContentIntent(apri)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(1, n)
    }
}

class RicevitorePromemoria : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        L10n.init(context.applicationContext)
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Promemoria.aggiorna(context, Archivio(context).impostazioni())
        } else {
            Promemoria.notifica(context)
        }
    }
}

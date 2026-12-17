// LifeHub AI — promemoria degli impegni e riepilogo del mattino con AlarmManager (funziona offline). © Roberto Di Flumeri
package com.lifehub.ai.dati

import android.Manifest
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
import com.lifehub.ai.MainActivity
import com.lifehub.ai.R
import com.lifehub.ai.dominio.Avvisi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import com.lifehub.ai.i18n.tr

object Pianificatore {
    const val CANALE_PROMEMORIA = "promemoria"
    const val CANALE_RIEPILOGO = "riepilogo"
    private const val AZIONE_PROMEMORIA = "com.lifehub.ai.PROMEMORIA"
    private const val AZIONE_RIEPILOGO = "com.lifehub.ai.RIEPILOGO"
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun creaCanali(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CANALE_PROMEMORIA, tr("Event reminders", "Promemoria impegni"), NotificationManager.IMPORTANCE_HIGH).apply { description = tr("Alerts before your scheduled events", "Avvisi prima degli impegni in agenda") })
        nm.createNotificationChannel(NotificationChannel(CANALE_RIEPILOGO, tr("Morning summary", "Riepilogo del mattino"), NotificationManager.IMPORTANCE_DEFAULT).apply { description = tr("Today's events, tasks and deadlines", "Impegni, attività e scadenze del giorno") })
    }

    /** Programma il prossimo promemoria e il prossimo riepilogo del mattino. */
    fun pianifica(context: Context) {
        val app = context.applicationContext
        scope.launch { runCatching { pianificaOra(app) } }
    }

    private suspend fun pianificaOra(context: Context) {
        val repo = Repository.get(context)
        val am = context.getSystemService(AlarmManager::class.java)
        val piPromemoria = pending(context, AZIONE_PROMEMORIA, 1)
        val piRiepilogo = pending(context, AZIONE_RIEPILOGO, 2)
        am.cancel(piPromemoria)
        am.cancel(piRiepilogo)
        if (!repo.prefs.notifiche) return

        val ora = LocalDateTime.now()
        Avvisi.prossimo(repo.db.impegni().elenco(), ora)?.let { allarme(am, it.quando, piPromemoria) }

        if (repo.prefs.riepilogoMattino) {
            val m = repo.prefs.oraRiepilogo
            var quando = LocalDate.now().atStartOfDay().plusMinutes(m.toLong())
            if (!quando.isAfter(ora)) quando = quando.plusDays(1)
            allarme(am, quando, piRiepilogo)
        }
    }

    private fun allarme(am: AlarmManager, quando: LocalDateTime, pi: PendingIntent) {
        val ms = quando.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val esatto = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
        if (esatto) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
    }

    private fun pending(context: Context, azione: String, codice: Int): PendingIntent =
        PendingIntent.getBroadcast(context, codice, Intent(context, PromemoriaReceiver::class.java).setAction(azione),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    /** Allarme scattato: mostra i promemoria dovuti (anche quelli persi a telefono spento) e ripianifica. */
    suspend fun allarmeScattato(context: Context, azione: String?) {
        val repo = Repository.get(context)
        val adesso = LocalDateTime.now()
        if (azione == AZIONE_RIEPILOGO) {
            val oggi = LocalDate.now().toEpochDay()
            if (repo.prefs.ultimoRiepilogo != oggi) {
                repo.prefs.ultimoRiepilogo = oggi
                Avvisi.riepilogoMattino(repo.istantanea())?.let { notifica(context, 5000, CANALE_RIEPILOGO, tr("Your day", "La tua giornata"), it) }
            }
        } else {
            val zona = ZoneId.systemDefault()
            val ultimo = repo.prefs.ultimoAvviso.takeIf { it > 0 }?.let { LocalDateTime.ofEpochSecond(it, 0, zona.rules.getOffset(adesso)) }
                ?: adesso.minusMinutes(5)
            // al massimo un giorno indietro: dopo un lungo spegnimento non arriva una valanga di notifiche
            val da = maxOf(ultimo, adesso.minusDays(1))
            Avvisi.traIntervallo(repo.db.impegni().elenco(), da, adesso.plusSeconds(30)).forEach { a ->
                notifica(context, (a.impegno.id * 31 + a.giorno.toEpochDay() % 1000).toInt(), CANALE_PROMEMORIA, tr("Reminder", "Promemoria"), Avvisi.testo(a))
            }
            repo.prefs.ultimoAvviso = adesso.plusSeconds(30).toEpochSecond(zona.rules.getOffset(adesso))
        }
        pianificaOra(context)
    }

    fun notifica(context: Context, id: Int, canale: String, titolo: String, testo: String) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val apri = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(context, canale)
            .setSmallIcon(R.drawable.ic_notifica)
            .setContentTitle(titolo)
            .setContentText(testo)
            .setStyle(NotificationCompat.BigTextStyle().bigText(testo))
            .setContentIntent(apri)
            .setAutoCancel(true)
            .setPriority(if (canale == CANALE_PROMEMORIA) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(id, n) }
    }
}

class PromemoriaReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val r = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { Pianificatore.allarmeScattato(context.applicationContext, intent.action) } finally { r.finish() }
        }
    }
}

/** Dopo il riavvio del telefono gli allarmi vanno ripianificati. */
class AvvioReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) Pianificatore.pianifica(context)
    }
}

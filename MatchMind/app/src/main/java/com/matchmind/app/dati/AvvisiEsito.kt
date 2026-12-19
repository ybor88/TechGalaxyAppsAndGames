package com.matchmind.app.dati

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.matchmind.app.MainActivity
import com.matchmind.app.R
import com.matchmind.app.dominio.StatoSchedina
import com.matchmind.app.i18n.tr
import java.text.NumberFormat
import java.util.Locale

/**
 * Notifica dell'esito quando le partite di una tua bolletta sono finite: spunta verde se presa, X rossa se persa,
 * con il nuovo saldo. Così non serve aprire l'app per sapere com'è andata.
 *
 * © Roberto Di Flumeri
 */
object AvvisiEsito {
    const val CANALE = "esiti"
    private val VERDE = Color.parseColor("#2E7D32")
    private val ROSSO = Color.parseColor("#C62828")
    private val GRIGIO = Color.parseColor("#607D8B")
    private val euro = NumberFormat.getCurrencyInstance(Locale.ITALY)

    fun creaCanale(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val canale = NotificationChannel(CANALE, tr("Betslip results", "Esito bollette"), NotificationManager.IMPORTANCE_HIGH).apply {
            description = tr("Won or lost, with the new balance, as soon as the matches end.",
                "Presa o persa, con il nuovo saldo, appena finiscono le partite.")
        }
        nm.createNotificationChannel(canale)
    }

    fun notifica(context: Context, chiuse: List<Repository.BollettaChiusa>, saldo: Double) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        creaCanale(context)
        val apri = PendingIntent.getActivity(context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val saldoTesto = tr("New balance: ${euro.format(saldo)}", "Nuovo saldo: ${euro.format(saldo)}")
        val nm = NotificationManagerCompat.from(context)
        for (b in chiuse) {
            val partite = tr("${b.partite} matches · odds ${"%.2f".format(Locale.ITALY, b.quota)}",
                "${b.partite} partite · quota ${"%.2f".format(Locale.ITALY, b.quota)}")
            val (icona, colore, titolo) = when (b.stato) {
                StatoSchedina.VINTA -> Triple(R.drawable.ic_esito_vinta, VERDE,
                    tr("✅ Betslip WON! +${euro.format(b.vincita)}", "✅ Bolletta PRESA! +${euro.format(b.vincita)}"))
                StatoSchedina.PERSA -> Triple(R.drawable.ic_esito_persa, ROSSO,
                    tr("❌ Betslip lost: −${euro.format(b.puntata)}", "❌ Bolletta persa: −${euro.format(b.puntata)}"))
                else -> Triple(R.drawable.ic_esito_vinta, GRIGIO,
                    tr("↩️ Betslip refunded: ${euro.format(b.vincita)}", "↩️ Bolletta rimborsata: ${euro.format(b.vincita)}"))
            }
            val n = NotificationCompat.Builder(context, CANALE)
                .setSmallIcon(icona)
                .setColor(colore)
                .setColorized(false)
                .setContentTitle(titolo)
                .setContentText(saldoTesto)
                .setStyle(NotificationCompat.BigTextStyle().bigText("$saldoTesto\n$partite"))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setContentIntent(apri)
                .setAutoCancel(true)
                .build()
            runCatching { nm.notify(10_000 + b.id.toInt(), n) }
        }
    }
}

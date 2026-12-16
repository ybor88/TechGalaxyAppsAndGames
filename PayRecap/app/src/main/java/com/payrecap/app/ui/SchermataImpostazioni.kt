// PayRecap — © Roberto Di Flumeri
package com.payrecap.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import com.payrecap.app.i18n.LanguageSwitch
import com.payrecap.app.i18n.tr
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.payrecap.app.dominio.Impostazioni
import kotlin.math.roundToInt

@Composable
fun SchermataImpostazioni(
    impostazioni: Impostazioni,
    numeroCedolini: Int,
    padding: PaddingValues,
    onCambia: (Impostazioni) -> Unit,
    onEsempi: () -> Unit,
    onEliminaTutto: () -> Unit,
) {
    var conferma by remember { mutableStateOf(false) }
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 4.dp, bottom = padding.calculateBottomPadding() + 16.dp),
        verticalArrangement = SpaziaturaElenco,
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Settings", "Impostazioni"), fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, modifier = Modifier.weight(1f))
                LanguageSwitch(accent = Colori.Blu, onAccent = Color.White, textColor = Colori.Navy, background = Colori.BluChiaro)
            }
        }
        item {
            Scheda(titolo = tr("Alerts", "Avvisi"), icona = Icons.Filled.NotificationsActive) {
                Text(tr("Report changes in net, gross and taxes above ${impostazioni.sogliaVariazione.roundToInt()}%", "Segnala variazioni di netto, lordo e tasse oltre il ${impostazioni.sogliaVariazione.roundToInt()}%"), fontSize = 14.sp)
                Slider(
                    value = impostazioni.sogliaVariazione.toFloat(),
                    onValueChange = { onCambia(impostazioni.copy(sogliaVariazione = it.roundToInt().toDouble())) },
                    valueRange = 3f..30f,
                )
                Text(tr("Warn ${impostazioni.giorniPreavvisoScadenza} days before the contract ends", "Avvisa ${impostazioni.giorniPreavvisoScadenza} giorni prima della scadenza del contratto"), fontSize = 14.sp)
                Slider(
                    value = impostazioni.giorniPreavvisoScadenza.toFloat(),
                    onValueChange = { onCambia(impostazioni.copy(giorniPreavvisoScadenza = (it / 5).roundToInt() * 5)) },
                    valueRange = 15f..180f,
                )
            }
        }
        item {
            Scheda(titolo = "Privacy", icona = Icons.Filled.Lock) {
                Text(
                    tr("Payslips are read and saved only on this phone. PayRecap doesn't ask for permission to access the ", "I cedolini vengono letti e salvati solo su questo telefono. PayRecap non chiede il permesso di accedere a ") +
                        tr("Internet: no data is sent to external servers. Android automatic backup is disabled.", "Internet: nessun dato viene inviato a server esterni. Il backup automatico di Android è disattivato."),
                    fontSize = 13.sp, color = Colori.TestoSecondario, lineHeight = 18.sp,
                )
            }
        }
        item {
            Scheda(titolo = tr("Data", "Dati"), icona = Icons.Filled.Science) {
                Text(tr(if (numeroCedolini == 1) "1 payslip saved" else "$numeroCedolini payslips saved", "$numeroCedolini cedolini salvati"), fontSize = 14.sp)
                SpazioVerticale(8.dp)
                OutlinedButton(onClick = onEsempi, modifier = Modifier.fillMaxWidth()) { Text(tr("Load the sample payslips", "Carica i cedolini di esempio")) }
                OutlinedButton(
                    onClick = { conferma = true }, modifier = Modifier.fillMaxWidth(), enabled = numeroCedolini > 0,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Colori.Rosso),
                ) {
                    Icon(Icons.Filled.DeleteForever, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(tr("Delete all payslips", "Elimina tutti i cedolini"))
                }
            }
        }
        item {
            Scheda(titolo = tr("How to read the data", "Come leggere i dati"), icona = Icons.Filled.Info) {
                Text(
                    tr("• Gross, net, IRPEF, local surcharges and contributions are those written in the payslip.\n", "• Lordo, netto, IRPEF, addizionali e contributi sono quelli scritti nel cedolino.\n") +
                        tr("• The IRPEF estimate is only indicative: it depends on contract, year-to-date taxable income, deductions and adjustments.\n", "• La stima IRPEF è solo indicativa: dipende da contratto, imponibile progressivo, detrazioni e conguagli.\n") +
                        tr("• Holidays and ROL: accrued, taken and remaining as stated in the payslip.\n", "• Ferie e ROL: maturati, goduti e residui come riportati in busta.\n") +
                        tr("• Overtime: hours worked, paid, banked and remaining hour bank, if present.\n", "• Straordinario: ore effettuate, pagate, accantonate e banca ore residua, se presenti.\n") +
                        tr("• Automatic recognition can make mistakes: always check the data on the review screen.", "• Il riconoscimento automatico può sbagliare: controlla sempre i dati nella schermata di revisione."),
                    fontSize = 13.sp, color = Colori.TestoSecondario, lineHeight = 19.sp,
                )
            }
        }
        item {
            Row(Modifier.fillMaxWidth()) {
                Text("PayRecap 1.1.0", fontSize = 12.sp, color = Colori.TestoSecondario, modifier = Modifier.weight(1f))
            }
            Copyright()
        }
    }
    if (conferma) {
        AlertDialog(
            onDismissRequest = { conferma = false },
            title = { Text(tr("Delete all payslips?", "Eliminare tutti i cedolini?")) },
            text = { Text(tr("All summaries saved on this phone will be deleted. This can't be undone.", "Tutti i riepiloghi salvati su questo telefono verranno cancellati. L'operazione non si può annullare.")) },
            confirmButton = { TextButton(onClick = { conferma = false; onEliminaTutto() }) { Text(tr("Delete all", "Elimina tutto"), color = Colori.Rosso) } },
            dismissButton = { TextButton(onClick = { conferma = false }) { Text(tr("Cancel", "Annulla")) } },
        )
    }
}

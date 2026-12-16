// Copyright © Roberto Di Flumeri
package com.scamradar.app.engine

import com.scamradar.app.i18n.tr

/** Messaggi di esempio per provare l'app (inventati, sul modello delle truffe più diffuse). */
object Examples {
    val all get() = listOf(
        tr("Parcel", "Pacco") to "Poste Italiane: il tuo pacco e in giacenza per indirizzo incompleto. Aggiorna i dati entro 24 ore e paga 1,99 EUR di spese: https://poste-it-consegna.top/verifica",
        tr("Mum", "Mamma") to "Ciao mamma, mi si è rotto il telefono, questo è il mio nuovo numero. Salvalo. Mi servono 480 euro urgenti per una fattura, puoi farmi un bonifico istantaneo?",
        tr("Bank", "Banca") to "Gentile cliente, abbiamo rilevato un accesso non autorizzato al tuo conto. Il conto verra sospeso. Verifica subito la tua identita: bit.ly/sicurezza-conto",
        tr("Safe", "Sicuro") to "Ciao! Ci vediamo domani alle 18 al campo per l'allenamento? Porta la borraccia.",
    )
}

// Copyright © Roberto Di Flumeri
package com.scamradar.app.engine

import com.scamradar.app.i18n.L10n
import com.scamradar.app.i18n.tr

/** I consigli pratici: cosa fare adesso, a chi segnalarlo e cosa fare se hai già cliccato. */
object Advice {

    fun build(verdict: Verdict, types: Set<ScamType>, links: List<LinkReport>): List<AdviceSection> {
        val out = mutableListOf<AdviceSection>()

        val now = mutableListOf<String>()
        when (verdict) {
            Verdict.SCAM -> {
                now += tr("Don't click the link and don't reply to the message, not even to say \"no\".", "Non cliccare il link e non rispondere al messaggio, nemmeno per dire \"no\".")
                now += tr("Block the sender. On WhatsApp: open the chat, tap the name and choose \"Block\". In SMS: long-press the message and choose \"Block\".", "Blocca il mittente. Su WhatsApp: apri la chat, tocca il nome e scegli \"Blocca\". Negli SMS: tieni premuto il messaggio e scegli \"Blocca\".")
                now += tr("If you like, report it: you'll find who to in the \"Who to report it to\" box. Then delete the message.", "Se vuoi, segnalalo: trovi a chi nel riquadro \"A chi segnalarlo\". Poi cancella il messaggio.")
            }
            Verdict.CAUTION -> {
                now += tr("Don't do anything in a hurry: nothing serious expires in the next five minutes.", "Non fare nulla di fretta: nessuna cosa seria scade nei prossimi cinque minuti.")
                now += tr("Don't use links or numbers written in the message. Check through a channel you already know: the official app, the site typed by you, the number on the back of your card.", "Non usare link o numeri scritti nel messaggio. Verifica con un canale che conosci già: l'app ufficiale, il sito scritto da te, il numero sul retro della carta.")
                now += tr("If in doubt, show it to someone you trust before replying.", "Se hai un dubbio, fallo vedere a una persona di fiducia prima di rispondere.")
            }
            Verdict.SAFE -> {
                now += tr("We found no signs of a scam, but \"safe\" doesn't mean guaranteed.", "Non abbiamo trovato segnali di truffa, ma \"sicuro\" non vuol dire garantito.")
                now += tr("If the message asks for money, codes or personal data, check anyway by contacting the company or the person yourself.", "Se il messaggio ti chiede soldi, codici o dati personali, verifica comunque contattando tu l'azienda o la persona.")
            }
        }
        out += AdviceSection(tr("What to do now", "Cosa fare adesso"), now)

        val specific = mutableListOf<String>()
        for (t in types) specific += when (t) {
            ScamType.PACCO -> tr("Parcel: check shipments only in the courier's app or website, typing the address yourself. Couriers don't ask you to pay small amounts by SMS.", "Pacco: controlla le spedizioni solo nell'app o sul sito del corriere, scrivendo tu l'indirizzo. I corrieri non chiedono di pagare piccole somme via SMS.")
            ScamType.BANCA -> tr("Bank or Poste: open the official app yourself or call the number on the back of your card. They never ask for PINs, passwords or codes by phone or message.", "Banca o Poste: apri tu l'app ufficiale o chiama il numero sul retro della carta. Non chiedono mai PIN, password o codici per telefono o per messaggio.")
            ScamType.FAMILIARE -> tr("Relative: call the person on the old number you know, or another relative. Ask a question only they could know. Don't send money to someone writing from a new number.", "Familiare: chiama la persona al vecchio numero che conosci, o un altro parente. Fai una domanda che solo lui o lei può sapere. Non mandare soldi a chi scrive da un numero nuovo.")
            ScamType.INVESTIMENTO -> tr("Investments: check whether the company is authorised on the CONSOB website (consob.it). Don't trust WhatsApp or Telegram groups, or ads with famous faces.", "Investimenti: controlla se la società è autorizzata sul sito della CONSOB (consob.it). Non fidarti di gruppi WhatsApp o Telegram, né di pubblicità con volti famosi.")
            ScamType.LAVORO -> tr("Job: a real job never asks you to pay to start or to \"unlock\" your earnings. Stop replying.", "Lavoro: un vero lavoro non ti chiede mai di pagare per iniziare o per \"sbloccare\" i guadagni. Smetti di rispondere.")
            ScamType.PREMIO -> tr("Prizes: if you didn't enter a contest you can't have won. Don't pay \"shipping costs\" and don't enter your card.", "Premi: se non hai partecipato a un concorso non puoi aver vinto. Non pagare \"spese di spedizione\" e non inserire la carta.")
            ScamType.ENTE -> tr("Public bodies: real fines, refunds and notices are checked in your personal area on the official site (with SPID or CIE), never via a link in a message.", "Enti pubblici: multe, rimborsi e avvisi veri si controllano nell'area personale del sito ufficiale (con SPID o CIE), mai dal link di un messaggio.")
            ScamType.BOLLETTA -> tr("Bills: check in the supplier's official customer area or call the number printed on your paper bill.", "Bollette: controlla nell'area clienti ufficiale del fornitore o chiama il numero scritto sulla bolletta di carta.")
            ScamType.ACCOUNT -> tr("Account: open the official app yourself. If there's really a problem, you'll find it there.", "Account: entra tu nell'app ufficiale. Se c'è davvero un problema lo trovi lì.")
            ScamType.ANNUNCI -> tr("Classified ads: deal only inside the site's app. To receive money you don't need your card details, codes or a top-up.", "Annunci: tratta solo dentro l'app del sito. Per ricevere soldi non servono i dati della tua carta, i codici o una ricarica.")
            ScamType.ASSISTENZA -> tr("Support: don't install apps suggested by strangers and don't let anyone control your phone remotely. End the call or chat.", "Assistenza: non installare app indicate da sconosciuti e non far controllare il telefono da remoto. Chiudi la chiamata o la chat.")
        }
        if (specific.isNotEmpty()) out += AdviceSection(tr("For this type of message", "Per questo tipo di messaggio"), specific)

        if (verdict != Verdict.SAFE) {
            out += AdviceSection(tr("If you've already clicked or replied", "Se hai già cliccato o risposto"), listOf(
                tr("You only opened the link without entering anything: close the page and don't download files or apps. The risk is usually low.", "Hai solo aperto il link senza inserire nulla: chiudi la pagina e non scaricare file o app. Di solito il rischio è basso."),
                tr("You entered a password: change it right away from the official app or site, and on every site where you use the same one. Turn on two-step verification.", "Hai inserito una password: cambiala subito dall'app o dal sito ufficiale, e anche su tutti i siti dove usi la stessa. Attiva la verifica in due passaggi."),
                tr("You gave your card details or a code: call your bank right away (number on the back of the card or in the app) and block the card. Check your transactions over the next few days.", "Hai dato i dati della carta o un codice: chiama subito la banca (numero sul retro della carta o nell'app) e blocca la carta. Controlla i movimenti dei prossimi giorni."),
                tr("You installed an app they told you to: uninstall it, put the phone in airplane mode and call your bank from another phone.", "Hai installato un'app che ti hanno indicato: disinstallala, metti il telefono in modalità aereo e chiama la banca da un altro telefono."),
                tr("You sent money: call your bank right away and ask to block or recall the payment. Then file a report with the Polizia Postale. An online report is only valid once you sign it at one of their offices.", "Hai mandato soldi: chiama subito la banca e chiedi di bloccare o richiamare il pagamento. Poi fai denuncia alla Polizia Postale. La denuncia fatta online vale solo dopo che la firmi in un loro ufficio."),
            ))
        }
        return out
    }

    /**
     * A chi si può segnalare il messaggio. ScamRadar non segnala niente da solo: mostra solo i canali
     * in un pop-up e lascia decidere all'utente.
     */
    fun reportChannels(types: Set<ScamType>): List<String> {
        val out = mutableListOf<String>()
        out += tr("To the Polizia Postale, via the online report form of the Commissariato di PS online: www.commissariatodips.it", "Alla Polizia Postale, con la segnalazione online del Commissariato di PS online: www.commissariatodips.it")
        val imitated = types.mapNotNull {
            when (it) {
                ScamType.BANCA -> tr("your bank or Poste", "alla tua banca o a Poste")
                ScamType.PACCO -> tr("the courier", "al corriere")
                ScamType.ENTE -> tr("the imitated body (INPS, Agenzia delle Entrate, town hall…)", "all'ente imitato (INPS, Agenzia delle Entrate, Comune…)")
                ScamType.BOLLETTA -> tr("your electricity or gas supplier", "al tuo fornitore di luce o gas")
                ScamType.ACCOUNT -> tr("the company behind the account (Netflix, Amazon, Apple…)", "all'azienda dell'account (Netflix, Amazon, Apple…)")
                ScamType.ANNUNCI -> tr("the classified-ads site (Subito, Vinted…), from the app", "al sito di annunci (Subito, Vinted…), dall'app")
                else -> null
            }
        }
        out += if (imitated.isNotEmpty()) {
            // in italiano ogni voce ha già la sua preposizione (al corriere, all'ente…)
            tr("To ", "") + imitated.joinToString(", ").let { if (L10n.isIt) it.replaceFirstChar { c -> c.uppercaseChar() } else it } + tr(", using only the contacts on the official site or app.", ", usando solo i contatti del sito o dell'app ufficiale.")
        } else {
            tr("To the company the message pretends to be, using only the contacts on its official site or app.", "All'azienda che il messaggio finge di essere, usando solo i contatti del suo sito o della sua app ufficiale.")
        }
        out += tr("To the platform it came from: \"Report\" on WhatsApp and Telegram, \"Report spam\" in SMS, \"Report phishing\" in your email.", "Alla piattaforma da cui è arrivato: \"Segnala\" su WhatsApp e Telegram, \"Segnala spam\" negli SMS, \"Segnala phishing\" nella tua email.")
        if (ScamType.FAMILIARE in types) out += tr("Warn your family: the same scammers often write to several people in the same family.", "Avvisa i tuoi familiari: spesso gli stessi truffatori scrivono a più persone della stessa famiglia.")
        return out
    }

    /** Il riepilogo da condividere, per esempio con un figlio o un genitore. */
    fun shareText(a: Analysis): String = buildString {
        val light = when (a.verdict) { Verdict.SAFE -> "🟢"; Verdict.CAUTION -> "🟡"; Verdict.SCAM -> "🔴" }
        appendLine("$light ScamRadar: ${a.verdict.title}")
        appendLine(a.verdict.subtitle)
        if (a.types.isNotEmpty()) appendLine(tr("Type: ", "Tipo: ") + a.types.joinToString { it.label })
        appendLine()
        appendLine(tr("Why:", "Perché:"))
        a.findings.filter { it.severity != Severity.INFO }.take(5).forEach { appendLine("• ${it.title}") }
        appendLine()
        append(tr("Checked with ScamRadar – © Roberto Di Flumeri", "Controllato con ScamRadar – © Roberto Di Flumeri"))
    }
}

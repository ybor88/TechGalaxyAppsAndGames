// Copyright © Roberto Di Flumeri
package com.scamradar.app.engine

/** I consigli pratici: cosa fare adesso, a chi segnalarlo e cosa fare se hai già cliccato. */
object Advice {

    fun build(verdict: Verdict, types: Set<ScamType>, links: List<LinkReport>): List<AdviceSection> {
        val out = mutableListOf<AdviceSection>()

        val now = mutableListOf<String>()
        when (verdict) {
            Verdict.SCAM -> {
                now += "Non cliccare il link e non rispondere al messaggio, nemmeno per dire \"no\"."
                now += "Blocca il mittente. Su WhatsApp: apri la chat, tocca il nome e scegli \"Blocca\". Negli SMS: tieni premuto il messaggio e scegli \"Blocca\"."
                now += "Se vuoi, segnalalo: trovi a chi nel riquadro \"A chi segnalarlo\". Poi cancella il messaggio."
            }
            Verdict.CAUTION -> {
                now += "Non fare nulla di fretta: nessuna cosa seria scade nei prossimi cinque minuti."
                now += "Non usare link o numeri scritti nel messaggio. Verifica con un canale che conosci già: l'app ufficiale, il sito scritto da te, il numero sul retro della carta."
                now += "Se hai un dubbio, fallo vedere a una persona di fiducia prima di rispondere."
            }
            Verdict.SAFE -> {
                now += "Non abbiamo trovato segnali di truffa, ma \"sicuro\" non vuol dire garantito."
                now += "Se il messaggio ti chiede soldi, codici o dati personali, verifica comunque contattando tu l'azienda o la persona."
            }
        }
        out += AdviceSection("Cosa fare adesso", now)

        val specific = mutableListOf<String>()
        for (t in types) specific += when (t) {
            ScamType.PACCO -> "Pacco: controlla le spedizioni solo nell'app o sul sito del corriere, scrivendo tu l'indirizzo. I corrieri non chiedono di pagare piccole somme via SMS."
            ScamType.BANCA -> "Banca o Poste: apri tu l'app ufficiale o chiama il numero sul retro della carta. Non chiedono mai PIN, password o codici per telefono o per messaggio."
            ScamType.FAMILIARE -> "Familiare: chiama la persona al vecchio numero che conosci, o un altro parente. Fai una domanda che solo lui o lei può sapere. Non mandare soldi a chi scrive da un numero nuovo."
            ScamType.INVESTIMENTO -> "Investimenti: controlla se la società è autorizzata sul sito della CONSOB (consob.it). Non fidarti di gruppi WhatsApp o Telegram, né di pubblicità con volti famosi."
            ScamType.LAVORO -> "Lavoro: un vero lavoro non ti chiede mai di pagare per iniziare o per \"sbloccare\" i guadagni. Smetti di rispondere."
            ScamType.PREMIO -> "Premi: se non hai partecipato a un concorso non puoi aver vinto. Non pagare \"spese di spedizione\" e non inserire la carta."
            ScamType.ENTE -> "Enti pubblici: multe, rimborsi e avvisi veri si controllano nell'area personale del sito ufficiale (con SPID o CIE), mai dal link di un messaggio."
            ScamType.BOLLETTA -> "Bollette: controlla nell'area clienti ufficiale del fornitore o chiama il numero scritto sulla bolletta di carta."
            ScamType.ACCOUNT -> "Account: entra tu nell'app ufficiale. Se c'è davvero un problema lo trovi lì."
            ScamType.ANNUNCI -> "Annunci: tratta solo dentro l'app del sito. Per ricevere soldi non servono i dati della tua carta, i codici o una ricarica."
            ScamType.ASSISTENZA -> "Assistenza: non installare app indicate da sconosciuti e non far controllare il telefono da remoto. Chiudi la chiamata o la chat."
        }
        if (specific.isNotEmpty()) out += AdviceSection("Per questo tipo di messaggio", specific)

        if (verdict != Verdict.SAFE) {
            out += AdviceSection("Se hai già cliccato o risposto", listOf(
                "Hai solo aperto il link senza inserire nulla: chiudi la pagina e non scaricare file o app. Di solito il rischio è basso.",
                "Hai inserito una password: cambiala subito dall'app o dal sito ufficiale, e anche su tutti i siti dove usi la stessa. Attiva la verifica in due passaggi.",
                "Hai dato i dati della carta o un codice: chiama subito la banca (numero sul retro della carta o nell'app) e blocca la carta. Controlla i movimenti dei prossimi giorni.",
                "Hai installato un'app che ti hanno indicato: disinstallala, metti il telefono in modalità aereo e chiama la banca da un altro telefono.",
                "Hai mandato soldi: chiama subito la banca e chiedi di bloccare o richiamare il pagamento. Poi fai denuncia alla Polizia Postale. La denuncia fatta online vale solo dopo che la firmi in un loro ufficio.",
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
        out += "Alla Polizia Postale, con la segnalazione online del Commissariato di PS online: www.commissariatodips.it"
        val imitated = types.mapNotNull {
            when (it) {
                ScamType.BANCA -> "la tua banca o Poste"
                ScamType.PACCO -> "il corriere"
                ScamType.ENTE -> "l'ente imitato (INPS, Agenzia delle Entrate, Comune…)"
                ScamType.BOLLETTA -> "il tuo fornitore di luce o gas"
                ScamType.ACCOUNT -> "l'azienda dell'account (Netflix, Amazon, Apple…)"
                ScamType.ANNUNCI -> "il sito di annunci (Subito, Vinted…), dall'app"
                else -> null
            }
        }
        out += if (imitated.isNotEmpty()) {
            "A " + imitated.joinToString(", ") + ", usando solo i contatti del sito o dell'app ufficiale."
        } else {
            "All'azienda che il messaggio finge di essere, usando solo i contatti del suo sito o della sua app ufficiale."
        }
        out += "Alla piattaforma da cui è arrivato: \"Segnala\" su WhatsApp e Telegram, \"Segnala spam\" negli SMS, \"Segnala phishing\" nella tua email."
        if (ScamType.FAMILIARE in types) out += "Avvisa i tuoi familiari: spesso gli stessi truffatori scrivono a più persone della stessa famiglia."
        return out
    }

    /** Il riepilogo da condividere, per esempio con un figlio o un genitore. */
    fun shareText(a: Analysis): String = buildString {
        val light = when (a.verdict) { Verdict.SAFE -> "🟢"; Verdict.CAUTION -> "🟡"; Verdict.SCAM -> "🔴" }
        appendLine("$light ScamRadar: ${a.verdict.title}")
        appendLine(a.verdict.subtitle)
        if (a.types.isNotEmpty()) appendLine("Tipo: " + a.types.joinToString { it.label })
        appendLine()
        appendLine("Perché:")
        a.findings.filter { it.severity != Severity.INFO }.take(5).forEach { appendLine("• ${it.title}") }
        appendLine()
        append("Controllato con ScamRadar – © Roberto Di Flumeri")
    }
}

// Copyright © Roberto Di Flumeri
package com.scamradar.app.engine

import com.scamradar.app.i18n.tr
import java.text.Normalizer

/**
 * I segnali di truffa nel testo del messaggio. Ogni regola cerca frasi tipiche (in italiano, con
 * qualche variante inglese) e spiega con parole semplici perché sono sospette.
 */
object TextRules {

    /** Minuscolo, senza accenti, apostrofi uniformi e spazi singoli. */
    fun normalize(s: String): String =
        Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("""\p{Mn}+"""), "")
            .replace('’', '\'').replace('`', '\'')
            .replace(Regex("""\s+"""), " ")
            .trim()

    private fun rx(p: String) = Regex(p)

    private class Rule(
        val type: ScamType?,
        val pattern: Regex,
        val finding: Finding,
        val also: Regex? = null,
        val unless: Regex? = null,
    ) {
        fun matches(t: String) = pattern.containsMatchIn(t) &&
            (also == null || also.containsMatchIn(t)) &&
            (unless == null || !unless.containsMatchIn(t))
    }

    // Un messaggio che avvisa di NON condividere il codice è il classico SMS vero con l'OTP.
    private val otpWarning = rx("""non (condividere|comunicare|dare|fornire|rivelare)|never share|do not share|non lo chiedera""")

    /** Ricreate a ogni analisi, così i testi seguono la lingua scelta. */
    private val rules get() = listOf(
        // ---- Segnali decisivi ----
        Rule(ScamType.ASSISTENZA, rx("""anydesk|teamviewer|quick ?support|rustdesk|supremo|airdroid|app di (assistenza|controllo) (remot|a distanza)"""),
            Finding(Severity.CRITICAL, tr("It asks you to install a remote-control app", "Ti chiede di installare un'app di controllo remoto"),
                tr("With apps like AnyDesk or TeamViewer a stranger sees and controls your phone, including your banking app. No bank or public body asks for this.", "Con app come AnyDesk o TeamViewer un estraneo vede e comanda il tuo telefono, compresa l'app della banca. Nessuna banca o ente lo chiede."))),
        Rule(ScamType.BANCA, rx("""conto (di sicurezza|sicuro|protetto|di appoggio)|spost(a|are|iamo) (i |tutti i )?(tuoi )?(soldi|fondi|risparmi)|mett(ere|i) al sicuro i (tuoi )?(soldi|risparmi)"""),
            Finding(Severity.CRITICAL, tr("It asks you to move your money to a \"safe account\"", "Ti chiede di spostare i soldi su un \"conto sicuro\""),
                tr("There's no such thing as a safety account: banks never ask you to move your money. Whoever asks wants to steal it.", "Non esiste nessun conto di sicurezza: la banca non chiede mai di spostare i tuoi soldi. Chi lo chiede vuole rubarli."))),
        Rule(null, rx("""(inserisci|inserire|comunica|comunicaci|comunicare|invia|inviaci|inviare|fornisci|fornire|conferma|confermare|dimmi|dettami|leggimi|rispondi con|mandami|girami|scrivi|digita)\b.{0,40}\b(pin|otp|codice|password|credenziali|cvv|cvc|dati della (tua )?carta|numero della (tua )?carta)"""),
            Finding(Severity.HIGH, tr("It asks for codes or secret data", "Ti chiede codici o dati segreti"),
                tr("No bank, Poste, courier or public body asks for PINs, passwords or codes received by SMS. Whoever asks wants to get into your account.", "Nessuna banca, Poste, corriere o ente chiede PIN, password o codici ricevuti per SMS. Chi li chiede vuole entrare nel tuo conto."), points = 6),
            unless = otpWarning),
        Rule(ScamType.FAMILIARE, rx("""(\b(mamma|mamy|mami|papa|babbo|nonna|nonno|zia|zio)\b.{0,60}(nuovo numero|cambiato (il )?numero|numero nuovo|telefono (rotto|nuovo|caduto)|perso il telefono))|questo e il mio nuovo numero|ho (cambiato|perso|rotto) (il )?(numero|telefono|cellulare)|salva (questo|il mio) (nuovo )?numero|mi si e rotto il (telefono|cellulare)"""),
            Finding(Severity.HIGH, tr("Pretends to be a family member", "Finge di essere un tuo familiare"),
                tr("It's the \"mum, I changed my number\" scam: the sender pretends to be a child or relative and soon asks for money for an emergency. Call your relative on the number you already know.", "È la truffa \"mamma, ho cambiato numero\": chi scrive finge di essere un figlio o un parente e poco dopo chiede soldi per un'urgenza. Chiama il tuo familiare al numero che conosci già."), points = 6)),

        // ---- Tipi di truffa ----
        Rule(ScamType.PACCO, rx("""pacco|spedizion|consegna|giacenz|corriere|tracking|parcel|delivery|sdoganament|dogan"""),
            Finding(Severity.MEDIUM, tr("Parcel delivery notice", "Avviso di consegna di un pacco"),
                tr("Fake held-parcel notices are the most common SMS scam. Couriers don't ask you to pay small amounts or update your address via a link. Check only on the courier's official site or app.", "I finti avvisi di pacchi in giacenza sono la truffa più diffusa via SMS. I corrieri non chiedono di pagare piccole somme o di aggiornare l'indirizzo con un link. Controlla solo sul sito o sull'app ufficiale del corriere."), points = 3),
            also = rx("""giacenz|non (e stato|siamo riusciti|e stato possibile)|tass[ae]|spese di (spedizione|consegna|sdoganamento)|aggiorna(re)? (l'|il tuo |i tuoi )?(indirizzo|dati)|riprogramm|conferma(re)? (l'|il tuo )?indirizzo|in attesa|sospes|bloccat|indirizzo (incomplet|errat|non)|pagare|paga """)),
        Rule(ScamType.BANCA, rx("""\b(conto|carta|postepay|bancoposta|home ?banking|banca|bancari[oa]|app (della )?banca|bonifico|bancomat)\b"""),
            Finding(Severity.HIGH, tr("Alert about your account or card", "Allarme sul conto o sulla carta"),
                tr("Banks and Poste never ask you to unlock your account or confirm your details via a link in an SMS, email or WhatsApp message. If in doubt, open the official app yourself.", "Banche e Poste non ti chiedono mai di sbloccare il conto o confermare i dati con un link in un SMS, un'email o un messaggio WhatsApp. Se sei in dubbio apri tu l'app ufficiale."), points = 5),
            also = rx("""bloccat|sospes|limitat|anomal|accesso (non autorizzato|sospetto|anomalo)|tentativo di (accesso|pagamento)|operazione (sospetta|non autorizzata|anomala|in corso)|addebito|verifica(re)? (i tuoi dati|l'identita|la tua identita|il (tuo )?conto|l'account)|aggiorna(re)? (i (tuoi )?dati|l'app|il profilo)|riattiv|scadut|disattivat|nuovo dispositivo|richiesta di bonifico""")),
        Rule(null, rx("""gift ?card|carta regalo|buono (amazon|google play|itunes|apple|steam)|paysafe ?card|neosurf|ricarica (la |una )?(postepay|paysafe|carta)|bitcoin|usdt|criptovalut|crypto ?wallet|western union|moneygram"""),
            Finding(Severity.HIGH, tr("It asks you to pay in a way that can't be reversed", "Ti chiede di pagare in un modo che non si può annullare"),
                tr("Gift cards, top-ups, cryptocurrencies and money transfers can't be reversed or traced: they're scammers' favourite methods.", "Carte regalo, ricariche, criptovalute e money transfer non si possono annullare né rintracciare: sono i metodi preferiti dai truffatori."), points = 5),
            also = rx("""pag|invia|manda|acquist|compra|ricaric|versa|deposit|trasferi|sblocc|codice""")),
        Rule(null, rx("""(mi )?(servono|serve|presti|prestare|anticipare|anticipi|mandare|mandi|inviare|invii|fare un bonifico|fai un bonifico|fare una ricarica)\b.{0,50}(soldi|euro|€|\d+ ?(euro|€)|bonifico|ricarica|pagamento)|bonifico (istantaneo|urgente)|pagare (una|la) (fattura|bolletta|multa) (per me|al posto mio)"""),
            Finding(Severity.HIGH, tr("It asks you to send money", "Ti chiede di mandare soldi"),
                tr("A request for money by message, especially an urgent one, should always be checked by calling the person on the number you already know.", "Una richiesta di denaro via messaggio, soprattutto se urgente, va sempre verificata chiamando la persona al numero che già conosci."), points = 4)),
        Rule(ScamType.INVESTIMENTO, rx("""trading|forex|broker|criptovalut|bitcoin|crypto|investiment|investire|investi |rendita passiva|raddoppia|piattaforma (di )?(investimento|trading)|segnali di trading|gruppo (vip|di investimento)"""),
            Finding(Severity.HIGH, tr("Promises easy investment returns", "Promette guadagni facili da un investimento"),
                tr("No serious investment promises high, guaranteed returns. These scams use famous faces, WhatsApp or Telegram groups and fake advisers.", "Nessun investimento serio promette guadagni alti e garantiti. Queste truffe usano volti famosi, gruppi WhatsApp o Telegram e finti consulenti."), points = 5),
            also = rx("""guadagn|rendiment|profitt|garantit|al giorno|a settimana|al mese|\d+ ?%|senza rischi|zero rischi|raddoppi|ricc""")),
        Rule(ScamType.LAVORO, rx("""lavoro|lavorare|offerta di lavoro|collaborazion|part.?time|impiego|posizione aperta|recruiter|selezionat[oa] per|reclutament|job"""),
            Finding(Severity.MEDIUM, tr("Suspicious job offer", "Offerta di lavoro sospetta"),
                tr("Fake offers promise lots of money for easy tasks (liking posts, writing reviews) and then ask for a \"deposit\" to unlock the earnings.", "Le finte offerte promettono tanti soldi per compiti facili (mettere like, scrivere recensioni) e poi chiedono un \"deposito\" per sbloccare i guadagni."), points = 4),
            also = rx("""\d+ ?(euro|€)? ?(al giorno|all'ora|l'ora|a settimana|al di)|da casa|like|mi piace|recension|task|compiti semplic|pochi minuti|smartphone|whatsapp|telegram|nessuna esperienza""")),
        Rule(ScamType.PREMIO, rx("""hai vinto|vincitor|sei stat[oa] (selezionat|estratt|scelt)|congratulazioni|premio|omaggio|in regalo|gratis|gratuit|buono (da|di) \d+|iphone|estrazione"""),
            Finding(Severity.MEDIUM, tr("Announces a prize or gift", "Annuncia un premio o un regalo"),
                tr("You can't win a contest you didn't enter. The \"prize\" is there to make you pay shipping costs or to steal your card details.", "Non si può vincere un concorso a cui non hai partecipato. Il \"premio\" serve a farti pagare le spese di spedizione o a rubarti i dati della carta."), points = 3),
            also = rx("""clicca|ritira|riscatt|conferma|spese|spedizion|link|http|www|entro|ultim|dati""")),
        Rule(ScamType.ENTE, rx("""agenzia (delle )?entrate|\binps\b|ministero|polizia|carabinieri|guardia di finanza|tribunale|procura|equitalia|riscossione|cartella esattoriale|multa|sanzione|contravvenzion|pedaggi|autostrad|telepass|rimborso (fiscale|irpef|del canone)|fascicolo|mandato|citazione|europol|interpol"""),
            Finding(Severity.HIGH, tr("Poses as a public body or the police", "Si presenta come un ente pubblico o le forze dell'ordine"),
                tr("Public bodies and the police don't send fines, refunds or summonses via a link in an SMS, email or WhatsApp, and don't ask for immediate payment.", "Enti pubblici e forze dell'ordine non mandano multe, rimborsi o convocazioni con un link in un SMS, un'email o su WhatsApp, e non chiedono pagamenti immediati."), points = 4),
            also = rx("""http|www|\.[a-z]{2,6}/|clicca|paga|pagamento|rimborso|entro|scaden|arresto|denuncia|procediment|accedi|link|scarica""")),
        Rule(ScamType.BOLLETTA, rx("""bolletta|fornitura|\bluce\b|\bgas\b|enel|contatore|utenza|energia"""),
            Finding(Severity.MEDIUM, tr("Notice about bills or utilities", "Avviso su bollette o forniture"),
                tr("Fake disconnection or bill-refund notices lead to fake sites. Check in your supplier's official customer area.", "I finti avvisi di distacco o rimborso della bolletta portano a siti falsi. Controlla nell'area clienti ufficiale del tuo fornitore."), points = 3),
            also = rx("""sospension|distacc|interruzion|insolut|rimborso|morosit|scadut|non pagat""")),
        Rule(ScamType.ACCOUNT, rx("""account|profilo|abbonamento|netflix|amazon|apple ?id|icloud|\bspid\b|whatsapp|instagram|facebook|casella (di posta|email)|mailbox|password"""),
            Finding(Severity.MEDIUM, tr("Account lock or renewal notice", "Avviso di blocco o rinnovo di un account"),
                tr("Messages about suspended accounts or declined payments are meant to steal your password or card. Open the official app yourself to check.", "I messaggi che parlano di account sospesi o pagamenti rifiutati servono a rubarti la password o la carta. Entra tu nell'app ufficiale per controllare."), points = 3),
            also = rx("""sospes|bloccat|scadut|disattivat|verific|aggiorna(re)? (il |i |la )?(metodo|pagamento|dati|carta)|pagamento (rifiutato|non riuscito|fallito)|rinnov|chiusur|eliminat|spazio (esaurito|pieno)"""),
            unless = otpWarning),
        Rule(ScamType.ANNUNCI, rx("""subito\.it|vinted|marketplace|wallapop|annuncio|inserzione|il tuo articolo|hai venduto|acquirente"""),
            Finding(Severity.HIGH, tr("Classified-ad payment outside the platform", "Pagamento di un annuncio fuori dalla piattaforma"),
                tr("On classified-ad sites scammers send a fake link \"to receive the payment\". To receive money you never need to enter card details or make a top-up.", "Sui siti di annunci i truffatori mandano un finto link \"per ricevere il pagamento\". Per ricevere soldi non devi mai inserire i dati della carta o fare una ricarica."), points = 5),
            also = rx("""link|clicca|ricev(i|ere) (il )?(pagamento|denaro|soldi)|accredit|corriere (ritira|passa)|iban|dati della carta|conferma (la )?vendita|whatsapp|email""")),
        Rule(ScamType.ASSISTENZA, rx("""virus|infett|hacker|il tuo (telefono|dispositivo|computer|pc) (e|risulta) (stato )?(infett|compromess|hackerat|bloccat)|assistenza (tecnica|microsoft|apple)"""),
            Finding(Severity.HIGH, tr("Fake virus alert or tech support", "Finto allarme virus o assistenza tecnica"),
                tr("No company writes to tell you your phone has a virus. These alerts are meant to make you install dangerous apps or pay a fake technician.", "Nessuna azienda ti scrive per dirti che il telefono ha un virus. Questi avvisi servono a farti installare app pericolose o pagare un finto tecnico."), points = 4)),

        // ---- Segnali di contorno ----
        Rule(null, rx("""urgent|immediatamente|entro (le )?(24|48|12|2) ?or[ae]|entro oggi|entro domani|ultimo avviso|ultima possibilita|ultimo giorno|verra (sospes|bloccat|cancellat|disattivat|chius|eliminat)|scade oggi|al piu presto|il prima possibile|subito\b|tempo limitato|solo per oggi"""),
            Finding(Severity.LOW, tr("It rushes you", "Ti mette fretta"),
                tr("Urgency is the main weapon of scams: it stops you thinking or asking for advice. A legitimate company gives you time to check.", "La fretta è l'arma principale delle truffe: serve a non farti riflettere né chiedere consiglio. Un'azienda seria ti lascia il tempo di verificare."), points = 2)),
        Rule(null, rx("""arresto|denuncia penale|procedimento penale|pignorament|sequestro|blocco definitivo|conseguenze legali|azioni legali|ufficiale giudiziario"""),
            Finding(Severity.LOW, tr("It uses threats to scare you", "Usa minacce per spaventarti"),
                tr("Threatening lawsuits, arrests or seizures is meant to make you act without thinking. Real notices arrive by registered mail or PEC.", "Minacciare denunce, arresti o pignoramenti serve a farti agire senza pensare. Le comunicazioni vere arrivano per raccomandata o PEC."), points = 2)),
        Rule(null, rx("""gentile cliente|caro cliente|gentile utente|caro utente|gentile titolare|dear customer|dear user|gentile correntista"""),
            Finding(Severity.LOW, tr("Generic greeting", "Saluto generico"),
                tr("The message doesn't use your name: the sender doesn't know who you are and sends it to thousands of people.", "Il messaggio non usa il tuo nome: chi lo manda non sa chi sei e lo invia a migliaia di persone."), points = 1)),
        Rule(null, rx("""(scrivimi|contattami|aggiungimi|scrivici|contattaci|passa|continuiamo|parliamo) (su|in|via) (whatsapp|telegram|signal)|wa\.me/|t\.me/"""),
            Finding(Severity.LOW, tr("It moves you to another chat", "Ti porta su un'altra chat"),
                tr("Moving the conversation to WhatsApp or Telegram lets scammers escape the platform's checks.", "Spostare la conversazione su WhatsApp o Telegram serve ai truffatori per uscire dai controlli della piattaforma."), points = 2)),
        Rule(null, rx("""(chiama|chiamaci|contatta|contattaci|richiama|telefona)\b.{0,30}(\+?\d[\d .]{7,})"""),
            Finding(Severity.LOW, tr("It asks you to call a number", "Ti chiede di chiamare un numero"),
                tr("The number in the message may belong to the scammers. Only call the number on the back of your card or on the official site.", "Il numero scritto nel messaggio può essere quello dei truffatori. Chiama solo il numero sul retro della carta o sul sito ufficiale."), points = 1)),
    )

    /** I segnali trovati e i tipi di truffa riconosciuti. */
    fun check(text: String): Pair<List<Finding>, Set<ScamType>> {
        val t = normalize(text)
        val findings = mutableListOf<Finding>()
        val types = linkedSetOf<ScamType>()
        for (r in rules) {
            if (r.matches(t)) {
                if (findings.none { it.title == r.finding.title }) findings += r.finding
                r.type?.let { types += it }
            }
        }
        return findings to types
    }

    /** Vero se il testo sembra un normale SMS con un codice usa e getta, che avvisa di non condividerlo. */
    fun isOtpNotice(text: String): Boolean {
        val t = normalize(text)
        return otpWarning.containsMatchIn(t) && rx("""\b\d{4,8}\b""").containsMatchIn(t) &&
            rx("""codice|code|otp|pin""").containsMatchIn(t)
    }
}

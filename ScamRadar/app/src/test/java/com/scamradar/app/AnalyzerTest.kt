// Copyright © Roberto Di Flumeri
package com.scamradar.app

import com.scamradar.app.data.OnlineChecker
import com.scamradar.app.engine.Advice
import com.scamradar.app.engine.Analyzer
import com.scamradar.app.engine.Brands
import com.scamradar.app.engine.Examples
import com.scamradar.app.engine.Links
import com.scamradar.app.engine.ScamType
import com.scamradar.app.engine.Severity
import com.scamradar.app.engine.Verdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import com.scamradar.app.i18n.L10n
import java.time.LocalDate

class AnalyzerTest {
    /** I testi attesi sono in italiano: la lingua dell'app è fissata a IT, qualunque sia la lingua del PC. */
    @Before fun lingua() { L10n.lang = "it" }


    private fun verdict(text: String) = Analyzer.analyze(text).verdict

    private val scams = listOf(
        "Poste Italiane: il tuo pacco e in giacenza per indirizzo incompleto. Aggiorna i dati entro 24 ore: https://poste-it-consegna.top/verifica",
        "BRT: la consegna della tua spedizione non e stata effettuata. Riprogramma qui: brt-consegne.xyz/track",
        "Ciao mamma, ho perso il telefono, questo è il mio nuovo numero. Scrivimi qui",
        "Ciao pa questo è il mio nuovo numero, salvalo",
        "INTESA SANPAOLO: abbiamo rilevato un accesso anomalo sul tuo conto. Verifica subito: https://intesa-sicurezza-app.com",
        "Gentile cliente, la sua carta è stata bloccata per motivi di sicurezza. Chiama subito il numero 02 9475 1234",
        "Sono un operatore della banca, per bloccare l'operazione sospetta mi detti il codice che ti arriva per SMS",
        "Il suo conto è a rischio, per proteggerla dobbiamo spostare i tuoi risparmi su un conto di sicurezza",
        "Per risolvere il problema installi AnyDesk e mi legga il codice",
        "Guadagna 500 euro al giorno con il trading automatico garantito! Entra nel gruppo vip su Telegram",
        "Offerta di lavoro part time da casa: 150 euro al giorno mettendo like ai video. Scrivimi su WhatsApp",
        "Congratulazioni! Sei stato selezionato per ricevere un iPhone 16. Paga solo le spese di spedizione: bit.ly/premio-iph",
        "Agenzia delle Entrate: hai diritto a un rimborso fiscale di 312 euro. Accedi entro oggi: https://agenziaentrate-rimborsi.online",
        "Hai una multa non pagata. Paga entro 48 ore per evitare il pignoramento: multe-italia.click/paga",
        "ENEL: la tua fornitura di luce sarà sospesa per bolletta non pagata. Regolarizza: enel-pagamenti.shop",
        "Netflix: il tuo abbonamento è sospeso, il pagamento è stato rifiutato. Aggiorna il metodo di pagamento: netflix-account-help.com",
        "Ciao, ho comprato il tuo articolo su Subito. Ho già pagato, clicca il link per ricevere il pagamento: subito-pagamento-sicuro.com",
        "Per sbloccare il pacco compra una gift card Amazon da 100 euro e mandami il codice",
        "Il tuo pacco DHL ti aspetta: https://dhl-delivery.pages.dev",
        "Verifica il tuo account PayPal: http://paypa1.com/login",
        "Il tuo telefono è infetto da un virus! Contatta subito l'assistenza tecnica",
    )

    private val legit = listOf(
        "Ciao! Ci vediamo domani alle 18 al campo per l'allenamento? Porta la borraccia.",
        "Il tuo codice di verifica WhatsApp è 482-913. Non condividere questo codice con nessuno.",
        "Poste Italiane: il codice per accedere è 734920. Non comunicarlo a nessuno, Poste non lo chiederà mai.",
        "Ti mando il link della ricetta: https://www.giallozafferano.it/ricetta/Lasagne",
        "Riunione spostata a giovedì alle 10. Ordine del giorno nel documento condiviso.",
        "Il tuo ordine Amazon è stato spedito. Segui la spedizione su https://www.amazon.it/your-orders",
        "Buongiorno, le ricordiamo l'appuntamento dal dentista di lunedì alle 9:30. Studio Rossi",
        "Auguri di buon compleanno! Un abbraccio dalla zia",
    )

    @Test
    fun truffeNonSonoMaiVerdi() {
        val wrong = scams.filter { verdict(it) == Verdict.SAFE }
        assertTrue("Truffe giudicate sicure: $wrong", wrong.isEmpty())
    }

    @Test
    fun quasiTutteLeTruffeSonoRosse() {
        val notRed = scams.filter { verdict(it) != Verdict.SCAM }
        // Senza controlli online alcune possono restare gialle, ma devono essere poche.
        assertTrue("Truffe non rosse: $notRed", notRed.size <= 2)
    }

    @Test
    fun messaggiNormaliNonSonoRossi() {
        val red = legit.filter { verdict(it) == Verdict.SCAM }
        assertTrue("Messaggi normali giudicati truffa: $red", red.isEmpty())
        val yellow = legit.filter { verdict(it) == Verdict.CAUTION }
        assertTrue("Messaggi normali in giallo: $yellow", yellow.isEmpty())
    }

    @Test
    fun esempiDellAppHannoIlVerdettoGiusto() {
        val byLabel = Examples.all.toMap()
        assertEquals(Verdict.SCAM, verdict(byLabel.getValue("Pacco")))
        assertEquals(Verdict.SCAM, verdict(byLabel.getValue("Mamma")))
        assertEquals(Verdict.SCAM, verdict(byLabel.getValue("Banca")))
        assertEquals(Verdict.SAFE, verdict(byLabel.getValue("Sicuro")))
    }

    @Test
    fun tipiRiconosciuti() {
        assertTrue(ScamType.PACCO in Analyzer.analyze(scams[0]).types)
        assertTrue(ScamType.FAMILIARE in Analyzer.analyze(scams[2]).types)
        assertTrue(ScamType.INVESTIMENTO in Analyzer.analyze(scams[9]).types)
        assertTrue(ScamType.ANNUNCI in Analyzer.analyze(scams[16]).types)
    }

    @Test
    fun linkEstrattiEScomposti() {
        val links = Links.extract("Vai su www.Poste.it oppure bit.ly/abc, scrivi a info@poste.it. Ciao.Me lo dici?")
        assertEquals(listOf("www.poste.it", "bit.ly"), links.map { it.host })
        assertEquals("poste.it", Links.registrable("login.secure.poste.it"))
        assertEquals("agenziaentrate.gov.it", Links.registrable("www.agenziaentrate.gov.it"))
        assertEquals(listOf("a.b.evil.com", "b.evil.com", "evil.com"), Links.hostChain("a.b.evil.com"))
    }

    @Test
    fun linkUfficialeEImitazioni() {
        val official = Analyzer.linkReports("https://www.poste.it/prodotti")
        assertEquals("Poste Italiane", official.single().official)
        val fake = Analyzer.linkReports("https://poste-verifica.com")
        assertTrue(fake.single().findings.any { it.severity == Severity.CRITICAL })
        val hosted = Analyzer.linkReports("https://s3.amazonaws.com/file")
        assertTrue(hosted.single().findings.none { it.title.startsWith("Finge") })
        assertEquals("PayPal", Brands.typosquatOf("paypa1.com")?.name)
        assertNull(Brands.typosquatOf("paypal.com"))
        // Lettere cirilliche che sembrano latine.
        val idn = Analyzer.linkReports("https://pоste.it")
        assertTrue(idn.single().host.startsWith("xn--"))
        assertTrue(idn.single().findings.any { it.severity == Severity.CRITICAL })
    }

    @Test
    fun dateDiRegistrazione() {
        val rdap = """{"events":[{"eventAction":"registration","eventDate":"1997-09-15T04:00:00Z"},{"eventAction":"expiration","eventDate":"2028-09-14T04:00:00Z"}]}"""
        assertEquals(LocalDate.of(1997, 9, 15), OnlineChecker.parseRdapCreated(rdap))
        val whois = "Domain:             poste.it\nStatus:             ok\nCreated:            2000-05-29 00:00:00\n"
        assertEquals(LocalDate.of(2000, 5, 29), OnlineChecker.parseWhoisCreated(whois))
        assertEquals(Severity.CRITICAL, OnlineChecker.ageFinding("x.com", 3).severity)
        assertEquals(Severity.INFO, OnlineChecker.ageFinding("x.com", 4000).severity)
    }

    @Test
    fun canaliDiSegnalazioneConPreposizioneGiusta() {
        val it = Advice.reportChannels(setOf(ScamType.PACCO, ScamType.ENTE))[1]
        assertTrue(it, it.startsWith("Al corriere, all'ente imitato"))
        L10n.lang = "en"
        val en = Advice.reportChannels(setOf(ScamType.PACCO))[1]
        assertTrue(en, en.startsWith("To the courier"))
        L10n.lang = "it"
    }
}

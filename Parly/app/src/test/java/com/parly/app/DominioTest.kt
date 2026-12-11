// Parly — test della logica di dominio. © Roberto Di Flumeri
package com.parly.app

import com.parly.app.dominio.Abitudine
import com.parly.app.dominio.CorrettoreBase
import com.parly.app.dominio.DivisoreFrasi
import com.parly.app.dominio.Livello
import com.parly.app.dominio.ParolaNuova
import com.parly.app.dominio.ParolaRipasso
import com.parly.app.dominio.Parlato
import com.parly.app.dominio.Prompt
import com.parly.app.dominio.Revisione
import com.parly.app.dominio.Ripasso
import com.parly.app.dominio.Scenari
import com.parly.app.dominio.Turno
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DivisoreFrasiTest {
    @Test fun frasiCompleteInStreaming() {
        val d = DivisoreFrasi()
        assertEquals(emptyList<String>(), d.aggiungi("Hi there"))
        assertEquals(listOf("Hi there!"), d.aggiungi("! How are"))
        assertEquals(listOf("How are you today?"), d.aggiungi(" you today? I"))
        assertEquals("I", d.chiudi())
        assertNull(d.chiudi())
    }

    @Test fun numeriEAbbreviazioniNonSpezzano() {
        val d = DivisoreFrasi()
        val frasi = d.aggiungi("It costs 3.5 pounds. Mr. Smith will call you. Okay")
        assertEquals(listOf("It costs 3.5 pounds.", "Mr. Smith will call you."), frasi)
        assertEquals("Okay", d.chiudi())
    }

    @Test fun puntoFinaleSenzaSpazioAspettaLaChiusura() {
        val d = DivisoreFrasi()
        assertTrue(d.aggiungi("See you soon.").isEmpty())
        assertEquals("See you soon.", d.chiudi())
    }
}

class ParlatoTest {
    @Test fun riconosceRichiesteDiRipetere() {
        assertTrue(Parlato.nonHaCapito("Sorry?"))
        assertTrue(Parlato.nonHaCapito("what"))
        assertTrue(Parlato.nonHaCapito("Can you repeat please"))
        assertTrue(Parlato.nonHaCapito("I don't understand"))
        assertTrue(Parlato.nonHaCapito("non ho capito"))
        assertFalse(Parlato.nonHaCapito("I work as a software developer in Milan"))
        // frase lunga che contiene "sorry" ma non è una richiesta di ripetere
        assertFalse(Parlato.nonHaCapito("I'm sorry but I think the order arrived late because the courier lost it yesterday"))
    }

    @Test fun pulisceIlTestoPerLaVoce() {
        assertEquals("Great job! Tell me more.", Parlato.perVoce("**Great** job! [smiles] Tell me  more."))
    }

    @Test fun contaLeParole() {
        assertEquals(4, Parlato.parole("I am 30 years-old ,"))
    }
}

class RevisioneTest {
    @Test fun leggeJsonAncheConTestoAttorno() {
        val testo = """Here you go:
            {"errori":[{"frase":"I have 30 years","corretta":"I am 30 years old","spiegazione":"L'età si dice con to be."},
                       {"frase":"Hello","corretta":"hello.","spiegazione":"uguale"}],
             "parole":[{"parola":"to sort out","significato":"risolvere","esempio":"Let's sort it out."},{"parola":""}],
             "commento":"Bravo!"}
        """
        val r = Revisione.daTesto(testo)
        assertNotNull(r)
        r!!
        assertEquals(1, r.errori.size) // la frase identica viene scartata
        assertEquals("I am 30 years old", r.errori[0].corretta)
        assertEquals(1, r.parole.size)
        assertEquals("Bravo!", r.commento)
        assertEquals(r, Revisione.daJson(r.json()))
    }

    @Test fun testoNonValidoRestituisceNull() {
        assertNull(Revisione.daTesto("niente json"))
        assertNull(Revisione.daTesto("{ rotto"))
    }
}

class CorrettoreBaseTest {
    @Test fun correggeErroriTipiciItaliani() {
        val c = CorrettoreBase.correggi(
            listOf("I have 30 years and I am agree", "It depends from the price", "We are here since three years", "Everything is fine"),
        )
        assertEquals(3, c.size)
        assertEquals("I am 30 years old and I agree", c[0].corretta)
        assertEquals("It depends on the price", c[1].corretta)
        assertEquals("We have been here for three years", c[2].corretta)
        assertTrue(c[0].spiegazione.contains("to be"))
    }

    @Test fun presentPerfectConFor() {
        val c = CorrettoreBase.correggi(listOf("I work as a developer since five years in Milan", "She is in London since 2 months"))
        assertEquals("I have been working as a developer for five years in Milan", c[0].corretta)
        assertEquals("She has been in London for 2 months", c[1].corretta)
        // "since" con un momento preciso è corretto
        assertTrue(CorrettoreBase.correggi(listOf("I have lived here since 2020")).isEmpty())
    }

    @Test fun frasiCorretteNonGeneranoErrori() {
        assertTrue(CorrettoreBase.correggi(listOf("I agree with you", "She doesn't like coffee")).isEmpty())
    }
}

class AbitudineTest {
    private val oggi = LocalDate.of(2026, 12, 11)

    @Test fun serieContaIGiorniConsecutivi() {
        val d = mapOf(oggi to 300, oggi.minusDays(1) to 60, oggi.minusDays(2) to 10, oggi.minusDays(4) to 600)
        assertEquals(3, Abitudine.serie(d, oggi))
    }

    @Test fun serieRestaSeOggiNonHaiAncoraParlato() {
        val d = mapOf(oggi.minusDays(1) to 60, oggi.minusDays(2) to 10)
        assertEquals(2, Abitudine.serie(d, oggi))
        assertEquals(0, Abitudine.serie(mapOf(oggi.minusDays(2) to 10), oggi))
    }

    @Test fun recordEAvanzamento() {
        val d = mapOf(oggi to 1, oggi.minusDays(5) to 1, oggi.minusDays(6) to 1, oggi.minusDays(7) to 1)
        assertEquals(3, Abitudine.record(d))
        assertEquals(0.5f, Abitudine.avanzamento(300, 10), 0.001f)
        assertEquals(1f, Abitudine.avanzamento(900, 10), 0.001f)
        assertEquals("2:05", Abitudine.formatoMinuti(125))
    }

    @Test fun settimanaInOrdine() {
        val s = Abitudine.settimana(mapOf(oggi to 600, oggi.minusDays(6) to 120), oggi)
        assertEquals(7, s.size)
        assertEquals(oggi.minusDays(6) to 2, s.first())
        assertEquals(oggi to 10, s.last())
    }
}

class RipassoTest {
    private val oggi = LocalDate.of(2026, 12, 11)
    private val nuova = ParolaRipasso.nuova(ParolaNuova("to sort out", "risolvere", ""), oggi)

    @Test fun ricordataSaleDiScatola() {
        assertTrue(nuova.daRipassare(oggi))
        val p1 = Ripasso.risposta(nuova, true, oggi)
        assertEquals(1, p1.scatola)
        assertEquals(oggi.plusDays(1), p1.prossimo)
        val p2 = Ripasso.risposta(p1, true, oggi.plusDays(1))
        assertEquals(oggi.plusDays(3), p2.prossimo)
        assertFalse(p2.daRipassare(oggi.plusDays(2)))
    }

    @Test fun sbagliataTornaAllInizio() {
        val p = Ripasso.risposta(nuova.copy(scatola = 4), false, oggi)
        assertEquals(0, p.scatola)
        assertEquals(oggi.plusDays(1), p.prossimo)
    }

    @Test fun imparataDopoTutteLeScatole() {
        var p = nuova
        repeat(Ripasso.INTERVALLI.size) { p = Ripasso.risposta(p, true, oggi) }
        assertTrue(p.imparata)
    }

    @Test fun unisciSenzaDoppioni() {
        val r = Ripasso.unisci(listOf(nuova), listOf(ParolaNuova("To Sort Out", "x", ""), ParolaNuova("delay", "ritardo", "")), oggi)
        assertEquals(listOf("to sort out", "delay"), r.map { it.parola })
    }
}

class PromptTest {
    @Test fun promptContieneRuoloELivello() {
        val s = Scenari.perId("aeroporto")
        val p = Prompt.conversazione(s, Livello.A2)
        assertTrue(p.contains("check-in agent"))
        assertTrue(p.contains("A2"))
        assertTrue(p.contains("Never correct"))
    }

    @Test fun trascrizioneEScenari() {
        assertEquals("PARLY: Hi\nLEARNER: Hello", Prompt.trascrizione(listOf(Turno(false, "Hi"), Turno(true, "Hello"))))
        assertEquals(6, Scenari.tutti.size)
        assertEquals("libera", Scenari.perId("sconosciuto").id)
        assertEquals(Livello.B1, Livello.da(null))
        assertEquals(Livello.C1, Livello.da("C1"))
    }
}

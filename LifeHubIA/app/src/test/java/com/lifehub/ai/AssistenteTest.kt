// LifeHub AI — test: l'assistente capisce le richieste e risponde con i dati giusti. © Roberto Di Flumeri
package com.lifehub.ai

import com.lifehub.ai.dominio.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class AssistenteTest {

    /** I testi attesi sono quelli italiani. */
    @Before fun lingua() { com.lifehub.ai.i18n.L10n.lang = "it" }
    private val oggi = LocalDate.of(2026, 12, 4)
    private fun capisci(s: String) = Assistente.capisci(s, oggi)

    @Test fun creaImpegnoConOrario() {
        val i = capisci("Riunione di progetto domani alle 10") as Intento.NuovoImpegno
        assertEquals("Riunione di progetto", i.titolo)
        assertEquals(oggi.plusDays(1), i.giorno)
        assertEquals(600, i.minuti)
    }

    @Test fun creaImpegnoConVerbo() {
        val i = capisci("Aggiungi dentista giovedì alle 16:30") as Intento.NuovoImpegno
        assertEquals("Dentista", i.titolo)
        assertEquals(LocalDate.of(2026, 12, 10), i.giorno)
        assertEquals(16 * 60 + 30, i.minuti)
    }

    @Test fun ricordamiSenzaOrarioDiventaAttivita() {
        val i = capisci("Ricordami di pagare la bolletta venerdì") as Intento.NuovaAttivita
        assertEquals("Pagare la bolletta", i.titolo)
        assertEquals(LocalDate.of(2026, 12, 11), i.scadenza)
    }

    @Test fun attivitaUrgente() {
        val i = capisci("Aggiungi attività: inviare il report urgente") as Intento.NuovaAttivita
        assertEquals("Inviare il report", i.titolo)
        assertEquals(Priorita.ALTA, i.priorita)
    }

    @Test fun spesaConCategoria() {
        val i = capisci("Ho speso 35 euro al supermercato") as Intento.NuovoMovimento
        assertEquals(TipoMovimento.USCITA, i.tipo)
        assertEquals(3500L, i.cent)
        assertEquals(CategoriaSpesa.SPESA, i.categoria)
        assertEquals("Supermercato", i.descrizione)
        assertEquals(oggi, i.giorno)
    }

    @Test fun spesaSenzaParolaEuroEDiIeri() {
        val i = capisci("ieri ho pagato 42,30 di benzina") as Intento.NuovoMovimento
        assertEquals(4230L, i.cent)
        assertEquals(CategoriaSpesa.TRASPORTI, i.categoria)
        assertEquals(oggi.minusDays(1), i.giorno)
        assertEquals("Benzina", i.descrizione)
    }

    @Test fun entrata() {
        val i = capisci("Ho ricevuto lo stipendio di 1.850 euro") as Intento.NuovoMovimento
        assertEquals(TipoMovimento.ENTRATA, i.tipo)
        assertEquals(185000L, i.cent)
        assertEquals(CategoriaSpesa.STIPENDIO, i.categoria)
    }

    @Test fun domande() {
        assertEquals(Intento.Agenda(oggi), capisci("Cosa ho in agenda oggi?"))
        assertEquals(Intento.Agenda(oggi.plusDays(1)), capisci("Che impegni ho domani?"))
        assertEquals(Intento.Scadenze, capisci("Quali documenti scadono?"))
        assertEquals(Intento.Consigli, capisci("Come posso risparmiare?"))
        assertEquals(Intento.DaFare, capisci("Cosa devo fare?"))
        assertEquals(Intento.Spese(null, YearMonth.of(2026, 12)), capisci("Quanto ho speso questo mese?"))
        assertEquals(Intento.Spese(CategoriaSpesa.RISTORANTI, YearMonth.of(2026, 11)), capisci("Quanto ho speso in ristoranti il mese scorso?"))
        assertEquals(Intento.Saldo, capisci("Qual è il mio saldo?"))
        assertEquals(Intento.AgendaSettimana, capisci("Cosa ho questa settimana?"))
        assertEquals(Intento.Salute, capisci("Come va con le abitudini?"))
        assertEquals(Intento.Obiettivi, capisci("A che punto sono i miei obiettivi?"))
        assertEquals(Intento.Riepilogo, capisci("riepilogo"))
    }

    @Test fun salutiEAiuto() {
        assertEquals(Intento.Saluto, capisci("Ciao!"))
        assertEquals(Intento.Grazie, capisci("grazie mille"))
        assertEquals(Intento.Aiuto, capisci("cosa sai fare?"))
        assertTrue(capisci("blablabla qwerty") is Intento.NonCapito)
    }

    @Test fun rispostaAgendaUsaIDati() {
        val s = Istantanea(oggi, impegni = listOf(
            Impegno(1, "Riunione di progetto", oggi.toEpochDay(), 600),
            Impegno(2, "Pausa pranzo", oggi.toEpochDay(), 780),
            Impegno(3, "Corso inglese", oggi.minusDays(7).toEpochDay(), 1110, ricorrenza = Ricorrenza.SETTIMANALE),
        ))
        val r = Assistente.rispondi(Intento.Agenda(oggi), s)
        assertTrue(r, r.startsWith("Oggi hai 3 impegni"))
        assertTrue(r.indexOf("Riunione") < r.indexOf("Pausa") && r.indexOf("Pausa") < r.indexOf("Corso inglese"))
        assertTrue(Assistente.rispondi(Intento.Agenda(oggi.plusDays(1)), s).contains("non hai impegni"))
    }

    @Test fun rispostaSpeseEBudget() {
        val s = Istantanea(oggi,
            movimenti = listOf(
                Movimento(1, TipoMovimento.USCITA, 8000, CategoriaSpesa.RISTORANTI, "Pizza", oggi.toEpochDay()),
                Movimento(2, TipoMovimento.USCITA, 4000, CategoriaSpesa.RISTORANTI, "Sushi", oggi.minusDays(1).toEpochDay()),
                Movimento(3, TipoMovimento.USCITA, 50000, CategoriaSpesa.CASA, "Affitto", oggi.minusDays(2).toEpochDay()),
            ),
            budget = listOf(Budget(CategoriaSpesa.RISTORANTI, 10000)),
        )
        val r = Assistente.rispondi(Intento.Spese(CategoriaSpesa.RISTORANTI, YearMonth.from(oggi)), s)
        assertTrue(r, r.contains("120,00 €") && r.contains("superato"))
        val tot = Assistente.rispondi(Intento.Spese(null, YearMonth.from(oggi)), s)
        assertTrue(tot, tot.contains("620,00 €") && tot.contains("Casa"))
    }

    @Test fun rispostaNuovaSpesaAvvisaBudget() {
        val s = Istantanea(oggi, budget = listOf(Budget(CategoriaSpesa.SPESA, 3000)))
        val r = Assistente.rispondi(Intento.NuovoMovimento(TipoMovimento.USCITA, 3500, CategoriaSpesa.SPESA, "Supermercato", oggi), s)
        assertTrue(r, r.contains("35,00 €") && r.contains("superato"))
    }

    @Test fun riepilogoNonVuoto() {
        val r = Assistente.riepilogo(Istantanea(oggi))
        assertTrue(r.contains("nessun impegno") && r.contains("💡"))
    }

    @Test fun salutoTradotto() {
        val s = Istantanea(LocalDate.of(2026, 12, 17))
        assertTrue(Assistente.rispondi(Intento.Saluto, s).contains("Come posso aiutarti oggi?"))
        com.lifehub.ai.i18n.L10n.lang = "en"
        try {
            val r = Assistente.rispondi(Intento.Saluto, s)
            assertTrue(r, r.contains("How can I help you today?") && !r.contains("Come posso"))
        } finally { com.lifehub.ai.i18n.L10n.lang = "it" }
    }
}

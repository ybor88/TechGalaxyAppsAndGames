// LifeHub AI — test: orari dei promemoria, riepilogo del mattino e dati di esempio. © Roberto Di Flumeri
package com.lifehub.ai

import com.lifehub.ai.dominio.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class AvvisiEsempiTest {

    /** I testi attesi sono quelli italiani. */
    @Before fun lingua() { com.lifehub.ai.i18n.L10n.lang = "it" }
    private val oggi = LocalDate.of(2026, 12, 4)

    @Test fun promemoriaQuindiciMinutiPrima() {
        val i = Impegno(1, "Riunione", oggi.toEpochDay(), 10 * 60, promemoria = 15)
        val l = Avvisi.traIntervallo(listOf(i), oggi.atTime(9, 0), oggi.atTime(10, 0))
        assertEquals(1, l.size)
        assertEquals(oggi.atTime(9, 45), l.first().quando)
        assertEquals("Riunione alle 10:00", Avvisi.testo(l.first()))
    }

    @Test fun nienteDoppioniNeIntervalliEsclusi() {
        val i = Impegno(1, "Riunione", oggi.toEpochDay(), 10 * 60, promemoria = 15)
        assertTrue(Avvisi.traIntervallo(listOf(i), oggi.atTime(9, 45), oggi.atTime(11, 0)).isEmpty()) // (da, a]
        assertTrue(Avvisi.traIntervallo(listOf(i.copy(promemoria = null)), oggi.atTime(9, 0), oggi.atTime(10, 0)).isEmpty())
        assertTrue(Avvisi.traIntervallo(listOf(i.copy(completato = true, giornoCompletato = oggi.toEpochDay())), oggi.atTime(9, 0), oggi.atTime(10, 0)).isEmpty())
    }

    @Test fun prossimoPromemoriaRicorrenteEGiornataIntera() {
        val corso = Impegno(1, "Corso", oggi.minusDays(7).toEpochDay(), 19 * 60, promemoria = 30, ricorrenza = Ricorrenza.SETTIMANALE)
        assertEquals(oggi.atTime(18, 30), Avvisi.prossimo(listOf(corso), oggi.atTime(12, 0))?.quando)
        assertEquals(oggi.plusDays(7).atTime(18, 30), Avvisi.prossimo(listOf(corso), oggi.atTime(19, 0))?.quando)
        val compleanno = Impegno(2, "Compleanno", oggi.plusDays(3).toEpochDay(), null, promemoria = 60 * 24)
        // senza orario: avviso alle 9 del giorno prima (24 ore di anticipo)
        assertEquals(oggi.plusDays(2).atTime(9, 0), Avvisi.prossimo(listOf(compleanno), LocalDateTime.of(oggi, java.time.LocalTime.NOON))?.quando)
        assertEquals("Compleanno domani", Avvisi.testo(Avvisi.prossimo(listOf(compleanno), LocalDateTime.of(oggi, java.time.LocalTime.NOON))!!))
        // anticipo breve su impegno senza orario: alle 9 del giorno stesso
        assertEquals(oggi.plusDays(3).atTime(9, 0), Avvisi.prossimo(listOf(compleanno.copy(promemoria = 15)), oggi.atTime(12, 0))?.quando)
        assertNull(Avvisi.prossimo(emptyList(), oggi.atStartOfDay()))
    }

    @Test fun riepilogoMattino() {
        assertNull(Avvisi.riepilogoMattino(Istantanea(oggi)))
        val s = Istantanea(oggi,
            impegni = listOf(Impegno(1, "Riunione", oggi.toEpochDay(), 600)),
            documenti = listOf(Documento(1, "Patente", TipoDocumento.PATENTE, scadenza = oggi.plusDays(10).toEpochDay())),
        )
        assertEquals("1 impegno (primo: Riunione alle 10:00) · Patente scade tra 10 giorni", Avvisi.riepilogoMattino(s))
    }

    @Test fun esempiComeNelDesign() {
        val s = Esempi.genera(oggi)
        assertEquals(listOf("Riunione di progetto", "Pausa pranzo", "Review rilasci SAP BTP", "Allenamento"), Ricorrenze.delGiorno(s.impegni, oggi).map { it.titolo })
        assertEquals(3, s.attivita.count { !it.completata && it.scadenza != null && it.scadenza!! <= oggi.plusDays(5).toEpochDay() })
        assertEquals(6000L, Suggerimenti.stimaRisparmioMensile(s))
        assertEquals("Puoi risparmiare circa 60 € al mese", Suggerimenti.delGiorno(s).titolo)
        assertTrue(Report.inRitardo(s.attivita, oggi).isEmpty())
        // ID univoci (Room li usa come chiave)
        assertEquals(s.movimenti.size, s.movimenti.map { it.id }.toSet().size)
    }

    @Test fun esempiValidiAncheAInizioMese() {
        // il 1° del mese non ci sono movimenti futuri e i suggerimenti non vanno in errore
        val inizio = LocalDate.of(2027, 3, 1)
        val s = Esempi.genera(inizio)
        assertTrue(s.movimenti.all { it.giorno <= inizio.toEpochDay() })
        assertTrue(Suggerimenti.tutti(s).isNotEmpty())
        assertTrue(Assistente.riepilogo(s).isNotBlank())
    }

    @Test fun utenteNuovoSenzaDati() {
        val primo = Suggerimenti.delGiorno(Istantanea(oggi))
        assertEquals("Inizia dall'assistente", primo.titolo)
        // nessun "0 minuti" a chi non ha ancora registrato nulla
        assertTrue(Suggerimenti.tutti(Istantanea(oggi)).none { Regex("\\b0 minuti").containsMatchIn(it.testo) })
    }
}

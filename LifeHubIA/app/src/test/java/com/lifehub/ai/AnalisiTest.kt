// LifeHub AI — test: ricorrenze, scadenze, abitudini, report e suggerimenti. © Roberto Di Flumeri
package com.lifehub.ai

import com.lifehub.ai.dominio.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class AnalisiTest {

    /** I testi attesi sono quelli italiani. */
    @Before fun lingua() { com.lifehub.ai.i18n.L10n.lang = "it" }
    private val oggi = LocalDate.of(2026, 12, 4)
    private fun g(d: LocalDate) = d.toEpochDay()

    @Test fun ricorrenze() {
        val sett = Impegno(titolo = "Corso", giorno = g(LocalDate.of(2026, 11, 6)), ricorrenza = Ricorrenza.SETTIMANALE)
        assertTrue(Ricorrenze.cadeIl(sett, oggi))
        assertFalse(Ricorrenze.cadeIl(sett, oggi.plusDays(1)))
        assertFalse(Ricorrenze.cadeIl(sett, LocalDate.of(2026, 10, 30))) // prima dell'inizio
        val mensile31 = Impegno(titolo = "Bonifico", giorno = g(LocalDate.of(2026, 1, 31)), ricorrenza = Ricorrenza.MENSILE)
        assertTrue(Ricorrenze.cadeIl(mensile31, LocalDate.of(2026, 2, 28)))
        assertTrue(Ricorrenze.cadeIl(mensile31, LocalDate.of(2026, 4, 30)))
        assertFalse(Ricorrenze.cadeIl(mensile31, LocalDate.of(2026, 4, 29)))
        val annuale = Impegno(titolo = "Compleanno", giorno = g(LocalDate.of(2020, 12, 4)), ricorrenza = Ricorrenza.ANNUALE)
        assertTrue(Ricorrenze.cadeIl(annuale, oggi))
        val giornaliera = Impegno(titolo = "Medicina", giorno = g(oggi.minusDays(10)), minuti = 480, ricorrenza = Ricorrenza.GIORNALIERA)
        assertTrue(Ricorrenze.cadeIl(giornaliera, oggi.plusDays(100)))
    }

    @Test fun ordineDelGiornoEcompletamentoRicorrente() {
        val l = listOf(
            Impegno(1, "B", g(oggi), 900), Impegno(2, "A", g(oggi), 600), Impegno(3, "Tutto il giorno", g(oggi), null),
        )
        assertEquals(listOf("Tutto il giorno", "A", "B"), Ricorrenze.delGiorno(l, oggi).map { it.titolo })
        val ric = Impegno(4, "Medicina", g(oggi.minusDays(3)), 480, ricorrenza = Ricorrenza.GIORNALIERA, completato = true, giornoCompletato = g(oggi))
        assertTrue(ric.completatoIl(g(oggi)))
        assertFalse(ric.completatoIl(g(oggi.plusDays(1))))
    }

    @Test fun scadenzeDocumenti() {
        val cie = Documento(1, "Carta d'identità", TipoDocumento.CIE, scadenza = g(oggi.plusDays(40)), preavvisoGiorni = 60)
        val patente = Documento(2, "Patente", TipoDocumento.PATENTE, scadenza = g(oggi.plusDays(400)))
        val bolletta = Documento(3, "Bolletta luce", TipoDocumento.BOLLETTA, scadenza = g(oggi.minusDays(2)))
        val spid = Documento(4, "SPID", TipoDocumento.SPID)
        assertEquals(StatoScadenza.IN_SCADENZA, Scadenze.stato(cie, oggi))
        assertEquals(StatoScadenza.VALIDO, Scadenze.stato(patente, oggi))
        assertEquals(StatoScadenza.SCADUTO, Scadenze.stato(bolletta, oggi))
        assertEquals(StatoScadenza.SENZA_SCADENZA, Scadenze.stato(spid, oggi))
        assertEquals(listOf("Bolletta luce", "Carta d'identità"), Scadenze.daGestire(listOf(cie, patente, bolletta, spid), oggi).map { it.nome })
        assertEquals("scaduto da 2 giorni", Scadenze.descrizione(bolletta, oggi))
        assertEquals("scade tra 40 giorni", Scadenze.descrizione(cie, oggi))
    }

    @Test fun serieAbitudini() {
        val acqua = Abitudine(1, "Acqua", TipoAbitudine.ACQUA, 8)
        val reg = listOf(
            RegistroAbitudine(1, g(oggi), 5), // oggi non ancora raggiunto: non interrompe la serie
            RegistroAbitudine(1, g(oggi.minusDays(1)), 8),
            RegistroAbitudine(1, g(oggi.minusDays(2)), 9),
            RegistroAbitudine(1, g(oggi.minusDays(3)), 3),
            RegistroAbitudine(1, g(oggi.minusDays(4)), 8),
        )
        assertEquals(2, Abitudini.serie(acqua, reg, oggi))
        assertEquals(3, Abitudini.serie(acqua, reg + RegistroAbitudine(1, g(oggi), 8), oggi))
        // 3 obiettivi raggiunti su 7 giorni = 42%
        assertEquals(42, Abitudini.completamentoSettimana(listOf(acqua), reg, oggi))
    }

    @Test fun reportFinanze() {
        val m = listOf(
            Movimento(1, TipoMovimento.ENTRATA, 200000, CategoriaSpesa.STIPENDIO, "Stipendio", g(oggi.withDayOfMonth(1))),
            Movimento(2, TipoMovimento.USCITA, 60000, CategoriaSpesa.CASA, "Affitto", g(oggi.withDayOfMonth(2)), ricorrente = true),
            Movimento(3, TipoMovimento.USCITA, 8000, CategoriaSpesa.SPESA, "Spesa", g(oggi)),
            Movimento(4, TipoMovimento.USCITA, 50000, CategoriaSpesa.SVAGO, "Viaggio", g(LocalDate.of(2026, 11, 20))),
        )
        val t = Report.totali(m, YearMonth.of(2026, 12))
        assertEquals(200000L, t.entrateCent)
        assertEquals(68000L, t.usciteCent)
        assertEquals(66, t.risparmioPerc)
        assertEquals(listOf(CategoriaSpesa.CASA, CategoriaSpesa.SPESA), Report.spesePerCategoria(m, YearMonth.of(2026, 12)).map { it.first })
        assertEquals(6, Report.andamento(m, oggi).size)
        assertEquals(50000L, Report.andamento(m, oggi)[4].usciteCent) // novembre
        // affitto fisso + 80 € variabili in 4 giorni → 80 * 31 / 4 = 620 €
        assertEquals(60000L + 62000L, Report.proiezioneUscite(m, oggi))
    }

    @Test fun attivitaInRitardoEOrdine() {
        val a = listOf(
            Attivita(1, "Senza data"),
            Attivita(2, "Scaduta", scadenza = g(oggi.minusDays(1))),
            Attivita(3, "Oggi alta", priorita = Priorita.ALTA, scadenza = g(oggi)),
            Attivita(4, "Oggi bassa", priorita = Priorita.BASSA, scadenza = g(oggi)),
            Attivita(5, "Fatta", completata = true, completataIl = g(oggi)),
        )
        assertEquals(listOf("Scaduta"), Report.inRitardo(a, oggi).map { it.titolo })
        assertEquals(listOf("Scaduta", "Oggi alta", "Oggi bassa", "Senza data"), Report.daFare(a, oggi).map { it.titolo })
        assertEquals(1, Report.completatePerGiorno(a, oggi)[4]) // venerdì
    }

    @Test fun stimaRisparmioDaSpeseRicorrenti() {
        val m = listOf(
            Movimento(1, TipoMovimento.USCITA, 1799, CategoriaSpesa.ABBONAMENTI, "Netflix", g(oggi.withDayOfMonth(1)), ricorrente = true),
            Movimento(2, TipoMovimento.USCITA, 1099, CategoriaSpesa.ABBONAMENTI, "Spotify", g(oggi.withDayOfMonth(2)), ricorrente = true),
            Movimento(3, TipoMovimento.USCITA, 4900, CategoriaSpesa.ABBONAMENTI, "Palestra", g(LocalDate.of(2026, 11, 3)), ricorrente = true),
            Movimento(4, TipoMovimento.USCITA, 2999, CategoriaSpesa.ABBONAMENTI, "DAZN", g(LocalDate.of(2026, 11, 5)), ricorrente = true),
            Movimento(5, TipoMovimento.USCITA, 2999, CategoriaSpesa.ABBONAMENTI, "DAZN", g(LocalDate.of(2026, 10, 5)), ricorrente = true),
            Movimento(6, TipoMovimento.USCITA, 60000, CategoriaSpesa.CASA, "Affitto", g(oggi), ricorrente = true), // essenziale: non conta
        )
        val s = Istantanea(oggi, movimenti = m)
        // DAZN contato una sola volta: 17,99 + 10,99 + 49 + 29,99 = 107,97 → 40% = 43,19 → 45 € (5 € più vicini)
        assertEquals(4, Suggerimenti.ricorrentiNonEssenziali(s).size)
        assertEquals(4500L, Suggerimenti.stimaRisparmioMensile(s))
        assertTrue(Suggerimenti.tutti(s).any { it.titolo.contains("45 €") })
    }

    @Test fun suggerimentiPriorita() {
        val s = Istantanea(oggi,
            documenti = listOf(Documento(1, "Patente", TipoDocumento.PATENTE, scadenza = g(oggi.minusDays(1)))),
            attivita = listOf(Attivita(1, "Report", scadenza = g(oggi.minusDays(2)))),
        )
        val l = Suggerimenti.tutti(s)
        assertEquals("Patente è scaduto", l.first().titolo)
        assertEquals("Patente è scaduto", Suggerimenti.delGiorno(s).titolo)
        assertTrue(l.any { it.area == AreaSuggerimento.ATTIVITA })
        assertTrue(l.any { it.area == AreaSuggerimento.SALUTE }) // 0 minuti di attività fisica
    }

    @Test fun budgetSuperatoSegnalato() {
        val s = Istantanea(oggi,
            movimenti = listOf(Movimento(1, TipoMovimento.USCITA, 25000, CategoriaSpesa.RISTORANTI, "Cene", g(oggi))),
            budget = listOf(Budget(CategoriaSpesa.RISTORANTI, 20000)),
        )
        assertTrue(Suggerimenti.tutti(s).any { it.titolo == "Budget Ristoranti e bar superato" && it.testo.contains("+25%") })
    }

    @Test fun obiettivoPercentuale() {
        assertEquals(45, Obiettivo(titolo = "Risparmio", area = AreaObiettivo.FINANZE, traguardo = 1000.0, attuale = 450.0).percentuale)
        assertEquals(100, Obiettivo(titolo = "Km", area = AreaObiettivo.SALUTE, traguardo = 100.0, attuale = 130.0).percentuale)
        assertTrue(Obiettivo(titolo = "Km", area = AreaObiettivo.SALUTE, traguardo = 100.0, attuale = 100.0).raggiunto)
    }
}

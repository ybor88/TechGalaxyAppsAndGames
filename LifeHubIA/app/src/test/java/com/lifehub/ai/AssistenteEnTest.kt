// LifeHub AI — test: l'assistente capisce anche le richieste in inglese (switch EN). © Roberto Di Flumeri
package com.lifehub.ai

import com.lifehub.ai.dominio.*
import com.lifehub.ai.i18n.L10n
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class AssistenteEnTest {

    @Before fun inglese() { L10n.lang = "en" }
    @After fun italiano() { L10n.lang = "it" }

    private val oggi = LocalDate.of(2026, 12, 4) // venerdì
    private fun capisci(s: String) = Assistente.capisci(s, oggi)

    @Test fun meetingTomorrowAt10() {
        val i = capisci("Project meeting tomorrow at 10") as Intento.NuovoImpegno
        assertEquals("Project meeting", i.titolo)
        assertEquals(oggi.plusDays(1), i.giorno)
        assertEquals(600, i.minuti)
    }

    @Test fun dentistThursdayPm() {
        val i = capisci("Add dentist on Thursday at 4:30pm") as Intento.NuovoImpegno
        assertEquals("Dentist", i.titolo)
        assertEquals(LocalDate.of(2026, 12, 10), i.giorno)
        assertEquals(16 * 60 + 30, i.minuti)
    }

    @Test fun remindMeBecomesTask() {
        val i = capisci("Remind me to pay the bill on Friday") as Intento.NuovaAttivita
        assertEquals("Pay the bill", i.titolo)
        assertEquals(LocalDate.of(2026, 12, 11), i.scadenza)
    }

    @Test fun spentAtSupermarket() {
        val i = capisci("I spent 35 euros at the supermarket") as Intento.NuovoMovimento
        assertEquals(TipoMovimento.USCITA, i.tipo)
        assertEquals(3500L, i.cent)
        assertEquals(CategoriaSpesa.SPESA, i.categoria)
        assertEquals("Supermarket", i.descrizione)
    }

    @Test fun spentOnFuelWithDecimals() {
        val i = capisci("I spent 25.50 euros on fuel") as Intento.NuovoMovimento
        assertEquals(2550L, i.cent)
        assertEquals(CategoriaSpesa.TRASPORTI, i.categoria)
        assertEquals("Fuel", i.descrizione)
    }

    @Test fun salaryIsIncome() {
        val i = capisci("I received 2000 euros salary") as Intento.NuovoMovimento
        assertEquals(TipoMovimento.ENTRATA, i.tipo)
        assertEquals(CategoriaSpesa.STIPENDIO, i.categoria)
    }

    @Test fun questions() {
        assertEquals(Intento.Agenda(oggi), capisci("What do I have today?"))
        assertEquals(Intento.Agenda(oggi.plusDays(1)), capisci("What do I have tomorrow?"))
        assertEquals(Intento.DaFare, capisci("What do I have to do?"))
        assertEquals(Intento.Scadenze, capisci("Which documents are expiring?"))
        assertEquals(Intento.Consigli, capisci("How can I save?"))
        assertEquals(Intento.Spese(null, YearMonth.from(oggi)), capisci("How much did I spend this month?"))
        assertEquals(Intento.Spese(null, YearMonth.from(oggi).minusMonths(1)), capisci("How much did I spend last month?"))
        assertEquals(Intento.Aiuto, capisci("help"))
        assertEquals(Intento.Saluto, capisci("Hello"))
    }

    @Test fun examplesAreUnderstood() {
        Assistente.esempi.forEach { e -> assertTrue(e, capisci(e) !is Intento.NonCapito) }
    }

    @Test fun repliesInEnglish() {
        val s = Esempi.genera(oggi)
        assertTrue(Assistente.rispondi(Intento.Grazie, s).startsWith("You're welcome"))
        assertTrue(Formati.relativo(oggi.plusDays(1), oggi) == "tomorrow")
    }
}

// LifeHub AI — dati di esempio (fittizi) per provare l'app subito: impegni, spese, documenti, salute, obiettivi. © Roberto Di Flumeri
package com.lifehub.ai.dominio

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

object Esempi {
    fun genera(oggi: LocalDate): Istantanea {
        fun g(d: LocalDate) = d.toEpochDay()
        val o = g(oggi)

        val impegni = listOf(
            Impegno(1, "Riunione di progetto", o, 10 * 60, 60, CategoriaImpegno.LAVORO, "Sala Orione", completato = true, giornoCompletato = o),
            Impegno(2, "Pausa pranzo", o, 13 * 60, 45, CategoriaImpegno.PERSONALE),
            Impegno(3, "Review rilasci SAP BTP", o, 15 * 60 + 30, 60, CategoriaImpegno.LAVORO, "Teams"),
            Impegno(4, "Allenamento", o, 18 * 60 + 30, 60, CategoriaImpegno.SALUTE, "Palestra"),
            Impegno(5, "Dentista", g(oggi.plusDays(2)), 16 * 60, 45, CategoriaImpegno.SALUTE, "Studio Bianchi"),
            Impegno(6, "Cena con Giulia e Marco", g(oggi.plusDays(1)), 20 * 60 + 30, 120, CategoriaImpegno.PERSONALE, "Trattoria da Mario"),
            Impegno(7, "Corso di inglese", g(oggi.minusDays(14).with(DayOfWeek.TUESDAY)), 19 * 60, 90, CategoriaImpegno.STUDIO, ricorrenza = Ricorrenza.SETTIMANALE),
            Impegno(8, "Compleanno di mamma", g(oggi.plusDays(9)).let { d -> g(LocalDate.ofEpochDay(d).minusYears(3)) }, null, 60, CategoriaImpegno.FAMIGLIA, ricorrenza = Ricorrenza.ANNUALE, promemoria = 60 * 24),
            Impegno(10, "Colloquio annuale", g(oggi.plusDays(3)), 11 * 60, 60, CategoriaImpegno.LAVORO),
        )

        val attivita = listOf(
            Attivita(1, "Preparare le slide della demo", "Lavoro", Priorita.ALTA, o),
            Attivita(2, "Chiamare il commercialista", "Casa", Priorita.MEDIA, g(oggi.plusDays(1))),
            Attivita(3, "Rinnovare l'assicurazione auto", "Casa", Priorita.ALTA, g(oggi.plusDays(5))),
            Attivita(4, "Leggere la documentazione CAP", "Formazione", Priorita.BASSA, null),
            Attivita(5, "Inviare il report settimanale", "Lavoro", Priorita.MEDIA, g(oggi.minusDays(1)), true, g(oggi.minusDays(1))),
            Attivita(6, "Prenotare il tagliando", "Casa", Priorita.MEDIA, null, true, g(oggi.minusDays(2))),
            Attivita(7, "Aggiornare il CV", "Personale", Priorita.BASSA, null, true, o),
            Attivita(8, "Pagare la TARI", "Casa", Priorita.ALTA, g(oggi.minusDays(3)), true, g(oggi.minusDays(3))),
        )

        // Movimenti: 6 mesi di storico con stipendio, spese fisse e variabili
        val movimenti = mutableListOf<Movimento>()
        var id = 1L
        val corrente = YearMonth.from(oggi)
        for (k in 5 downTo 0) {
            val mese = corrente.minusMonths(k.toLong())
            fun giorno(d: Int): Long? {
                val dd = mese.atDay(minOf(d, mese.lengthOfMonth()))
                return if (dd.isAfter(oggi)) null else g(dd)
            }
            fun add(tipo: TipoMovimento, cent: Long, c: CategoriaSpesa, descr: String, d: Int, ric: Boolean = false) {
                giorno(d)?.let { movimenti += Movimento(id++, tipo, cent, c, descr, it, ric) }
            }
            val varia = (k * 7) % 5 // piccola variazione tra i mesi
            add(TipoMovimento.ENTRATA, 215000, CategoriaSpesa.STIPENDIO, "Stipendio", 1, true)
            if (k == 2) add(TipoMovimento.ENTRATA, 35000, CategoriaSpesa.ENTRATE_EXTRA, "Progetto freelance", 18)
            add(TipoMovimento.USCITA, 65000, CategoriaSpesa.CASA, "Affitto", 2, true)
            add(TipoMovimento.USCITA, 7800 + varia * 600L, CategoriaSpesa.BOLLETTE, "Bolletta luce e gas", 6, true)
            add(TipoMovimento.USCITA, 2490, CategoriaSpesa.BOLLETTE, "Internet fibra", 3, true)
            add(TipoMovimento.USCITA, 1799, CategoriaSpesa.ABBONAMENTI, "Netflix", 4, true)
            add(TipoMovimento.USCITA, 1099, CategoriaSpesa.ABBONAMENTI, "Spotify", 5, true)
            add(TipoMovimento.USCITA, 3499, CategoriaSpesa.ABBONAMENTI, "DAZN", 5, true)
            add(TipoMovimento.USCITA, 4900, CategoriaSpesa.ABBONAMENTI, "Palestra", 1, true)
            add(TipoMovimento.USCITA, 899, CategoriaSpesa.ABBONAMENTI, "Disney+", 7, true)
            add(TipoMovimento.USCITA, 2200, CategoriaSpesa.ABBONAMENTI, "ChatGPT Plus", 8, true)
            add(TipoMovimento.USCITA, 499, CategoriaSpesa.ABBONAMENTI, "Amazon Prime", 9, true)
            add(TipoMovimento.USCITA, 6230 + varia * 450L, CategoriaSpesa.SPESA, "Supermercato", 3)
            add(TipoMovimento.USCITA, 4870, CategoriaSpesa.SPESA, "Esselunga", 10)
            add(TipoMovimento.USCITA, 5510 - varia * 300L, CategoriaSpesa.SPESA, "Supermercato", 17)
            add(TipoMovimento.USCITA, 6040, CategoriaSpesa.SPESA, "Spesa settimanale", 24)
            add(TipoMovimento.USCITA, 5500, CategoriaSpesa.TRASPORTI, "Benzina", 4)
            add(TipoMovimento.USCITA, 5200, CategoriaSpesa.TRASPORTI, "Benzina", 19)
            add(TipoMovimento.USCITA, 3200 + varia * 500L, CategoriaSpesa.RISTORANTI, "Pizza con amici", 6)
            add(TipoMovimento.USCITA, 1850, CategoriaSpesa.RISTORANTI, "Pranzo fuori", 13)
            add(TipoMovimento.USCITA, 4500, CategoriaSpesa.RISTORANTI, "Cena sushi", 21)
            add(TipoMovimento.USCITA, 2390, CategoriaSpesa.SALUTE, "Farmacia", 11)
            if (k % 2 == 0) add(TipoMovimento.USCITA, 7990, CategoriaSpesa.SHOPPING, "Scarpe", 15)
            if (k == 3) add(TipoMovimento.USCITA, 42000, CategoriaSpesa.SVAGO, "Weekend a Firenze", 20)
            add(TipoMovimento.USCITA, 1500, CategoriaSpesa.SVAGO, "Cinema", 26)
        }
        val budget = listOf(
            Budget(CategoriaSpesa.SPESA, 30000), Budget(CategoriaSpesa.RISTORANTI, 15000),
            Budget(CategoriaSpesa.TRASPORTI, 15000), Budget(CategoriaSpesa.SHOPPING, 10000), Budget(CategoriaSpesa.ABBONAMENTI, 16000),
        )

        val documenti = listOf(
            Documento(1, "Carta d'identità", TipoDocumento.CIE, g(oggi.plusDays(214)), 60, "CA12345AB"),
            Documento(2, "Patente di guida", TipoDocumento.PATENTE, g(oggi.plusYears(3).plusDays(40)), 60, "U1X2Y3Z4"),
            Documento(3, "Assicurazione auto", TipoDocumento.ASSICURAZIONE, g(oggi.plusDays(25)), 30, importoCent = 48000),
            Documento(4, "Revisione auto", TipoDocumento.REVISIONE, g(oggi.plusDays(120)), 30),
            Documento(5, "Bolletta luce e gas", TipoDocumento.BOLLETTA, g(oggi.plusDays(12)), 7, importoCent = 9600),
            Documento(6, "SPID", TipoDocumento.SPID, null, 30, note = "Credenziali su Poste ID"),
            Documento(7, "Tessera sanitaria", TipoDocumento.TESSERA_SANITARIA, g(oggi.plusYears(2)), 30),
            Documento(8, "Bollo auto", TipoDocumento.BOLLO, g(oggi.plusDays(70)), 15, importoCent = 21400),
        )

        val abitudini = listOf(
            Abitudine(1, "Bere acqua", TipoAbitudine.ACQUA, 8),
            Abitudine(2, "Passi", TipoAbitudine.PASSI, 8000),
            Abitudine(3, "Sonno", TipoAbitudine.SONNO, 7),
            Abitudine(4, "Meditazione", TipoAbitudine.MEDITAZIONE, 10),
        )
        val registro = mutableListOf<RegistroAbitudine>()
        for (d in 0..20) {
            val giorno = g(oggi.minusDays(d.toLong()))
            val r = (d * 37 + 11) % 10
            registro += RegistroAbitudine(1, giorno, if (d == 0) 5 else if (r < 8) 8 + r % 2 else 6)
            registro += RegistroAbitudine(2, giorno, if (d == 0) 4320 else 6000 + r * 450)
            registro += RegistroAbitudine(3, giorno, if (r < 6) 7 else 6)
            if (d in 1..6 || r < 4) registro += RegistroAbitudine(4, giorno, 10)
        }

        val allenamenti = listOf(
            Allenamento(1, TipoAllenamento.PALESTRA, 50, g(oggi.minusDays(1))),
            Allenamento(2, TipoAllenamento.CORSA, 35, g(oggi.minusDays(3))),
            Allenamento(3, TipoAllenamento.CAMMINATA, 30, g(oggi.minusDays(4))),
            Allenamento(4, TipoAllenamento.YOGA, 25, g(oggi.minusDays(8))),
            Allenamento(5, TipoAllenamento.CORSA, 40, g(oggi.minusDays(10))),
            Allenamento(6, TipoAllenamento.BICI, 60, g(oggi.minusDays(12))),
        )

        val obiettivi = listOf(
            Obiettivo(1, "Fondo emergenza", AreaObiettivo.FINANZE, 3000.0, 1850.0, "€", g(oggi.plusMonths(4))),
            Obiettivo(2, "Correre 100 km", AreaObiettivo.SALUTE, 100.0, 62.0, "km", g(oggi.plusDays(40))),
            Obiettivo(3, "Leggere 12 libri", AreaObiettivo.PERSONALE, 12.0, 9.0, "libri", g(oggi.withDayOfYear(oggi.lengthOfYear()))),
            Obiettivo(4, "Certificazione SAP BTP", AreaObiettivo.CARRIERA, 100.0, 60.0, "%", g(oggi.plusMonths(2))),
        )

        return Istantanea(oggi, "", impegni, attivita, movimenti, budget, documenti, abitudini, registro, allenamenti, obiettivi)
    }
}

// PayRecap — © Roberto Di Flumeri
package com.payrecap.app

import com.payrecap.app.dominio.Cedolino
import com.payrecap.app.dominio.LettoreGriglia
import com.payrecap.app.dominio.ModuloNoto
import com.payrecap.app.dominio.ParserCedolino
import com.payrecap.app.dominio.Pezzo
import com.payrecap.app.i18n.L10n
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/** Cedolini fittizi di formati diversi, letti con la posizione delle parole (vedi test_cedolini/genera_modelli.py). */
class LettoreGrigliaTest {
    @Before fun lingua() { L10n.lang = "it" }

    private fun pezzi(righe: List<String>) = righe.filter { it.isNotBlank() }.map { r -> r.split('\t').let { Pezzo(it[0], it[1].toFloat(), it[2].toFloat(), it[3].toFloat(), it[4].toFloat(), it.getOrNull(5)?.ifEmpty { null }) } }
    private fun modello(nome: String) = pezzi(javaClass.getResource("/$nome.tsv")!!.readText().lines())
    private fun leggi(p: List<Pezzo>) = ParserCedolino.analizza(LettoreGriglia.righeDiTesto(p), 2025, 1, null, p)

    private fun vale(atteso: Double, letto: Double?) = assertEquals(atteso, letto ?: Double.NaN, 0.001)

    private fun controllaCaselle(c: Cedolino) {
        assertEquals(5, c.mese); assertEquals(2026, c.anno)
        vale(1953.01, c.lordo); vale(1488.0, c.netto); vale(1771.53, c.imponibileFiscale); vale(229.25, c.irpef)
        vale(27.40, c.addizionaleRegionale); vale(9.10, c.addizionaleComunale); vale(181.48, c.contributiPrevidenziali)
        assertEquals("METALMECCANICI ARTIGIANI", c.ccnl); assertEquals("4°", c.livello); assertEquals("Officine Aurora S.r.l.", c.azienda)
        vale(78.67, c.ferieMaturate); vale(40.0, c.ferieGodute); vale(38.67, c.ferieResidue); assertEquals(Cedolino.UNITA_ORE, c.unitaFerie)
        vale(27.33, c.rolMaturati); vale(16.0, c.rolGoduti); vale(11.33, c.rolResidui)
        assertNull(c.scadenza)
    }

    @Test fun caselleConEtichettaSopra() = controllaCaselle(leggi(modello("modello_caselle")).cedolino)

    /** Le stesse caselle con le parole come le dà PdfBox sul telefono: più basse e con due etichette unite. */
    @Test fun caselleLetteSulTelefono() = controllaCaselle(leggi(modello("modello_caselle_telefono")).cedolino)

    @Test fun caselleConPosizioniImprecise() {
        // come dall'OCR: ogni parola spostata e di altezza un po' diversa
        val p = modello("modello_caselle").mapIndexed { i, z -> val d = ((i * 37) % 7 - 3) * 0.18f; z.copy(y0 = z.y0 + d, y1 = z.y1 + d * 0.5f, x0 = z.x0 + d) }
        controllaCaselle(leggi(p).cedolino)
    }

    @Test fun tabellaFerieGirataELettereDistanziate() {
        val c = leggi(modello("modello_girato")).cedolino
        assertEquals(4, c.mese); assertEquals(2026, c.anno)
        vale(1520.40, c.lordo); vale(1232.0, c.netto); vale(121.18, c.irpef); vale(139.72, c.contributiPrevidenziali)
        vale(18.30, c.addizionaleRegionale); vale(9.20, c.addizionaleComunale)
        vale(11.67, c.ferieMaturate); vale(2.0, c.ferieGodute); vale(9.67, c.ferieResidue)
        vale(22.0, c.rolMaturati); vale(6.0, c.rolGoduti); vale(16.0, c.rolResidui)
        assertEquals("C1", c.livello); assertEquals("Tempo indeterminato", c.tipoContratto); assertEquals("Cooperative Sociali", c.ccnl)
    }

    @Test fun entePubblico() {
        val c = leggi(modello("modello_pubblico")).cedolino
        assertEquals(3, c.mese)
        vale(2310.55, c.lordo); vale(1670.48, c.netto); vale(342.77, c.irpef); vale(251.90, c.contributiPrevidenziali)
        vale(24.40, c.addizionaleRegionale); vale(9.0, c.addizionaleComunale); vale(2058.65, c.imponibileFiscale)
        assertEquals("D3", c.livello)
    }

    /** Modulo con etichette abbreviate ("TOT.CTR PREVID.", "CTR IVS") e scritte verticali; è una tredicesima. */
    private fun controllaTredicesima(r: ParserCedolino.Risultato) {
        val c = r.cedolino
        assertEquals(12, c.mese); assertEquals(2026, c.anno); assertEquals(true, c.aggiuntiva)
        vale(1508.81, c.lordo); vale(1066.0, c.netto); vale(1308.62, c.imponibileFiscale); vale(300.98, c.irpef); vale(138.59, c.contributiPrevidenziali)
        assertEquals("METALMECCANICA - P.M.I.", c.ccnl); assertEquals("1°", c.livello); assertEquals("Tempo pieno", c.tipoContratto); assertEquals("ROSSI IMPIANTI SRL", c.azienda)
        vale(16.70, c.ferieMaturate); vale(13.60, c.ferieGodute); vale(3.10, c.ferieResidue)
        vale(86.70, c.rolMaturati); vale(11.0, c.rolGoduti); vale(75.70, c.rolResidui)
        assertNull(c.addizionaleRegionale); assertNull(c.scadenza)
        assertEquals(emptyList<String>(), r.campiMancanti)
    }

    @Test fun tredicesimaACaselleAbbreviate() = controllaTredicesima(leggi(modello("modello_giotto")))

    @Test fun libroUnicoConRiepilogoInFondo() {
        val r = leggi(modello("modello_moderno")); val c = r.cedolino
        assertEquals(7, c.mese); assertEquals(2026, c.anno); assertEquals(false, c.aggiuntiva)
        vale(3433.88, c.lordo); vale(2311.14, c.netto); vale(3108.0, c.imponibileFiscale); vale(669.36, c.irpef); vale(325.88, c.contributiPrevidenziali)
        vale(94.74, c.addizionaleRegionale); vale(32.76, c.addizionaleComunale)
        assertEquals("Metalmeccanici industria", c.ccnl); assertEquals("B2", c.livello); assertEquals("Tempo indeterminato", c.tipoContratto); assertEquals("AURORA TECHNOLOGY SERVICES S.R.L", c.azienda)
        vale(80.80, c.ferieMaturate); vale(56.0, c.ferieGodute); vale(24.80, c.ferieResidue); assertEquals(Cedolino.UNITA_ORE, c.unitaFerie)
        vale(271.67, c.rolMaturati); vale(8.0, c.rolGoduti); vale(263.67, c.rolResidui); vale(19.60, c.straordinarioPagate)
        assertEquals(emptyList<String>(), r.campiMancanti)
    }

    @Test fun numeriLettiMaleDallOcr() {
        assertEquals(1681.02, LettoreGriglia.numeroDi("1.68l,O2")!!, 0.001)
        assertNull(LettoreGriglia.numeroDi("C2")); assertNull(LettoreGriglia.numeroDi("12/2026")); assertNull(LettoreGriglia.numeroDi("S.p.A."))
        val p = listOf(Pezzo("Nelto", 10f, 10f, 40f, 20f), Pezzo("in", 43f, 10f, 50f, 20f), Pezzo("busta", 53f, 10f, 80f, 20f), Pezzo("1.681", 120f, 10f, 145f, 20f), Pezzo(",02", 146f, 10f, 156f, 20f))
        assertEquals(1681.02, leggi(p).cedolino.netto!!, 0.001)
    }

    @Test fun periodoDalNomeDelFile() {
        for (n in listOf("busta_paga_novembre_2026.pdf", "cedolino 2026-11.pdf", "11-2026.pdf")) {
            val c = ParserCedolino.analizza("Netto 1.000,00", 2025, 7, n).cedolino
            assertEquals(n, 11, c.mese); assertEquals(n, 2026, c.anno)
        }
    }

    /** Facoltativo: PAYRECAP_TSV=a.tsv;b.tsv stampa come viene letto un documento reale (più letture si completano). */
    @Test fun documentoEsterno() {
        val f = System.getenv("PAYRECAP_TSV") ?: return
        val r = f.split(';').map { leggi(pezzi(File(it).readLines())) }
        r.forEach { println("ESTERNO " + it.punti + " " + it.cedolino.copy(testoEstratto = "") + it.campiMancanti) }
        val t = r.sortedByDescending { it.punti }.let { l -> l.drop(1).fold(l[0]) { a, b -> ParserCedolino.completa(a, b) } }
        println("ESTERNO INSIEME " + t.cedolino.copy(testoEstratto = "") + t.campiMancanti)
    }

    /** Fac-simile INAIL (dati fittizi) in un'immagine di 628 punti: etichette illeggibili, caselle rilette da vicino. */
    @Test fun moduloConosciutoInUnImmaginePiccola() {
        for (n in listOf("modulo_facsimile_whatsapp")) {
            val r = leggi(modello(n)); val c = r.cedolino
            assertEquals(11, r.campiRiconosciuti); assertEquals(true, r.quadra)
            assertEquals(11, c.mese); assertEquals(2025, c.anno)
            vale(1907.05, c.lordo); vale(1447.0, c.netto); vale(1659.15, c.imponibileFiscale); vale(290.51, c.irpef); vale(169.90, c.contributiPrevidenziali)
            vale(0.0, c.addizionaleRegionale); vale(0.0, c.addizionaleComunale) // 169,90 + 290,51 sono già tutte le trattenute
            vale(14.67, c.ferieMaturate); vale(32.0, c.ferieGodute); vale(-17.33, c.ferieResidue)
            vale(3.33, c.rolMaturati); vale(4.0, c.rolGoduti); vale(-0.67, c.rolResidui)
            assertEquals("AF PORTO", c.ccnl); assertEquals("3°", c.livello); assertEquals("AZIENDA FITTIZIA", c.azienda)
        }
    }

    /** Lo stesso modulo con altri numeri: ferie, permessi e livello non devono dipendere dal primo esempio. */
    @Test fun moduloConosciutoConAltriNumeri() {
        val r = leggi(modello("modulo_altri_numeri")); val c = r.cedolino
        assertEquals(11, r.campiRiconosciuti); assertEquals("5°", c.livello); vale(1907.05, c.lordo); vale(1447.0, c.netto)
        vale(13.33, c.ferieMaturate); vale(16.0, c.ferieGodute); vale(-2.67, c.ferieResidue)
        vale(10.17, c.rolMaturati); vale(5.0, c.rolGoduti); vale(5.17, c.rolResidui)
    }

    /** Gli altri formati non devono essere scambiati per il modulo conosciuto. */
    @Test fun gliAltriFormatiNonSonoIlModulo() {
        for (n in listOf("modello_caselle", "modello_giotto", "modello_moderno", "modello_pubblico", "modello_girato")) assertNull(ModuloNoto.trova(modello(n)))
    }
}

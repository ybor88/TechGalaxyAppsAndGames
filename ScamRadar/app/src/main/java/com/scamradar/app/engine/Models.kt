// Copyright © Roberto Di Flumeri
package com.scamradar.app.engine

import com.scamradar.app.i18n.tr

/** Il semaforo finale. */
enum class Verdict(private val titleEn: String, private val titleIt: String, private val subtitleEn: String, private val subtitleIt: String) {
    SAFE("Safe", "Sicuro", "No suspicious signs found", "Nessun segnale sospetto trovato"),
    CAUTION("Caution", "Attenzione", "Some things aren't clear", "Alcuni elementi non sono chiari"),
    SCAM("Likely scam", "Truffa probabile", "Don't click and don't reply", "Non cliccare e non rispondere");

    val title: String get() = tr(titleEn, titleIt)
    val subtitle: String get() = tr(subtitleEn, subtitleIt)
}

/** Gravità di un segnale: decide il colore con cui viene mostrato. GOOD è un segnale rassicurante. */
enum class Severity { GOOD, INFO, LOW, MEDIUM, HIGH, CRITICAL }

/**
 * Un motivo del verdetto, scritto per chi non è esperto.
 * [points] pesa nel punteggio (vedi [Analyzer.verdictFor]); [decisive] porta da solo al rosso.
 */
data class Finding(
    val severity: Severity,
    val title: String,
    val detail: String,
    val points: Int = defaultPoints(severity),
    val decisive: Boolean = severity == Severity.CRITICAL,
) {
    companion object {
        fun defaultPoints(s: Severity) = when (s) {
            Severity.GOOD, Severity.INFO -> 0
            Severity.LOW -> 1
            Severity.MEDIUM -> 2
            Severity.HIGH -> 4
            Severity.CRITICAL -> 10
        }
    }
}

/** I tipi di truffa riconosciuti: servono a dare consigli mirati. */
enum class ScamType(private val labelEn: String, private val labelIt: String) {
    PACCO("Fake parcel or courier", "Finto pacco o corriere"),
    BANCA("Fake bank or Poste", "Finta banca o Poste"),
    FAMILIARE("Fake relative", "Finto parente"),
    INVESTIMENTO("Fake investment", "Finto investimento"),
    LAVORO("Fake job offer", "Finta offerta di lavoro"),
    PREMIO("Fake prize or gift", "Finto premio o regalo"),
    ENTE("Fake public body or fine", "Finto ente pubblico o multa"),
    BOLLETTA("Fake bill or supplier", "Finta bolletta o fornitore"),
    ACCOUNT("Fake account lock", "Finto blocco dell'account"),
    ANNUNCI("Classified-ads scam", "Truffa su siti di annunci"),
    ASSISTENZA("Fake tech support", "Finta assistenza tecnica");

    val label: String get() = tr(labelEn, labelIt)
}

/** Il risultato del controllo di un link. */
data class LinkReport(
    val original: String,
    val host: String,
    val finalUrl: String? = null,
    val finalHost: String? = null,
    val ageDays: Long? = null,
    val listed: Boolean = false,
    val official: String? = null,
    val findings: List<Finding> = emptyList(),
    val onlineChecked: Boolean = false,
)

data class AdviceSection(val title: String, val items: List<String>)

data class Analysis(
    val text: String,
    val verdict: Verdict,
    val score: Int,
    val findings: List<Finding>,
    val types: Set<ScamType>,
    val links: List<LinkReport>,
    val advice: List<AdviceSection>,
)

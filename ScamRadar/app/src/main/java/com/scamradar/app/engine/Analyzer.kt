// Copyright © Roberto Di Flumeri
package com.scamradar.app.engine

import com.scamradar.app.i18n.tr

/**
 * Mette insieme segnali del testo e dei link e decide il semaforo.
 *
 * L'analisi avviene in due tempi: [linkReports] fa i controlli sul telefono (subito, anche offline);
 * i controlli online (età del sito, liste di siti pericolosi, link accorciati) aggiungono segnali ai
 * [LinkReport] e poi [analyze] ricalcola il verdetto.
 */
object Analyzer {

    const val SCAM_SCORE = 6
    const val CAUTION_SCORE = 2

    fun linkReports(text: String): List<LinkReport> = Links.extract(text).map { link ->
        val (findings, official) = LinkRules.check(link)
        LinkReport(original = link.original, host = link.host, official = official?.name, findings = findings)
    }

    fun analyze(text: String, links: List<LinkReport> = linkReports(text)): Analysis {
        val (textFindings, types) = TextRules.check(text)
        val findings = textFindings.toMutableList()
        val linkFindings = links.flatMap { it.findings }
        val suspiciousLinks = links.filter { it.official == null }

        if (suspiciousLinks.isNotEmpty() && (types.isNotEmpty() || textFindings.any { it.points >= 4 })) {
            findings += Finding(Severity.MEDIUM, tr("It asks you to open a link", "Ti chiede di aprire un link"),
                tr("The message wants you to click a link that isn't from an official site: that's where scammers collect data and money.", "Il messaggio vuole farti cliccare un link che non è di un sito ufficiale: è lì che i truffatori raccolgono dati e soldi."))
        }
        if (TextRules.isOtpNotice(text) && suspiciousLinks.isEmpty() && textFindings.none { it.points >= 4 }) {
            findings += Finding(Severity.GOOD, tr("Looks like a normal access code", "Sembra un normale codice di accesso"),
                tr("It's the typical SMS with a code that warns you not to share it. If you didn't request it, someone is trying to get into your account: don't give it to anyone.", "È il tipico SMS con un codice che ti avvisa di non condividerlo. Se non l'hai richiesto tu, qualcuno sta provando a entrare nel tuo account: non darlo a nessuno."))
        }

        val all = (findings + linkFindings)
        val score = all.sumOf { it.points }
        val verdict = verdictFor(score, all.any { it.decisive })
        val ordered = all.distinctBy { it.title + it.detail }
            .sortedWith(compareByDescending<Finding> { it.severity.ordinal }.thenByDescending { it.points })
        return Analysis(text, verdict, score, ordered, types, links, Advice.build(verdict, types, links))
    }

    fun verdictFor(score: Int, decisive: Boolean): Verdict = when {
        decisive || score >= SCAM_SCORE -> Verdict.SCAM
        score >= CAUTION_SCORE -> Verdict.CAUTION
        else -> Verdict.SAFE
    }
}

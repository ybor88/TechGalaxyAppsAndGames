// Copyright © Roberto Di Flumeri
package com.scamradar.app.data

import com.scamradar.app.i18n.tr
import com.scamradar.app.engine.Brands
import com.scamradar.app.engine.Finding
import com.scamradar.app.engine.LinkReport
import com.scamradar.app.engine.LinkRules
import com.scamradar.app.engine.Links
import com.scamradar.app.engine.Severity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.net.InetSocketAddress
import java.net.Socket
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

/**
 * I controlli dei link che richiedono internet. Il sito sospetto non viene MAI aperto:
 * - le liste di siti pericolosi si scaricano intere e si consultano sul telefono;
 * - l'età del dominio si chiede ai registri dei domini (RDAP, whois.nic.it per i .it);
 * - dei link accorciati si chiede solo al servizio di accorciamento dove portano.
 * Il testo del messaggio non lascia mai il telefono: viaggiano solo i nomi dei siti.
 */
class OnlineChecker(private val dir: File) {

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(false)
        .followSslRedirects(false)
        .build()
    private val rdapClient = client.newBuilder().followRedirects(true).followSslRedirects(true).build()

    private val listMutex = Mutex()
    @Volatile private var blocked: Set<String>? = null
    @Volatile private var blockedLoadedAt = 0L
    private val ageCache = HashMap<String, Long?>()

    suspend fun check(reports: List<LinkReport>): List<LinkReport> = coroutineScope {
        val lists = runCatching { blockList() }.getOrNull()
        reports.map { r -> async(Dispatchers.IO) { checkOne(r, lists) } }.awaitAll()
    }

    private suspend fun checkOne(report: LinkReport, lists: Set<String>?): LinkReport {
        val link = Links.parse(report.original) ?: return report
        val findings = report.findings.toMutableList()
        var target = link
        var finalUrl: String? = null
        var official = report.official

        if (LinkRules.isShortener(link.host)) {
            val expanded = runCatching { expand(link.url) }.getOrNull()
            val parsed = expanded?.let { Links.parse(it) }
            if (parsed != null && parsed.host != link.host) {
                target = parsed
                finalUrl = parsed.url
                val (more, brand) = LinkRules.check(parsed)
                official = brand?.name
                findings += Finding(Severity.INFO, tr("The shortened link leads to ${parsed.host}", "Il link accorciato porta a ${parsed.host}"),
                    tr("We asked ${link.host} where the link leads, without opening the site: the destination is ${parsed.host}.", "Abbiamo chiesto a ${link.host} dove porta il link, senza aprire il sito: la destinazione è ${parsed.host}."))
                findings += more
            }
        }

        var listed = false
        if (lists == null) {
            findings += Finding(Severity.INFO, tr("Dangerous-site lists unreachable", "Liste dei siti pericolosi non raggiungibili"),
                tr("Without internet we can't check the phishing-site lists: the verdict is based on the other signals.", "Senza internet non possiamo controllare le liste dei siti di phishing: il verdetto si basa sugli altri segnali."))
        } else {
            val hosts = (Links.hostChain(link.host) + Links.hostChain(target.host)).toSet()
            if (hosts.any { it in lists }) {
                listed = true
                findings += Finding(Severity.CRITICAL, tr("The site is on the dangerous-sites list", "Il sito è nella lista dei siti pericolosi"),
                    tr("${target.host} is reported as a phishing site in public lists (Phishing Army, OpenPhish).", "${target.host} è segnalato come sito di phishing nelle liste pubbliche (Phishing Army, OpenPhish)."))
            }
        }

        var ageDays: Long? = null
        val checkAge = official == null && !Links.isIp(target.host) && LinkRules.hostingOf(target.host) == null &&
            !LinkRules.isShortener(target.host) && Brands.officialOf(target.registrable) == null
        if (checkAge) {
            ageDays = runCatching { ageDays(target.registrable) }.getOrNull()
            ageDays?.let { findings += ageFinding(target.registrable, it) }
        }

        return report.copy(
            finalUrl = finalUrl, finalHost = finalUrl?.let { target.host }, ageDays = ageDays,
            listed = listed, official = official, findings = findings.distinctBy { it.title }, onlineChecked = true,
        )
    }

    // ------------------------------------------------------------------ link accorciati

    /** Segue i redirect solo finché l'indirizzo è un servizio di accorciamento (massimo 5 passi). */
    private fun expand(url: String): String? {
        var current = url
        repeat(5) {
            val host = Links.parse(current)?.host ?: return current
            if (!LinkRules.isShortener(host)) return current
            val req = Request.Builder().url(current).head().header("User-Agent", UA).build()
            val location = client.newCall(req).execute().use { resp ->
                if (resp.code == 405) {
                    client.newCall(Request.Builder().url(current).get().header("User-Agent", UA).build()).execute()
                        .use { it.header("Location") }
                } else resp.header("Location")
            } ?: return current
            current = if (location.startsWith("/")) "https://$host$location" else location
        }
        return current
    }

    // ------------------------------------------------------------------ età del dominio

    private fun ageDays(domain: String): Long? {
        synchronized(ageCache) { if (ageCache.containsKey(domain)) return ageCache[domain] }
        val created = if (domain.endsWith(".it")) whoisItCreated(domain) else rdapCreated(domain)
        val days = created?.let { ChronoUnit.DAYS.between(it, LocalDate.now(ZoneOffset.UTC)) }
        synchronized(ageCache) { ageCache[domain] = days }
        return days
    }

    private fun rdapCreated(domain: String): LocalDate? {
        val req = Request.Builder().url("https://rdap.org/domain/$domain")
            .header("Accept", "application/rdap+json").header("User-Agent", UA).build()
        return rdapClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) null else parseRdapCreated(resp.body?.string().orEmpty())
        }
    }

    private fun whoisItCreated(domain: String): LocalDate? {
        Socket().use { s ->
            s.connect(InetSocketAddress("whois.nic.it", 43), 8000)
            s.soTimeout = 8000
            s.getOutputStream().apply { write("$domain\r\n".toByteArray()); flush() }
            val text = s.getInputStream().readBytes().toString(Charsets.UTF_8)
            return parseWhoisCreated(text)
        }
    }

    // ------------------------------------------------------------------ liste dei siti pericolosi

    private suspend fun blockList(): Set<String> = listMutex.withLock {
        val now = System.currentTimeMillis()
        blocked?.let { if (now - blockedLoadedAt < LIST_TTL) return it }
        withContext(Dispatchers.IO) {
            dir.mkdirs()
            val army = refresh(File(dir, "phishing_army.txt"), PHISHING_ARMY)
            val open = refresh(File(dir, "openphish.txt"), OPENPHISH)
            if (army == null && open == null) error(tr("lists unavailable", "liste non disponibili"))
            val set = HashSet<String>(200_000)
            army?.forEachLine { line ->
                val l = line.trim().lowercase()
                if (l.isNotEmpty() && !l.startsWith("#")) set += l
            }
            open?.forEachLine { line -> Links.parse(line.trim())?.host?.let { set += it } }
            blocked = set
            blockedLoadedAt = now
            set
        }
    }

    /** Il file della lista, scaricato di nuovo se ha più di 6 ore; la copia vecchia se il download fallisce. */
    private fun refresh(file: File, url: String): File? {
        val fresh = file.exists() && System.currentTimeMillis() - file.lastModified() < LIST_TTL
        if (!fresh) {
            runCatching {
                val req = Request.Builder().url(url).header("User-Agent", UA).build()
                rdapClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) {
                        val tmp = File(file.path + ".tmp")
                        resp.body?.byteStream()?.use { input -> tmp.outputStream().use { input.copyTo(it) } }
                        if (tmp.length() > 0) tmp.renameTo(file).also { if (!it) { file.delete(); tmp.renameTo(file) } }
                    }
                }
            }
        }
        return file.takeIf { it.exists() && it.length() > 0 }
    }

    companion object {
        private const val UA = "ScamRadar/1.0 (Android)"
        private const val LIST_TTL = 6 * 60 * 60 * 1000L
        const val PHISHING_ARMY = "https://phishing.army/download/phishing_army_blocklist.txt"
        const val OPENPHISH = "https://openphish.com/feed.txt"

        /** Data di registrazione da una risposta RDAP (evento "registration"). */
        fun parseRdapCreated(json: String): LocalDate? {
            val events = runCatching { JSONObject(json).optJSONArray("events") }.getOrNull() ?: return null
            for (i in 0 until events.length()) {
                val e = events.optJSONObject(i) ?: continue
                if (e.optString("eventAction") == "registration") {
                    val date = e.optString("eventDate")
                    return runCatching { Instant.parse(date).atZone(ZoneOffset.UTC).toLocalDate() }.getOrNull()
                        ?: runCatching { LocalDate.parse(date.take(10)) }.getOrNull()
                }
            }
            return null
        }

        /** Data di creazione dalla risposta whois di nic.it ("Created:   2000-05-29 00:00:00"). */
        fun parseWhoisCreated(text: String): LocalDate? {
            val m = Regex("""(?m)^\s*Created:\s*(\d{4}-\d{2}-\d{2})""").find(text) ?: return null
            return runCatching { LocalDate.parse(m.groupValues[1]) }.getOrNull()
        }

        fun ageFinding(domain: String, days: Long): Finding = when {
            days < 14 -> Finding(Severity.CRITICAL, tr("Site created a few days ago", "Sito creato da pochi giorni"),
                tr("$domain has existed for only ${plural(days, "day", "days")}. Scam sites live only a few days: they're created, used and abandoned.",
                    "$domain esiste solo da ${plural(days, "giorno", "giorni")}. I siti truffa vivono pochi giorni: vengono creati, usati e abbandonati."))
            days < 90 -> Finding(Severity.HIGH, tr("Recently created site", "Sito creato da poco"),
                tr("$domain has existed for ${plural(days, "day", "days")}. Real companies have had sites online for years.",
                    "$domain esiste da ${plural(days, "giorno", "giorni")}. Le aziende vere hanno siti attivi da anni."))
            days < 365 -> Finding(Severity.LOW, tr("Recent site", "Sito recente"),
                tr("$domain has existed for less than a year (${plural(days, "day", "days")}).",
                    "$domain esiste da meno di un anno (${plural(days, "giorno", "giorni")})."))
            else -> Finding(Severity.INFO, tr("Site online for ${plural(days / 365, "year", "years")}", "Sito attivo da ${plural(days / 365, "anno", "anni")}"),
                tr("$domain has been registered for a long time. On its own that doesn't mean it's trustworthy.", "$domain è registrato da tempo. Da solo non basta a dire che è affidabile."))
        }

        private fun plural(n: Long, one: String, many: String) = if (n == 1L) "1 $one" else "$n $many"
    }
}

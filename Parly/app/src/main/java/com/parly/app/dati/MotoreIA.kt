// Parly — motore di conversazione: Claude oppure demo senza chiave. © Roberto Di Flumeri
package com.parly.app.dati

import com.anthropic.client.AnthropicClient
import com.anthropic.client.okhttp.AnthropicOkHttpClient
import com.anthropic.core.http.StreamResponse
import com.anthropic.errors.AnthropicServiceException
import com.anthropic.errors.PermissionDeniedException
import com.anthropic.errors.RateLimitException
import com.anthropic.errors.UnauthorizedException
import com.anthropic.models.beta.AnthropicBeta
import com.anthropic.models.beta.messages.BetaOutputConfig
import com.anthropic.models.beta.messages.BetaRawMessageStreamEvent
import com.anthropic.models.beta.messages.BetaStopReason
import com.anthropic.models.beta.messages.MessageCreateParams
import com.parly.app.dominio.CorrettoreBase
import com.parly.app.dominio.DivisoreFrasi
import com.parly.app.dominio.Livello
import com.parly.app.dominio.ParolaNuova
import com.parly.app.dominio.Parlato
import com.parly.app.dominio.Prompt
import com.parly.app.dominio.Revisione
import com.parly.app.dominio.Scenario
import com.parly.app.dominio.Turno
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.time.Duration

/** Errore da mostrare all'utente, già in italiano. */
class ErroreIA(messaggio: String) : Exception(messaggio)

interface MotoreIA {
    /** Risposta del robot. [suFrase] riceve ogni frase appena è pronta, per farla leggere subito. */
    suspend fun rispondi(scenario: Scenario, livello: Livello, storia: List<Turno>, suFrase: (String) -> Unit): String

    /** Correzione di fine sessione. */
    suspend fun correggi(livello: Livello, storia: List<Turno>): Revisione
}

/** Conversazione con Claude, in streaming: la voce parte dalla prima frase. */
class MotoreClaude(chiave: String) : MotoreIA {

    private val client: AnthropicClient = AnthropicOkHttpClient.builder()
        .apiKey(chiave)
        .timeout(Duration.ofSeconds(60))
        .build()

    override suspend fun rispondi(
        scenario: Scenario, livello: Livello, storia: List<Turno>, suFrase: (String) -> Unit,
    ): String = withContext(Dispatchers.IO) {
        val builder = MessageCreateParams.builder()
            .model(MODELLO)
            .maxTokens(4000L)
            .system(Prompt.conversazione(scenario, livello))
            // Risposte brevi e rapide come al telefono: poco ragionamento
            .outputConfig(BetaOutputConfig.builder().effort(BetaOutputConfig.Effort.LOW).build())
            // In caso di rifiuto, il server riprova con un modello di riserva
            .fallbacksDefault()
            .addBeta(AnthropicBeta.SERVER_SIDE_FALLBACK_2026_07_01)
        aggiungiStoria(builder, scenario, storia)

        val divisore = DivisoreFrasi()
        val testo = StringBuilder()
        var rifiutata = false
        chiama {
            client.beta().messages().createStreaming(builder.build()).use { flusso: StreamResponse<BetaRawMessageStreamEvent> ->
                flusso.stream().forEach { evento ->
                    evento.contentBlockDelta().flatMap { it.delta().text() }.ifPresent { delta ->
                        testo.append(delta.text())
                        divisore.aggiungi(delta.text()).forEach { suFrase(Parlato.perVoce(it)) }
                    }
                    evento.messageDelta().flatMap { it.delta().stopReason() }.ifPresent { motivo ->
                        if (motivo == BetaStopReason.REFUSAL) rifiutata = true
                    }
                }
            }
        }
        divisore.chiudi()?.let { suFrase(Parlato.perVoce(it)) }
        if (rifiutata && testo.isBlank()) {
            val alternativa = "Let's talk about something else. What did you do last weekend?"
            suFrase(alternativa)
            return@withContext alternativa
        }
        Parlato.perVoce(testo.toString())
    }

    override suspend fun correggi(livello: Livello, storia: List<Turno>): Revisione = withContext(Dispatchers.IO) {
        if (storia.none { it.utente }) return@withContext Revisione.VUOTA
        val params = MessageCreateParams.builder()
            .model(MODELLO)
            .maxTokens(16000L)
            .system(Prompt.correzione(livello))
            .outputConfig(BetaOutputConfig.builder().effort(BetaOutputConfig.Effort.MEDIUM).build())
            .fallbacksDefault()
            .addBeta(AnthropicBeta.SERVER_SIDE_FALLBACK_2026_07_01)
            .addUserMessage(Prompt.trascrizione(storia))
            .build()
        val risposta = chiama { client.beta().messages().create(params) }
        val testo = risposta.content().joinToString("") { b -> b.text().map { it.text() }.orElse("") }
        Revisione.daTesto(testo) ?: throw ErroreIA("La correzione non è arrivata in un formato leggibile. Riprova.")
    }

    /** Messaggi alterni utente/assistente; la storia inizia sempre con la battuta del robot. */
    private fun aggiungiStoria(b: MessageCreateParams.Builder, scenario: Scenario, storia: List<Turno>) {
        // Il primo messaggio deve essere dell'utente: un avvio fittizio della chiamata
        b.addUserMessage("(The call starts. Greet me and open the conversation.)")
        var ultimoUtente = true
        for (t in storia) {
            if (t.utente == ultimoUtente) {
                // due battute di fila dello stesso ruolo: le uniamo
                if (t.utente) b.addAssistantMessage("Mm-hm.") else b.addUserMessage("(silence)")
            }
            if (t.utente) b.addUserMessage(t.testo) else b.addAssistantMessage(t.testo)
            ultimoUtente = t.utente
        }
        if (!ultimoUtente) b.addUserMessage("(silence)")
    }

    private inline fun <T> chiama(azione: () -> T): T = try {
        azione()
    } catch (e: UnauthorizedException) {
        throw ErroreIA("Chiave API non valida. Controllala in Profilo.")
    } catch (e: PermissionDeniedException) {
        throw ErroreIA("La chiave API non ha accesso al modello.")
    } catch (e: RateLimitException) {
        throw ErroreIA("Troppe richieste: aspetta qualche secondo e riprova.")
    } catch (e: AnthropicServiceException) {
        throw ErroreIA("Il servizio IA ha risposto con un errore (${e.statusCode()}). Riprova.")
    } catch (e: ErroreIA) {
        throw e
    } catch (e: Exception) {
        throw ErroreIA("Connessione non riuscita. Controlla internet e riprova.")
    }

    companion object {
        const val MODELLO = "claude-opus-5-5"
    }
}

/** Modalità demo: battute preparate per scenario e correttore di base. Funziona offline. */
class MotoreDemo : MotoreIA {
    override suspend fun rispondi(
        scenario: Scenario, livello: Livello, storia: List<Turno>, suFrase: (String) -> Unit,
    ): String {
        delay(450)
        val ultimo = storia.lastOrNull { it.utente }?.testo.orEmpty()
        val risposteRobot = storia.count { !it.utente }
        val testo = when {
            Parlato.nonHaCapito(ultimo) -> storia.lastOrNull { !it.utente }?.testo ?: scenario.apertura
            risposteRobot - 1 < scenario.demo.size -> scenario.demo[(risposteRobot - 1).coerceAtLeast(0)]
            else -> "That was great practice! Shall we finish here? Tap the red button to see your results."
        }
        DivisoreFrasi().let { d -> (d.aggiungi("$testo ") + listOfNotNull(d.chiudi())).forEach(suFrase) }
        return testo
    }

    override suspend fun correggi(livello: Livello, storia: List<Turno>): Revisione {
        delay(300)
        val errori = CorrettoreBase.correggi(storia.filter { it.utente }.map { it.testo })
        val commento = if (errori.isEmpty()) {
            "Ottimo lavoro! Nessun errore tipico trovato. In modalità demo il controllo è semplice: con la chiave IA ricevi una correzione completa."
        } else {
            "Bravo, hai tenuto la conversazione! Ripassa le frasi corrette qui sotto: sono errori molto comuni per chi parla italiano."
        }
        return Revisione(errori, PAROLE_DEMO, commento)
    }

    companion object {
        val PAROLE_DEMO = listOf(
            ParolaNuova("to look forward to", "non vedere l'ora di", "I'm looking forward to the meeting."),
            ParolaNuova("to sort out", "risolvere, sistemare", "Let's sort out the problem today."),
            ParolaNuova("on the way", "in arrivo, per strada", "Your order is on the way."),
        )
    }
}

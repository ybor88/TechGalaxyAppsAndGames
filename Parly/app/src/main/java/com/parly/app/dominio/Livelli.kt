// Parly — livelli e scenari di conversazione. © Roberto Di Flumeri
package com.parly.app.dominio

import com.parly.app.i18n.tr

/** Livello del quadro europeo: guida vocabolario del robot e velocità della voce. */
enum class Livello(
    val codice: String,
    private val nomeIt: String,
    private val nomeEn: String,
    private val descrizioneIt: String,
    private val descrizioneEn: String,
    /** Velocità della sintesi vocale (1.0 = normale). */
    val velocitaVoce: Float,
    /** Istruzioni per il modello, in inglese. */
    val guida: String,
) {
    A2(
        "A2", "Elementare", "Elementary", "Frasi brevi, parole di tutti i giorni", "Short sentences, everyday words",
        0.80f,
        "The learner is A2 (elementary). Use very common words, short simple sentences (max 12 words), present and past simple only, no idioms. Speak clearly.",
    ),
    B1(
        "B1", "Intermedio", "Intermediate", "Conversazioni quotidiane e di lavoro semplici", "Everyday and simple work conversations",
        0.90f,
        "The learner is B1 (intermediate). Use everyday vocabulary, clear sentences, few phrasal verbs, explain any uncommon word in simple English.",
    ),
    B2(
        "B2", "Intermedio alto", "Upper intermediate", "Discussioni fluide, qualche espressione idiomatica", "Fluent discussions, some idioms",
        1.0f,
        "The learner is B2 (upper intermediate). Use natural spoken English with some common idioms and phrasal verbs, at a normal pace.",
    ),
    C1(
        "C1", "Avanzato", "Advanced", "Inglese naturale e veloce, come con un madrelingua", "Natural, fast English, like with a native speaker",
        1.05f,
        "The learner is C1 (advanced). Speak like a native professional: rich vocabulary, idioms, natural rhythm. Challenge them with follow-up questions.",
    );

    val nome: String get() = tr(nomeEn, nomeIt)
    val descrizione: String get() = tr(descrizioneEn, descrizioneIt)

    companion object {
        fun da(codice: String?): Livello = entries.firstOrNull { it.codice == codice } ?: B1
    }
}

/** Uno scenario pratico: il robot interpreta un ruolo e apre la conversazione. */
data class Scenario(
    val id: String,
    val titolo: String,
    val sottotitolo: String,
    val emoji: String,
    /** Ruolo del robot, in inglese, per il modello. */
    val ruolo: String,
    /** Prima battuta del robot (la "telefonata" parte subito). */
    val apertura: String,
    /** Battute di riserva per la modalità demo, senza chiave IA. */
    val demo: List<String>,
)

object Scenari {
    /** Ricreato a ogni lettura, così titoli e sottotitoli seguono la lingua scelta. */
    val tutti: List<Scenario> get() = listOf(
        Scenario(
            "colloquio", tr("Job interview", "Colloquio di lavoro"), tr("Introduce yourself and talk about your experience", "Presentati e parla delle tue esperienze"), "💼",
            "You are a friendly HR manager interviewing the learner for a job they want. Ask typical interview questions one at a time: background, strengths, a difficult situation, why this company, salary expectations.",
            "Hi, thanks for coming in today! Let's start easy: could you tell me a little about yourself?",
            listOf(
                "That sounds interesting. What are your main strengths?",
                "Great. Can you tell me about a difficult situation at work and how you handled it?",
                "Why would you like to work for our company?",
                "Thank you! Do you have any questions for me?",
            ),
        ),
        Scenario(
            "meeting", "Meeting", tr("Updates, opinions and decisions", "Aggiornamenti, opinioni e decisioni"), "📊",
            "You are a colleague leading a weekly team meeting in English. Ask the learner for a project update, their opinion on a decision, and next steps. Keep it realistic and collaborative.",
            "Morning everyone! Let's get started. Could you give us a quick update on your project?",
            listOf(
                "Thanks. Are there any problems or blockers we should know about?",
                "What do you think we should do first?",
                "Okay. When do you think it will be ready?",
                "Perfect. Let's wrap up: what are your next steps for this week?",
            ),
        ),
        Scenario(
            "cliente", tr("Client call", "Call con un cliente"), tr("Handle requests and problems", "Gestisci richieste e problemi"), "📞",
            "You are a client calling the learner's company. You have a problem with a delayed order and some questions about price and delivery. Be polite but a bit demanding, so the learner practises handling a customer.",
            "Hello, this is Mark from Brightline. I'm calling about our order, it hasn't arrived yet. Can you help me?",
            listOf(
                "The order number is 4521. We needed it last week. What happened?",
                "I see. When can you deliver it?",
                "Okay. Can you offer us a discount for the delay?",
                "Alright, thank you. Can you send me an email to confirm?",
            ),
        ),
        Scenario(
            "aeroporto", tr("Airport", "Aeroporto"), tr("Check-in, luggage, gates and surprises", "Check-in, bagagli, gate e imprevisti"), "✈️",
            "You are an airline check-in agent at London Heathrow. Help the learner check in: passport, luggage, seat preference, then mention a gate change or a small delay.",
            "Good afternoon! Where are you flying to today?",
            listOf(
                "Lovely. Can I see your passport, please?",
                "Thank you. How many bags are you checking in?",
                "Would you prefer a window or an aisle seat?",
                "Here's your boarding pass. Just so you know, your flight is delayed by thirty minutes. Do you have any questions?",
            ),
        ),
        Scenario(
            "ristorante", tr("Restaurant", "Ristorante"), tr("Ordering, asking, paying", "Ordinare, chiedere, pagare"), "🍽️",
            "You are a friendly waiter in a restaurant in London. Greet the learner, take the order, suggest dishes, handle a small issue and the bill.",
            "Good evening and welcome! Have you got a reservation?",
            listOf(
                "Perfect, follow me. Can I get you something to drink?",
                "Are you ready to order, or do you need a few more minutes?",
                "Good choice. How would you like your steak cooked?",
                "Was everything okay with your meal? Would you like some dessert?",
            ),
        ),
        Scenario(
            "libera", tr("Free chat", "Chiacchiere libere"), tr("Talk about whatever you like", "Parla di quello che vuoi"), "💬",
            "You are a friendly English-speaking friend having a relaxed chat. Talk about everyday topics (weekend, hobbies, travel, food, films, work) and follow the learner's interests.",
            "Hey! It's nice to talk to you. How's your day going so far?",
            listOf(
                "Nice! What do you usually do in your free time?",
                "That's cool. Have you travelled anywhere interesting recently?",
                "What's your favourite food?",
                "Sounds great. What are your plans for the weekend?",
            ),
        ),
    )

    fun perId(id: String?): Scenario = tutti.firstOrNull { it.id == id } ?: tutti.last()
}

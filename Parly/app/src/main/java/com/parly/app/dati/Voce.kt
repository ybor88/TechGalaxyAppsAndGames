// Parly — voce del robot (sintesi vocale) e ascolto (riconoscimento vocale). © Roberto Di Flumeri
package com.parly.app.dati

import com.parly.app.i18n.tr
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

/** Legge le frasi in coda, con voce inglese naturale e velocità adattabile. */
class Voce(context: Context, private val suParla: (Boolean) -> Unit) {
    private var pronta = false
    private var locale: Locale = Locale.UK
    private val inCoda = AtomicInteger(0)
    private val attesa = mutableListOf<Pair<String, Float>>()
    private var contatore = 0

    private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { stato ->
        pronta = stato == TextToSpeech.SUCCESS
        if (pronta) {
            impostaLocale(locale)
            synchronized(attesa) { attesa.forEach { (t, v) -> parla(t, v) }; attesa.clear() }
        }
    }

    init {
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(id: String?) = suParla(true)
            override fun onDone(id: String?) {
                if (inCoda.decrementAndGet() <= 0) { inCoda.set(0); suParla(false) }
            }
            @Deprecated("Deprecated in Java")
            override fun onError(id: String?) = onDone(id)
            override fun onStop(id: String?, interrupted: Boolean) { inCoda.set(0); suParla(false) }
        })
    }

    fun impostaLocale(nuovo: Locale) {
        locale = nuovo
        if (!pronta) return
        tts.language = nuovo
        // preferisce una voce di qualità alta e non di rete, se presente
        val migliore = runCatching {
            tts.voices?.filter { it.locale.language == nuovo.language && it.locale.country == nuovo.country && !it.isNetworkConnectionRequired }
                ?.maxByOrNull { it.quality }
        }.getOrNull()
        if (migliore != null && migliore.quality >= Voice.QUALITY_NORMAL) tts.voice = migliore
    }

    /** Aggiunge una frase alla coda di lettura. */
    fun parla(testo: String, velocita: Float) {
        if (testo.isBlank()) return
        if (!pronta) { synchronized(attesa) { attesa += testo to velocita }; return }
        tts.setSpeechRate(velocita)
        inCoda.incrementAndGet()
        tts.speak(testo, TextToSpeech.QUEUE_ADD, Bundle(), "parly-${contatore++}")
    }

    fun ferma() {
        synchronized(attesa) { attesa.clear() }
        tts.stop()
        inCoda.set(0)
        suParla(false)
    }

    fun chiudi() { tts.stop(); tts.shutdown() }
}

/** Trascrive la voce dell'utente in inglese. */
class Ascolto(
    private val context: Context,
    private val suParziale: (String) -> Unit,
    private val suVolume: (Float) -> Unit,
    private val suFinito: (testo: String?, errore: String?) -> Unit,
) {
    private var riconoscitore: SpeechRecognizer? = null

    val disponibile get() = SpeechRecognizer.isRecognitionAvailable(context)

    fun avvia(lingua: String) {
        ferma()
        val r = SpeechRecognizer.createSpeechRecognizer(context)
        riconoscitore = r
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) = suVolume(((rmsdB + 2f) / 12f).coerceIn(0f, 1f))
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) {
                val msg = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> tr("I didn't hear anything. Try again, speaking close to the phone.", "Non ho sentito nulla. Riprova parlando vicino al telefono.")
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> tr("Speech recognition needs an internet connection.", "Il riconoscimento vocale richiede internet.")
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> tr("Microphone permission is required.", "Serve il permesso del microfono.")
                    else -> tr("Speech recognition failed. Try again.", "Riconoscimento vocale non riuscito. Riprova.")
                }
                suFinito(null, msg)
            }
            override fun onResults(results: Bundle?) {
                val testo = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                suFinito(testo?.trim()?.ifEmpty { null }, if (testo.isNullOrBlank()) tr("I didn't catch that, try again.", "Non ho capito, riprova.") else null)
            }
            override fun onPartialResults(partialResults: Bundle?) {
                partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let(suParziale)
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, lingua)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, lingua)
            .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            .putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
        r.startListening(intent)
    }

    /** Fine della frase: chiede il risultato. */
    fun stop() { riconoscitore?.stopListening() }

    fun ferma() {
        riconoscitore?.destroy()
        riconoscitore = null
    }
}

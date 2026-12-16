// Copyright © Roberto Di Flumeri
package com.scamradar.app

import com.scamradar.app.i18n.L10n
import com.scamradar.app.i18n.tr
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.scamradar.app.data.OnlineChecker
import com.scamradar.app.data.ScreenshotReader
import com.scamradar.app.data.Settings
import com.scamradar.app.engine.Advice
import com.scamradar.app.engine.Analysis
import com.scamradar.app.engine.Analyzer
import com.scamradar.app.ui.HomeScreen
import com.scamradar.app.ui.InfoScreen
import com.scamradar.app.ui.ResultScreen
import com.scamradar.app.ui.ScamRadarTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class Screen { HOME, RESULT, INFO }

class MainActivity : ComponentActivity() {

    private var input by mutableStateOf("")
    private var screen by mutableStateOf(Screen.HOME)
    private var analysis by mutableStateOf<Analysis?>(null)
    private var busy by mutableStateOf<String?>(null)
    private var error by mutableStateOf<String?>(null)
    private var onlineRunning by mutableStateOf(false)
    private var online by mutableStateOf(true)

    private lateinit var settings: Settings
    private lateinit var checker: OnlineChecker
    private var onlineJob: Job? = null

    private val pickImage = registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) readScreenshot(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        L10n.init(applicationContext)
        val bars = SystemBarStyle.dark(android.graphics.Color.parseColor("#050B24"))
        enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        settings = Settings(this)
        checker = OnlineChecker(filesDir.resolve("lists"))
        online = settings.onlineChecks
        if (savedInstanceState == null) handleIntent(intent)

        setContent {
            ScamRadarTheme {
                BackHandler(enabled = screen != Screen.HOME) { screen = Screen.HOME }
                when (screen) {
                    Screen.HOME -> HomeScreen(
                        input = input, onInput = { input = it; error = null }, busy = busy, error = error,
                        online = online, onOnline = { online = it; settings.onlineChecks = it },
                        onPaste = ::paste, onScreenshot = {
                            pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onAnalyze = ::analyze, onInfo = { screen = Screen.INFO },
                    )
                    Screen.RESULT -> analysis?.let { a ->
                        // Una nuova analisi riparte dall'alto della pagina.
                        key(a.text) { ResultScreen(
                            a = a, onlineRunning = onlineRunning, onlineEnabled = online,
                            onBack = { screen = Screen.HOME }, onShare = { share(a) },
                        ) }
                    }
                    Screen.INFO -> InfoScreen(onBack = { screen = Screen.HOME }, onOpenUrl = ::openUrl)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    /** Testo o immagine arrivati da "Condividi" o dal menu di selezione del testo. */
    private fun handleIntent(intent: Intent?) {
        intent ?: return
        when (intent.action) {
            Intent.ACTION_SEND -> {
                val stream = if (Build.VERSION.SDK_INT >= 33) {
                    intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                } else {
                    @Suppress("DEPRECATION") intent.getParcelableExtra(Intent.EXTRA_STREAM)
                }
                val text = intent.getStringExtra(Intent.EXTRA_TEXT)
                val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)
                when {
                    intent.type?.startsWith("image/") == true && stream != null -> {
                        screen = Screen.HOME
                        readScreenshot(stream)
                    }
                    !text.isNullOrBlank() -> {
                        input = listOfNotNull(subject?.takeIf { it.isNotBlank() }, text).joinToString("\n")
                        analyze()
                    }
                }
            }
            Intent.ACTION_PROCESS_TEXT -> {
                val text = intent.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()
                if (!text.isNullOrBlank()) {
                    input = text
                    analyze()
                }
            }
        }
    }

    private fun paste() {
        val cm = getSystemService(ClipboardManager::class.java)
        val text = cm?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString()
        if (text.isNullOrBlank()) error = tr("The clipboard is empty: copy the message first.", "Gli appunti sono vuoti: copia prima il messaggio.") else {
            input = text
            error = null
        }
    }

    private fun readScreenshot(uri: Uri) {
        busy = tr("Reading the screenshot text…", "Leggo il testo dello screenshot…")
        error = null
        lifecycleScope.launch {
            val text = runCatching { ScreenshotReader.read(this@MainActivity, uri) }
            busy = null
            text.onSuccess {
                if (it.isBlank()) error = tr("I couldn't find any text in the image. Try a sharper screenshot.", "Non ho trovato testo nell'immagine. Prova con uno screenshot più nitido.")
                else {
                    input = it
                    analyze()
                }
            }.onFailure {
                error = tr("I can't read the image. Make sure Google Play Services is up to date and try again.", "Non riesco a leggere l'immagine. Controlla che Google Play Services sia aggiornato e riprova.")
            }
        }
    }

    private fun analyze() {
        val text = input.trim()
        if (text.isEmpty()) {
            error = tr("Paste a message or a link, or choose a screenshot.", "Incolla un messaggio o un link, oppure scegli uno screenshot.")
            return
        }
        error = null
        onlineJob?.cancel()
        val links = Analyzer.linkReports(text)
        analysis = Analyzer.analyze(text, links)
        screen = Screen.RESULT
        if (online && links.isNotEmpty()) {
            onlineRunning = true
            val job = lifecycleScope.launch {
                // Senza rete resta il verdetto dei controlli fatti sul telefono.
                val checked = runCatching { checker.check(links) }.getOrNull()
                if (checked != null && isActive) analysis = Analyzer.analyze(text, checked)
            }
            onlineJob = job
            job.invokeOnCompletion { if (onlineJob === job) onlineRunning = false }
        } else {
            onlineRunning = false
        }
    }

    private fun share(a: Analysis) {
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, Advice.shareText(a))
        startActivity(Intent.createChooser(send, tr("Share the result", "Condividi il risultato")))
    }

    private fun openUrl(url: String) {
        runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
    }
}

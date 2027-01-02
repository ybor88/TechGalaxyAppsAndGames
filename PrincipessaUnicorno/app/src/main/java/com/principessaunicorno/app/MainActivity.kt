// Vesti la Principessa Unicorno Android — © Roberto Di Flumeri
// Guscio nativo di Vesti la Principessa Unicorno: le pagine (AIForge/pwa/PrincipessaUnicorno) sono dentro l'APK e vengono
// servite da https://appassets.androidplatform.net, quindi il gioco funziona tutto offline e i progressi restano sul telefono.
// Schermo intero (barre di sistema nascoste, si riaprono con uno swipe dal bordo), schermo sempre acceso in partita,
// verticale od orizzontale come preferisci. Il tasto Indietro mette in pausa il gioco o chiude la finestra aperta.
package com.principessaunicorno.app

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.view.ViewGroup
import android.view.WindowManager
import android.speech.tts.TextToSpeech
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.webkit.WebViewAssetLoader
import java.util.Locale

class MainActivity : ComponentActivity() {

    private lateinit var web: WebView
    private val voce by lazy { Voce(this) }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val root = FrameLayout(this)
        web = WebView(this)
        root.addView(web, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        setContentView(root)
        immersive()

        val assets = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        with(web.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            mediaPlaybackRequiresUserGesture = false // suoni del gioco (Web Audio)
        }
        web.addJavascriptInterface(voce, "Voce")
        web.addJavascriptInterface(Foto(this), "Foto")
        web.overScrollMode = WebView.OVER_SCROLL_NEVER

        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                if (request.url.host == HOST) assets.shouldInterceptRequest(request.url) else null

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val url = request.url
                if (url.host == HOST || url.scheme == "about" || url.scheme == "blob" || url.scheme == "data") return false
                openExternal(url)
                return true
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                web.evaluateJavascript("window.appBack ? window.appBack() : false") { handled ->
                    if (handled != "true") finish()
                }
            }
        })

        if (savedInstanceState != null) web.restoreState(savedInstanceState)
        else web.loadUrl(START_URL)
    }

    /** Gioco a tutto schermo: barre di stato e di navigazione nascoste, riappaiono con uno swipe dal bordo. */
    private fun immersive() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) immersive()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        web.saveState(outState)
    }

    override fun onResume() { super.onResume(); web.onResume() }
    override fun onPause() { voce.zitto(); web.onPause(); super.onPause() }
    override fun onDestroy() { voce.chiudi(); web.destroy(); super.onDestroy() }

    /** Siti web (es. la scheda del gioco su AIForge): si aprono nel browser. */
    private fun openExternal(url: Uri) {
        if (url.scheme != "http" && url.scheme != "https" && url.scheme != "mailto") return
        try {
            startActivity(Intent(Intent.ACTION_VIEW, url))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_app, Toast.LENGTH_SHORT).show()
        }
    }

    companion object {
        private const val HOST = "appassets.androidplatform.net"
        private const val START_URL = "https://$HOST/assets/web/index.html"
    }
}

/** La voce che spiega il gioco a chi non sa ancora leggere: sintesi vocale del telefono, in italiano, senza internet. */
class Voce(attivita: ComponentActivity) {
    @Volatile private var pronta = false
    @Volatile private var attesa: String? = null
    private lateinit var tts: TextToSpeech

    init {
        tts = TextToSpeech(attivita.applicationContext) { esito ->
            if (esito == TextToSpeech.SUCCESS) {
                val lingua = tts.setLanguage(Locale.ITALY)
                pronta = lingua != TextToSpeech.LANG_MISSING_DATA && lingua != TextToSpeech.LANG_NOT_SUPPORTED
                tts.setSpeechRate(.96f)
                tts.setPitch(1.1f)
                attesa?.let { di(it) }
            }
            attesa = null
        }
    }

    @JavascriptInterface
    fun di(testo: String) {
        if (pronta) tts.speak(testo.take(200), TextToSpeech.QUEUE_FLUSH, null, "gioco") else attesa = testo
    }

    @JavascriptInterface
    fun zitto() { attesa = null; if (pronta) tts.stop() }

    fun chiudi() { pronta = false; tts.shutdown() }
}

/** Salva il disegno nella galleria (cartella Immagini). Nessun permesso: l'app scrive solo la propria foto. */
class Foto(private val attivita: ComponentActivity) {
    @JavascriptInterface
    fun salva(dati: String, nome: String): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || !dati.startsWith(INIZIO)) return false
        return try {
            val jpeg = Base64.decode(dati.substring(INIZIO.length), Base64.DEFAULT)
            val scheda = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, nome.filter { it.isLetterOrDigit() || it == '-' } + "-" + System.currentTimeMillis() + ".jpg")
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES)
            }
            val dove = attivita.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, scheda) ?: return false
            attivita.contentResolver.openOutputStream(dove)?.use { it.write(jpeg) } != null
        } catch (e: Exception) {
            false
        }
    }

    private companion object { const val INIZIO = "data:image/jpeg;base64," }
}

// Naviga lo Stesso! Android — © Roberto Di Flumeri
// Guscio nativo: le pagine (AIForge/pwa/NavigaLoStesso) sono dentro l'APK, servite da https://appassets.androidplatform.net.
// Ponte "NLAndroid": apre il browser che salva le pagine, legge lo zaino e svuota la coda quando torna la rete.
package com.navigalostesso.app

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.webkit.WebViewAssetLoader

class MainActivity : ComponentActivity() {

    private lateinit var web: WebView
    private lateinit var root: FrameLayout

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT)) // fondo blu: icone chiare
        super.onCreate(savedInstanceState)
        Zaino.apri(this)
        root = FrameLayout(this)
        web = WebView(this)
        root.addView(web, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        setContentView(root)
        root.setBackgroundColor(getColor(R.color.page_bg))
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val b = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime())
            v.setPadding(b.left, b.top, b.right, b.bottom)
            WindowInsetsCompat.CONSUMED
        }

        val assets = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        with(web.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
        }
        web.addJavascriptInterface(Bridge(), "NLAndroid")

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
                web.evaluateJavascript("window.nlBack ? window.nlBack() : false") { handled ->
                    if (handled != "true") finish()
                }
            }
        })

        if (savedInstanceState != null) web.restoreState(savedInstanceState)
        else web.loadUrl(START_URL)
        if (savedInstanceState == null) condiviso(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        web.saveState(outState)
    }

    override fun onResume() { super.onResume(); web.onResume(); manda("window.nlTorna && nlTorna()") }
    override fun onPause() { web.onPause(); super.onPause() }
    override fun onDestroy() { raccolta?.chiudi(); web.destroy(); super.onDestroy() }

    /** Siti web (es. la scheda dell'app su AIForge): si aprono nel browser. */
    private fun openExternal(url: Uri) {
        if (url.scheme != "http" && url.scheme != "https" && url.scheme != "mailto") return
        try {
            startActivity(Intent(Intent.ACTION_VIEW, url))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_app, Toast.LENGTH_SHORT).show()
        }
    }

    private var raccolta: Raccolta? = null
    private fun manda(js: String) = runOnUiThread { if (!isDestroyed) web.evaluateJavascript(js, null) }

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); condiviso(intent) }

    /** Collegamento arrivato con "Condividi" da un'altra app. */
    private fun condiviso(i: Intent?) {
        if (i?.action != Intent.ACTION_SEND) return
        val u = Regex("https?://\\S+").find(i.getStringExtra(Intent.EXTRA_TEXT) ?: "")?.value ?: return
        i.action = null; startActivity(Intent(this, BrowserActivity::class.java).putExtra("url", u))
    }

    private inner class Bridge {
        @JavascriptInterface fun zaino(): String = Zaino.tutto().toString()
        @JavascriptInterface fun togli(id: String) = Zaino.togli(id)
        @JavascriptInterface fun fissa(id: String, si: Boolean) = Zaino.fissa(id, si)
        @JavascriptInterface fun scorda(u: String) = Zaino.scorda(u)
        @JavascriptInterface fun accoda(u: String) = Zaino.accoda(u)
        @JavascriptInterface fun naviga(u: String) = runOnUiThread { startActivity(Intent(this@MainActivity, BrowserActivity::class.java).apply { if (u.isNotBlank()) putExtra("url", u) }) }
        @JavascriptInterface fun leggi(id: String) = runOnUiThread { startActivity(Intent(this@MainActivity, BrowserActivity::class.java).putExtra("id", id)) }

        /** Salva adesso le pagine in coda. */
        @JavascriptInterface fun svuota() = runOnUiThread {
            val l = Zaino.inCoda()
            if (raccolta != null || l.isEmpty() || !Zaino.rete(this@MainActivity)) return@runOnUiThread
            raccolta = Raccolta(this@MainActivity, root, { i, n -> manda("window.nlPasso && nlPasso($i,$n)") }, { n -> raccolta = null; manda("window.nlFine && nlFine($n)") }).also { it.parti(l) }
        }
    }

    companion object {
        private const val HOST = "appassets.androidplatform.net"
        private const val START_URL = "https://$HOST/assets/web/index.html"
    }
}

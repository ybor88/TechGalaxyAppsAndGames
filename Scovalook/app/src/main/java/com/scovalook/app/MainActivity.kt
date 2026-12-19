// Scovalook Android — © Roberto Di Flumeri
// Guscio nativo della web app Scovalook: le pagine (AIForge/pwa/Scovalook) sono dentro l'APK e vengono servite da
// https://appassets.androidplatform.net. Le ricerche /api/scovalook/... vengono girate al server AIForge (stringa
// api_base, da build.gradle), che tiene le chiavi dei negozi. I link ai negozi (Amazon, Shein, AliExpress...) si
// aprono nelle loro app o nel browser del telefono. Google Shopping si apre in una schermata interna sopra l'app
// (Indietro o "<- Scovalook" tornano ai risultati senza perderli): e' la stessa ricerca che faresti tu su Google.
package com.scovalook.app

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.webkit.WebViewAssetLoader
import java.io.ByteArrayInputStream
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : ComponentActivity() {

    private lateinit var web: WebView
    private lateinit var root: FrameLayout
    /** Schermata interna per Google Shopping (creata al primo uso). */
    private var shop: LinearLayout? = null
    private var shopWeb: WebView? = null
    private val apiBase by lazy { getString(R.string.api_base) }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        root = FrameLayout(this)
        web = WebView(this)
        root.addView(web, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        setContentView(root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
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
            mediaPlaybackRequiresUserGesture = true
        }
        web.addJavascriptInterface(Bridge(), "ScovalookAndroid")

        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                val url = request.url
                if (url.host == HOST && url.path.orEmpty().startsWith("/api/")) return proxy(url)
                return assets.shouldInterceptRequest(url)
            }

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val url = request.url
                if (url.host == HOST) return false
                if (url.scheme == "https" && isGoogle(url)) openShop(url) else openExternal(url)
                return true
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val sw = shopWeb
                if (sw != null && shop?.visibility == View.VISIBLE) {
                    if (sw.canGoBack()) sw.goBack() else closeShop()
                    return
                }
                web.evaluateJavascript("window.slBack ? window.slBack() : false") { handled ->
                    if (handled != "true") finish()
                }
            }
        })

        if (savedInstanceState != null) web.restoreState(savedInstanceState)
        else web.loadUrl(START_URL)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        web.saveState(outState)
    }

    override fun onResume() { super.onResume(); web.onResume() }
    override fun onPause() { web.onPause(); super.onPause() }
    override fun onDestroy() { shopWeb?.destroy(); web.destroy(); super.onDestroy() }

    /** Pagine di Google (google.it, www.google.com...), esclusi i rimandi /url che portano ai negozi. */
    private fun isGoogle(url: Uri): Boolean {
        val h = url.host.orEmpty()
        return (h.startsWith("google.") || h.contains(".google.")) && !url.path.orEmpty().startsWith("/url")
    }

    /** Apre Google Shopping nella schermata interna; i link ai negozi escono verso le loro app o il browser. */
    @SuppressLint("SetJavaScriptEnabled")
    private fun openShop(url: Uri) {
        if (shop == null) {
            val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(Color.WHITE) }
            val bar = TextView(this).apply {
                text = getString(R.string.back_to_app)
                setTextColor(Color.parseColor("#D6156C"))
                textSize = 16f
                gravity = Gravity.CENTER_VERTICAL
                val pad = (12 * resources.displayMetrics.density).toInt()
                setPadding(pad, pad, pad, pad)
                setBackgroundColor(Color.parseColor("#FFF6FA"))
                setOnClickListener { closeShop() }
            }
            val sw = WebView(this).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                        val u = request.url
                        if ((u.scheme == "https" || u.scheme == "http") && isGoogle(u)) return false
                        openExternal(u)
                        return true
                    }
                }
            }
            panel.addView(bar, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
            panel.addView(sw, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
            root.addView(panel, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
            shop = panel
            shopWeb = sw
        }
        shop?.visibility = View.VISIBLE
        shopWeb?.loadUrl(url.toString())
    }

    private fun closeShop() {
        shop?.visibility = View.GONE
        shopWeb?.loadUrl("about:blank")
        shopWeb?.clearHistory()
    }

    /**
     * Gira la richiesta al server AIForge (su un thread di WebView). Se il server indicato non risponde (es. l'APK
     * di debug pensato per il PC di sviluppo, installato sul telefono) riprova sul sito online.
     */
    private fun proxy(url: Uri): WebResourceResponse {
        val path = url.path + (url.encodedQuery?.let { "?$it" } ?: "")
        val bases = listOf(apiBase.trimEnd('/'), ONLINE).distinct()
        for (base in bases) {
            try {
                val conn = (URL(base + path).openConnection() as HttpURLConnection).apply {
                    connectTimeout = if (base == ONLINE) 15000 else 4000
                    readTimeout = 45000
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "ScovalookAndroid")
                }
                val code = conn.responseCode
                val body = (if (code >= 400) conn.errorStream else conn.inputStream)?.use { it.readBytes() } ?: ByteArray(0)
                conn.disconnect()
                if (code == 404 && base != ONLINE) continue
                return json(code, body)
            } catch (e: Exception) {
                // server non raggiungibile: si passa al prossimo
            }
        }
        return json(503, """{"ok":false,"error":"network"}""".toByteArray())
    }

    private fun json(code: Int, body: ByteArray) = WebResourceResponse(
        "application/json", "utf-8", code, if (code < 400) "OK" else "Error",
        mapOf("Cache-Control" to "no-store"), ByteArrayInputStream(body)
    )

    /** Negozi, WhatsApp e siti web: si aprono nelle app del telefono (Amazon, Shein, AliExpress...) o nel browser. */
    private fun openExternal(url: Uri) {
        val intent = when (url.scheme) {
            "intent" -> runCatching {
                Intent.parseUri(url.toString(), Intent.URI_INTENT_SCHEME).addCategory(Intent.CATEGORY_BROWSABLE).apply { component = null; selector = null }
            }.getOrNull()
            "http", "https", "mailto" -> Intent(Intent.ACTION_VIEW, url)
            else -> null
        } ?: return
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_app, Toast.LENGTH_SHORT).show()
        }
    }

    private inner class Bridge {
        @JavascriptInterface
        fun share(text: String) {
            runOnUiThread {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                startActivity(Intent.createChooser(send, getString(R.string.share_title)))
            }
        }

        @JavascriptInterface
        fun open(url: String) {
            runOnUiThread {
                val u = Uri.parse(url)
                if (u.scheme == "https" && isGoogle(u)) openShop(u) else openExternal(u)
            }
        }
    }

    companion object {
        private const val HOST = "appassets.androidplatform.net"
        private const val ONLINE = "https://www.aiforge-community.it"
        private const val START_URL = "https://$HOST/assets/web/index.html"
    }
}

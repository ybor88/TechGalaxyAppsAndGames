// GuastoRadar Android — © Roberto Di Flumeri
// Guscio nativo della web app GuastoRadar: le pagine (AIForge/pwa/GuastoRadar) sono dentro l'APK e vengono
// servite da https://appassets.androidplatform.net (origine sicura, quindi il GPS del browser funziona).
// Le ricerche /api/guastoradar/... vengono girate al server AIForge (stringa api_base, da build.gradle), che tiene la chiave TomTom.
package com.guastoradar.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.GeolocationPermissions
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.webkit.WebViewAssetLoader
import java.io.ByteArrayInputStream
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : ComponentActivity() {

    private lateinit var web: WebView
    private val apiBase by lazy { getString(R.string.api_base) }
    private var pendingGeo: Pair<String, GeolocationPermissions.Callback>? = null

    private val askLocation = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        val ok = res.values.any { it }
        pendingGeo?.let { (origin, cb) -> cb.invoke(origin, ok, false) }
        pendingGeo = null
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val root = FrameLayout(this)
        web = WebView(this)
        root.addView(web, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        setContentView(root)
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            WindowInsetsCompat.CONSUMED
        }

        val assets = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        with(web.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            setGeolocationEnabled(true)
            allowFileAccess = false
            allowContentAccess = false
            mediaPlaybackRequiresUserGesture = true
        }
        web.addJavascriptInterface(Bridge(), "GuastoRadarAndroid")

        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                val url = request.url
                if (url.host == HOST && url.path.orEmpty().startsWith("/api/")) return proxy(url)
                return assets.shouldInterceptRequest(url)
            }

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val url = request.url
                if (url.host == HOST) return false
                openExternal(url)
                return true
            }
        }

        web.webChromeClient = object : WebChromeClient() {
            override fun onGeolocationPermissionsShowPrompt(origin: String, callback: GeolocationPermissions.Callback) {
                if (hasLocation()) {
                    callback.invoke(origin, true, false)
                } else {
                    pendingGeo = origin to callback
                    askLocation.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
                }
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                web.evaluateJavascript("window.grBack ? window.grBack() : false") { handled ->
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
    override fun onDestroy() { web.destroy(); super.onDestroy() }

    private fun hasLocation() =
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    /**
     * Gira la richiesta al server AIForge (gira su un thread di WebView, non su quello principale).
     * Se il server indicato non risponde (es. l'APK di debug, pensato per il PC di sviluppo, installato sul telefono)
     * riprova sul sito online, così l'app trova comunque i risultati.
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
                    setRequestProperty("User-Agent", "GuastoRadarAndroid")
                }
                val code = conn.responseCode
                val body = (if (code >= 400) conn.errorStream else conn.inputStream)?.use { it.readBytes() } ?: ByteArray(0)
                conn.disconnect()
                // Una pagina HTML (es. 404 di un server senza GuastoRadar) non è una risposta valida: si prova il prossimo.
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

    /** Telefono, Google Maps, WhatsApp, siti web: si aprono nelle app del telefono. */
    private fun openExternal(url: Uri) {
        val intent = when (url.scheme) {
            "tel" -> Intent(Intent.ACTION_DIAL, url)
            "intent" -> runCatching {
                Intent.parseUri(url.toString(), Intent.URI_INTENT_SCHEME).addCategory(Intent.CATEGORY_BROWSABLE).apply { component = null; selector = null }
            }.getOrNull()
            else -> Intent(Intent.ACTION_VIEW, url)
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
    }

    companion object {
        private const val HOST = "appassets.androidplatform.net"
        private const val ONLINE = "https://www.aiforge-community.it"
        private const val START_URL = "https://$HOST/assets/web/index.html"
    }
}

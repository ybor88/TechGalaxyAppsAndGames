// Posso Farlo? Android — © Roberto Di Flumeri
// Guscio nativo della web app: le pagine (AIForge/pwa/PossoFarlo) sono dentro l'APK e vengono servite da
// https://appassets.androidplatform.net, quindi le risposte già ricevute si rileggono anche senza rete.
// Domande, ricerca e testi delle leggi arrivano da https://www.aiforge-community.it/api/possofarlo/.
// Ponte "PossoAndroid": testo(t) apre il menu di condivisione. Il tasto Indietro torna alla schermata precedente.
package com.possofarlo.app

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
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

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        super.onCreate(savedInstanceState)

        val root = FrameLayout(this)
        web = WebView(this)
        root.addView(web, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        setContentView(root)
        root.setBackgroundColor(Color.parseColor("#000A2C"))
        val sotto = View(this).apply { setBackgroundColor(Color.parseColor("#08184A")) } // dietro la barra di navigazione
        addContentView(sotto, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, Gravity.BOTTOM))
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            sotto.layoutParams = (sotto.layoutParams as FrameLayout.LayoutParams).apply { height = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom }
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
        web.setBackgroundColor(Color.parseColor("#000A2C"))
        web.addJavascriptInterface(Bridge(), "PossoAndroid")

        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                if (request.url.host == HOST) assets.shouldInterceptRequest(request.url) else null

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                if (request.url.host == HOST) return false
                openExternal(request.url)
                return true
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                web.evaluateJavascript("window.possoBack ? window.possoBack() : false") { handled ->
                    if (handled != "true") finish()
                }
            }
        })

        web.loadUrl("https://$HOST/assets/web/index.html")
    }

    override fun onResume() { super.onResume(); web.onResume() }
    override fun onPause() { web.onPause(); super.onPause() }
    override fun onDestroy() { web.destroy(); super.onDestroy() }

    /** Normattiva e il sito di AIForge si aprono nel browser. */
    private fun openExternal(url: Uri) {
        if (url.scheme == "https" || url.scheme == "http") avvia(Intent(Intent.ACTION_VIEW, url))
    }

    private fun avvia(i: Intent) {
        try {
            startActivity(i)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_app, Toast.LENGTH_SHORT).show()
        }
    }

    private inner class Bridge {
        @JavascriptInterface
        fun testo(t: String) = runOnUiThread {
            avvia(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, t) }, getString(R.string.share_title)))
        }
    }

    companion object {
        private const val HOST = "appassets.androidplatform.net"
    }
}

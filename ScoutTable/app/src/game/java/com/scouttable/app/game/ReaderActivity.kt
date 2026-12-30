// Copyright © Roberto Di Flumeri
package com.scouttable.app.game

import android.annotation.SuppressLint
import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback

/**
 * Mostra la pagina della squadra (FBref o Proballers) come un browser: eventuali accessi e controlli li fa
 * l'utente. "Leggi squadra" legge le tabelle già visibili nella pagina aperta, niente altro.
 */
class ReaderActivity : ComponentActivity() {
    private lateinit var web: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dp = resources.displayMetrics.density
        val stato = TextView(this).apply {
            text = "Carico la pagina…"
            setTextColor(Color.WHITE)
            textSize = 14f
        }
        val leggi = Button(this).apply {
            text = "Leggi squadra"
            isAllCaps = false
            setTextColor(Color.rgb(6, 33, 15))
            backgroundTintList = ColorStateList.valueOf(Color.rgb(47, 208, 122))
            setOnClickListener { leggi(stato) }
        }
        web = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            settings.useWideViewPort = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean = request.url.scheme != "https"

                override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) { stato.text = "Carico la pagina…" }

                override fun onPageFinished(view: WebView, url: String) {
                    stato.text = "Quando vedi le statistiche della stagione, premi il pulsante."
                }
            }
        }
        val barra = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.rgb(20, 29, 51))
            val p = (10 * dp).toInt()
            setPadding(p, p / 2, p, p / 2)
            addView(stato, LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f))
            addView(leggi, LinearLayout.LayoutParams(WRAP_CONTENT, (52 * dp).toInt()))
        }
        setContentView(
            LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                fitsSystemWindows = true
                addView(web, LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f))
                addView(barra, LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT))
            },
        )
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() { if (web.canGoBack()) web.goBack() else finish() }
        })
        web.loadUrl(intent.getStringExtra(URL).orEmpty())
    }

    private fun leggi(stato: TextView) {
        stato.text = "Leggo le tabelle…"
        val js = assets.open("game/estrai.js").bufferedReader().use { it.readText() }
        web.evaluateJavascript(js) { r ->
            // r è una stringa JavaScript già tra virgolette (il JSON delle tabelle), pronta da passare al gioco.
            if (r == null || r == "null" || !r.startsWith("\"")) {
                stato.text = "Non riesco a leggere questa pagina: riprova quando è completa."
            } else if (r.contains("\\\"tabelle\\\":[]")) {
                stato.text = "Qui non ci sono tabelle con i giocatori. Forse serve l'accesso, o la pagina della stagione."
            } else {
                letto = r
                setResult(Activity.RESULT_OK)
                finish()
            }
        }
    }

    override fun onDestroy() { web.destroy(); super.onDestroy() }

    companion object {
        const val URL = "url"

        /** Le tabelle lette, troppo grandi per un Intent. */
        @Volatile var letto: String? = null
    }
}

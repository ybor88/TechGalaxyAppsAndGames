// Naviga lo Stesso! Android — salva una fila di pagine una dopo l'altra, con un WebView che non si vede. © Roberto Di Flumeri
package com.navigalostesso.app

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout

class Raccolta(a: Activity, radice: FrameLayout, private val passo: (Int, Int) -> Unit, private val fine: (Int) -> Unit) {
    private val w = WebView(a)
    private val mano = Handler(Looper.getMainLooper())
    private var fila = listOf<String>(); private var i = 0; private var buone = 0; private var rotta = false; private var chiusa = false; private var giro = 0

    init {
        @SuppressLint("SetJavaScriptEnabled") w.settings.javaScriptEnabled = true
        w.settings.domStorageEnabled = true; w.settings.allowFileAccess = false; w.settings.allowContentAccess = false
        w.alpha = 0f; w.isClickable = false; w.isFocusable = false
        radice.addView(w, 0, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        w.webViewClient = object : WebViewClient() {
            override fun onPageStarted(v: WebView, url: String, f: Bitmap?) { rotta = false }
            override fun onReceivedError(v: WebView, r: WebResourceRequest, e: WebResourceError) { if (r.isForMainFrame) rotta = true }
            override fun onPageFinished(v: WebView, url: String) { val g = giro; mano.postDelayed({ if (g == giro) salva() }, 1200) } // il tempo di far comparire le immagini
        }
    }

    fun parti(l: List<String>) { fila = l; i = 0; buone = 0; avanti() }
    fun chiudi() { if (chiusa) return; chiusa = true; mano.removeCallbacksAndMessages(null); (w.parent as? ViewGroup)?.removeView(w); w.destroy() }

    private fun avanti() {
        if (chiusa) return
        if (i >= fila.size) { val n = buone; chiudi(); fine(n); return }
        passo(i + 1, fila.size); val g = ++giro; w.loadUrl(fila[i])
        mano.postDelayed({ if (g == giro) salva() }, 20_000) // pagina che non finisce mai: si salva quello che c'è
    }

    private fun salva() {
        if (chiusa) return
        giro++; val url = fila[i++]
        if (rotta || w.url.isNullOrEmpty() || w.url!!.startsWith("chrome-error")) { Zaino.scorda(url); avanti(); return }
        val t = w.title ?: ""
        w.saveWebArchive(Zaino.file(Zaino.id(url)).path, false) { if (it != null) { Zaino.salvata(url, t, true); buone++ } else Zaino.scorda(url); avanti() }
    }
}

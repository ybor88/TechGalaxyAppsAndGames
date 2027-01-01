// Naviga lo Stesso! Android — il browser: con la rete naviga e salva, senza rete apre la copia. © Roberto Di Flumeri
package com.navigalostesso.app

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import org.json.JSONArray
import java.net.URLEncoder
import java.text.DateFormat
import java.util.Date

class BrowserActivity : ComponentActivity() {
    private lateinit var web: WebView
    private lateinit var riga: EditText
    private lateinit var salva: Button
    private lateinit var barra: ProgressBar
    private lateinit var striscia: TextView
    private lateinit var radice: FrameLayout
    private var raccolta: Raccolta? = null
    private var vera = "" // indirizzo vero della pagina, anche quando si legge la copia
    private var rotta = false
    private var copia = false
    private val passi = ArrayList<String>() // strada fatta: con le copie la cronologia del WebView non basta

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(b: Bundle?) {
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        super.onCreate(b); Zaino.apri(this)
        val d = resources.displayMetrics.density; fun dp(v: Int) = (v * d).toInt()
        fun fondo(c: String, r: Int) = GradientDrawable().apply { setColor(Color.parseColor(c)); cornerRadius = dp(r).toFloat() }
        fun tasto(t: String, c: String, tc: String) = Button(this).apply { text = t; isAllCaps = false; textSize = 16f; setTextColor(Color.parseColor(tc)); background = fondo(c, 12); minWidth = 0; minimumWidth = 0; setPadding(dp(14), 0, dp(14), 0); stateListAnimator = null }
        radice = FrameLayout(this).apply { setBackgroundColor(getColor(R.color.page_bg)) }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val alto = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(dp(8), dp(6), dp(8), dp(6)) }
        val via = tasto("‹", "#12265F", "#FFFFFF").apply { textSize = 26f; contentDescription = getString(R.string.indietro); setOnClickListener { indietro() } }
        riga = EditText(this).apply { hint = getString(R.string.indirizzo); setHintTextColor(Color.parseColor("#5A6788")); setTextColor(Color.parseColor("#0B1638")); textSize = 16f; background = fondo("#FFFFFF", 12); isSingleLine = true; setSelectAllOnFocus(true); setPadding(dp(14), 0, dp(14), 0); inputType = EditorInfo.TYPE_CLASS_TEXT or EditorInfo.TYPE_TEXT_VARIATION_URI; imeOptions = EditorInfo.IME_ACTION_GO
            setOnEditorActionListener { _, id, e -> if (id == EditorInfo.IME_ACTION_GO || e?.keyCode == KeyEvent.KEYCODE_ENTER) { vai(indirizzo(text.toString())); true } else false } }
        salva = tasto(getString(R.string.salva), "#10B981", "#02231A").apply {
            setOnClickListener { if (vera.isNotEmpty() && !copia) archivia(true) }
            setOnLongClickListener { scegli(); true }
        }
        val altro = tasto("⋮", "#12265F", "#FFFFFF").apply { textSize = 20f; contentDescription = getString(R.string.salva_con); setOnClickListener { scegli() } }
        alto.addView(via, LinearLayout.LayoutParams(dp(46), dp(46)))
        alto.addView(riga, LinearLayout.LayoutParams(0, dp(46), 1f).apply { setMargins(dp(8), 0, dp(8), 0) })
        alto.addView(salva, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(46)))
        alto.addView(altro, LinearLayout.LayoutParams(dp(40), dp(46)).apply { leftMargin = dp(6) })
        barra = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply { max = 100; visibility = View.GONE }
        striscia = TextView(this).apply { setBackgroundColor(Color.parseColor("#FFB020")); setTextColor(Color.parseColor("#2A1A00")); textSize = 16f; setPadding(dp(14), dp(8), dp(14), dp(8)); visibility = View.GONE }
        web = WebView(this).apply { setBackgroundColor(Color.WHITE) }
        col.addView(alto); col.addView(striscia); col.addView(barra, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(4)))
        val campo = FrameLayout(this); campo.addView(web); col.addView(campo, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        radice.addView(col); setContentView(radice)
        ViewCompat.setOnApplyWindowInsetsListener(radice) { v, ins -> val x = ins.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime()); v.setPadding(x.left, x.top, x.right, x.bottom); WindowInsetsCompat.CONSUMED }

        with(web.settings) { domStorageEnabled = true; builtInZoomControls = true; displayZoomControls = false; allowContentAccess = false; useWideViewPort = true; loadWithOverviewMode = true }
        web.webChromeClient = object : WebChromeClient() { override fun onProgressChanged(v: WebView, n: Int) { barra.progress = n; barra.visibility = if (n < 100) View.VISIBLE else View.GONE } }
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(v: WebView, r: WebResourceRequest): Boolean {
                val u = r.url; if (!r.isForMainFrame) return false
                if (u.scheme != "http" && u.scheme != "https") { if (u.scheme in setOf("mailto", "tel", "geo")) try { startActivity(Intent(Intent.ACTION_VIEW, u)) } catch (e: ActivityNotFoundException) { Toast.makeText(this@BrowserActivity, R.string.no_app, Toast.LENGTH_SHORT).show() }; return true }
                if (copia && vera.isNotEmpty() && Zaino.id(u.toString()) == Zaino.id(vera) && u.fragment != null) return false
                if (copia || !Zaino.rete(this@BrowserActivity)) { vai(u.toString()); return true } // dalla copia si decide ogni volta: rete, zaino o coda
                return false
            }
            override fun onPageStarted(v: WebView, url: String, f: Bitmap?) { if (!url.startsWith("file:")) { rotta = false; if (url.startsWith("http")) { vera = url; segna(url); riga.setText(url); salva.setText(R.string.salva) } } }
            override fun onReceivedError(v: WebView, r: WebResourceRequest, e: WebResourceError) { if (r.isForMainFrame && !copia) { rotta = true; val u = r.url.toString(); v.stopLoading(); v.post { senza(u) } } }
            override fun onPageFinished(v: WebView, url: String) { if (!copia && !rotta && url.startsWith("http")) { val u = url; v.postDelayed({ if (!isDestroyed && !copia && !rotta && vera == u) archivia(false) }, 1500) } }
        }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) { override fun handleOnBackPressed() = indietro() })
        val id = intent.getStringExtra("id"); val u = intent.getStringExtra("url")
        if (id != null) Zaino.voce(id)?.let { if (Zaino.rete(this) && intent.getBooleanExtra("fresca", false)) vai(it.getString("u")) else leggi(it.getString("u")) }
        else if (u != null) vai(indirizzo(u)) else { riga.requestFocus() }
    }

    private fun indirizzo(t: String): String { val s = t.trim(); return if (s.startsWith("http://") || s.startsWith("https://")) s else if (!s.contains(' ') && s.contains('.')) "https://$s" else "https://duckduckgo.com/html/?q=" + URLEncoder.encode(s, "UTF-8") }
    private fun segna(u: String) { if (passi.lastOrNull()?.let { Zaino.id(it) } != Zaino.id(u)) passi.add(u) }
    private fun tastiera() { getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(riga.windowToken, 0); web.requestFocus() }

    private fun vai(u: String) { tastiera(); if (Zaino.rete(this)) diretta(u) else if (Zaino.trova(u) != null) leggi(u) else senza(u) }
    private fun diretta(u: String) { copia = false; rotta = false; striscia.visibility = View.GONE; @SuppressLint("SetJavaScriptEnabled") web.settings.javaScriptEnabled = true; web.settings.allowFileAccess = false; web.loadUrl(u) }

    /** Apre la copia: senza JavaScript, perché la pagina è ferma a quando è stata salvata. */
    private fun leggi(u: String) {
        val v = Zaino.trova(u) ?: return senza(u); copia = true; vera = u; segna(u); riga.setText(u); salva.setText(R.string.salvata)
        web.settings.javaScriptEnabled = false; web.settings.allowFileAccess = true; web.loadUrl(Uri.fromFile(Zaino.file(v.getString("id"))).toString())
        striscia.text = getString(R.string.copia_del, DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(v.getLong("q")))); striscia.visibility = if (Zaino.rete(this)) View.GONE else View.VISIBLE
    }

    private fun senza(u: String) {
        if (Zaino.trova(u) != null) return leggi(u)
        Zaino.accoda(u)
        if (passi.isEmpty() || web.url == null) { striscia.setText(R.string.senza_rete); striscia.visibility = View.VISIBLE; riga.setText(u); web.visibility = View.INVISIBLE; web.postDelayed({ web.visibility = View.VISIBLE }, 300); web.loadData("", "text/html", "utf-8") }
        else { Toast.makeText(this, R.string.in_coda, Toast.LENGTH_LONG).show(); if (!copia && Zaino.trova(passi.last()) != null) leggi(passi.last()) }
    }

    private fun archivia(mia: Boolean) {
        val u = vera; val t = web.title ?: ""
        web.saveWebArchive(Zaino.file(Zaino.id(u)).path, false) { p -> if (p != null) { Zaino.salvata(u, t, mia); if (vera == u) salva.setText(R.string.salvata); if (mia) Toast.makeText(this, getString(R.string.salvate, Zaino.tutto().getJSONArray("pagine").length()), Toast.LENGTH_SHORT).show() } else if (mia) Toast.makeText(this, R.string.non_salvata, Toast.LENGTH_SHORT).show() }
    }

    private fun scegli() { if (copia || vera.isEmpty() || raccolta != null) return; PopupMenu(this, salva).apply { menu.add(R.string.salva_con); setOnMenuItemClickListener { collegate(); true } }.show() }

    /** Le pagine dello stesso sito collegate a questa, al massimo 15. */
    private fun collegate() = web.evaluateJavascript("(()=>{const s=new Set(),h=location.hostname;for(const a of (document.querySelector('main,article')||document.body).querySelectorAll('a[href]')){const u=a.href.split('#')[0];if(a.hostname===h&&/^https?:/.test(u)&&u!==location.href.split('#')[0]&&a.textContent.trim().length>3&&!/login|logout|accedi|signin|cart|\\.(zip|pdf|apk|exe|mp4|jpg|png)$/i.test(u))s.add(u);if(s.size>=15)break}return [...s]})()") { r ->
        val a = try { JSONArray(r) } catch (e: Exception) { JSONArray() }; val l = listOf(vera) + (0 until a.length()).map { a.getString(it) }
        raccolta = Raccolta(this, radice, { i, n -> striscia.text = getString(R.string.salvo, i, n); striscia.visibility = View.VISIBLE }, { n -> raccolta = null; striscia.visibility = View.GONE; Toast.makeText(this, getString(R.string.salvate, n), Toast.LENGTH_LONG).show() }).also { it.parti(l) }
    }

    private fun indietro() { if (passi.size > 1) { passi.removeAt(passi.lastIndex); val u = passi.removeAt(passi.lastIndex); if (Zaino.trova(u) != null) leggi(u) else vai(u) } else finish() }
    override fun onDestroy() { raccolta?.chiudi(); web.destroy(); super.onDestroy() }
}

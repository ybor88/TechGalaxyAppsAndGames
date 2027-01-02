// Copyright © Roberto Di Flumeri
package com.scouttable.app.game

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Base64
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.core.graphics.drawable.toBitmap
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import androidx.webkit.WebViewAssetLoader
import coil.imageLoader
import coil.request.ImageRequest
import java.io.ByteArrayOutputStream
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** La partita simulata: pagina locale (assets/game) con la grafica 3D; squadre e partita sospesa restano nel telefono. */
class GameActivity : ComponentActivity() {
    private lateinit var web: WebView
    private var sportLetto = ""

    private val lettore = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val json = ReaderActivity.letto ?: return@registerForActivityResult
        ReaderActivity.letto = null
        if (it.resultCode == Activity.RESULT_OK) chiama("paginaLetta($json, ${JSONObject.quote(sportLetto)})")
    }

    // La foto per la carriera: dalla fotocamera o dalla galleria, letta solo dalla pagina del gioco.
    private var attesaFoto: ValueCallback<Array<Uri>>? = null
    private val fileFoto get() = File(cacheDir, "foto").apply { mkdirs() }.resolve("volto.jpg")
    private val galleria = registerForActivityResult(ActivityResultContracts.GetContent()) { consegna(it) }
    private val fotocamera = registerForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        consegna(if (ok && fileFoto.length() > 0) uriFoto() else null)
    }

    private fun uriFoto(): Uri = FileProvider.getUriForFile(this, "$packageName.foto", fileFoto)

    private fun consegna(uri: Uri?) {
        attesaFoto?.onReceiveValue(uri?.let { arrayOf(it) })
        attesaFoto = null
    }

    private val pagina = object : WebChromeClient() {
        override fun onShowFileChooser(view: WebView, esito: ValueCallback<Array<Uri>>, parametri: FileChooserParams): Boolean {
            attesaFoto?.onReceiveValue(null)
            attesaFoto = esito
            val scatta = parametri.isCaptureEnabled && Intent(MediaStore.ACTION_IMAGE_CAPTURE).resolveActivity(packageManager) != null
            try {
                if (scatta) { fileFoto.delete(); fotocamera.launch(uriFoto()) } else galleria.launch("image/*")
            } catch (e: Exception) { // fotocamera non disponibile: resta la galleria
                runCatching { galleria.launch("image/*") }.onFailure { consegna(null) }
            }
            return true
        }
    }

    private fun chiama(js: String) = web.evaluateJavascript("window.$js", null)

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val assets = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()
        web = WebView(this).apply {
            setBackgroundColor(Color.rgb(10, 16, 32))
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            webChromeClient = pagina
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                    assets.shouldInterceptRequest(request.url)

                // Solo le pagine del gioco: i siti si aprono nel lettore, senza accesso a questo ponte.
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean = true
            }
            addJavascriptInterface(Ponte(), "GiocoApp")
            loadUrl("https://appassets.androidplatform.net/assets/game/index.html")
        }
        setContentView(web)
        web.isFocusableInTouchMode = true
        web.requestFocus()
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                web.evaluateJavascript("window.indietro ? indietro() : false") { if (it != "true") finish() }
            }
        })
    }

    override fun onResume() { super.onResume(); web.onResume() }

    override fun onPause() { web.onPause(); super.onPause() }

    override fun onDestroy() { File(cacheDir, "foto").deleteRecursively(); web.destroy(); super.onDestroy() }

    private fun schermoIntero(si: Boolean) {
        WindowCompat.setDecorFitsSystemWindows(window, !si)
        WindowCompat.getInsetsController(window, web).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (si) hide(WindowInsetsCompat.Type.systemBars()) else show(WindowInsetsCompat.Type.systemBars())
        }
    }

    private inner class Ponte {
        @JavascriptInterface
        fun pronta() = Unit

        /** La carriera arrivata da un backup, da rimettere nella memoria della pagina; vuoto se non ce n'è. */
        @JavascriptInterface
        fun importata(): String = ArchivioCarriera.fileImportato(this@GameActivity).takeIf { it.exists() }?.readText().orEmpty()

        @JavascriptInterface
        fun importataOk() { ArchivioCarriera.fileImportato(this@GameActivity).delete() }

        /** Apre la pagina della squadra nel lettore: accessi e controlli del sito li fa l'utente. */
        @JavascriptInterface
        fun apri(url: String, sport: String) = runOnUiThread {
            if (!url.startsWith("https://")) return@runOnUiThread
            sportLetto = sport
            lettore.launch(Intent(this@GameActivity, ReaderActivity::class.java).putExtra(ReaderActivity.URL, url))
        }

        /** In partita lo schermo è orizzontale e intero. */
        @JavascriptInterface
        fun orienta(partita: Boolean) = runOnUiThread {
            requestedOrientation = if (partita) ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE else ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            schermoIntero(partita)
        }

        /** Lo stemma della squadra come PNG, da disegnare sulle maglie. */
        @JavascriptInterface
        fun immagine(id: String, url: String) {
            if (!url.startsWith("https://")) return
            lifecycleScope.launch {
                val png = withContext(Dispatchers.IO) {
                    runCatching {
                        val r = ImageRequest.Builder(this@GameActivity).data(url).size(256).allowHardware(false).build()
                        val out = ByteArrayOutputStream()
                        imageLoader.execute(r).drawable?.toBitmap()?.compress(Bitmap.CompressFormat.PNG, 100, out)
                        out.toByteArray().takeIf { it.isNotEmpty() }?.let { "data:image/png;base64," + Base64.encodeToString(it, Base64.NO_WRAP) }
                    }.getOrNull()
                }
                if (png != null) chiama("logoLetto(${JSONObject.quote(id)}, '$png')")
            }
        }
    }
}

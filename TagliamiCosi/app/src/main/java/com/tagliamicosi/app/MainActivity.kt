// Tagliami Così! Android — © Roberto Di Flumeri
// Guscio nativo della web app: le pagine (AIForge/pwa/TagliamiCosi, con il riconoscimento del viso) sono dentro l'APK e
// vengono servite da https://appassets.androidplatform.net, quindi foto, colori e schede funzionano anche offline.
// Solo la prova del taglio con l'IA e lo schermo condiviso chiamano https://www.aiforge-community.it/api/tagliami/.
// Foto: "Scatta" apre la fotocamera del telefono, "Galleria" il selettore di Android; nessun permesso richiesto.
// Ponte "TagliamiAndroid": begin → chunk (base64) → finish("save" | "share", app); testo(link, app); luce(si/no) tiene lo
// schermo acceso e al massimo mentre si mostra la foto al barbiere. Il tasto Indietro torna alla schermata precedente.
package com.tagliamicosi.app

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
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
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.webkit.WebViewAssetLoader
import java.io.File
import java.io.FileOutputStream

class MainActivity : ComponentActivity() {

    private lateinit var web: WebView

    // file in arrivo dalla pagina (scritto a pezzi nella cache, poi salvato o condiviso)
    private var outFile: File? = null
    private var outStream: FileOutputStream? = null
    private var outMime = "application/octet-stream"
    private var readyFile: File? = null

    // foto scelta o scattata, da restituire alla pagina
    private var fileCallback: ValueCallback<Array<Uri>>? = null
    private var shot: Uri? = null
    private val pickPhoto = registerForActivityResult(ActivityResultContracts.GetContent()) { uri -> giveFile(uri) }
    private val takePhoto = registerForActivityResult(FrontCamera()) { ok -> giveFile(if (ok) shot else null) }

    private fun giveFile(uri: Uri?) {
        fileCallback?.onReceiveValue(if (uri == null) null else arrayOf(uri))
        fileCallback = null
    }

    private val saveFile = registerForActivityResult(CreateFile()) { uri ->
        val src = readyFile
        readyFile = null
        if (uri == null || src == null) return@registerForActivityResult
        val ok = runCatching {
            contentResolver.openOutputStream(uri)?.use { out -> src.inputStream().use { it.copyTo(out) } } != null
        }.getOrDefault(false)
        Toast.makeText(this, if (ok) R.string.file_ok else R.string.file_ko, Toast.LENGTH_SHORT).show()
    }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        // sfondo nero: icone chiare nella barra di stato e in quella di navigazione
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        super.onCreate(savedInstanceState)

        val root = FrameLayout(this)
        web = WebView(this)
        root.addView(web, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        setContentView(root)
        root.setBackgroundColor(Color.parseColor("#0B0A09"))
        val sotto = View(this).apply { setBackgroundColor(Color.parseColor("#0B0A09")) } // dietro la barra di navigazione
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
            databaseEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            mediaPlaybackRequiresUserGesture = false
        }
        web.addJavascriptInterface(Bridge(), "TagliamiAndroid")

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

        web.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(view: WebView, callback: ValueCallback<Array<Uri>>, params: FileChooserParams): Boolean {
                fileCallback?.onReceiveValue(null)
                fileCallback = callback
                return try {
                    if (params.isCaptureEnabled) {
                        val f = File(File(cacheDir, "share").apply { mkdirs() }, "scatto.jpg")
                        val uri = FileProvider.getUriForFile(this@MainActivity, "$packageName.files", f)
                        shot = uri
                        takePhoto.launch(uri)
                    } else {
                        pickPhoto.launch("image/*")
                    }
                    true
                } catch (e: ActivityNotFoundException) {
                    fileCallback = null
                    Toast.makeText(this@MainActivity, R.string.no_app, Toast.LENGTH_SHORT).show()
                    false
                }
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                web.evaluateJavascript("window.tagliamiBack ? window.tagliamiBack() : false") { handled ->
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
    override fun onDestroy() { runCatching { outStream?.close() }; web.destroy(); super.onDestroy() }

    /** Siti web e email: si aprono nel browser o nelle app del telefono. */
    private fun openExternal(url: Uri) {
        if (url.scheme != "http" && url.scheme != "https" && url.scheme != "mailto") return
        try {
            startActivity(Intent(Intent.ACTION_VIEW, url))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_app, Toast.LENGTH_SHORT).show()
        }
    }

    /** dove: "whatsapp" oppure vuoto. Se l'app non c'è si apre il menu di condivisione. */
    private fun shareFile(f: File, mime: String, dove: String) {
        val uri = FileProvider.getUriForFile(this, "$packageName.files", f)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(null, uri) // così anche l'anteprima del menu può leggere la foto
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        send(send, dove)
    }

    private fun shareText(t: String, dove: String) =
        send(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, t) }, dove)

    private fun send(send: Intent, dove: String) {
        for (app in APPS[dove].orEmpty()) {
            try {
                startActivity(Intent(send).setPackage(app))
                return
            } catch (e: ActivityNotFoundException) { /* non installata o non accetta questo file: si prova la prossima */ }
        }
        try {
            startActivity(Intent.createChooser(send, getString(R.string.share_title)))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_app, Toast.LENGTH_SHORT).show()
        }
    }

    /** Ponte per la pagina: begin → chunk (base64) ripetuto → finish("save" | "share", app). */
    private inner class Bridge {
        @JavascriptInterface
        fun begin(name: String, mime: String) {
            runCatching { outStream?.close() }
            val dir = File(cacheDir, "share").apply { mkdirs(); listFiles()?.forEach { if (it.name != "scatto.jpg") it.delete() } }
            val safe = name.replace(Regex("[^\\p{L}\\p{N}._-]"), "_").take(80).ifBlank { "look" }
            outFile = File(dir, safe)
            outMime = mime.ifBlank { "application/octet-stream" }
            outStream = FileOutputStream(outFile!!)
        }

        /** Schermo sempre acceso e luminoso mentre lo guarda il barbiere. */
        @JavascriptInterface
        fun luce(on: Boolean) = runOnUiThread {
            if (on) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) else window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            window.attributes = window.attributes.apply {
                screenBrightness = if (on) WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            }
        }

        @JavascriptInterface
        fun testo(t: String, dove: String) = runOnUiThread { shareText(t, dove) }

        @JavascriptInterface
        fun chunk(b64: String) {
            outStream?.write(Base64.decode(b64, Base64.DEFAULT))
        }

        @JavascriptInterface
        fun finish(action: String, dove: String) {
            runCatching { outStream?.close() }
            outStream = null
            val f = outFile ?: return
            val mime = outMime
            runOnUiThread {
                if (action == "share") shareFile(f, mime, dove)
                else {
                    readyFile = f
                    try {
                        saveFile.launch(f.name to mime)
                    } catch (e: ActivityNotFoundException) {
                        readyFile = null
                        Toast.makeText(this@MainActivity, R.string.file_ko, Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    /** Fotocamera del telefono, con la richiesta di partire da quella frontale (non tutte le app la seguono). */
    private class FrontCamera : ActivityResultContracts.TakePicture() {
        override fun createIntent(context: Context, input: Uri): Intent = super.createIntent(context, input)
            .putExtra("android.intent.extras.CAMERA_FACING", 1)
            .putExtra("android.intent.extras.LENS_FACING_FRONT", 1)
            .putExtra("android.intent.extra.USE_FRONT_CAMERA", true)
            .apply {
                clipData = ClipData.newRawUri(null, input)
                addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
    }

    /** Finestra "Salva" di Android con il nome e il tipo del file (JPEG). */
    private class CreateFile : ActivityResultContract<Pair<String, String>, Uri?>() {
        override fun createIntent(context: Context, input: Pair<String, String>): Intent =
            Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType(input.second).putExtra(Intent.EXTRA_TITLE, input.first)

        override fun parseResult(resultCode: Int, intent: Intent?): Uri? =
            if (resultCode == Activity.RESULT_OK) intent?.data else null
    }

    companion object {
        private const val HOST = "appassets.androidplatform.net"
        private val APPS = mapOf(
            "whatsapp" to listOf("com.whatsapp", "com.whatsapp.w4b"),
        )
        private const val START_URL = "https://$HOST/assets/web/index.html"
    }
}

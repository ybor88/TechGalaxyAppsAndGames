// ANALISÌ Android — © Roberto Di Flumeri
// Guscio nativo della web app ANALISÌ: le pagine (AIForge/pwa/Analisi, con il corso, KaTeX e i grafici) sono dentro l'APK
// e vengono servite da https://appassets.androidplatform.net, quindi lezioni, grafici ed esercizi funzionano offline.
// Il Tutor AI chiama direttamente https://www.aiforge-community.it/api/analisi/ai (il server risponde a questa origine).
// Foto di un esercizio: si sceglie tra fotocamera e galleria. I link esterni si aprono nel browser;
// il tasto Indietro chiude il Tutor o torna alla schermata precedente.
// Backup: "Esporta" usa la finestra Salva di Android, "Importa" il selettore di file.
package com.analisi.app

import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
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
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.webkit.WebViewAssetLoader
import java.io.File

class MainActivity : ComponentActivity() {

    private lateinit var web: WebView
    private var fileCallback: ValueCallback<Array<Uri>>? = null
    private var pendingBackup: String? = null

    private var photoUri: Uri? = null

    private val pickFile = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> deliver(uri) }
    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri -> deliver(uri) }
    private val takePhoto = registerForActivityResult(ActivityResultContracts.TakePicture()) { ok -> deliver(if (ok) photoUri else null) }

    private fun deliver(uri: Uri?) {
        fileCallback?.onReceiveValue(if (uri != null) arrayOf(uri) else null)
        fileCallback = null
    }

    private val saveFile = registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        val data = pendingBackup
        pendingBackup = null
        if (uri == null || data == null) return@registerForActivityResult
        val ok = runCatching { contentResolver.openOutputStream(uri)?.use { it.write(data.toByteArray()) } != null }.getOrDefault(false)
        Toast.makeText(this, if (ok) R.string.backup_ok else R.string.backup_ko, Toast.LENGTH_SHORT).show()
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
        web.addJavascriptInterface(Bridge(), "AnalisiAndroid")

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

        // Dialoghi JavaScript (conferme), foto dell'esercizio (fotocamera o galleria) e file di backup da importare.
        web.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(view: WebView, callback: ValueCallback<Array<Uri>>, params: FileChooserParams): Boolean {
                fileCallback?.onReceiveValue(null)
                fileCallback = callback
                if (params.acceptTypes.any { it.startsWith("image") }) {
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle(R.string.photo_title)
                        .setItems(arrayOf(getString(R.string.photo_camera), getString(R.string.photo_gallery))) { _, which ->
                            if (which == 0) openCamera() else launchSafely { pickImage.launch("image/*") }
                        }
                        .setOnCancelListener { deliver(null) }
                        .show()
                    return true
                }
                return launchSafely { pickFile.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }
            }
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                web.evaluateJavascript("window.anBack ? window.anBack() : false") { handled ->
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

    private fun launchSafely(launch: () -> Unit): Boolean = try {
        launch(); true
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(this, R.string.no_app, Toast.LENGTH_SHORT).show()
        deliver(null); false
    }

    /** La foto scattata va in un file temporaneo dell'app (cache/photos), letto subito dalla pagina. */
    private fun openCamera() {
        val dir = File(cacheDir, "photos").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() }
        val file = File(dir, "esercizio_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(this, "$packageName.files", file)
        photoUri = uri
        launchSafely { takePhoto.launch(uri) }
    }

    /** Siti web e email: si aprono nel browser o nelle app del telefono. */
    private fun openExternal(url: Uri) {
        if (url.scheme != "http" && url.scheme != "https" && url.scheme != "mailto") return
        try {
            startActivity(Intent(Intent.ACTION_VIEW, url))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_app, Toast.LENGTH_SHORT).show()
        }
    }

    private inner class Bridge {
        @JavascriptInterface
        fun saveBackup(json: String, name: String) {
            runOnUiThread {
                pendingBackup = json
                try {
                    saveFile.launch(name.replace(Regex("[^A-Za-z0-9._-]"), "_"))
                } catch (e: ActivityNotFoundException) {
                    pendingBackup = null
                    Toast.makeText(this@MainActivity, R.string.backup_ko, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    companion object {
        private const val HOST = "appassets.androidplatform.net"
        private const val START_URL = "https://$HOST/assets/web/index.html"
    }
}

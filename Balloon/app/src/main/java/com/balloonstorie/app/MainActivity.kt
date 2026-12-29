// Balloon! Android — © Roberto Di Flumeri
// Guscio nativo della web app Balloon!: le pagine (AIForge/pwa/Balloon, con motore di animazione, voce italiana e
// creazione dei video) sono dentro l'APK e vengono servite da https://appassets.androidplatform.net, quindi cartoni,
// voci, MP3 e fumetti nascono anche offline. Solo l'IA che scrive le storie chiama
// https://www.aiforge-community.it/api/balloon/storia (CORS abilitato).
// File (MP4, MP3, PDF, PNG): la pagina li passa a pezzi al ponte "BalloonAndroid"; poi si salvano con la finestra "Salva"
// di Android oppure si condividono: direttamente con WhatsApp, Instagram, TikTok e Facebook, o dal menu del telefono.
// Il tasto Indietro chiude il pannello aperto o torna all'inizio.
package com.balloonstorie.app

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.util.Log
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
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
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContract
import androidx.core.content.FileProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import androidx.webkit.WebViewAssetLoader
import java.io.File
import java.io.FileOutputStream

@androidx.annotation.OptIn(UnstableApi::class)
class MainActivity : ComponentActivity() {

    private lateinit var web: WebView

    // file in arrivo dalla pagina (scritto a pezzi nella cache, poi salvato o condiviso)
    private var outFile: File? = null
    private var outStream: FileOutputStream? = null
    private var outMime = "application/octet-stream"
    private var readyFile: File? = null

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
        // sfondo chiaro: icone scure nella barra di stato e in quella di navigazione
        enableEdgeToEdge(SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT), SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT))
        super.onCreate(savedInstanceState)

        val root = FrameLayout(this)
        web = WebView(this)
        root.addView(web, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        setContentView(root)
        root.setBackgroundColor(Color.parseColor("#FFC62B"))
        val sotto = View(this).apply { setBackgroundColor(Color.parseColor("#EAF4FF")) } // dietro la barra di navigazione
        addContentView(sotto, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, Gravity.BOTTOM))
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime())
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            sotto.layoutParams = (sotto.layoutParams as FrameLayout.LayoutParams).apply { height = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom }
            WindowInsetsCompat.CONSUMED
        }

        val assets = WebViewAssetLoader.Builder()
            .addPathHandler("/video/", WebViewAssetLoader.InternalStoragePathHandler(this, File(cacheDir, "video").apply { mkdirs() }))
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        with(web.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            mediaPlaybackRequiresUserGesture = false // il cartone parte quando voci e musica sono pronte
        }
        web.addJavascriptInterface(Bridge(), "BalloonAndroid")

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

        web.webChromeClient = WebChromeClient()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                web.evaluateJavascript("window.balloonBack ? window.balloonBack() : false") { handled ->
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

    /** dove: "whatsapp", "instagram", "tiktok", "facebook" oppure vuoto. Se l'app non c'è si apre il menu di condivisione. */
    private fun shareFile(f: File, mime: String, dove: String) {
        val uri = FileProvider.getUriForFile(this, "$packageName.files", f)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, getString(R.string.app_name))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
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

    /**
     * Video da rendere adatto a WhatsApp, Instagram e agli altri social: H.264 + AAC in MP4 con i codificatori del telefono.
     * Serve solo sui WebView che non sanno crearlo da soli. Alla fine la pagina riceve l'indirizzo locale del file.
     */
    private fun convert(f: File) {
        val dir = File(cacheDir, "video").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
        val out = File(dir, "video_${System.currentTimeMillis()}.mp4")
        fun done(url: String) = web.evaluateJavascript("window.balloonConvertito && window.balloonConvertito('$url')", null)
        val transformer = Transformer.Builder(this)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .setEncoderFactory(
                DefaultEncoderFactory.Builder(this)
                    .setRequestedVideoEncoderSettings(VideoEncoderSettings.Builder().setBitrate(2_600_000).build())
                    .build(),
            )
            .addListener(object : Transformer.Listener {
                override fun onCompleted(composition: Composition, result: ExportResult) = done("https://$HOST/video/${out.name}")
                override fun onError(composition: Composition, result: ExportResult, e: ExportException) {
                    Log.w("Balloon", "conversione video", e)
                    done("")
                }
            })
            .build()
        transformer.start(MediaItem.fromUri(Uri.fromFile(f)), out.path)
        val holder = ProgressHolder()
        web.postDelayed(object : Runnable {
            override fun run() {
                when (transformer.getProgress(holder)) {
                    Transformer.PROGRESS_STATE_NOT_STARTED -> return
                    Transformer.PROGRESS_STATE_AVAILABLE ->
                        web.evaluateJavascript("window.balloonConverte && window.balloonConverte(${holder.progress})", null)
                }
                web.postDelayed(this, 400)
            }
        }, 400)
    }

    /** Ponte per la pagina: begin → chunk (base64) ripetuto → finish("save" | "share" | "convert", app). */
    private inner class Bridge {
        @JavascriptInterface
        fun begin(name: String, mime: String) {
            runCatching { outStream?.close() }
            val dir = File(cacheDir, "share").apply { mkdirs(); listFiles()?.forEach { it.delete() } }
            val safe = name.replace(Regex("[^\\p{L}\\p{N}._-]"), "_").take(80).ifBlank { "storia" }
            outFile = File(dir, safe)
            outMime = mime.ifBlank { "application/octet-stream" }
            outStream = FileOutputStream(outFile!!)
        }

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
                if (action == "convert") convert(f)
                else if (action == "share") shareFile(f, mime, dove)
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

    /** Finestra "Salva" di Android con il nome e il tipo del file (MP4, MP3, PDF, PNG). */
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
            "instagram" to listOf("com.instagram.android"),
            "tiktok" to listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill"),
            "facebook" to listOf("com.facebook.katana"),
        )
        private const val START_URL = "https://$HOST/assets/web/index.html"
    }
}

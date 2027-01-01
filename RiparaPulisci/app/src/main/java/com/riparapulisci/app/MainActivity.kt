// Ripara e Pulisci! Android — © Roberto Di Flumeri
// Guscio nativo: le pagine (AIForge/pwa/RiparaPulisci) sono dentro l'APK, servite da https://appassets.androidplatform.net.
// Ponte "RPAndroid": ogni richiesta ha un numero e risponde con window.rpRisposta(numero, json). Nessun dato esce dal telefono.
package com.riparapulisci.app

import android.Manifest
import android.annotation.SuppressLint
import android.app.AppOpsManager
import android.app.usage.StorageStatsManager
import android.app.usage.UsageStatsManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Process
import android.os.storage.StorageManager
import android.provider.Settings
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
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.webkit.WebViewAssetLoader
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {

    private lateinit var web: WebView
    private val lavoro = Executors.newFixedThreadPool(2)
    private val pulizia = Pulizia { n, b, d -> manda("window.rpPasso && rpPasso($n,$b,${JSONObject.quote(d)})") }
    private val vecchiPermessi = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { manda("window.rpTorna && rpTorna()") }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        val root = FrameLayout(this)
        web = WebView(this)
        root.addView(web, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        setContentView(root)
        root.setBackgroundColor(getColor(R.color.page_bg))
        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val b = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            v.setPadding(b.left, b.top, b.right, b.bottom)
            WindowInsetsCompat.CONSUMED
        }
        val assets = WebViewAssetLoader.Builder().addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this)).build()
        with(web.settings) { javaScriptEnabled = true; domStorageEnabled = true; allowFileAccess = false; allowContentAccess = false }
        web.addJavascriptInterface(Ponte(), "RPAndroid")
        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                if (request.url.host == HOST) assets.shouldInterceptRequest(request.url) else null

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                if (request.url.host == HOST) return false
                if (request.url.scheme == "https") apri(Intent(Intent.ACTION_VIEW, request.url))
                return true // il ponte con i file resta solo per le pagine dell'app
            }
        }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = web.evaluateJavascript("window.rpBack ? window.rpBack() : false") { if (it != "true") finish() }
        })
        web.loadUrl(START_URL)
    }

    override fun onResume() { super.onResume(); web.onResume(); manda("window.rpTorna && rpTorna()") }
    override fun onPause() { web.onPause(); super.onPause() }
    override fun onDestroy() { pulizia.ferma = true; lavoro.shutdownNow(); web.destroy(); super.onDestroy() }

    private fun manda(js: String) = runOnUiThread { if (!isDestroyed) web.evaluateJavascript(js, null) }

    private fun apri(vararg prove: Intent) {
        for (i in prove) try { startActivity(i); return } catch (e: ActivityNotFoundException) { continue } catch (e: SecurityException) { continue }
        Toast.makeText(this, R.string.no_app, Toast.LENGTH_SHORT).show()
    }

    private fun permessoFile() = if (Build.VERSION.SDK_INT >= 30) Environment.isExternalStorageManager()
        else ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED

    private fun permessoUso(): Boolean {
        val ops = getSystemService(AppOpsManager::class.java)
        @Suppress("DEPRECATION")
        return ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName) == AppOpsManager.MODE_ALLOWED
    }

    private fun memoria(): JSONObject {
        val s = getSystemService(StorageManager::class.java); val st = getSystemService(StorageStatsManager::class.java)
        val u = StorageManager.UUID_DEFAULT
        val o = JSONObject().put("totale", st.getTotalBytes(u)).put("libera", st.getFreeBytes(u)).put("file", permessoFile()).put("uso", permessoUso()).put("android", Build.VERSION.SDK_INT)
        o.put("cache", Build.VERSION.SDK_INT >= 30)
        return o.put("liberabile", try { s.getAllocatableBytes(u) } catch (e: Exception) { 0 })
    }

    private fun app(): JSONObject {
        val pm = packageManager; val st = getSystemService(StorageStatsManager::class.java); val us = getSystemService(UsageStatsManager::class.java)
        val ora = System.currentTimeMillis()
        val uso = us.queryAndAggregateUsageStats(ora - 365L * 86_400_000, ora)
        val lista = ArrayList<JSONObject>()
        for (a in pm.getInstalledApplications(0)) {
            if (a.packageName == packageName) continue
            val x = try { st.queryStatsForPackage(a.storageUuid, a.packageName, Process.myUserHandle()) } catch (e: Exception) { continue }
            val sis = a.flags and ApplicationInfo.FLAG_SYSTEM != 0
            val ins = try { pm.getPackageInfo(a.packageName, 0).firstInstallTime } catch (e: Exception) { ora }
            if (sis && x.cacheBytes < 1_000_000) continue
            lista.add(JSONObject().put("p", a.packageName).put("n", pm.getApplicationLabel(a).toString()).put("b", x.appBytes + x.dataBytes).put("c", x.cacheBytes).put("s", sis).put("u", uso[a.packageName]?.lastTimeUsed ?: 0L).put("i", ins))
        }
        return JSONObject().put("app", JSONArray(lista.sortedByDescending { it.getLong("c") }))
    }

    private inner class Ponte {
        @JavascriptInterface
        fun chiedi(n: Int, cosa: String, dati: String) {
            lavoro.execute {
                val r = try {
                    when (cosa) {
                        "memoria" -> memoria()
                        "cerca" -> if (permessoFile()) pulizia.cerca() else JSONObject().put("errore", "permesso")
                        "elimina" -> if (permessoFile()) pulizia.elimina(JSONArray(dati)) else JSONObject().put("errore", "permesso")
                        "app" -> if (permessoUso()) app() else JSONObject().put("errore", "permesso")
                        "rete" -> Rete.stato(this@MainActivity)
                        else -> JSONObject().put("errore", "sconosciuto")
                    }
                } catch (e: Exception) { JSONObject().put("errore", e.javaClass.simpleName) }
                manda("rpRisposta($n,$r)")
            }
        }

        @JavascriptInterface fun ferma() { pulizia.ferma = true }

        @JavascriptInterface
        fun permesso(tipo: String) = runOnUiThread {
            val io = Uri.parse("package:$packageName")
            if (tipo == "uso") apri(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, io), Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
            else if (Build.VERSION.SDK_INT >= 30) apri(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, io), Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
            else vecchiPermessi.launch(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE))
        }

        /** Finestra di Android che svuota in un colpo la cache di tutte le app (da Android 11). */
        @JavascriptInterface
        fun svuotaCache() = runOnUiThread {
            if (Build.VERSION.SDK_INT >= 30) @Suppress("DEPRECATION") try { startActivityForResult(Intent(StorageManager.ACTION_CLEAR_APP_CACHE), 7) } catch (e: Exception) { apri(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)) }
            else apri(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS))
        }

        @JavascriptInterface
        fun apriApp(pacchetto: String, togli: Boolean) = runOnUiThread {
            val u = Uri.fromParts("package", pacchetto, null)
            apri(if (togli) Intent(Intent.ACTION_DELETE, u) else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, u))
        }

        @JavascriptInterface
        fun impostazioni(dove: String) = runOnUiThread {
            val rete = Intent(Settings.ACTION_WIRELESS_SETTINGS)
            when (dove) {
                "internet" -> if (Build.VERSION.SDK_INT >= 29) apri(Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY), rete) else apri(Intent(Settings.ACTION_WIFI_SETTINGS), rete)
                "wifi" -> apri(Intent(Settings.ACTION_WIFI_SETTINGS), rete)
                "aereo" -> apri(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS), rete)
                "mobile" -> apri(Intent(Settings.ACTION_DATA_ROAMING_SETTINGS), rete)
                "vpn" -> apri(Intent(Settings.ACTION_VPN_SETTINGS), rete)
                "accesso" -> apri(Intent(Intent.ACTION_VIEW, Uri.parse("http://neverssl.com/")))
                "memoria" -> apri(Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS))
                else -> apri(rete)
            }
        }
    }

    companion object {
        private const val HOST = "appassets.androidplatform.net"
        private const val START_URL = "https://$HOST/assets/web/index.html"
    }
}

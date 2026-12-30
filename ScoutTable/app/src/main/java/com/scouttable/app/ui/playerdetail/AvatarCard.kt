// Copyright © Roberto Di Flumeri
package com.scouttable.app.ui.playerdetail

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.drawable.toBitmap
import androidx.webkit.WebViewAssetLoader
import coil.imageLoader
import coil.request.ImageRequest
import com.scouttable.app.data.Player
import com.scouttable.app.data.Sport
import com.scouttable.app.data.lookup.isPortiere
import com.scouttable.app.data.looksLikePlayerPhoto
import com.scouttable.app.i18n.L10n
import java.io.ByteArrayOutputStream
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * Avatar 3D del giocatore con la divisa del club principale (quello dello stemma mostrato in lista):
 * si gira con il dito, gioca con la palla al tocco e si personalizza. È la stessa pagina della web app
 * (cartella AIForge/pwa/ScoutTable/avatar, copiata negli asset a ogni build), senza dati in rete se
 * non la ricerca di altezza, numero e aspetto nelle fonti pubbliche.
 */
@Composable
fun AvatarCard(player: Player, sport: Sport, onAspetto: (String?) -> Unit) {
    val context = LocalContext.current
    // Cambia solo con i dati che si vedono sull'avatar: segnare "visionato" non deve ricaricarlo.
    val chiave = listOf(player.id, player.nome, player.carrieraMigliore, player.logoPath, player.femminile, player.ruolo).joinToString("|")
    key(chiave) {
        var view by remember { mutableStateOf<WebView?>(null) }
        var pronta by remember { mutableStateOf(false) }
        var logo by remember { mutableStateOf<String?>(null) }
        val dati = remember {
            JSONObject()
                .put("nome", player.nome)
                .put("anno", player.anno)
                .put("sport", if (sport.isBasket) "basket" else "calcio")
                .put("regionale", sport == Sport.BASKET_REGIONALE)
                .put("femminile", player.femminile)
                .put("portiere", sport == Sport.CALCIO && isPortiere(player.ruolo))
                .put("club", player.carrieraMigliore)
                .put("aspetto", player.aspetto ?: JSONObject.NULL)
                .put("lingua", if (L10n.isIt) "it" else "en")
                .toString()
        }
        LaunchedEffect(Unit) { logo = stemmaDataUrl(context, player.logoPath) }
        LaunchedEffect(pronta, logo) {
            val url = logo
            if (pronta && url != null) view?.evaluateJavascript("window.stemma && stemma('$url')", null)
        }
        AndroidView(
            factory = { ctx -> creaVista(ctx, dati, { pronta = true }, onAspetto).also { view = it } },
            onRelease = { it.destroy(); view = null },
            modifier = Modifier.fillMaxWidth().height(420.dp).clip(RoundedCornerShape(16.dp)),
        )
    }
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
private fun creaVista(context: Context, dati: String, onPronta: () -> Unit, onAspetto: (String?) -> Unit): WebView {
    val assets = WebViewAssetLoader.Builder()
        .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(context))
        .build()
    val main = Handler(Looper.getMainLooper())
    var pannelloAperto = false
    return WebView(context).apply {
        // Senza una misura esplicita il WebView vale "wrap content" e nella pagina 100vh diventa zero.
        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        setBackgroundColor(Color.TRANSPARENT)
        settings.javaScriptEnabled = true
        settings.allowFileAccess = false
        settings.allowContentAccess = false
        webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                assets.shouldInterceptRequest(request.url)

            // Solo la pagina dell'avatar: nessuna navigazione altrove.
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean = true
        }
        addJavascriptInterface(
            object {
                @JavascriptInterface
                fun dati(): String = dati

                @JavascriptInterface
                fun pronta() { main.post(onPronta) }

                /** "Personalizza" aperto: il pannello scorre in verticale, il gesto non va alla scheda. */
                @JavascriptInterface
                fun pannello(aperto: Boolean) { main.post { pannelloAperto = aperto } }

                @JavascriptInterface
                fun aspetto(json: String) { main.post { onAspetto(json.takeIf { it.isNotBlank() && it.length < 1000 }) } }
            },
            "ScoutAvatar",
        )
        // Trascinando in orizzontale (o dentro il pannello aperto) il gesto è dell'avatar, in verticale scorre la scheda.
        var x0 = 0f
        var y0 = 0f
        val soglia = ViewConfiguration.get(context).scaledTouchSlop
        setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    x0 = e.x
                    y0 = e.y
                    v.parent.requestDisallowInterceptTouchEvent(pannelloAperto)
                }
                MotionEvent.ACTION_MOVE -> if (abs(e.x - x0) > soglia && abs(e.x - x0) > abs(e.y - y0)) v.parent.requestDisallowInterceptTouchEvent(true)
            }
            false
        }
        loadUrl("https://appassets.androidplatform.net/assets/avatar/index.html")
    }
}

/** Lo stemma (link, SVG o immagine scelta dal telefono) come PNG da disegnare sulla divisa; null se non si carica. */
private suspend fun stemmaDataUrl(context: Context, path: String?): String? {
    if (path.isNullOrBlank() || looksLikePlayerPhoto(path)) return null
    return withContext(Dispatchers.IO) {
        runCatching {
            val request = ImageRequest.Builder(context).data(path).size(256).allowHardware(false).build()
            val bitmap = context.imageLoader.execute(request).drawable?.toBitmap() ?: return@runCatching null
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            "data:image/png;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        }.getOrNull()
    }
}

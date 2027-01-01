// Ripara e Pulisci! Android — controllo della rete, un passo alla volta. © Roberto Di Flumeri
package com.riparapulisci.app

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.provider.Settings
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import java.util.concurrent.FutureTask
import java.util.concurrent.TimeUnit

object Rete {
    private val BERSAGLI = listOf("8.8.8.8", "1.1.1.1")

    fun stato(c: Context): JSONObject {
        val cm = c.getSystemService(ConnectivityManager::class.java)
        val o = JSONObject()
        o.put("aereo", Settings.Global.getInt(c.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1)
        val n = cm.activeNetwork; val cap = n?.let { cm.getNetworkCapabilities(it) }
        o.put("collegato", cap != null)
        if (cap == null) return o
        o.put("tipo", when {
            cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "wifi"
            cap.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "mobile"
            cap.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "cavo"
            else -> "altro"
        })
        o.put("vpn", cap.hasTransport(NetworkCapabilities.TRANSPORT_VPN))
        o.put("accesso", cap.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL))
        o.put("valida", cap.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))
        o.put("consumo", !cap.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED))
        o.put("stima", cap.linkDownstreamBandwidthKbps)
        if (android.os.Build.VERSION.SDK_INT >= 29 && cap.signalStrength != NetworkCapabilities.SIGNAL_STRENGTH_UNSPECIFIED) o.put("segnale", cap.signalStrength)
        val lp = cm.getLinkProperties(n)
        if (android.os.Build.VERSION.SDK_INT >= 28) o.put("dnsPrivato", lp?.privateDnsServerName ?: "")
        // passo 1: il router risponde?  passo 2: internet si raggiunge?  passo 3: i nomi dei siti si traducono?  passo 4: una pagina si apre?
        val via = lp?.routes?.firstOrNull { it.isDefaultRoute && it.gateway != null }?.gateway
        if (via != null) o.put("router", try { via.isReachable(1500) } catch (e: Exception) { false })
        val pagina = entro { pagina() }
        val bersaglio = BERSAGLI.firstOrNull { apre(it) } // alcune reti bloccano un indirizzo: se ne provano altri
        o.put("internet", pagina || bersaglio != null)
        o.put("dns", pagina || entro { InetAddress.getAllByName("www.google.com").isNotEmpty() })
        o.put("pagina", pagina)
        val tempi = (1..5).map { tempo(bersaglio ?: if (pagina) "www.gstatic.com" else BERSAGLI[0]) }
        val buoni = tempi.filter { it >= 0 }.sorted()
        o.put("persi", tempi.count { it < 0 }); if (buoni.isNotEmpty()) o.put("ms", buoni[buoni.size / 2])
        return o
    }

    /** Senza DNS una richiesta può restare appesa a lungo: dopo 5 secondi vale come "no". */
    private fun entro(f: () -> Boolean): Boolean {
        val x = FutureTask { try { f() } catch (e: Exception) { false } }
        Thread(x).apply { isDaemon = true }.start()
        return try { x.get(5, TimeUnit.SECONDS) } catch (e: Exception) { false }
    }

    private fun apre(h: String) = tempo(h) >= 0
    private fun tempo(h: String): Int = try { val t = System.nanoTime(); Socket().use { it.connect(InetSocketAddress(h, 443), 2500) }; ((System.nanoTime() - t) / 1_000_000).toInt() } catch (e: Exception) { -1 }
    private fun pagina(): Boolean = try {
        val h = URL("https://connectivitycheck.gstatic.com/generate_204").openConnection() as HttpURLConnection
        h.connectTimeout = 4000; h.readTimeout = 4000; h.instanceFollowRedirects = false; (h.responseCode == 204).also { h.disconnect() }
    } catch (e: Exception) { false }
}

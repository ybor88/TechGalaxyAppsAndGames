// Copyright © Roberto Di Flumeri
package com.scamradar.app.i18n

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

/**
 * Lingua dell'interfaccia (italiano / inglese), come nell'app AIForge: ogni testo è scritto nelle due
 * lingue dove serve, tr("English", "Italiano"). Di base segue la lingua del telefono (italiano → it,
 * altre → en); la scelta fatta con lo switch resta salvata sul telefono.
 */
object L10n {
    private const val PREFS = "scamradar_lang"
    private const val KEY = "lang"

    var lang by mutableStateOf(if (Locale.getDefault().language == "it") "it" else "en")
        internal set // internal: i test fissano la lingua
    val isIt: Boolean get() = lang == "it"

    fun init(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
            ?.takeIf { it == "it" || it == "en" }?.let { lang = it }
    }

    fun set(context: Context, value: String) {
        lang = if (value == "it") "it" else "en"
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, lang).apply()
    }
}

fun tr(en: String, it: String): String = if (L10n.isIt) it else en

/** Switch IT / EN: la scelta resta salvata sul telefono. */
@Composable
fun LanguageSwitch(
    modifier: Modifier = Modifier,
    accent: Color = Color(0xFFFFC93C),
    onAccent: Color = Color(0xFF1A1033),
    textColor: Color = Color.White,
    background: Color = Color(0x33FFFFFF),
) {
    val context = LocalContext.current
    Row(
        modifier.clip(RoundedCornerShape(50)).background(background).padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        listOf("it" to "🇮🇹 IT", "en" to "🇬🇧 EN").forEach { (code, label) ->
            val selected = L10n.lang == code
            Text(
                label,
                color = if (selected) onAccent else textColor,
                fontSize = 13.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(RoundedCornerShape(50))
                    .background(if (selected) accent else Color.Transparent)
                    .clickable { L10n.set(context, code) }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        }
    }
}

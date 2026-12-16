package com.example.turbobrothers.data

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import com.example.turbobrothers.R
import com.example.turbobrothers.i18n.tr
import com.example.turbobrothers.ui.theme.ChristianOrange
import com.example.turbobrothers.ui.theme.LelioBlue
import com.example.turbobrothers.ui.theme.SaverioGreen

data class GameCharacter(
    val id: String,
    val name: String,
    // Testi in inglese e italiano: ageLabel e description seguono la lingua scelta.
    private val ageEn: String,
    private val ageIt: String,
    private val descriptionEn: String,
    private val descriptionIt: String,
    @DrawableRes val portraitRes: Int,
    @DrawableRes val runSpriteRes: Int,
    val runAspect: Float, // larghezza/altezza dello sprite di corsa originale
    val color: Color,
    // Piccoli bonus per dare un motivo di rigiocare scegliendo un fratello diverso
    val jumpBoost: Float = 1f,
    val extraLife: Int = 0,
    val coinMultiplier: Float = 1f
) {
    val ageLabel: String get() = tr(ageEn, ageIt)
    val description: String get() = tr(descriptionEn, descriptionIt)
}

val TurboCharacters = listOf(
    GameCharacter(
        id = "lelio",
        name = "Lelio",
        ageEn = "5 years old",
        ageIt = "5 anni",
        descriptionEn = "Energetic and hyperactive, he jumps higher than anyone!",
        descriptionIt = "Energico e iperattivo, salta più in alto di tutti!",
        portraitRes = R.drawable.img_char_lelio,
        runSpriteRes = R.drawable.ic_run_lelio,
        runAspect = 140f / 190f,
        color = LelioBlue,
        jumpBoost = 1.15f
    ),
    GameCharacter(
        id = "saverio",
        name = "Saverio",
        ageEn = "3 years old",
        ageIt = "3 anni",
        descriptionEn = "Sturdy and rebellious, he starts with an extra heart!",
        descriptionIt = "Robusto e ribelle, parte con un cuore in più!",
        portraitRes = R.drawable.img_char_saverio,
        runSpriteRes = R.drawable.ic_run_saverio,
        runAspect = 140f / 190f,
        color = SaverioGreen,
        extraLife = 1
    ),
    GameCharacter(
        id = "christian",
        name = "Christian",
        ageEn = "6 months old",
        ageIt = "6 mesi",
        descriptionEn = "Always laughing and lucky: double coins!",
        descriptionIt = "Ride sempre ed è fortunato: monete raddoppiate!",
        portraitRes = R.drawable.ic_run_christian,
        runSpriteRes = R.drawable.ic_run_christian,
        runAspect = 138f / 190f,
        color = ChristianOrange,
        coinMultiplier = 2f
    )
)

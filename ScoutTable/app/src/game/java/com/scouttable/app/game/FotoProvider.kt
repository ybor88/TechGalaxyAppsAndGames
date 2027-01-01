// Copyright © Roberto Di Flumeri
package com.scouttable.app.game

import androidx.core.content.FileProvider

/** La foto appena scattata, prestata alla fotocamera e riletta dal gioco. Classe propria per non scontrarsi con altri FileProvider. */
class FotoProvider : FileProvider()

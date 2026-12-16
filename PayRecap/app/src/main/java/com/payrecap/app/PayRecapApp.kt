// PayRecap — © Roberto Di Flumeri
package com.payrecap.app

import com.payrecap.app.i18n.L10n
import android.app.Application

class PayRecapApp : Application() {
    override fun onCreate() {
        super.onCreate()
        L10n.init(this)
    }
}

package com.volcanoescape.app

import android.app.Application
import com.volcanoescape.app.i18n.L10n
import org.osmdroid.config.Configuration

class VolcanoEscapeApp : Application() {
    override fun onCreate() {
        super.onCreate()
        L10n.init(this)
        Configuration.getInstance().userAgentValue = packageName
    }
}

// Copyright © Roberto Di Flumeri
package com.techgalaxy.soccermanager.data

import android.content.Context
import kotlinx.serialization.json.Json
import java.io.File

/** Salva la carriera in un file JSON nella memoria privata dell'app (si gioca tutto offline). */
class Store(context: Context) {
    private val file = File(context.filesDir, "career.json")
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    fun load(): Career? = try {
        if (file.exists()) json.decodeFromString(Career.serializer(), file.readText()) else null
    } catch (_: Exception) {
        null
    }

    fun save(c: Career) {
        val tmp = File(file.parentFile, "career.tmp")
        tmp.writeText(json.encodeToString(Career.serializer(), c))
        if (!tmp.renameTo(file)) { file.delete(); tmp.renameTo(file) }
    }

    fun delete() { file.delete() }
}

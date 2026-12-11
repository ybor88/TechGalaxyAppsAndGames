// CookForge — immagini: caricamento dal web con cache in memoria e compressione delle foto da inviare. © Roberto Di Flumeri
package com.cookforge.app.dati

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.util.LruCache
import android.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

object Immagini {
    private val cache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    fun inCache(url: String): Bitmap? = cache.get(url)

    suspend fun carica(url: String, lato: Int = 900): Bitmap? {
        cache.get(url)?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val c = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10_000; readTimeout = 20_000
                    setRequestProperty("User-Agent", "CookForge/1.0 (Android)")
                }
                val byte = c.inputStream.use { it.readBytes() }
                c.disconnect()
                decodifica(byte, lato)
            }.getOrNull()?.also { cache.put(url, it) }
        }
    }

    private fun decodifica(byte: ByteArray, lato: Int): Bitmap? {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(byte, 0, byte.size, o)
        var scala = 1
        while (o.outWidth / (scala * 2) >= lato && o.outHeight / (scala * 2) >= lato) scala *= 2
        return BitmapFactory.decodeByteArray(byte, 0, byte.size, BitmapFactory.Options().apply { inSampleSize = scala })
    }

    /** Legge una foto (galleria o fotocamera), la raddrizza e la comprime in JPEG con il lato lungo di al massimo [lato] px. */
    suspend fun jpeg(context: Context, uri: Uri, lato: Int = 1280, qualita: Int = 82): ByteArray? = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap: Bitmap = if (Build.VERSION.SDK_INT >= 28) {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { dec, info, _ ->
                    val s = info.size
                    val r = minOf(1f, lato.toFloat() / maxOf(s.width, s.height))
                    dec.setTargetSize((s.width * r).toInt().coerceAtLeast(1), (s.height * r).toInt().coerceAtLeast(1))
                    dec.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            } else {
                val byte = context.contentResolver.openInputStream(uri)!!.use { it.readBytes() }
                val b = decodifica(byte, lato)!!
                val gradi = runCatching {
                    when (ExifInterface(byte.inputStream()).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                        else -> 0f
                    }
                }.getOrDefault(0f)
                val r = minOf(1f, lato.toFloat() / maxOf(b.width, b.height))
                val m = Matrix().apply { postScale(r, r); postRotate(gradi) }
                Bitmap.createBitmap(b, 0, 0, b.width, b.height, m, true)
            }
            ByteArrayOutputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, qualita, out)
                out.toByteArray()
            }
        }.getOrNull()
    }
}

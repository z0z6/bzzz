package pl.bzzz.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/** Zdjęcie przygotowane do analizy: przeskalowane, obrócone wg EXIF, bez metadanych (w tym GPS). */
data class DiagPhoto(val id: String, val preview: Bitmap, val base64: String, val sharpness: Double, val brightness: Double) {
    val quality: String
        get() = when {
            brightness < 0.12 -> "Za ciemne"
            brightness > 0.92 -> "Prześwietlone"
            sharpness < 0.0015 -> "Możliwie nieostre"
            else -> "OK"
        }
}

object Photos {
    private const val MAX_DIM = 1600

    /** Plik tymczasowy na zdjęcie z aparatu. */
    fun newCaptureUri(ctx: Context): Uri {
        val dir = File(ctx.cacheDir, "photos").apply { mkdirs() }
        val f = File(dir, "bzzz_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", f)
    }

    suspend fun load(ctx: Context, uri: Uri): DiagPhoto? = withContext(Dispatchers.IO) {
        try {
            val cr = ctx.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
            var sample = 1
            while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_DIM) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val raw = cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return@withContext null

            val rotation = try {
                cr.openInputStream(uri)?.use { ExifInterface(it).rotationDegrees } ?: 0
            } catch (_: Exception) { 0 }

            val longSide = max(raw.width, raw.height)
            val scale = if (longSide > MAX_DIM) MAX_DIM.toFloat() / longSide else 1f
            val m = Matrix().apply {
                if (scale != 1f) postScale(scale, scale)
                if (rotation != 0) postRotate(rotation.toFloat())
            }
            val bmp = if (scale != 1f || rotation != 0)
                Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true) else raw

            val out = ByteArrayOutputStream()
            bmp.compress(Bitmap.CompressFormat.JPEG, 88, out)
            val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)

            val (sharp, bright) = measure(bmp)
            val previewScale = 480f / max(bmp.width, bmp.height)
            val preview = if (previewScale < 1f)
                Bitmap.createScaledBitmap(bmp, (bmp.width * previewScale).roundToInt(), (bmp.height * previewScale).roundToInt(), true)
            else bmp
            DiagPhoto(UUID.randomUUID().toString(), preview, b64, sharp, bright)
        } catch (_: Exception) {
            null
        }
    }

    /** Prosta ocena ostrości (energia gradientu) i jasności – podpowiedź, nie wyrocznia. */
    private fun measure(b: Bitmap): Pair<Double, Double> {
        val w = 160
        val h = (b.height * (w.toFloat() / b.width)).roundToInt().coerceAtLeast(1)
        val s = Bitmap.createScaledBitmap(b, w, h, true)
        val px = IntArray(w * h)
        s.getPixels(px, 0, w, 0, 0, w, h)
        val lum = DoubleArray(px.size) { i ->
            val c = px[i]
            (0.299 * ((c shr 16) and 0xFF) + 0.587 * ((c shr 8) and 0xFF) + 0.114 * (c and 0xFF)) / 255.0
        }
        var grad = 0.0
        var n = 0
        for (y in 1 until h - 1) for (x in 1 until w - 1) {
            val i = y * w + x
            val lap = 4 * lum[i] - lum[i - 1] - lum[i + 1] - lum[i - w] - lum[i + w]
            grad += lap * lap
            n++
        }
        val sharp = if (n > 0) grad / n else 0.0
        val bright = lum.average()
        return sharp to bright
    }
}

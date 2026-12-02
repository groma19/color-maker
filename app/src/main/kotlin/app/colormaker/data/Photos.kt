package app.colormaker.data

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import android.net.Uri
import kotlin.math.ceil
import kotlin.math.max

/**
 * Holds the photo being sampled. Camera captures are kept in memory rather than written to disk,
 * so their pixels are never altered by re-encoding.
 */
class PhotoHolder {
    @Volatile
    var current: Bitmap? = null
}

class PhotoLoader(private val contentResolver: ContentResolver) {

    /** Decodes to software sRGB pixels, honouring rotation and converting any embedded colour profile. */
    fun load(uri: Uri): Bitmap {
        val source = ImageDecoder.createSource(contentResolver, uri)
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
            val longSide = max(info.size.width, info.size.height)
            if (longSide > MAX_SIDE) decoder.setTargetSampleSize(ceil(longSide / MAX_SIDE.toDouble()).toInt())
        }
    }

    companion object {
        /** Limits memory use: a 4096 px photo still has plenty of detail for picking colours. */
        const val MAX_SIDE = 4096
    }
}

/** Converts any bitmap (hardware, wide-gamut or other formats) to software ARGB_8888 pixels in sRGB. */
fun Bitmap.toSoftwareSrgb(): Bitmap {
    val srgb = ColorSpace.get(ColorSpace.Named.SRGB)
    if (config == Bitmap.Config.ARGB_8888 && colorSpace == srgb) return this
    val converted = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888, hasAlpha(), srgb)
    Canvas(converted).drawBitmap(copy(Bitmap.Config.ARGB_8888, false), 0f, 0f, null)
    return converted
}

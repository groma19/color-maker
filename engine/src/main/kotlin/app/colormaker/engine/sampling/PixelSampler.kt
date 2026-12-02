package app.colormaker.engine.sampling

import app.colormaker.engine.color.Srgb

/** A rectangular block of ARGB pixels, row by row. */
class PixelBlock(val pixels: IntArray, val width: Int, val height: Int) {
    init {
        require(pixels.size == width * height) { "Expected ${width * height} pixels, got ${pixels.size}" }
    }

    fun argb(x: Int, y: Int): Int = pixels[y * width + x]
}

object PixelSampler {

    /**
     * Per-channel median of the pixels within [radius] of the centre. The median ignores small
     * outliers such as glossy highlights, dust and canvas texture, which an average would not.
     */
    fun medianInCircle(block: PixelBlock, centerX: Int, centerY: Int, radius: Int): Srgb {
        val red = IntArray(256)
        val green = IntArray(256)
        val blue = IntArray(256)
        var count = 0
        val radiusSquared = radius * radius

        for (y in (centerY - radius).coerceAtLeast(0)..(centerY + radius).coerceAtMost(block.height - 1)) {
            for (x in (centerX - radius).coerceAtLeast(0)..(centerX + radius).coerceAtMost(block.width - 1)) {
                val dx = x - centerX
                val dy = y - centerY
                if (dx * dx + dy * dy > radiusSquared) continue
                val argb = block.argb(x, y)
                red[(argb shr 16) and 0xFF]++
                green[(argb shr 8) and 0xFF]++
                blue[argb and 0xFF]++
                count++
            }
        }
        require(count > 0) { "The circle lies outside the pixel block" }
        return Srgb.from8Bit(median(red, count), median(green, count), median(blue, count))
    }

    private fun median(histogram: IntArray, count: Int): Int {
        val middle = (count + 1) / 2
        var seen = 0
        for (value in histogram.indices) {
            seen += histogram[value]
            if (seen >= middle) return value
        }
        return histogram.lastIndex
    }
}

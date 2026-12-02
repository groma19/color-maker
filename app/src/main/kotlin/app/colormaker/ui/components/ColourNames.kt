package app.colormaker.ui.components

import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import app.colormaker.R
import app.colormaker.engine.color.Srgb
import app.colormaker.engine.color.toLab
import kotlin.math.atan2
import kotlin.math.hypot

/**
 * Plain-language colour names such as "dark muted green", for screen readers and for anyone who
 * finds it hard to tell colours apart. Built from CIELAB lightness, chroma and hue angle.
 */
object ColourNames {
    @StringRes
    fun words(color: Srgb): List<Int> {
        val lab = color.toLab()
        val chroma = hypot(lab.a, lab.b)
        val hue = Math.toDegrees(atan2(lab.b, lab.a)).let { if (it < 0) it + 360 else it }

        if (chroma < GREY_CHROMA) {
            return when {
                lab.l > 92 -> listOf(R.string.colour_white)
                lab.l < 12 -> listOf(R.string.colour_black)
                else -> listOfNotNull(lightness(lab.l), R.string.colour_grey)
            }
        }
        val warm = hue < 105 || hue >= 350
        if (warm && lab.l < 50 && chroma < 50) {
            return listOfNotNull(lightness(lab.l).takeIf { lab.l < 20 }, mutedOrVivid(chroma), R.string.colour_brown)
        }
        val name = when {
            (hue >= 330 || hue < 30) && lab.l > 70 -> R.string.colour_pink
            hue < 50 || hue >= 350 -> R.string.colour_red
            hue < 75 -> R.string.colour_orange
            hue < 105 -> R.string.colour_yellow
            hue < 130 -> R.string.colour_yellow_green
            hue < 170 -> R.string.colour_green
            hue < 220 -> R.string.colour_teal
            hue < 300 -> R.string.colour_blue
            hue < 320 -> R.string.colour_violet
            else -> R.string.colour_purple
        }
        return listOfNotNull(lightness(lab.l), mutedOrVivid(chroma), name)
    }

    fun describe(resources: Resources, color: Srgb): String = words(color).joinToString(" ") { resources.getString(it) }

    @StringRes
    private fun lightness(l: Double): Int? = when {
        l < 20 -> R.string.colour_very_dark
        l < 40 -> R.string.colour_dark
        l < 65 -> null
        l < 85 -> R.string.colour_light
        else -> R.string.colour_very_light
    }

    @StringRes
    private fun mutedOrVivid(chroma: Double): Int? = when {
        chroma < MUTED_CHROMA -> R.string.colour_muted
        chroma > VIVID_CHROMA -> R.string.colour_vivid
        else -> null
    }

    private const val GREY_CHROMA = 8.0
    private const val MUTED_CHROMA = 25.0
    private const val VIVID_CHROMA = 65.0
}

@Composable
fun colourName(color: Srgb): String = ColourNames.describe(LocalContext.current.resources, color)

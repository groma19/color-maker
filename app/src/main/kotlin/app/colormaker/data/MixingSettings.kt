package app.colormaker.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class Scale { EASEL, WALL }

enum class EaselUnit { PARTS, GRAMS, DROPS }

/** How much paint the artist wants to mix: a small batch on the easel, or a volume for a wall. */
data class MixingAmount(
    val scale: Scale = Scale.EASEL,
    val easelUnit: EaselUnit = EaselUnit.PARTS,
    val grams: Double = 20.0,
    val drops: Int = 30,
    val litres: Double = 1.0,
)

/** Remembers the last mixing amount, so a muralist doesn't have to switch to wall scale every time. */
class MixingSettings(context: Context) {
    private val preferences = context.getSharedPreferences("mixing", Context.MODE_PRIVATE)
    private val _amount = MutableStateFlow(load())
    val amount: StateFlow<MixingAmount> = _amount.asStateFlow()

    fun update(amount: MixingAmount) {
        _amount.value = amount
        preferences.edit()
            .putString(SCALE, amount.scale.name)
            .putString(EASEL_UNIT, amount.easelUnit.name)
            .putFloat(GRAMS, amount.grams.toFloat())
            .putInt(DROPS, amount.drops)
            .putFloat(LITRES, amount.litres.toFloat())
            .apply()
    }

    private fun load(): MixingAmount {
        val defaults = MixingAmount()
        return MixingAmount(
            scale = enumOrNull<Scale>(preferences.getString(SCALE, null)) ?: defaults.scale,
            easelUnit = enumOrNull<EaselUnit>(preferences.getString(EASEL_UNIT, null)) ?: defaults.easelUnit,
            grams = preferences.getFloat(GRAMS, defaults.grams.toFloat()).toDouble(),
            drops = preferences.getInt(DROPS, defaults.drops),
            litres = preferences.getFloat(LITRES, defaults.litres.toFloat()).toDouble(),
        )
    }

    private inline fun <reified T : Enum<T>> enumOrNull(name: String?): T? = enumValues<T>().firstOrNull { it.name == name }

    private companion object {
        const val SCALE = "scale"
        const val EASEL_UNIT = "easelUnit"
        const val GRAMS = "grams"
        const val DROPS = "drops"
        const val LITRES = "litres"
    }
}

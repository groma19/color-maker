package app.colormaker.data

import android.content.Context

/** Remembers whether the introduction has been seen. */
class Onboarding(context: Context) {
    private val preferences = context.getSharedPreferences("onboarding", Context.MODE_PRIVATE)

    val introSeen: Boolean get() = preferences.getBoolean(INTRO_SEEN, false)

    fun markIntroSeen() = preferences.edit().putBoolean(INTRO_SEEN, true).apply()

    private companion object {
        const val INTRO_SEEN = "introSeen"
    }
}

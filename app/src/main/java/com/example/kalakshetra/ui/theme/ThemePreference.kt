package com.example.kalakshetra.ui.theme

import android.content.Context

object ThemeMode {
    /** Follow the phone's own light/dark setting. */
    const val SYSTEM = "system"
    const val LIGHT = "light"
    const val DARK = "dark"
}

/**
 * Remembers the user's chosen theme across launches.
 *
 * SharedPreferences rather than DataStore: this is one small string read once at
 * startup, and DataStore's coroutine API would mean the first frame renders before the
 * preference arrives, showing the wrong theme briefly.
 */
class ThemePreference(context: Context) {

    private val preferences =
        context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    var mode: String
        get() = preferences.getString(KEY_MODE, ThemeMode.SYSTEM) ?: ThemeMode.SYSTEM
        set(value) {
            preferences.edit().putString(KEY_MODE, value).apply()
        }

    private companion object {
        const val FILE_NAME = "kalakshetra_settings"
        const val KEY_MODE = "theme_mode"
    }
}

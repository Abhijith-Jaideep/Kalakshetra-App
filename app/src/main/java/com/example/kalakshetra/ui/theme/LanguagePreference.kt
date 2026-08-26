package com.example.kalakshetra.ui.theme

import android.content.Context
import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.kalakshetra.R
import com.example.kalakshetra.data.model.AppStrings
import java.util.Locale

object AppLanguage {
    /** Whatever the phone is set to. */
    const val SYSTEM = "system"
    const val ENGLISH = "en"
    const val MALAYALAM = "ml"

    /**
     * The phone's own setting, not English.
     *
     * Most people this app is for have their phone in Malayalam or in English already,
     * and honouring that is a better first impression than picking for them. The
     * switch exists for the case where the two disagree.
     */
    const val DEFAULT = SYSTEM

    fun labelOf(code: String): String = when (code) {
        MALAYALAM -> "മലയാളം"
        ENGLISH -> "English"
        else -> AppStrings.get(R.string.language_system)
    }
}

/**
 * Remembers the chosen language across launches.
 *
 * Shares the settings file with [ThemePreference] and works the same way: one small
 * string read synchronously at startup, because the locale has to be applied before
 * the first view is inflated, not a frame later.
 */
class LanguagePreference(context: Context) {

    private val preferences =
        context.applicationContext.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    var code: String
        get() = preferences.getString(KEY_LANGUAGE, AppLanguage.DEFAULT) ?: AppLanguage.DEFAULT
        set(value) {
            preferences.edit().putString(KEY_LANGUAGE, value).apply()
        }

    private companion object {
        const val FILE_NAME = "kalakshetra_settings"
        const val KEY_LANGUAGE = "app_language"
    }
}

/**
 * Picks between the two versions of a piece of text that came from Firestore.
 *
 * Event and album names are typed by the owner, so they cannot live in strings.xml the
 * way the rest of the app's words do. Instead each document may carry a Malayalam field
 * beside the English one -- titleMl beside title -- and this chooses between them.
 *
 * An empty Malayalam field means "not translated yet", not "show nothing": the English
 * is used, so a half-filled collection still reads properly. That also means adding the
 * Malayalam to Firestore is enough on its own; nothing needs rebuilding.
 *
 * The language is read from a string resource rather than from [LanguagePreference], so
 * the answer always agrees with the strings.xml the app is actually resolving against,
 * whether that came from the in-app switch or from the phone's own setting.
 */
@Composable
fun localised(english: String, malayalam: String): String =
    localised(
        english = english,
        malayalam = malayalam,
        inMalayalam = stringResource(R.string.language_code) == AppLanguage.MALAYALAM
    )

/**
 * The same choice, for code that cannot call a composable.
 *
 * Scheduling a reminder happens inside a LaunchedEffect, which is not a composable
 * scope, so the caller reads the language marker once outside and passes it in. The
 * rule itself lives in one place rather than being written out twice.
 */
fun localised(english: String, malayalam: String, inMalayalam: Boolean): String =
    if (inMalayalam && malayalam.isNotBlank()) malayalam else english

/**
 * Applies the saved language to a Context.
 *
 * Done by wrapping the activity's base context rather than with
 * AppCompatDelegate.setApplicationLocales, which would mean adding AppCompat to an app
 * that otherwise has no use for it. This works on every API level the app supports.
 *
 * Call from Activity.attachBaseContext, before anything reads a resource.
 */
fun Context.withAppLanguage(): Context {
    val code = LanguagePreference(this).code

    if (code == AppLanguage.SYSTEM) {
        AppStrings.use(this)
        return this
    }

    val locale = Locale(code)
    Locale.setDefault(locale)

    val configuration = Configuration(resources.configuration).apply {
        setLocale(locale)
        setLayoutDirection(locale)
    }

    // The application context, wrapped the same way, is what non-UI code resolves its
    // strings from. Handing it the activity instead would leak the activity for as
    // long as the process lives.
    AppStrings.use(applicationContext.createConfigurationContext(configuration))

    return createConfigurationContext(configuration)
}

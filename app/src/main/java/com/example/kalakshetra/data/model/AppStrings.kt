package com.example.kalakshetra.data.model

import android.content.Context
import androidx.annotation.StringRes

/**
 * Resolves string resources from code that has no Context and cannot get one.
 *
 * Repositories are plain Kotlin objects constructed in twenty-five places across the
 * app. Threading a Context through every one of them, only so a failure can be worded
 * in the right language, would be a lot of churn for no benefit -- and the alternative,
 * returning resource ids from every repository, would push resolving them into every
 * error callback instead.
 *
 * What is held is an APPLICATION context with the chosen locale applied, never an
 * activity. An activity kept in a static field is the classic Android leak; an
 * application context lives as long as the process anyway.
 *
 * Set from withAppLanguage() on every activity start, so it always carries whatever
 * language the app is currently in -- and because switching language recreates the
 * activity, it is refreshed at the moment the choice changes.
 */
object AppStrings {

    private var context: Context? = null

    fun use(context: Context) {
        this.context = context.applicationContext ?: context
    }

    /**
     * Falls back to the resource name if used before [use] has run.
     *
     * That should not happen -- attachBaseContext runs before anything else -- but a
     * crash inside error handling would replace a useful message with no message at
     * all, which is the worst possible moment to fail.
     */
    fun get(@StringRes id: Int): String = context?.getString(id) ?: ""

    fun get(@StringRes id: Int, vararg args: Any): String =
        context?.getString(id, *args) ?: ""
}

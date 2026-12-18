package com.streamtube.app

import android.content.Context
import android.content.res.Configuration
import android.os.Build
import java.util.Locale

/**
 * App UI locale support.
 *
 * Android 13+ uses the platform per-app language API. Older Android versions
 * persist the choice and apply it through a configuration context.
 */
object LocaleHelper {
    private const val PREFS = "app_locale"
    private const val KEY_LANGUAGE = "language_tag"

    fun languageTag(context: Context): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(android.app.LocaleManager::class.java)
                ?.applicationLocales?.toLanguageTags().orEmpty()
        } else {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY_LANGUAGE, "").orEmpty()
        }

    fun setLanguage(context: Context, languageTag: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(android.app.LocaleManager::class.java)
                ?.applicationLocales = android.os.LocaleList.forLanguageTags(languageTag)
        } else {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LANGUAGE, languageTag)
                .apply()
        }
    }

    fun wrap(context: Context): Context {
        val tag = languageTag(context)
        val locale = if (tag.isBlank()) {
            context.resources.configuration.locales[0]
        } else {
            Locale.forLanguageTag(tag)
        }
        Locale.setDefault(locale)
        if (tag.isBlank()) return context

        val configuration = Configuration(context.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
        }
        return context.createConfigurationContext(configuration)
    }
}

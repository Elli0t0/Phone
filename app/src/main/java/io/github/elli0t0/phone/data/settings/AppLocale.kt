package io.github.elli0t0.phone.data.settings

import android.content.Context
import android.content.res.Configuration
import io.github.elli0t0.phone.data.settings.model.AppLanguage
import io.github.elli0t0.phone.data.settings.model.languageFromPref
import io.github.elli0t0.phone.data.settings.model.localeTag
import java.util.Locale

// The language also lives in a tiny SharedPreferences file, as a
// boot cache: DataStore is async, so attachBaseContext (which runs
// before anything can suspend) cannot read it. setLanguage writes
// both stores, so the cache only ever lags after a backup restore
// or a reset — and import/reset re-sync it too.
private const val LANGUAGE_PREFS = "app_language"
private const val KEY_LANGUAGE = "language"

/** The saved app language, read straight from the boot cache without
 * init, so it can be used in attachBaseContext. */
fun readAppLanguage(context: Context): AppLanguage {
    val prefs = context.getSharedPreferences(LANGUAGE_PREFS, Context.MODE_PRIVATE)
    return languageFromPref(prefs.getString(KEY_LANGUAGE, null))
}

fun saveAppLanguage(context: Context, lang: AppLanguage) {
    context.getSharedPreferences(LANGUAGE_PREFS, Context.MODE_PRIVATE)
        .edit().putString(KEY_LANGUAGE, lang.name).apply()
}

/**
 * The context wrapped in the app language's locale for strings only.
 * The layout direction is always LTR (0.3.10) and the text direction
 * is LTR too (0.4.0): with Persian selected the screens look exactly
 * like English — all text starts at the left, only the words are
 * Persian. Works on minSdk 29 without AppCompat. Also sets the JVM
 * default locale, so locale-aware formatting (contact grouping,
 * number display) follows the app language.
 *
 * Digits and calendar are forced Latin/Gregorian (0.4.0): the locale
 * carries the Unicode extensions nu=latn and ca=gregory, so times,
 * dates and durations format with Latin digits and the Gregorian
 * calendar even in Persian (Persian words in those strings, e.g.
 * the AM/PM marker, stay Persian). localeTag() returns only "fa" or
 * "en" with no region, so setLanguage takes it directly.
 */
fun Context.withAppLocale(lang: AppLanguage): Context {
    val locale = Locale.Builder()
        .setLanguage(lang.localeTag())
        .setUnicodeLocaleKeyword("nu", "latn")
        .setUnicodeLocaleKeyword("ca", "gregory")
        .build()
    Locale.setDefault(locale)
    val config = Configuration(resources.configuration)
    config.setLocale(locale)
    config.setLayoutDirection(Locale.ENGLISH) // layout always LTR
    return createConfigurationContext(config)
}

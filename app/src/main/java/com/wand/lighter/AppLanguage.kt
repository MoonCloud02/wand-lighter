package com.wand.lighter

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

enum class AppLanguage(val tag: String) {
    SYSTEM(""), ES("es"), EN("en");

    /** The chosen language, or [fallback] (the phone's) when following the phone. */
    fun languageOr(fallback: String): String = tag.ifEmpty { fallback }

    /** Following the phone resolves to Spanish if the phone speaks it, English otherwise: the two languages the app has. */
    fun effective(phoneLanguage: String): AppLanguage =
        if (this != SYSTEM) this else if (phoneLanguage.equals("es", ignoreCase = true)) ES else EN

    companion object {
        fun fromTag(tag: String?): AppLanguage {
            val language = tag?.substringBefore('-')?.substringBefore('_')
            return entries.firstOrNull { it != SYSTEM && it.tag.equals(language, ignoreCase = true) } ?: SYSTEM
        }
    }
}

/** The app's own language: LocaleManager on Android 13+, a pref and a wrapped context below. */
object AppLanguages {
    private const val PREF = "appLanguage"

    private fun prefs(context: Context) = context.getSharedPreferences("wand", Context.MODE_PRIVATE)

    fun current(context: Context): AppLanguage =
        if (Build.VERSION.SDK_INT >= 33) {
            AppLanguage.fromTag(context.getSystemService(LocaleManager::class.java).applicationLocales[0]?.toLanguageTag())
        } else {
            AppLanguage.fromTag(prefs(context).getString(PREF, null))
        }

    fun set(activity: Activity, lang: AppLanguage) {
        if (Build.VERSION.SDK_INT >= 33) {
            activity.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags(lang.tag)
        } else {
            prefs(activity).edit().putString(PREF, lang.tag).apply()
            activity.recreate()
        }
    }

    fun wrap(base: Context): Context {
        if (Build.VERSION.SDK_INT >= 33) return base
        val lang = AppLanguage.fromTag(prefs(base).getString(PREF, null))
        if (lang == AppLanguage.SYSTEM) return base
        val config = Configuration(base.resources.configuration).apply { setLocale(Locale.forLanguageTag(lang.tag)) }
        return base.createConfigurationContext(config)
    }
}

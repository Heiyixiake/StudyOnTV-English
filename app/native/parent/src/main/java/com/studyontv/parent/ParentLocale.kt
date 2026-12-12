package com.studyontv.parent

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/**
 * ENGLISH-ONLY EDITION
 *
 * Lightweight locale runtime for the standalone parent app (zero third-party
 * deps). Every device locale, stored preference and language-menu choice
 * resolves to English, so no Chinese can surface anywhere.
 */
object ParentLocale {
    private const val PREF_FILE = "sotv_parent_prefs"
    private const val KEY_LANGUAGE = "language"
    const val SYSTEM = "system"

    data class Option(val code: String, val nativeLabel: String)

    // The language menu offers a single option.
    val OPTIONS = listOf(
        Option("en", "English")
    )

    val SUPPORTED = OPTIONS.map { it.code }

    fun getSetting(context: Context): String {
        val raw = context.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE).getString(KEY_LANGUAGE, SYSTEM)
        return normalizeSetting(raw)
    }

    fun setSetting(context: Context, value: String) {
        context.getSharedPreferences(PREF_FILE, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, normalizeSetting(value))
            .apply()
    }

    fun normalizeSetting(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty() || trimmed.equals(SYSTEM, ignoreCase = true)) return SYSTEM
        return matchSupported(trimmed) ?: SYSTEM
    }

    /** Every tag resolves to English. */
    fun matchSupported(tag: String?): String? = "en"

    /** WebView and LAN APIs always use English. */
    fun effectiveCode(context: Context): String = "en"

    fun toJavaLocale(code: String): Locale = Locale.ENGLISH

    /** Always applies an English configuration. */
    fun wrap(base: Context): Context {
        val target = Locale.ENGLISH
        Locale.setDefault(target)
        val cfg = Configuration(base.resources.configuration)
        cfg.setLocale(target)
        return base.createConfigurationContext(cfg)
    }
}

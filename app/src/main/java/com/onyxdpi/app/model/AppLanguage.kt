package com.onyxdpi.app.model

import java.util.Locale

/**
 * Supported in-app languages (10 full localizations + automatic phone locale detection).
 */
enum class AppLanguage(
    val code: String,
    val nativeName: String,
) {
    SYSTEM("system", "Auto (System)"),
    TR("tr", "Türkçe"),
    EN("en", "English"),
    ES("es", "Español"),
    DE("de", "Deutsch"),
    FR("fr", "Français"),
    RU("ru", "Русский"),
    AR("ar", "العربية"),
    PT("pt", "Português"),
    IT("it", "Italiano"),
    AZ("az", "Azərbaycanca");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: SYSTEM

        fun resolveEffective(selected: AppLanguage, systemLocale: Locale = Locale.getDefault()): AppLanguage {
            if (selected != SYSTEM) return selected
            val lang = systemLocale.language.lowercase(Locale.ROOT)
            return entries.firstOrNull { it != SYSTEM && it.code == lang } ?: EN
        }
    }
}

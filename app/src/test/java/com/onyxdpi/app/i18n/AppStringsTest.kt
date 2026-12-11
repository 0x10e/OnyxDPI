package com.onyxdpi.app.i18n

import com.onyxdpi.app.model.AppLanguage
import com.onyxdpi.app.model.AppThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class AppStringsTest {

    @Test
    fun allTenLanguagesProvideNonBlankCoreTranslations() {
        val concreteLanguages = AppLanguage.entries.filter { it != AppLanguage.SYSTEM }
        assertEquals(10, concreteLanguages.size)

        for (lang in concreteLanguages) {
            val s = stringsFor(lang)
            assertTrue("${lang.code} tabConnect blank", s.tabConnect.isNotBlank())
            assertTrue("${lang.code} btnStart blank", s.btnStart.isNotBlank())
            assertTrue("${lang.code} updatesTitle blank", s.updatesTitle.isNotBlank())
            assertTrue("${lang.code} settingsTitle blank", s.settingsTitle.isNotBlank())
            assertTrue("${lang.code} playProtectTitle blank", s.playProtectTitle.isNotBlank())
        }
    }

    @Test
    fun systemLocaleResolvesAutomaticallyWithEnglishFallback() {
        assertEquals(AppLanguage.TR, AppLanguage.resolveEffective(AppLanguage.SYSTEM, Locale("tr", "TR")))
        assertEquals(AppLanguage.ES, AppLanguage.resolveEffective(AppLanguage.SYSTEM, Locale("es", "ES")))
        assertEquals(AppLanguage.DE, AppLanguage.resolveEffective(AppLanguage.SYSTEM, Locale("de", "DE")))
        assertEquals(AppLanguage.EN, AppLanguage.resolveEffective(AppLanguage.SYSTEM, Locale("ja", "JP")))
        assertEquals(AppLanguage.FR, AppLanguage.resolveEffective(AppLanguage.FR, Locale("tr", "TR")))
    }

    @Test
    fun themeModeParsesAndDefaultsToSystem() {
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromId(null))
        assertEquals(AppThemeMode.DARK, AppThemeMode.fromId("dark"))
        assertEquals(AppThemeMode.LIGHT, AppThemeMode.fromId("light"))
        assertEquals(AppThemeMode.SYSTEM, AppThemeMode.fromId("unknown"))
    }
}

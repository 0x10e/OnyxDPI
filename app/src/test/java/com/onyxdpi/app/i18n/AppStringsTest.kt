package com.onyxdpi.app.i18n

import com.onyxdpi.app.model.AppLanguage
import com.onyxdpi.app.model.AppThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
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
    fun websiteAndDnsTextsAreTranslatedInEveryLanguage() {
        val texts: List<(AppStrings) -> String> = listOf(
            { it.websitesTitle }, { it.modeOnlyListed }, { it.siteInputHint }, { it.siteInputError },
            { it.sitesAllTitle }, { it.sitesEmptyTitle }, { it.sitesEmptyBody }, { it.siteRowExcluded },
            { it.siteRowActive }, { it.siteModeAllDesc }, { it.siteModeOnlyDesc }, { it.siteModeExcludeDesc },
            { it.appModeAllDesc }, { it.appModeOnlyDesc }, { it.appModeExcludeDesc }, { it.applyBtn },
            { it.autoUpdateTitle }, { it.autoUpdateSub }, { it.updateAllowInstall },
            { it.dnsWarnTitle }, { it.dnsWarnBody }
        )
        // Every language is a copy of English or Turkish, so a missing key shows up as that base text
        for (base in listOf(AppLanguage.EN, AppLanguage.TR)) {
            for (lang in AppLanguage.entries.filter { it != AppLanguage.SYSTEM && it != base }) {
                texts.forEachIndexed { index, text ->
                    assertNotEquals("${lang.code} text #$index", text(stringsFor(base)), text(stringsFor(lang)))
                }
            }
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

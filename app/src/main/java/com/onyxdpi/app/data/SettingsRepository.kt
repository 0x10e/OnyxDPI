package com.onyxdpi.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.onyxdpi.app.model.AppFilterMode
import com.onyxdpi.app.model.AppLanguage
import com.onyxdpi.app.model.AppThemeMode
import com.onyxdpi.app.model.DohProvider
import com.onyxdpi.app.model.OnyxSettings
import com.onyxdpi.app.model.TurkeyIspProfile
import com.onyxdpi.app.model.WebsiteFilterMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.onyxDataStore: DataStore<Preferences> by preferencesDataStore(name = "onyxdpi_settings")

class SettingsRepository(private val context: Context) {

    private object Keys {
        val PROFILE_ID = stringPreferencesKey("profile_id")
        val CUSTOM_ARGS = stringPreferencesKey("custom_args")
        val DOH_PROVIDER = stringPreferencesKey("doh_provider")
        val SHOW_NOTIFICATION = booleanPreferencesKey("show_notification")
        val BLOCK_QUIC = booleanPreferencesKey("block_quic")
        val AUTO_START_ON_BOOT = booleanPreferencesKey("auto_start_on_boot")
        val APP_FILTER_MODE = stringPreferencesKey("app_filter_mode")
        val SELECTED_PACKAGES = stringSetPreferencesKey("selected_packages")
        val WEBSITE_FILTER_MODE = stringPreferencesKey("website_filter_mode")
        val CUSTOM_WEBSITES = stringSetPreferencesKey("custom_websites")
        val STARTUP_PERMS_DISMISSED = booleanPreferencesKey("startup_perms_dismissed")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val LAST_UPDATE_CHECK_MS = longPreferencesKey("last_update_check_ms")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val settingsFlow: Flow<OnyxSettings> = context.onyxDataStore.data.map { prefs ->
        OnyxSettings(
            profile = TurkeyIspProfile.fromId(prefs[Keys.PROFILE_ID]),
            customArgs = prefs[Keys.CUSTOM_ARGS] ?: TurkeyIspProfile.CLASSIC_TR.defaultArgs,
            dohProvider = DohProvider.fromId(prefs[Keys.DOH_PROVIDER]),
            showNotification = prefs[Keys.SHOW_NOTIFICATION] ?: true,
            blockQuic = prefs[Keys.BLOCK_QUIC] ?: true,
            autoStartOnBoot = prefs[Keys.AUTO_START_ON_BOOT] ?: false,
            appFilterMode = AppFilterMode.fromId(prefs[Keys.APP_FILTER_MODE]),
            selectedPackages = prefs[Keys.SELECTED_PACKAGES] ?: emptySet(),
            websiteFilterMode = WebsiteFilterMode.fromId(prefs[Keys.WEBSITE_FILTER_MODE]),
            customWebsites = prefs[Keys.CUSTOM_WEBSITES] ?: emptySet(),
            startupPermissionsDismissed = prefs[Keys.STARTUP_PERMS_DISMISSED] ?: false,
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: true,
            lastUpdateCheckEpochMs = prefs[Keys.LAST_UPDATE_CHECK_MS] ?: 0L,
            language = AppLanguage.fromCode(prefs[Keys.LANGUAGE_CODE]),
            themeMode = AppThemeMode.fromId(prefs[Keys.THEME_MODE]),
        )
    }

    suspend fun getSnapshot(): OnyxSettings = settingsFlow.first()

    suspend fun setProfile(profile: TurkeyIspProfile) {
        context.onyxDataStore.edit { it[Keys.PROFILE_ID] = profile.id }
    }

    suspend fun setCustomArgs(args: String) {
        context.onyxDataStore.edit { it[Keys.CUSTOM_ARGS] = args }
    }

    suspend fun setDohProvider(provider: DohProvider) {
        context.onyxDataStore.edit { it[Keys.DOH_PROVIDER] = provider.id }
    }

    suspend fun setShowNotification(show: Boolean) {
        context.onyxDataStore.edit { it[Keys.SHOW_NOTIFICATION] = show }
    }

    suspend fun setBlockQuic(block: Boolean) {
        context.onyxDataStore.edit { it[Keys.BLOCK_QUIC] = block }
    }

    suspend fun setAutoStartOnBoot(enabled: Boolean) {
        context.onyxDataStore.edit { it[Keys.AUTO_START_ON_BOOT] = enabled }
    }

    suspend fun setAppFilterMode(mode: AppFilterMode) {
        context.onyxDataStore.edit { it[Keys.APP_FILTER_MODE] = mode.id }
    }

    suspend fun setSelectedPackages(packages: Set<String>) {
        context.onyxDataStore.edit { it[Keys.SELECTED_PACKAGES] = packages }
    }

    suspend fun setStartupPermissionsDismissed(dismissed: Boolean) {
        context.onyxDataStore.edit { it[Keys.STARTUP_PERMS_DISMISSED] = dismissed }
    }

    suspend fun setAutoCheckUpdates(enabled: Boolean) {
        context.onyxDataStore.edit { it[Keys.AUTO_CHECK_UPDATES] = enabled }
    }

    suspend fun setLastUpdateCheckEpochMs(epochMs: Long) {
        context.onyxDataStore.edit { it[Keys.LAST_UPDATE_CHECK_MS] = epochMs }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.onyxDataStore.edit { it[Keys.LANGUAGE_CODE] = language.code }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.onyxDataStore.edit { it[Keys.THEME_MODE] = mode.id }
    }

    suspend fun togglePackage(packageName: String) {
        context.onyxDataStore.edit { prefs ->
            val current = prefs[Keys.SELECTED_PACKAGES]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(packageName)) {
                current.remove(packageName)
            }
            prefs[Keys.SELECTED_PACKAGES] = current
        }
    }

    suspend fun setWebsiteFilterMode(mode: WebsiteFilterMode) {
        context.onyxDataStore.edit { it[Keys.WEBSITE_FILTER_MODE] = mode.id }
    }

    suspend fun addWebsites(domains: Collection<String>) {
        if (domains.isEmpty()) return
        context.onyxDataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_WEBSITES]?.toMutableSet() ?: mutableSetOf()
            current.addAll(domains)
            prefs[Keys.CUSTOM_WEBSITES] = current
        }
    }

    suspend fun removeWebsite(domain: String) {
        context.onyxDataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_WEBSITES]?.toMutableSet() ?: mutableSetOf()
            current.remove(domain)
            prefs[Keys.CUSTOM_WEBSITES] = current
        }
    }
}

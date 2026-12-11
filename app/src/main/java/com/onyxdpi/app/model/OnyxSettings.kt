package com.onyxdpi.app.model

data class OnyxSettings(
    val profile: TurkeyIspProfile = TurkeyIspProfile.AUTO_TURKEY,
    val customArgs: String = TurkeyIspProfile.CLASSIC_TR.defaultArgs,
    val dohProvider: DohProvider = DohProvider.AUTO_FAILOVER,
    val showNotification: Boolean = true,
    val blockQuic: Boolean = true,
    val autoStartOnBoot: Boolean = false,
    val appFilterMode: AppFilterMode = AppFilterMode.ALL_APPS,
    val selectedPackages: Set<String> = emptySet(),
    val websiteFilterMode: WebsiteFilterMode = WebsiteFilterMode.ALL_SITES,
    val customWebsites: Set<String> = emptySet(),
    val startupPermissionsDismissed: Boolean = false,
    val autoCheckUpdates: Boolean = true,
    val lastUpdateCheckEpochMs: Long = 0L,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
) {
    fun effectiveByeDpiArgs(): String {
        return if (profile == TurkeyIspProfile.CUSTOM) {
            customArgs.trim().ifBlank { TurkeyIspProfile.AUTO_TURKEY.defaultArgs }
        } else {
            profile.defaultArgs
        }
    }
}

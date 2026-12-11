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
) {
    fun effectiveByeDpiArgs(): String {
        return if (profile == TurkeyIspProfile.CUSTOM) {
            customArgs.trim().ifBlank { TurkeyIspProfile.AUTO_TURKEY.defaultArgs }
        } else {
            profile.defaultArgs
        }
    }
}

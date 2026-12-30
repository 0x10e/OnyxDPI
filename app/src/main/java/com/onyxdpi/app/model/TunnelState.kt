package com.onyxdpi.app.model

enum class TunnelStatus {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    ERROR
}

data class TunnelStats(
    val txBytes: Long = 0L,
    val rxBytes: Long = 0L,
    val dnsQueriesResolved: Long = 0L,
    val quicPacketsBlocked: Long = 0L,
    val connectedSinceEpochMs: Long = 0L,
)

data class TunnelState(
    val status: TunnelStatus = TunnelStatus.DISCONNECTED,
    val activeProfile: TurkeyIspProfile = TurkeyIspProfile.AUTO_TURKEY,
    val stats: TunnelStats = TunnelStats(),
    val errorMessage: String? = null,
    /** True while encrypted DNS lookups keep failing on every endpoint. */
    val dnsFailing: Boolean = false,
) {
    val isRunning: Boolean
        get() = status == TunnelStatus.CONNECTED || status == TunnelStatus.CONNECTING
}

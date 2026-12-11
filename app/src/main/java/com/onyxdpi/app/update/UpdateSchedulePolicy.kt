package com.onyxdpi.app.update

import java.util.Calendar
import java.util.TimeZone

/**
 * Zero-background-drain update check policy:
 * - Never uses background services, alarms, or WorkManager wakeups.
 * - Runs ONLY when the user actively opens the app, and at most ONCE per daily
 *   12:00 (noon) window to avoid redundant cellular/Wi-Fi radio wakeups.
 */
object UpdateSchedulePolicy {

    const val CHECK_WINDOW_HOUR = 12

    fun shouldAutoCheckOnLaunch(
        autoCheckEnabled: Boolean,
        lastCheckEpochMs: Long,
        nowEpochMs: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): Boolean {
        if (!autoCheckEnabled) return false
        if (lastCheckEpochMs <= 0L) return true
        if (lastCheckEpochMs > nowEpochMs) return false

        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowEpochMs
            set(Calendar.HOUR_OF_DAY, CHECK_WINDOW_HOUR)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayNoonMs = cal.timeInMillis
        val mostRecentNoonMs = if (nowEpochMs >= todayNoonMs) {
            todayNoonMs
        } else {
            cal.add(Calendar.DAY_OF_YEAR, -1)
            cal.timeInMillis
        }

        return lastCheckEpochMs < mostRecentNoonMs
    }
}

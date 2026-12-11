package com.onyxdpi.app.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class UpdateSchedulePolicyTest {

    private val tz: TimeZone = TimeZone.getTimeZone("Europe/Istanbul")

    private fun epoch(year: Int, month: Int, day: Int, hour: Int, minute: Int = 0): Long {
        return Calendar.getInstance(tz).apply {
            set(year, month - 1, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun disabledAutoCheckNeverChecksAutomatically() {
        assertFalse(
            UpdateSchedulePolicy.shouldAutoCheckOnLaunch(
                autoCheckEnabled = false,
                lastCheckEpochMs = 0L,
                nowEpochMs = epoch(2026, 12, 11, 13, 0),
                timeZone = tz
            )
        )
    }

    @Test
    fun firstLaunchAlwaysChecksOnce() {
        assertTrue(
            UpdateSchedulePolicy.shouldAutoCheckOnLaunch(
                autoCheckEnabled = true,
                lastCheckEpochMs = 0L,
                nowEpochMs = epoch(2026, 12, 11, 9, 0),
                timeZone = tz
            )
        )
    }

    @Test
    fun checksAtMostOnceAfterNoonWindow() {
        val checkedAt1230 = epoch(2026, 12, 11, 12, 30)
        // Re-opening app at 18:00 same day -> skip (already checked after today's 12:00)
        assertFalse(
            UpdateSchedulePolicy.shouldAutoCheckOnLaunch(
                autoCheckEnabled = true,
                lastCheckEpochMs = checkedAt1230,
                nowEpochMs = epoch(2026, 12, 11, 18, 0),
                timeZone = tz
            )
        )
        // Opening next morning at 10:00 -> still skip until 12:00 noon!
        assertFalse(
            UpdateSchedulePolicy.shouldAutoCheckOnLaunch(
                autoCheckEnabled = true,
                lastCheckEpochMs = checkedAt1230,
                nowEpochMs = epoch(2026, 12, 12, 10, 0),
                timeZone = tz
            )
        )
        // Opening next day at 12:05 -> check once for the new noon window!
        assertTrue(
            UpdateSchedulePolicy.shouldAutoCheckOnLaunch(
                autoCheckEnabled = true,
                lastCheckEpochMs = checkedAt1230,
                nowEpochMs = epoch(2026, 12, 12, 12, 5),
                timeZone = tz
            )
        )
    }

    @Test
    fun morningCheckBeforeNoonStillAllowsNoonWindowOnce() {
        val checkedAt0900 = epoch(2026, 12, 11, 9, 0)
        // Opening again at 11:30 -> skip (still same morning before 12:00)
        assertFalse(
            UpdateSchedulePolicy.shouldAutoCheckOnLaunch(
                autoCheckEnabled = true,
                lastCheckEpochMs = checkedAt0900,
                nowEpochMs = epoch(2026, 12, 11, 11, 30),
                timeZone = tz
            )
        )
        // Opening at 12:15 -> new 12:00 window reached, check once
        assertTrue(
            UpdateSchedulePolicy.shouldAutoCheckOnLaunch(
                autoCheckEnabled = true,
                lastCheckEpochMs = checkedAt0900,
                nowEpochMs = epoch(2026, 12, 11, 12, 15),
                timeZone = tz
            )
        )
    }
}

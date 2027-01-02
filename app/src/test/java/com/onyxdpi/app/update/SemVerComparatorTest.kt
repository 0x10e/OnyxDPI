package com.onyxdpi.app.update

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SemVerComparatorTest {

    @Test
    fun detectsNewerMajorMinorPatchVersions() {
        assertTrue(SemVerComparator.isNewer("v1.0.1", "1.0.0"))
        assertTrue(SemVerComparator.isNewer("v1.0.9", "1.0.8"))
        assertTrue(SemVerComparator.isNewer("v1.1.0", "1.0.0"))
        assertTrue(SemVerComparator.isNewer("v2.0.0", "1.9.9"))
        assertTrue(SemVerComparator.isNewer("v1.10.0", "1.2.0"))
    }

    @Test
    fun equalOrOlderVersionsAreNotNewer() {
        assertFalse(SemVerComparator.isNewer("v1.0.0", "1.0.0"))
        assertFalse(SemVerComparator.isNewer("1.0.0", "v1.0.0"))
        assertFalse(SemVerComparator.isNewer("v0.9.9", "1.0.0"))
        assertFalse(SemVerComparator.isNewer("v1.2.0", "1.10.0"))
    }

    @Test
    fun stableReleaseBeatsPreRelease() {
        assertTrue(SemVerComparator.isNewer("v1.0.0", "1.0.0-beta.1"))
        assertFalse(SemVerComparator.isNewer("v1.0.0-rc.1", "1.0.0"))
    }

    @Test
    fun handlesInvalidStringsSafely() {
        assertNull(SemVerComparator.parse(""))
        assertNull(SemVerComparator.parse("not-a-version"))
        assertFalse(SemVerComparator.isNewer("invalid", "1.0.0"))
    }

    @Test
    fun parsesZeroRateLimitLatestWebFallbackJson() {
        val sample = """{"id":477926859,"tag_name":"v1.0.9","update_url":"/OxelDev/OnyxDPI/releases/tag/v1.0.9"}"""
        val info = GitHubUpdateChecker.parseLatestWebJson(sample)
        assertNotNull(info)
        assertEquals("v1.0.9", info!!.tagName)
        assertEquals(
            "https://github.com/OxelDev/OnyxDPI/releases/download/v1.0.9/OnyxDPI-v1.0.9-universal.apk",
            info.apkDownloadUrl
        )
        assertNull(GitHubUpdateChecker.parseLatestWebJson("{}"))
    }
}

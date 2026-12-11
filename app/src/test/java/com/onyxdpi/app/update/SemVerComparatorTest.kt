package com.onyxdpi.app.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SemVerComparatorTest {

    @Test
    fun detectsNewerMajorMinorPatchVersions() {
        assertTrue(SemVerComparator.isNewer("v1.0.1", "1.0.0"))
        assertTrue(SemVerComparator.isNewer("v1.1.0", "1.0.0"))
        assertTrue(SemVerComparator.isNewer("v2.0.0", "1.9.9"))
        assertTrue(SemVerComparator.isNewer("v1.10.0", "1.2.0"))
    }

    @Test
    fun equalOrOlderVersionsAreNotNewer() {
        assertFalse(SemVerComparator.isNewer("v1.0.0", "1.0.0"))
        assertFalse(SemVerComparator.isNewer("1.0.0", "v1.0.0"))
        assertFalse(SemVerComparator.isNewer("v0.9.9", "1.0.0"))
        assertFalse(SemVerComparator.isNewer("1.2.0", "1.10.0"))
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
}

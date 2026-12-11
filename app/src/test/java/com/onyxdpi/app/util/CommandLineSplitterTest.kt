package com.onyxdpi.app.util

import com.onyxdpi.app.model.TurkeyIspProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandLineSplitterTest {

    @Test
    fun splitHandlesWhitespaceAndQuotes() {
        val tokens = CommandLineSplitter.split("""-s1 -At "hello world" '-f-1' -r1+s""")
        assertEquals(listOf("-s1", "-At", "hello world", "-f-1", "-r1+s"), tokens)
    }

    @Test
    fun buildByeDpiArgvForcesLoopbackAndStripsConflictingFlags() {
        val argv = CommandLineSplitter.buildByeDpiArgv(
            rawArgs = "-i 0.0.0.0 -p 9999 -D -E -s1 -At -d2 -r1+s -An",
            listenHost = "127.0.0.1",
            listenPort = 18443
        ).toList()

        assertEquals(listOf("-i", "127.0.0.1", "-p", "18443", "-s1", "-At", "-d2", "-r1+s", "-An"), argv)
    }

    @Test
    fun allTurkeyProfilesProduceValidNonEmptyArgv() {
        for (profile in TurkeyIspProfile.entries) {
            val argv = CommandLineSplitter.buildByeDpiArgv(profile.defaultArgs, "127.0.0.1", 10808)
            assertTrue("Profile ${profile.id} should have desync flags", argv.size > 4)
            assertEquals("-i", argv[0])
            assertEquals("127.0.0.1", argv[1])
            assertEquals("-p", argv[2])
            assertEquals("10808", argv[3])
            assertFalse(argv.contains("-D"))
        }
    }
}

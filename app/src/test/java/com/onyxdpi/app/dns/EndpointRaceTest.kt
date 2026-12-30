package com.onyxdpi.app.dns

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EndpointRaceTest {

    @Test
    fun healthyFirstEndpointIsTheOnlyOneAsked() = runTest {
        val asked = mutableListOf<Int>()
        val result = raceEndpoints(backgroundScope, listOf(2, 0, 1), hedgeDelayMs = 500) {
            asked += it
            delay(40)
            "ok"
        }
        assertEquals(2 to "ok", result)
        assertEquals(listOf(2), asked)
    }

    @Test
    fun silentEndpointIsOvertakenAfterTheHedgeDelay() = runTest {
        val result = raceEndpoints(backgroundScope, listOf(0, 1), hedgeDelayMs = 500) {
            if (it == 0) awaitCancellation()
            delay(40)
            "backup"
        }
        assertEquals(1 to "backup", result)
        assertEquals(540L, currentTime)
    }

    @Test
    fun failedEndpointMovesOnWithoutWaiting() = runTest {
        val result = raceEndpoints(backgroundScope, listOf(0, 1), hedgeDelayMs = 500) {
            delay(10)
            if (it == 0) null else "backup"
        }
        assertEquals(1 to "backup", result)
        assertEquals(20L, currentTime)
    }

    @Test
    fun slowFirstEndpointCanStillWin() = runTest {
        val result = raceEndpoints(backgroundScope, listOf(0, 1), hedgeDelayMs = 500) {
            delay(if (it == 0) 600 else 5000)
            "answer$it"
        }
        assertEquals(0 to "answer0", result)
        assertEquals(600L, currentTime)
    }

    @Test
    fun returnsNullWhenEveryEndpointFails() = runTest {
        assertNull(raceEndpoints<String>(backgroundScope, listOf(0, 1, 2), hedgeDelayMs = 500) { null })
    }
}

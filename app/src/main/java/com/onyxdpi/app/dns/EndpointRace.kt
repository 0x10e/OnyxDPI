package com.onyxdpi.app.dns

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.selects.onTimeout
import kotlinx.coroutines.selects.select

/**
 * Tries endpoints in [order] and returns the first success with its index, or null if all fail.
 * The next endpoint starts as soon as one fails, or after [hedgeDelayMs] without an answer, so a
 * single silent server cannot stall a lookup.
 *
 * Attempts run in [attemptScope] because blocking HTTP calls cannot be cancelled: a slow loser
 * finishes on its own timeout without holding up the winner.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal suspend fun <T : Any> raceEndpoints(
    attemptScope: CoroutineScope,
    order: List<Int>,
    hedgeDelayMs: Long,
    attempt: suspend (Int) -> T?,
): Pair<Int, T>? {
    val results = Channel<Pair<Int, T?>>(Channel.UNLIMITED)
    val waiting = ArrayDeque(order)
    var running = 0

    while (true) {
        val next = waiting.removeFirstOrNull()
        if (next != null) {
            running++
            attemptScope.launch { results.send(next to attempt(next)) }
        } else if (running == 0) {
            return null
        }

        val finished = if (waiting.isEmpty()) {
            results.receive()
        } else {
            select<Pair<Int, T?>?> {
                results.onReceive { it }
                onTimeout(hedgeDelayMs) { null }
            }
        }
        if (finished != null) {
            running--
            finished.second?.let { return finished.first to it }
        }
    }
}

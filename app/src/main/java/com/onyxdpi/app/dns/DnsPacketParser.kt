package com.onyxdpi.app.dns

/**
 * Pure Kotlin RFC 1035 DNS wire-format helper for caching, TTL inspection,
 * and safe error response construction.
 */
object DnsPacketParser {

    data class QueryKey(
        val domain: String,
        val qType: Int,
        val qClass: Int,
    )

    fun extractQueryKey(packet: ByteArray, length: Int = packet.size): QueryKey? {
        if (length < 12) return null
        val qdCount = ((packet[4].toInt() and 0xFF) shl 8) or (packet[5].toInt() and 0xFF)
        if (qdCount < 1) return null

        val sb = StringBuilder()
        var pos = 12
        var hops = 0
        while (pos < length && hops < 128) {
            val labelLen = packet[pos].toInt() and 0xFF
            if (labelLen == 0) {
                pos++
                break
            }
            // Reject compression pointers in question section
            if ((labelLen and 0xC0) != 0) return null
            pos++
            if (pos + labelLen > length) return null
            if (sb.isNotEmpty()) sb.append('.')
            for (i in 0 until labelLen) {
                sb.append((packet[pos + i].toInt() and 0xFF).toChar().lowercaseChar())
            }
            pos += labelLen
            hops++
        }

        if (pos + 4 > length) return null
        val qType = ((packet[pos].toInt() and 0xFF) shl 8) or (packet[pos + 1].toInt() and 0xFF)
        val qClass = ((packet[pos + 2].toInt() and 0xFF) shl 8) or (packet[pos + 3].toInt() and 0xFF)
        return QueryKey(sb.toString(), qType, qClass)
    }

    /**
     * Returns a copy of [cachedResponse] with its 2-byte Transaction ID replaced by
     * the Transaction ID from [request].
     */
    fun rewriteTransactionId(cachedResponse: ByteArray, request: ByteArray): ByteArray {
        if (cachedResponse.size < 2 || request.size < 2) return cachedResponse
        val copy = cachedResponse.copyOf()
        copy[0] = request[0]
        copy[1] = request[1]
        return copy
    }

    /**
     * Parses the minimum answer TTL in seconds from a DNS response packet,
     * clamped to [minTtlSeconds, maxTtlSeconds].
     */
    fun extractMinTtlSeconds(
        response: ByteArray,
        minTtlSeconds: Long = 30L,
        maxTtlSeconds: Long = 300L,
    ): Long {
        if (response.size < 12) return minTtlSeconds
        val rcode = response[3].toInt() and 0x0F
        if (rcode != 0) return 0L // Don't cache NXDOMAIN / SERVFAIL

        val qdCount = ((response[4].toInt() and 0xFF) shl 8) or (response[5].toInt() and 0xFF)
        val anCount = ((response[6].toInt() and 0xFF) shl 8) or (response[7].toInt() and 0xFF)
        if (anCount == 0) return 0L

        var pos = 12
        repeat(qdCount) {
            pos = skipName(response, pos)
            if (pos < 0 || pos + 4 > response.size) return minTtlSeconds
            pos += 4
        }

        var minTtl = Long.MAX_VALUE
        repeat(anCount) {
            pos = skipName(response, pos)
            if (pos < 0 || pos + 10 > response.size) {
                return if (minTtl == Long.MAX_VALUE) minTtlSeconds else minTtl.coerceIn(minTtlSeconds, maxTtlSeconds)
            }
            val ttl = ((response[pos + 4].toLong() and 0xFF) shl 24) or
                ((response[pos + 5].toLong() and 0xFF) shl 16) or
                ((response[pos + 6].toLong() and 0xFF) shl 8) or
                (response[pos + 7].toLong() and 0xFF)
            val rdLength = ((response[pos + 8].toInt() and 0xFF) shl 8) or (response[pos + 9].toInt() and 0xFF)
            if (ttl in 1 until minTtl) {
                minTtl = ttl
            }
            pos += 10 + rdLength
            if (pos > response.size) {
                return if (minTtl == Long.MAX_VALUE) minTtlSeconds else minTtl.coerceIn(minTtlSeconds, maxTtlSeconds)
            }
        }

        return if (minTtl == Long.MAX_VALUE) {
            minTtlSeconds
        } else {
            minTtl.coerceIn(minTtlSeconds, maxTtlSeconds)
        }
    }

    /**
     * Builds a minimal SERVFAIL DNS response matching the request header and question.
     */
    fun buildServFailResponse(request: ByteArray, length: Int = request.size): ByteArray? {
        if (length < 12) return null
        val resp = request.copyOf(length)
        // QR = 1 (response), preserve Opcode & RD
        resp[2] = ((resp[2].toInt() and 0x79) or 0x80).toByte()
        // RA = 1, RCODE = 2 (SERVFAIL)
        resp[3] = 0x82.toByte()
        // ANCOUNT = NSCOUNT = ARCOUNT = 0
        for (i in 6 until 12) {
            resp[i] = 0
        }
        return resp
    }

    private fun skipName(packet: ByteArray, startPos: Int): Int {
        var pos = startPos
        var steps = 0
        while (pos < packet.size && steps < 128) {
            val len = packet[pos].toInt() and 0xFF
            if (len == 0) return pos + 1
            if ((len and 0xC0) == 0xC0) {
                return if (pos + 2 <= packet.size) pos + 2 else -1
            }
            pos += 1 + len
            steps++
        }
        return -1
    }
}

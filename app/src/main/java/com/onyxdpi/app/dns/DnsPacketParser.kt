package com.onyxdpi.app.dns

/**
 * Pure Kotlin RFC 1035 DNS wire-format helper for caching, TTL inspection,
 * and safe error response construction.
 */
object DnsPacketParser {

    private const val RCODE_NXDOMAIN = 3
    private const val TYPE_SOA = 6
    private const val MAX_NEGATIVE_TTL_SECONDS = 60L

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
     * clamped to [minTtlSeconds, maxTtlSeconds]. "No such name" and "no record of this type"
     * answers use the SOA negative TTL (RFC 2308), capped at [MAX_NEGATIVE_TTL_SECONDS].
     */
    fun extractMinTtlSeconds(
        response: ByteArray,
        minTtlSeconds: Long = 30L,
        maxTtlSeconds: Long = 300L,
    ): Long {
        if (response.size < 12) return minTtlSeconds
        val rcode = response[3].toInt() and 0x0F
        if (rcode != 0 && rcode != RCODE_NXDOMAIN) return 0L // Don't cache SERVFAIL and friends

        val qdCount = ((response[4].toInt() and 0xFF) shl 8) or (response[5].toInt() and 0xFF)
        val anCount = ((response[6].toInt() and 0xFF) shl 8) or (response[7].toInt() and 0xFF)
        if (anCount == 0 || rcode == RCODE_NXDOMAIN) return negativeTtlSeconds(response, qdCount, anCount)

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

    private fun negativeTtlSeconds(response: ByteArray, qdCount: Int, anCount: Int): Long {
        val nsCount = readU16(response, 8)
        var pos = 12
        repeat(qdCount) {
            pos = skipName(response, pos)
            if (pos < 0 || pos + 4 > response.size) return 0L
            pos += 4
        }
        repeat(anCount + nsCount) { index ->
            pos = skipName(response, pos)
            if (pos < 0 || pos + 10 > response.size) return 0L
            val rdLength = readU16(response, pos + 8)
            val end = pos + 10 + rdLength
            if (end > response.size) return 0L
            if (index >= anCount && readU16(response, pos) == TYPE_SOA && rdLength >= 22) {
                // The SOA MINIMUM field is the last 4 bytes of its data
                return minOf(readU32(response, pos + 4), readU32(response, end - 4), MAX_NEGATIVE_TTL_SECONDS)
            }
            pos = end
        }
        return 0L
    }

    private fun readU16(packet: ByteArray, pos: Int): Int =
        ((packet[pos].toInt() and 0xFF) shl 8) or (packet[pos + 1].toInt() and 0xFF)

    private fun readU32(packet: ByteArray, pos: Int): Long =
        (readU16(packet, pos).toLong() shl 16) or readU16(packet, pos + 2).toLong()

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

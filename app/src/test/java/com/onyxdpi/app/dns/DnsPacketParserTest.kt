package com.onyxdpi.app.dns

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.io.ByteArrayOutputStream

class DnsPacketParserTest {

    private fun buildDnsQuery(txId: Int, domain: String, qType: Int = 1, qClass: Int = 1): ByteArray {
        val out = ByteArrayOutputStream()
        // Header: 12 bytes
        out.write((txId shr 8) and 0xFF)
        out.write(txId and 0xFF)
        out.write(0x01) // RD=1
        out.write(0x00)
        out.write(0x00); out.write(0x01) // QDCOUNT=1
        out.write(0x00); out.write(0x00) // ANCOUNT=0
        out.write(0x00); out.write(0x00) // NSCOUNT=0
        out.write(0x00); out.write(0x00) // ARCOUNT=0
        for (label in domain.split('.')) {
            out.write(label.length)
            out.write(label.toByteArray(Charsets.US_ASCII))
        }
        out.write(0x00)
        out.write((qType shr 8) and 0xFF); out.write(qType and 0xFF)
        out.write((qClass shr 8) and 0xFF); out.write(qClass and 0xFF)
        return out.toByteArray()
    }

    @Test
    fun extractQueryKeyParsesDomainTypeAndClass() {
        val query = buildDnsQuery(0x1234, "Gateway.Discord.GG", qType = 28, qClass = 1)
        val key = DnsPacketParser.extractQueryKey(query)
        assertNotNull(key)
        assertEquals("gateway.discord.gg", key!!.domain)
        assertEquals(28, key.qType)
        assertEquals(1, key.qClass)
    }

    @Test
    fun rewriteTransactionIdPreservesPayloadAndSwapsFirstTwoBytes() {
        val cached = buildDnsQuery(0xAAAA, "discord.com")
        val incoming = buildDnsQuery(0x5B7C, "discord.com")
        val rewritten = DnsPacketParser.rewriteTransactionId(cached, incoming)

        assertEquals(0x5B.toByte(), rewritten[0])
        assertEquals(0x7C.toByte(), rewritten[1])
        assertEquals(cached.size, rewritten.size)
        // Original cached buffer must remain untouched
        assertEquals(0xAA.toByte(), cached[0])
    }

    @Test
    fun extractMinTtlSecondsReadsAndClampsAnswerTtl() {
        val query = buildDnsQuery(0x0042, "discord.com")
        val out = ByteArrayOutputStream()
        out.write(query)
        // Patch response flags & ANCOUNT=1
        val respPrefix = out.toByteArray()
        respPrefix[2] = 0x81.toByte()
        respPrefix[3] = 0x80.toByte()
        respPrefix[7] = 0x01.toByte()

        val full = ByteArrayOutputStream()
        full.write(respPrefix)
        // Answer: pointer to offset 12 (0xC00C), TYPE A (1), CLASS IN (1), TTL 120s, RDLENGTH 4, IP 162.159.135.232
        full.write(byteArrayOf(
            0xC0.toByte(), 0x0C,
            0x00, 0x01,
            0x00, 0x01,
            0x00, 0x00, 0x00, 120,
            0x00, 0x04,
            162.toByte(), 159.toByte(), 135.toByte(), 232.toByte()
        ))

        val ttl = DnsPacketParser.extractMinTtlSeconds(full.toByteArray())
        assertEquals(120L, ttl)
    }

    @Test
    fun buildServFailSetsQrAndRcode2() {
        val query = buildDnsQuery(0x7788, "discord.com")
        val servfail = DnsPacketParser.buildServFailResponse(query)
        assertNotNull(servfail)
        assertEquals(0x77.toByte(), servfail!![0])
        assertEquals(0x88.toByte(), servfail[1])
        assertEquals(0x80, servfail[2].toInt() and 0x80) // QR=1
        assertEquals(0x02, servfail[3].toInt() and 0x0F) // RCODE=2 (SERVFAIL)
    }
}

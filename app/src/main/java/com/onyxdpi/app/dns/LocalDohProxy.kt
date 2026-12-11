package com.onyxdpi.app.dns

import android.util.Log
import com.onyxdpi.app.model.DohProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.io.ByteArrayOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.SocketException
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import javax.net.ssl.HttpsURLConnection

/**
 * Local UDP DNS server that translates intercepted UDP/53 queries into encrypted
 * RFC 8484 DNS-over-HTTPS (DoH) requests with IP-SAN failover and Yandex alt-port
 * 77.88.88.8:1253 emergency fallback. Completely eliminates Turkish ISP DNS hijacking.
 */
class LocalDohProxy(
    private val provider: DohProvider,
) {
    private data class CacheEntry(
        val response: ByteArray,
        val expiresAtMs: Long,
    )

    private val cache = ConcurrentHashMap<DnsPacketParser.QueryKey, CacheEntry>()
    private val concurrencyLimit = Semaphore(permits = 48)
    private val preferredEndpointIdx = AtomicInteger(0)
    private val resolvedCount = AtomicLong(0L)

    @Volatile
    private var socket: DatagramSocket? = null

    @Volatile
    private var scope: CoroutineScope? = null

    val localPort: Int
        get() = socket?.localPort ?: 0

    val queriesResolved: Long
        get() = resolvedCount.get()

    fun start(): Int {
        stop()
        val udpSocket = DatagramSocket(0, InetAddress.getByName("127.0.0.1"))
        udpSocket.soTimeout = 0
        socket = udpSocket

        val newScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = newScope

        newScope.launch {
            val buffer = ByteArray(MAX_DNS_PACKET_SIZE)
            while (isActive && !udpSocket.isClosed) {
                val packet = DatagramPacket(buffer, buffer.size)
                try {
                    udpSocket.receive(packet)
                } catch (_: SocketException) {
                    break
                } catch (e: Exception) {
                    Log.w(TAG, "UDP DNS receive error: ${e.message}")
                    continue
                }

                val queryBytes = packet.data.copyOf(packet.length)
                val clientAddress = packet.address
                val clientPort = packet.port

                newScope.launch {
                    concurrencyLimit.withPermit {
                        val reply = resolveQuery(queryBytes)
                        if (reply != null && !udpSocket.isClosed) {
                            try {
                                val outPacket = DatagramPacket(reply, reply.size, clientAddress, clientPort)
                                synchronized(udpSocket) {
                                    if (!udpSocket.isClosed) {
                                        udpSocket.send(outPacket)
                                    }
                                }
                            } catch (_: Exception) {
                                // Socket may have closed during stop
                            }
                        }
                    }
                }
            }
        }

        Log.i(TAG, "LocalDoH proxy started on 127.0.0.1:${udpSocket.localPort} (${provider.displayName})")
        return udpSocket.localPort
    }

    fun clearCache() {
        cache.clear()
    }

    fun stop() {
        val s = socket
        socket = null
        try {
            s?.close()
        } catch (_: Exception) {
        }
        scope?.cancel()
        scope = null
        cache.clear()
    }

    private fun resolveQuery(query: ByteArray): ByteArray? {
        val now = System.currentTimeMillis()
        val key = DnsPacketParser.extractQueryKey(query)
        if (key != null) {
            val cached = cache[key]
            if (cached != null) {
                if (cached.expiresAtMs > now) {
                    resolvedCount.incrementAndGet()
                    return DnsPacketParser.rewriteTransactionId(cached.response, query)
                } else {
                    cache.remove(key)
                }
            }
        }

        val endpoints = provider.endpoints
        val startIdx = preferredEndpointIdx.get().coerceIn(0, endpoints.lastIndex)

        for (offset in endpoints.indices) {
            val idx = (startIdx + offset) % endpoints.size
            val endpoint = endpoints[idx]
            val response = queryDohEndpoint(endpoint, query)
            if (response != null && response.size >= 12) {
                preferredEndpointIdx.set(idx)
                resolvedCount.incrementAndGet()
                cacheResponse(key, response, now)
                return response
            }
        }

        // Last-resort alt-port UDP DNS fallback (Yandex 77.88.88.8:1253 — GoodbyeDPI-Turkey standard)
        val fallback = queryAltPortUdp(query, FALLBACK_DNS_HOST, FALLBACK_DNS_PORT)
        if (fallback != null && fallback.size >= 12) {
            resolvedCount.incrementAndGet()
            cacheResponse(key, fallback, now)
            return fallback
        }

        return DnsPacketParser.buildServFailResponse(query)
    }

    private fun cacheResponse(
        key: DnsPacketParser.QueryKey?,
        response: ByteArray,
        nowMs: Long,
    ) {
        if (key == null) return
        val ttlSec = DnsPacketParser.extractMinTtlSeconds(response)
        if (ttlSec <= 0L) return
        if (cache.size >= MAX_CACHE_ENTRIES) {
            // Evict expired entries first, then clear if still full
            val iter = cache.entries.iterator()
            while (iter.hasNext()) {
                if (iter.next().value.expiresAtMs <= nowMs) {
                    iter.remove()
                }
            }
            if (cache.size >= MAX_CACHE_ENTRIES) {
                cache.clear()
            }
        }
        cache[key] = CacheEntry(response.copyOf(), nowMs + ttlSec * 1000L)
    }

    private fun queryDohEndpoint(endpointUrl: String, query: ByteArray): ByteArray? {
        var conn: HttpsURLConnection? = null
        return try {
            conn = (URL(endpointUrl).openConnection() as HttpsURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 2500
                readTimeout = 3000
                doOutput = true
                useCaches = false
                setRequestProperty("Content-Type", "application/dns-message")
                setRequestProperty("Accept", "application/dns-message")
                setRequestProperty("Connection", "keep-alive")
                setFixedLengthStreamingMode(query.size)
            }
            conn.outputStream.use { os ->
                os.write(query)
                os.flush()
            }
            if (conn.responseCode == 200) {
                conn.inputStream.use { input ->
                    val out = ByteArrayOutputStream()
                    val chunk = ByteArray(1024)
                    var n = input.read(chunk)
                    while (n != -1) {
                        out.write(chunk, 0, n)
                        if (out.size() > MAX_DNS_PACKET_SIZE) break
                        n = input.read(chunk)
                    }
                    out.toByteArray()
                }
            } else {
                null
            }
        } catch (e: Exception) {
            Log.d(TAG, "DoH endpoint failed ($endpointUrl): ${e.message}")
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun queryAltPortUdp(query: ByteArray, host: String, port: Int): ByteArray? {
        return try {
            DatagramSocket().use { s ->
                s.soTimeout = 2500
                val addr = InetAddress.getByName(host)
                s.send(DatagramPacket(query, query.size, addr, port))
                val buf = ByteArray(MAX_DNS_PACKET_SIZE)
                val resp = DatagramPacket(buf, buf.size)
                s.receive(resp)
                resp.data.copyOf(resp.length)
            }
        } catch (e: Exception) {
            Log.d(TAG, "Alt-port UDP fallback failed ($host:$port): ${e.message}")
            null
        }
    }

    companion object {
        private const val TAG = "OnyxDPI-DoH"
        private const val MAX_DNS_PACKET_SIZE = 4096
        private const val MAX_CACHE_ENTRIES = 512
        private const val FALLBACK_DNS_HOST = "77.88.88.8"
        private const val FALLBACK_DNS_PORT = 1253
    }
}

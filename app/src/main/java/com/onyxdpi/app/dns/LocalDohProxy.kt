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
import kotlinx.coroutines.withTimeoutOrNull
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
 * RFC 8484 DNS-over-HTTPS (DoH) requests with IP-SAN failover. Queries never leave the
 * device unencrypted: if every endpoint fails the client gets SERVFAIL.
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
    private val consecutiveFailures = AtomicInteger(0)

    @Volatile
    private var socket: DatagramSocket? = null

    @Volatile
    private var scope: CoroutineScope? = null

    val localPort: Int
        get() = socket?.localPort ?: 0

    val queriesResolved: Long
        get() = resolvedCount.get()

    val isFailing: Boolean
        get() = consecutiveFailures.get() >= FAILING_THRESHOLD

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
                    // The deadline also covers waiting for a permit, so stale queries cannot pile up
                    val answer = withTimeoutOrNull(QUERY_DEADLINE_MS) {
                        concurrencyLimit.withPermit { resolveQuery(newScope, queryBytes) }
                    }
                    if (answer != null) {
                        resolvedCount.incrementAndGet()
                        consecutiveFailures.set(0)
                    } else {
                        consecutiveFailures.incrementAndGet()
                    }
                    val reply = answer ?: DnsPacketParser.buildServFailResponse(queryBytes)
                    if (reply != null && !udpSocket.isClosed) {
                        try {
                            val outPacket = DatagramPacket(reply, reply.size, clientAddress, clientPort)
                            // Never lock the socket here: receive() holds its monitor while waiting, so
                            // the answer would be stuck until the next query arrives
                            udpSocket.send(outPacket)
                        } catch (_: Exception) {
                            // Socket may have closed during stop
                        }
                    }
                }
            }
        }

        Log.i(TAG, "LocalDoH proxy started on 127.0.0.1:${udpSocket.localPort} (${provider.displayName})")
        return udpSocket.localPort
    }

    /** Forgets everything learned on the previous network. */
    fun onNetworkChanged() {
        cache.clear()
        preferredEndpointIdx.set(0)
        consecutiveFailures.set(0)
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

    private suspend fun resolveQuery(attemptScope: CoroutineScope, query: ByteArray): ByteArray? {
        val now = System.currentTimeMillis()
        val key = DnsPacketParser.extractQueryKey(query)
        if (key != null) {
            val cached = cache[key]
            if (cached != null) {
                if (cached.expiresAtMs > now) {
                    return DnsPacketParser.rewriteTransactionId(cached.response, query)
                } else {
                    cache.remove(key)
                }
            }
        }

        val endpoints = provider.endpoints
        val startIdx = preferredEndpointIdx.get().coerceIn(0, endpoints.lastIndex)

        val order = endpoints.indices.map { (startIdx + it) % endpoints.size }

        val (idx, response) = raceEndpoints(attemptScope, order, HEDGE_DELAY_MS) {
            queryDohEndpoint(endpoints[it], query)
        } ?: return null
        preferredEndpointIdx.set(idx)
        cacheResponse(key, response, now)
        return response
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
        var reusable = false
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
                    while (n != -1 && out.size() <= MAX_DNS_PACKET_SIZE) {
                        out.write(chunk, 0, n)
                        n = input.read(chunk)
                    }
                    reusable = n == -1
                    // Never hand out (or cache) a truncated answer
                    out.toByteArray().takeIf { it.size in 12..MAX_DNS_PACKET_SIZE }
                }
            } else {
                null
            }
        } catch (e: Exception) {
            Log.d(TAG, "DoH endpoint failed ($endpointUrl): ${e.message}")
            null
        } finally {
            // A fully read connection goes back to the keep-alive pool and saves the next TLS handshake
            if (!reusable) conn?.disconnect()
        }
    }

    companion object {
        private const val TAG = "OnyxDPI-DoH"
        private const val MAX_DNS_PACKET_SIZE = 4096
        private const val MAX_CACHE_ENTRIES = 512
        private const val HEDGE_DELAY_MS = 500L
        private const val QUERY_DEADLINE_MS = 5000L
        private const val FAILING_THRESHOLD = 3
    }
}

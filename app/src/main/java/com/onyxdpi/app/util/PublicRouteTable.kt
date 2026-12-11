package com.onyxdpi.app.util

/**
 * Computes IPv4 public-internet CIDR routes that exclude all local/LAN/Hotspot/Tethering
 * and multicast subnets so Android Wi-Fi Hotspot, USB tethering, Chromecast, local routers,
 * and captive portals are never broken by the local VPN tunnel.
 */
object PublicRouteTable {

    data class Cidr(val address: String, val prefixLength: Int)

    /**
     * Subnets excluded from the TUN (Hotspot, LAN, loopback, link-local, CGNAT, multicast).
     * Note: Our TUN interface uses RFC 2544 benchmark space (198.18.0.1/30, DNS 198.18.0.2)
     * so 10.0.0.0/8 stays 100% untouched for Hotspot/enterprise/carrier networks.
     */
    val EXCLUDED_IPV4_SUBNETS: List<Cidr> = listOf(
        Cidr("0.0.0.0", 8),          // "This" network
        Cidr("10.0.0.0", 8),         // Private / Hotspot / Carrier
        Cidr("100.64.0.0", 10),      // Shared CGNAT local space
        Cidr("127.0.0.0", 8),        // Loopback
        Cidr("169.254.0.0", 16),     // Link-local
        Cidr("172.16.0.0", 12),      // Private / Hotspot / Docker
        Cidr("192.168.0.0", 16),     // Private / Wi-Fi Hotspot (192.168.43.x, 192.168.x.x)
        Cidr("224.0.0.0", 4),        // Multicast / mDNS
        Cidr("240.0.0.0", 4),        // Reserved / Broadcast (255.255.255.255)
    )

    val EXCLUDED_IPV6_SUBNETS: List<Cidr> = listOf(
        Cidr("::1", 128),            // Loopback
        Cidr("fc00::", 7),           // Unique Local (LAN / Hotspot)
        Cidr("fe80::", 10),          // Link-local
        Cidr("ff00::", 8),           // Multicast
    )

    /**
     * System tethering / hotspot / captive portal packages that should never be captured
     * in ALL_APPS or EXCLUDE_SELECTED modes.
     */
    val TETHERING_SYSTEM_PACKAGES: List<String> = listOf(
        "com.android.networkstack.tethering",
        "com.google.android.networkstack.tethering",
        "com.samsung.android.networkstack.tethering",
        "com.android.networkstack",
        "com.google.android.networkstack",
        "com.android.captiveportallogin",
        "com.google.android.captiveportallogin",
    )

    /**
     * Exact disjoint public IPv4 CIDRs covering [0.0.0.0/0] minus [EXCLUDED_IPV4_SUBNETS],
     * used on Android 8–12 (API 26–32) where VpnService.Builder.excludeRoute is unavailable.
     */
    val PUBLIC_IPV4_ROUTES: List<Cidr> by lazy {
        computePublicIpv4Cidrs()
    }

    internal fun ipToLong(ip: String): Long {
        val parts = ip.split('.')
        require(parts.size == 4) { "Invalid IPv4: $ip" }
        var result = 0L
        for (p in parts) {
            val v = p.toLong()
            require(v in 0L..255L) { "Invalid octet in $ip" }
            result = (result shl 8) or v
        }
        return result
    }

    internal fun longToIp(v: Long): String {
        return "${(v ushr 24) and 0xFF}.${(v ushr 16) and 0xFF}.${(v ushr 8) and 0xFF}.${v and 0xFF}"
    }

    internal fun cidrToRange(cidr: Cidr): Pair<Long, Long> {
        val mask = if (cidr.prefixLength == 0) 0L else (0xFFFFFFFFL shl (32 - cidr.prefixLength)) and 0xFFFFFFFFL
        val start = ipToLong(cidr.address) and mask
        val size = 1L shl (32 - cidr.prefixLength)
        return start to (start + size - 1L)
    }

    private fun computePublicIpv4Cidrs(): List<Cidr> {
        val excluded = EXCLUDED_IPV4_SUBNETS
            .map { cidrToRange(it) }
            .sortedBy { it.first }

        // Merge overlapping/adjacent excluded ranges
        val merged = mutableListOf<Pair<Long, Long>>()
        for (r in excluded) {
            if (merged.isEmpty() || r.first > merged.last().second + 1L) {
                merged.add(r)
            } else {
                val last = merged.removeAt(merged.lastIndex)
                merged.add(last.first to maxOf(last.second, r.second))
            }
        }

        // Compute complement intervals in [0, 0xFFFFFFFF]
        val allowed = mutableListOf<Pair<Long, Long>>()
        var cursor = 0L
        for (ex in merged) {
            if (cursor < ex.first) {
                allowed.add(cursor to (ex.first - 1L))
            }
            cursor = ex.second + 1L
        }
        if (cursor <= 0xFFFFFFFFL) {
            allowed.add(cursor to 0xFFFFFFFFL)
        }

        // Split each allowed interval into aligned CIDRs
        val cidrs = mutableListOf<Cidr>()
        for ((startInit, end) in allowed) {
            var s = startInit
            while (s <= end) {
                var prefix = 32
                while (prefix > 0) {
                    val step = 1L shl (32 - (prefix - 1))
                    if ((s and (step - 1L)) == 0L && s + step - 1L <= end) {
                        prefix--
                    } else {
                        break
                    }
                }
                cidrs.add(Cidr(longToIp(s), prefix))
                s += 1L shl (32 - prefix)
            }
        }
        return cidrs
    }

    fun isIpv4RoutedThroughTunnel(ip: String): Boolean {
        val v = ipToLong(ip)
        for (cidr in PUBLIC_IPV4_ROUTES) {
            val (start, end) = cidrToRange(cidr)
            if (v in start..end) return true
        }
        return false
    }
}

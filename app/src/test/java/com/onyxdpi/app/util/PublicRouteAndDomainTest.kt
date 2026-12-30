package com.onyxdpi.app.util

import com.onyxdpi.app.model.WebsiteFilterMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PublicRouteAndDomainTest {

    @Test
    fun hotspotAndLanAddressesAreNeverRoutedThroughTunnel() {
        val localIps = listOf(
            "192.168.43.1",   // Android AOSP / Xiaomi Wi-Fi Hotspot gateway
            "192.168.43.128", // Hotspot client
            "192.168.137.1",  // Windows / Samsung Hotspot
            "192.168.1.1",    // Home router admin
            "10.0.0.1",       // Carrier / Enterprise LAN
            "172.16.0.5",     // Private LAN / Hotspot
            "169.254.10.2",   // Link-local
            "127.0.0.1",      // Loopback
            "224.0.0.251",    // mDNS multicast
            "255.255.255.255" // Broadcast
        )
        for (ip in localIps) {
            assertFalse("Expected local/hotspot IP $ip to bypass tunnel", PublicRouteTable.isIpv4RoutedThroughTunnel(ip))
        }
    }

    @Test
    fun publicInternetAndTunDnsAreRoutedThroughTunnel() {
        val publicIps = listOf(
            "1.1.1.1",          // Cloudflare
            "8.8.8.8",          // Google
            "162.159.135.232",  // Discord
            "198.18.0.2",       // OnyxDPI internal TUN DNS
            "140.82.121.4"      // GitHub
        )
        for (ip in publicIps) {
            assertTrue("Expected public IP $ip to be routed through tunnel", PublicRouteTable.isIpv4RoutedThroughTunnel(ip))
        }
    }

    @Test
    fun normalizesUrlsAndDomainsCleanly() {
        assertEquals("discord.com", DomainHelper.normalizeDomain("https://www.Discord.com/channels/123"))
        assertEquals("roblox.com", DomainHelper.normalizeDomain("  ROBLOX.COM:443/home?a=1 "))
        assertEquals("turkiye.gov.tr", DomainHelper.normalizeDomain("www.turkiye.gov.tr"))
        assertEquals("cdn.discordapp.com", DomainHelper.normalizeDomain("cdn.discordapp.com"))
        assertNull(DomainHelper.normalizeDomain("not a domain"))
        assertNull(DomainHelper.normalizeDomain("localhost"))
        assertNull(DomainHelper.normalizeDomain(""))
    }

    @Test
    fun injectsHostsFlagForOnlyListedAndExcludeListedModes() {
        val base = "-L3 -T2 -s1 -At,r,s -d2 -r1+s -An"
        val path = "/data/cache/onyxdpi_hosts.txt"
        val domains = setOf("discord.com", "roblox.com")

        val only = DomainHelper.applyWebsiteFilterToArgs(base, WebsiteFilterMode.ONLY_LISTED, path, domains)
        assertEquals("-L3 -T2 -H $path -s1 -At,r,s -H $path -d2 -r1+s -An", only)

        val excl = DomainHelper.applyWebsiteFilterToArgs(base, WebsiteFilterMode.EXCLUDE_LISTED, path, domains)
        assertEquals("-L3 -T2 -H $path -An -s1 -At,r,s -d2 -r1+s -An", excl)

        val all = DomainHelper.applyWebsiteFilterToArgs(base, WebsiteFilterMode.ALL_SITES, path, domains)
        assertEquals(base, all)

        // A value written apart from its option must stay next to it
        val spaced = DomainHelper.applyWebsiteFilterToArgs("-L 3 -T 2 -s1 -An", WebsiteFilterMode.EXCLUDE_LISTED, path, domains)
        assertEquals("-L 3 -T 2 -H $path -An -s1 -An", spaced)
    }
}

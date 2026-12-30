package com.onyxdpi.app.model

import com.onyxdpi.app.util.Formatters
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormattersAndProfilesTest {

    @Test
    fun allDohProvidersUseDirectIpSanHttpsEndpoints() {
        val ipHttpsRegex = Regex("""^https://\d{1,3}(\.\d{1,3}){3}/dns-query$""")
        for (provider in DohProvider.entries) {
            assertTrue("Provider ${provider.id} must have endpoints", provider.endpoints.isNotEmpty())
            for (url in provider.endpoints) {
                assertTrue("DoH URL must use direct IP to avoid ISP DNS deadlock: $url", ipHttpsRegex.matches(url))
            }
        }
    }

    @Test
    fun cloudflareIsTheDefaultAndNeverUsesAnotherProvider() {
        assertEquals(DohProvider.CLOUDFLARE, OnyxSettings().dohProvider)
        assertEquals(DohProvider.CLOUDFLARE, DohProvider.fromId(null))
        val cloudflareIps = setOf("1.1.1.1", "1.0.0.1", "162.159.36.1", "162.159.46.1")
        assertEquals(cloudflareIps, DohProvider.CLOUDFLARE.endpoints.map { java.net.URI(it).host }.toSet())
    }

    @Test
    fun formattersRenderBytesAndDurationCleanly() {
        assertEquals("512 B", Formatters.formatBytes(512))
        assertEquals("1.5 KB", Formatters.formatBytes(1536))
        assertEquals("2.0 MB", Formatters.formatBytes(2L * 1024 * 1024))
        assertEquals("01:02:03", Formatters.formatDuration((3600L + 120L + 3L) * 1000L))
    }

    @Test
    fun onyxSettingsFallsBackCleanlyWhenCustomArgsBlank() {
        val settings = OnyxSettings(profile = TurkeyIspProfile.CUSTOM, customArgs = "   ")
        assertEquals(TurkeyIspProfile.AUTO_TURKEY.defaultArgs, settings.effectiveByeDpiArgs())
    }
}

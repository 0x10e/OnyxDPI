package com.onyxdpi.app.model

/**
 * Encrypted DNS-over-HTTPS (RFC 8484) endpoints using direct IP SAN URLs
 * so DNS resolution never depends on hijacked ISP UDP/53 servers.
 */
enum class DohProvider(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val endpoints: List<String>,
) {
    CLOUDFLARE(
        id = "cloudflare",
        displayName = "Cloudflare DoH (1.1.1.1)",
        subtitle = "Varsayılan · Yalnızca Cloudflare, 4 yedek adres",
        endpoints = listOf(
            "https://1.1.1.1/dns-query",
            "https://1.0.0.1/dns-query",
            "https://162.159.36.1/dns-query",
            "https://162.159.46.1/dns-query"
        )
    ),
    AUTO_FAILOVER(
        id = "auto",
        displayName = "Otomatik (Cloudflare + AdGuard + Google)",
        subtitle = "Önce Cloudflare, engelde otomatik yedek geçiş",
        endpoints = listOf(
            "https://1.1.1.1/dns-query",
            "https://1.0.0.1/dns-query",
            "https://94.140.14.14/dns-query",
            "https://8.8.8.8/dns-query"
        )
    ),
    ADGUARD(
        id = "adguard",
        displayName = "AdGuard DoH (94.140.14.14)",
        subtitle = "Türkiye ISS'lerinde yüksek kararlılık + reklam engelleme",
        endpoints = listOf(
            "https://94.140.14.14/dns-query",
            "https://94.140.15.15/dns-query",
            "https://1.1.1.1/dns-query"
        )
    ),
    GOOGLE(
        id = "google",
        displayName = "Google DoH (8.8.8.8)",
        subtitle = "Küresel yedekli şifreli DNS",
        endpoints = listOf(
            "https://8.8.8.8/dns-query",
            "https://8.8.4.4/dns-query",
            "https://1.1.1.1/dns-query"
        )
    ),
    QUAD9(
        id = "quad9",
        displayName = "Quad9 DoH (9.9.9.9)",
        subtitle = "Güvenlik ve gizlilik odaklı şifreli DNS",
        endpoints = listOf(
            "https://9.9.9.9/dns-query",
            "https://149.112.112.112/dns-query",
            "https://1.1.1.1/dns-query"
        )
    );

    companion object {
        fun fromId(id: String?): DohProvider =
            entries.firstOrNull { it.id == id } ?: CLOUDFLARE
    }
}

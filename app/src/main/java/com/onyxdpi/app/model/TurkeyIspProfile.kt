package com.onyxdpi.app.model

/**
 * Proven Turkey ISP DPI bypass profiles mapped to native ByeDPI desync chains.
 * Each profile uses auto-detection (-A / -L3 / -T3) so blocked connections
 * automatically escalate to stronger desync techniques and cache the winner.
 */
enum class TurkeyIspProfile(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val defaultArgs: String,
) {
    AUTO_TURKEY(
        id = "auto_turkey",
        displayName = "Otomatik · Tüm Türkiye",
        subtitle = "TT, Superonline, Turkcell, Vodafone ve TurkNet için akıllı kademeli bypass",
        defaultArgs = "-L3 -T3 -s1 -r1+s -Mh,d,r -At,r,s -d2 -r1+s -At,r,s -o1+s -r1+s -At,r,s -f-1 -t5 -r1+s -An"
    ),
    TURK_TELEKOM(
        id = "turk_telekom",
        displayName = "Türk Telekom / TT Mobil",
        subtitle = "Hızlı TLS kayıt + TCP parçalama ve düşük gecikmeli fallback",
        defaultArgs = "-L3 -T3 -s1 -r1+s -Mh,d,r -At,r -d1 -r1+s -At,r -f-1 -t5 -r1+s -An"
    ),
    SUPERONLINE(
        id = "superonline",
        displayName = "Superonline / Turkcell",
        subtitle = "Agresif DPI için OOB, DisOOB, TLS bölme ve sahte TTL paketi",
        defaultArgs = "-L3 -T3 -r1+s -s1 -At,r,s -o1+s -r1+s -At,r,s -q1 -r1+s -At,r,s -f-1 -t4 -r1+s -d2 -At,r,s -An"
    ),
    VODAFONE_TURKNET(
        id = "vodafone_turknet",
        displayName = "Vodafone / TurkNet / Kablonet",
        subtitle = "SNI içi bölme ve hafif disorder ile sıfır gecikme",
        defaultArgs = "-L3 -T3 -s1+s -r1+s -Mh,d,r -At,r -d2 -r1+s -An"
    ),
    CLASSIC_TR(
        id = "classic_tr",
        displayName = "Klasik TR Profili",
        subtitle = "Yaygın Türkiye ByeDPI zinciri (-s1 -At -d2 -At -f-1 -r1+s -An)",
        defaultArgs = "-s1 -At -d2 -At -f-1 -r1+s -An"
    ),
    CUSTOM(
        id = "custom",
        displayName = "Özel Komut Satırı",
        subtitle = "Kendi ByeDPI parametrelerini düzenle",
        defaultArgs = "-s1 -At -d2 -At -f-1 -r1+s -An"
    );

    companion object {
        fun fromId(id: String?): TurkeyIspProfile =
            entries.firstOrNull { it.id == id } ?: AUTO_TURKEY
    }
}

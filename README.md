# OnyxDPI

Android (Samsung OneUI & Xiaomi HyperOS/MIUI) için geliştirilmiş, **minimalist saf siyah (OLED)** arayüzlü, sunucusuz yerel **DPI Bypass (GoodbyeDPI / ByeDPI uyarlaması)** uygulaması.

## Özellikler

- **Sunucusuz Yerel DPI Motoru (`ByeDPI` + `hev-socks5-tunnel`)**: Trafik telefon dışındaki herhangi bir VPN sunucusuna gönderilmez; hız kaybı ve ping artışı olmadan doğrudan Türkiye ISS DPI filtrelerini aşar.
- **Otomatik Şifreli DNS (DoH)**: Tüm UDP/53 DNS sorguları yerel olarak yakalanıp doğrudan IP-SAN şifreli DNS-over-HTTPS (Cloudflare `1.1.1.1`, AdGuard `94.140.14.14`, Google `8.8.8.8`, Quad9 `9.9.9.9` + `77.88.88.8:1253` acil yedek) üzerinden çözülür.
- **QUIC (UDP/443) Engelleme**: Tarayıcıların ve Discord'un TCP/TLS DPI aşımını atlamasını engellerken Discord sesli aramaları (UDP yüksek portlar) kesintisiz çalışır.
- **Türkiye ISS Hazır Profilleri**: Otomatik · Tüm Türkiye, Türk Telekom / TT Mobil, Superonline / Turkcell, Vodafone / TurkNet / Kablonet, Klasik TR ve Özel Komut Satırı.
- **Bildirim Kontrolü & Hızlı Ayarlar**: Ana ekrandan bildirim gösterimini açıp kapatabilme, bildirim çubuğundan tek dokunuşla **Başlat / Kapat**, ayrıca bildirim kapalıyken bile çalışabilen **Hızlı Ayarlar (Quick Settings) kutucuğu**.
- **Uygulama Seçici**: Tüm Uygulamalar / Sadece Seçililer (tek tık *Discord ve Tarayıcılar* şablonu) / Seçilileri Hariç Tut (bankacılık/oyunlar etkilenmeden).
- **Samsung & Xiaomi Rehberi**: Pil kısıtlaması kaldırma, Xiaomi AutoStart kısayolu, Samsung Pil kısayolu ve root'suz VPN ikonu gizleme (Good Lock QuickStar / ADB `icon_blacklist`).

## Derleme

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat testDebugUnitTest assembleDebug
```

Çıktı APK: `app\build\outputs\apk\debug\app-debug.apk`

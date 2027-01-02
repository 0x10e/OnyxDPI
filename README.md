<div align="center">

<img src="assets/onyxdpi-icon.png" alt="OnyxDPI Logo" width="96" height="96" />

# ONYX DPI

**Android 8.0 / 9.0 ve Üzeri için Modern, Hafif ve Sunucusuz Yerel DPI Aşım Uygulaması**

[**Türkçe**](README.md) · [**English**](README.en.md) · [**Español**](README.es.md)

<br />

![Android](https://img.shields.io/badge/Android-8.0%20%2F%209.0%2B%20(API%2026--37)-10B981?style=flat-square&logo=android&logoColor=white)
![Release](https://img.shields.io/github/v/release/OxelDev/OnyxDPI?style=flat-square&color=10B981&label=Son%20S%C3%BCr%C3%BCm)
![Size](https://img.shields.io/badge/APK-2.5%20MB-18181B?style=flat-square)
![Languages](https://img.shields.io/badge/Dil-10%20Dil%20%2B%20Otomatik-18181B?style=flat-square)
![Theme](https://img.shields.io/badge/Tema-Koyu%20OLED%20%7C%20A%C3%A7%C4%B1k-18181B?style=flat-square)
![Root](https://img.shields.io/badge/Root-Gerektirmez-10B981?style=flat-square)

<br />

**[Son Sürüm APK'yı İndir (GitHub Releases)](https://github.com/OxelDev/OnyxDPI/releases/latest)**

<br />

![OnyxDPI Demo](assets/onyxdpi-demo.gif)

</div>

---

## Neden OnyxDPI?

Klasik VPN uygulamaları tüm internet trafiğini uzak sunuculardan dolaştırdığı için hızını düşürür, pingini artırır ve mobil veri/pil tüketimini yükseltir. **OnyxDPI dış bir VPN sunucusu kullanmaz.**

Uygulama, Android'in yerel `VpnService` (TUN) arayüzünü yalnızca paketleri cihaz içinde yakalamak için kullanır; yerleşik C motoru (`ByeDPI` + `lwIP`) ile yalnızca bağlantının ilk paketine DPI aşımı uygular ve tüm trafiğini doğrudan kendi Wi-Fi veya 4.5G/5G hattından geçirir:

- **Sıfır hız kaybı, sıfır ping artışı ve ekstra veri tüketimi yok** — Video, Discord sesli aramaları ve indirmeler ekstra tünel başlığı eklenmeden doğrudan akar.
- **Geniş Android Sürüm Desteği** — **Android 8.0 / 9.0 (Pie) ve üzeri tüm sürümler** (Android 9, 10, 11, 12, 13, 14, 15, 16 ve 17 · API 26–37) ile 16 KB sayfa boyutu destekli tam uyumluluk.
- **Telefonu Yormayan Mimari** — Arka planda `%0` GPU çizimi, ekran kapalıyken telefonu uyandırmayan sağlık kontrolü, sınırlandırılmış native RAM tamponları (`max-session-count: 512`) ve LRU ikon önbelleği (`onTrimMemory` destekli).
- **Root Gerektirmez** — Samsung OneUI, Xiaomi HyperOS/MIUI ve diğer tüm Android cihazlarda tek dokunuşla çalışır.

---

## Ekran Görüntüleri

<div align="center">

![OnyxDPI Ekran Görüntüleri](assets/onyxdpi-screens.png)

</div>

---

## Öne Çıkan Özellikler

- **Koyu OLED & Açık Tema (Otomatik Sistem Uyumu)**: Telefonun sistem temasını otomatik yakalar; istersen Ayarlar'dan *Sistem / Koyu / Açık* arasında anında geçiş yapabilirsin.
- **10 Dil Desteği + Otomatik Telefon Dili**: Telefonun dilini otomatik algılar ve Ayarlar'dan tek dokunuşla değiştirilebilir (*Türkçe, English, Español, Deutsch, Français, Русский, العربية, Português, Italiano, Azərbaycanca*).
- **Modern Yüzen Alt Menü & Tek Elle Kullanım**: *Bağlantı*, *Uygulamalar*, *Güncelleme* ve *Ayarlar* sekmelerine hızlı erişim.
- **GitHub Otomatik Güncelleme & Güncelleme Sekmesi**:
  - Uygulama açıldığında yeni sürümü otomatik kontrol eder, varsa uyarı penceresi ve bildirim gösterir.
  - **Güncelleme** sekmesinden sürüm geçmişini inceleyip yeni APK'yı uygulama içinden indirip kurabilirsin.
- **Akıllı İlk Kurulum İzinleri**: Gerekli izinleri yalnızca ilk kurulumda sırayla ister; onaylandığında bir daha sormaz.
- **Esnek Bildirim & Hızlı Ayarlar**: Ana ekrandan bildirim gösterimini açıp kapatabilir, bildirimden tek tuşla **Başlat / Kapat** yapabilir veya üst paneldeki **Hızlı Ayarlar (Quick Tile)** kutucuğunu kullanabilirsin.
- **Türkiye ISS Hazır Profilleri & Şifreli DoH DNS**: Türk Telekom, Superonline, Turkcell, Vodafone, TurkNet ve Kablonet için hazır kademeli profiller; tüm UDP/53 sorgularını otomatik yakalayan IP-SAN şifreli DoH (varsayılan `Cloudflare`; isteğe bağlı `AdGuard`, `Google`, `Quad9`; şifresiz yedek yoktur) ve QUIC (UDP/443) engelleme.
- **Gerçek İkonlu Uygulama Seçici**: Yüklü uygulamaların gerçek simgelerini gösterir; *Tümü*, *Sadece Seçili* (tek tık **Discord ve Tarayıcılar** şablonu) veya *Hariç Tut* (bankacılık/oyunlar etkilenmeden).
- **Otomatik Marka Tespiti (Samsung / Xiaomi / Diğer)**: Cihaz markasını otomatik tanır; tanınmayan markalarda hızlı seçim sunarak doğru pil ve arka plan ayarlarına yönlendirir.

---

## Teknik Mimari ve Paket Akışı

```mermaid
flowchart LR
    Apps["Android Uygulamaları\n(Discord, Chrome, vb.)"] --> TUN["Android VpnService\nYerel TUN (IPv4 + IPv6)"]
    TUN --> HEV["hev-socks5-tunnel\n(lwIP Kullanıcı Alanı TCP/IP)"]
    HEV --> BYE["libonyxdpi.so\n(ByeDPI v0.17.3 C Motoru)"]

    BYE -- "TCP / TLS (443, 80)\nSplit · Disorder · OOB · Fake TTL · TLSRec" --> NET["Gerçek İnternet\n(Wi-Fi / 4.5G / 5G)"]
    BYE -- "UDP/53 Yakalama\n(Orijinal DNS Adresi Korunur)" --> DOH["LocalDohProxy\n(IP-SAN HTTPS DoH + Önbellek)"]
    DOH -- "Şifreli TLS/443\n(Varsayılan: Cloudflare 1.1.1.1 / 1.0.0.1)" --> NET
    BYE -- "UDP/443 (QUIC)\n(TCP/443 Fallback)" --> DROP["QUIC Engelleme"]
    BYE -- "Yüksek UDP Portları\n(Discord Ses, WebRTC, Oyun)" --> NET
```

---

## Türkiye ISS Hazır Profilleri

| Profil | Hedef Ağlar | ByeDPI Parametre Zinciri |
| :--- | :--- | :--- |
| **Otomatik · Tüm Türkiye** *(Varsayılan)* | Türk Telekom, Superonline, Turkcell, Vodafone, TurkNet | `-L3 -T2 -s1 -At,r,s -d2 -r1+s -At,r,s -f-1 -t5 -r1+s -At,r,s -o1+s -r1+s -An` |
| **Türk Telekom / TT Mobil** | Türk Telekom Fiber/VDSL ve TT Mobil | `-L3 -T2 -s1 -At,r,s -d1 -r1+s -At,r,s -f-1 -t5 -r1+s -An` |
| **Superonline / Turkcell** | Superonline Fiber ve Turkcell 4.5G/5G | `-L3 -T2 -s1 -r1+s -At,r,s -f-1 -t4 -r1+s -At,r,s -o1+s -r1+s -At,r,s -d2 -r1+s -An` |
| **Vodafone / TurkNet / Kablonet** | Vodafone, TurkNet, Kablonet | `-L3 -T2 -s1+s -At,r,s -d2 -r1+s -An` |
| **Klasik TR Profili** | Genel uyumlu Türkiye yapılandırması | `-s1 -At -d2 -At -f-1 -r1+s -An` |
| **Özel Komut Satırı** | İleri düzey kullanıcılar | Kullanıcı tanımlı `ByeDPI` argümanları |

---

## Kurulum ve Google Play Protect Hakkında

1. [GitHub Releases](https://github.com/OxelDev/OnyxDPI/releases/latest) sayfasından `OnyxDPI-vX.Y.Z-universal.apk` dosyasını indir (`arm64-v8a`, `armeabi-v7a`, `x86_64` tek pakette, ~2.5 MB).
2. APK'yı açıp kurulumu onayla.

> **Google Play Protect Uyarısı Neden Çıkabilir?**
> OnyxDPI tamamen açık kaynaklıdır ve ücretli Google Play mağazası yerine doğrudan GitHub üzerinden ücretsiz dağıtılır. Google Play dışından kurulan tüm açık kaynak uygulamalar gibi Android kurulum sırasında *"Bilinmeyen uygulama / Güvenli olmayabilir"* uyarısı gösterebilir.
> - Uygulama geniş `QUERY_ALL_PACKAGES` izni yerine kısıtlı `<queries>` kapsamı kullanır, root istemez ve veri toplamaz.
> - `REQUEST_INSTALL_PACKAGES` ve `UPDATE_PACKAGES_WITHOUT_USER_ACTION` izinleri yalnızca uygulamanın kendi güncellemesini kurması içindir; Play Protect uyarısını tetikleyebilir.
> - Kurulum penceresinde **Diğer ayrıntılar → Yine de yükle** adımıyla güvenle kurabilir veya kaynak kodu inceleyip kendi APK'nı aşağıdan derleyebilirsin.

---

## Kaynak Koddan Derleme

### Gereksinimler
- **JDK 17+** (Android Studio JBR 25 dahil uyumlu)
- **Android SDK** (`compileSdk 37`, `minSdk 26` / Android 8.0+, NDK `28.x`)

```powershell
# Windows (PowerShell)
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat testDebugUnitTest assembleRelease
```

```bash
# Linux / macOS
./gradlew testDebugUnitTest assembleRelease
```

Sürüm imza anahtarı (`ONYX_KEYSTORE_PATH`, `ONYX_KEYSTORE_PASSWORD`, `ONYX_KEY_ALIAS`, `ONYX_KEY_PASSWORD`) tanımlı değilse `assembleRelease` imzasız APK üretir. Denemek için `assembleDebug` kullan.

---

## Açık Kaynak Bileşenler

- **[ByeDPI (ciadpi)](https://github.com/hufrea/byedpi)** — MIT Lisansı
- **[hev-socks5-tunnel](https://github.com/heiher/hev-socks5-tunnel)** (`hev-task-system`, `libyaml`) — MIT Lisansı
- **lwIP** — BSD Lisansı

---

## Lisans

OnyxDPI, [MIT Lisansı](LICENSE) ile yayımlanır. Yukarıdaki bileşenler kendi lisanslarını korur.

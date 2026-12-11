<div align="center">

# ONYX DPI

**Android için Modern, Minimalist Saf Siyah (OLED) ve Sunucusuz DPI Aşım Uygulaması**

Türkiye'deki erişim engellerini (Discord, web siteleri vb.) dış bir VPN sunucusuna bağlanmadan, hız kaybı ve ping artışı olmadan doğrudan cihaz içinde aşmak için geliştirildi.

![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-10B981?style=flat-square&logo=android&logoColor=white)
![Release](https://img.shields.io/github/v/release/0x10e/OnyxDPI?style=flat-square&color=10B981&label=Son%20S%C3%BCr%C3%BCm)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-18181B?style=flat-square&logo=kotlin&logoColor=white)
![Native](https://img.shields.io/badge/NDK-ByeDPI%20%2B%20lwIP-18181B?style=flat-square&logo=c&logoColor=white)
![ABI](https://img.shields.io/badge/ABI-arm64--v8a%20%7C%20armeabi--v7a%20%7C%20x86__64-18181B?style=flat-square)
![Root](https://img.shields.io/badge/Root-Gerektirmez-10B981?style=flat-square)

<br />

**[Son Sürüm APK'yı İndir (GitHub Releases)](https://github.com/0x10e/OnyxDPI/releases/latest)**

<br />

![OnyxDPI Demo](assets/onyxdpi-demo.gif)

</div>

---

## Neden OnyxDPI?

Klasik VPN uygulamaları tüm trafiğini yurt dışındaki uzak sunuculara gönderdiği için hızını düşürür, pingini artırır ve pil tüketir. **OnyxDPI ise gerçek bir VPN sunucusu kullanmaz.**

Uygulama, Android'in yerel `VpnService` (TUN) arayüzünü yalnızca paketleri cihaz içinde yakalamak için kullanır; yerel C motoru (`ByeDPI`) ile **DPI (Derin Paket İnceleme)** filtrelerini şaşırtan TCP/TLS paket düzenlemelerini uygular ve trafiği doğrudan kendi internet hattından (Wi-Fi veya 4.5G/5G mobil veri) çıkarır:

- **Sıfır hız kaybı ve sıfır ping artışı** — Trafik uzak bir sunucuya uğramaz.
- **Root gerektirmez** — Samsung OneUI, Xiaomi HyperOS/MIUI ve diğer tüm Android 8.0+ cihazlarda tek tıkla çalışır.
- **Elle DNS ayarı gerektirmez** — Dahili şifreli DoH motoru tüm UDP/53 DNS sorgularını otomatik yakalayıp şifreler.
- **Discord sesli aramalarıyla tam uyumlu** — TCP/443 paketleri DPI aşımından geçerken, sesli aramaların kullandığı yüksek UDP portları doğrudan iletilir.

---

## Ekran Görüntüleri

<div align="center">

![OnyxDPI Ekran Görüntüleri](assets/onyxdpi-screens.png)

</div>

---

## Öne Çıkan Özellikler

- **Minimalist Saf Siyah (OLED) ve Tam Mobil Uyumlu Arayüz**: Tam `#000000` zemin, küçük ve büyük tüm telefon ekranlarına otomatik uyarlanan Başlat/Durdur düğmesi, canlı ağ göstergesi (`Wi-Fi` / `Mobil Veri`), canlı indirme/yükleme/DoH/QUIC sayaçları ve tek elle kolay kullanım için 4 sekmeli alt gezinme çubuğu.
- **GitHub Üzerinden Otomatik Güncelleme & Güncellemeler Sekmesi**:
  - Uygulama her açıldığında GitHub Releases üzerinden yeni sürüm kontrolü yapar; yeni sürüm varsa hem uygulama içi uyarı penceresiyle hem de Android bildirimiyle **"Son sürümü indirin"** uyarısı verir.
  - Özel **Güncelleme** sekmesinden manuel kontrol yapabilir, sürüm notlarını görebilir ve yeni APK'yı uygulama içinden indirip doğrudan kurabilirsin.
- **Esnek Bildirim & Hızlı Ayarlar Kontrolü**:
  - Ana ekrandaki **Bildirim Göster** anahtarıyla bildirimi tek dokunuşla açıp kapatabilirsin.
  - Bildirim açıkken bildirim çubuğundan uygulamaya girmeden **Başlat / Kapat** yapabilirsin.
  - Bildirim kapalıyken bile üst çekmecedeki **Hızlı Ayarlar (Quick Settings) kutucuğu** üzerinden tek dokunuşla açıp kapatabilirsin.
- **Türkiye ISS Hazır Profilleri & Tek Dokunuşla Otomatik Ayar**: Türk Telekom, Superonline, Turkcell, Vodafone, TurkNet ve Kablonet için test edilmiş kademeli `ByeDPI` profilleri, Wi-Fi ↔ 4.5G/5G geçişlerinde kesintisiz ağ aktarımı ve tek tıkla otomatik kurulum.
- **Dahili Şifreli DNS (DoH) + Acil Yedek**: Cloudflare (`1.1.1.1`), AdGuard (`94.140.14.14`), Google (`8.8.8.8`), Quad9 (`9.9.9.9`) IP-SAN uç noktaları, bellek içi TTL önbelleği ve `77.88.88.8:1253` alternatif port yedeği.
- **QUIC (UDP/443) Engelleme**: Tarayıcıların ve Discord'un HTTP/3 (QUIC) üzerinden TCP DPI aşımını atlamasını önler.
- **Gerçek İkonlu Uygulama Seçici**: Yüklü tüm uygulamaların gerçek simgelerini çeker; *Tüm Uygulamalar*, *Sadece Seçililer* (tek tık **Discord ve Tarayıcılar** şablonu) veya *Seçilileri Hariç Tut* (bankacılık/oyunlar etkilenmeden) modlarını destekler.
- **Samsung & Xiaomi Arka Plan Koruması**: Pil kısıtlamasını kaldırma, Xiaomi AutoStart kısayolu, açılışta otomatik başlatma ve VPN ikonu gizleme rehberi.

---

## Teknik Mimari ve Paket Akışı

OnyxDPI, yüksek kararlılık ve düşük pil tüketimi için Kotlin/Compose arayüzü ile iki yerel C motorunu JNI üzerinden birleştirir:

```mermaid
flowchart LR
    Apps["Android Uygulamaları\n(Discord, Chrome, vb.)"] --> TUN["Android VpnService\nYerel TUN (IPv4 + IPv6)"]
    TUN --> HEV["hev-socks5-tunnel\n(lwIP Kullanıcı Alanı TCP/IP)"]
    HEV --> BYE["libonyxdpi.so\n(ByeDPI v0.17.3 C Motoru)"]

    BYE -- "TCP / TLS (443, 80)\nSplit · Disorder · OOB · Fake TTL · TLSRec" --> NET["Gerçek İnternet\n(Wi-Fi / 4.5G / 5G)"]
    BYE -- "UDP/53 Yakalama\n(Orijinal DNS Adresi Korunur)" --> DOH["LocalDohProxy\n(IP-SAN HTTPS DoH + Önbellek)"]
    DOH -- "Şifreli TLS/443\n(1.1.1.1 / 94.140.14.14 / 8.8.8.8)" --> NET
    BYE -- "UDP/443 (QUIC)\n(İsteğe Bağlı Düşür)" --> DROP["TCP/443 Fallback"]
    BYE -- "Yüksek UDP Portları\n(Discord Ses, WebRTC, Oyun)" --> NET
```

- **Döngü Koruması**: OnyxDPI uygulaması kendi paketini TUN dışında bıraktığı (`addDisallowedApplication(packageName)` veya izin listesi dışında tutma) için giden soketler ekstra `protect()` yükü olmadan doğrudan gerçek ağ arayüzüne çıkar.
- **16 KB Sayfa Boyutu Uyumluluğu**: Tüm yerel `.so` kütüphaneleri Android 15/16/17 cihazlar için `-Wl,-z,max-page-size=16384` bayrağı ile derlenir.

---

## Türkiye ISS Hazır Profilleri

Her profil, ilk yöntem engellenirse (TCP RST, zaman aşımı veya HTTP yönlendirme) otomatik olarak bir sonraki tekniğe geçip çalışan yöntemi hedef IP için önbelleğe alır (`-L3 -T3`):

| Profil | Hedef Ağlar | Kullanılan ByeDPI Parametre Zinciri |
| :--- | :--- | :--- |
| **Otomatik · Tüm Türkiye** *(Varsayılan)* | Türk Telekom, Superonline, Turkcell, Vodafone, TurkNet | `-L3 -T3 -s1 -r1+s -Mh,d,r -At,r,s -d2 -r1+s -At,r,s -o1+s -r1+s -At,r,s -f-1 -t5 -r1+s -An` |
| **Türk Telekom / TT Mobil** | Türk Telekom Fiber/VDSL ve TT Mobil | `-L3 -T3 -s1 -r1+s -Mh,d,r -At,r -d1 -r1+s -At,r -f-1 -t5 -r1+s -An` |
| **Superonline / Turkcell** | Superonline Fiber ve Turkcell 4.5G/5G | `-L3 -T3 -r1+s -s1 -At,r,s -o1+s -r1+s -At,r,s -q1 -r1+s -At,r,s -f-1 -t4 -r1+s -d2 -At,r,s -An` |
| **Vodafone / TurkNet / Kablonet** | Vodafone, TurkNet, Kablonet | `-L3 -T3 -s1+s -r1+s -Mh,d,r -At,r -d2 -r1+s -An` |
| **Klasik TR Profili** | Yaygın genel Türkiye yapılandırması | `-s1 -At -d2 -At -f-1 -r1+s -An` |
| **Özel Komut Satırı** | İleri düzey kullanıcılar | Kullanıcı tanımlı `ByeDPI` argümanları |

> **İpucu:** Superonline veya Turkcell mobil hatta ilk bağlantıda yavaşlama yaşarsan **Ayarlar → Superonline / Turkcell** profilini seçmen önerilir.

---

## Samsung & Xiaomi Arka Plan Koruması ve VPN İkonu Gizleme

### Arka Plan Koruması (Kapanmayı Önleme)

Samsung OneUI ve Xiaomi HyperOS/MIUI pil tasarrufu nedeniyle arka plan servislerini durdurabilir. Uygulama içindeki **Kalkan (Cihaz Rehberi)** simgesinden tek tıkla:

- **Tüm Cihazlar**: *Pil Optimizasyonunu Kapat* → OnyxDPI için **Kısıtlanmamış (Unrestricted)** seç.
- **Xiaomi / Redmi / POCO**: *Xiaomi AutoStart* kısayolundan otomatik başlatmayı aç ve Pil Tasarrufu ayarını **Kısıtlama Yok** yap.
- **Samsung**: *Samsung Pil* → Arka plan kullanım sınırları → OnyxDPI'yı **Asla uyutmayan uygulamalar** listesine ekle.

### Üst Çubuktaki VPN İkonunu Root'suz Gizleme

Android işletim sistemi güvenlik gereği root'suz yerel `VpnService` tünellerinde üst çubukta anahtar/VPN simgesini zorunlu olarak gösterir (OnyxDPI dış VPN sunucusu kullanmasa bile). Bu simgeyi root olmadan gizlemek için:

1. **Samsung (En Kolay ve Kalıcı)**
   - Galaxy Store üzerinden **Good Lock** uygulamasını ve içindeki **QuickStar** modülünü kur.
   - `QuickStar → Visibility of Indicator Icons → VPN` seçeneğini kapat.

2. **Xiaomi ve Diğer Android Cihazlar (PC ADB veya Shizuku)**
   - Telefonunda *USB Hata Ayıklama* açıkken tek seferlik şu komutu çalıştır:
     ```bash
     adb shell settings put secure icon_blacklist vpn
     ```
   - Eski haline döndürmek için:
     ```bash
     adb shell settings delete secure icon_blacklist
     ```
   - *Not: Bazı Xiaomi HyperOS sürümlerinde sistem arayüzü `icon_blacklist` ayarını yoksayabilir; simge görünse dahi trafik yerel kalır ve hız etkilenmez.*

---

## Kaynak Koddan Derleme ve Kurulum

### Gereksinimler

- **JDK 17+** (Android Studio JBR 25 dahil tam uyumludur)
- **Android SDK** (`compileSdk 37`, Android NDK `28.x` — Gradle tarafından otomatik indirilir)
- **Gradle Wrapper** (proje içinde hazırdır, ayrıca Gradle kurulumu gerekmez)

### Derleme ve Birim Testleri

```powershell
# Windows (PowerShell)
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat testDebugUnitTest assembleDebug
```

```bash
# Linux / macOS
./gradlew testDebugUnitTest assembleDebug
```

Üretilen APK dosyası:
```text
app/build/outputs/apk/debug/app-debug.apk
```

### USB ile Telefona Kurulum

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

## Proje Yapısı

```text
OnyxDPI/
├── assets/                          # Demo GIF ve ekran görüntüleri
├── app/
│   ├── build.gradle.kts             # AGP 9 + Jetpack Compose + NDK yapılandırması
│   └── src/
│       ├── main/
│       │   ├── cpp/
│       │   │   ├── Android.mk       # libonyxdpi.so & libhev-socks5-tunnel.so derleme kuralları
│       │   │   ├── onyxdpi_jni.c    # ByeDPI C motoru JNI köprüsü ve yaşam döngüsü yönetimi
│       │   │   └── third_party/
│       │   │       ├── byedpi/      # ByeDPI v0.17.3 (UDP/53 DoH & UDP/443 QUIC kancalı)
│       │   │       └── hev-socks5-tunnel/  # hev-socks5-tunnel 2.21.0 (lwIP TUN köprüsü)
│       │   └── java/com/onyxdpi/app/
│       │       ├── data/            # Jetpack DataStore ayar deposu
│       │       ├── dns/             # LocalDohProxy & RFC 1035 DnsPacketParser
│       │       ├── model/           # Türkiye ISS profilleri, DoH sağlayıcıları, durum modelleri
│       │       ├── nativeengine/    # JNI arayüzleri (ByeDpiBridge, HevTunnelBridge)
│       │       ├── service/         # OnyxTunnelService, NotificationManager, QuickTile, BootReceiver
│       │       ├── ui/              # Saf siyah OLED Compose ekranları (Bağlantı, Uygulamalar, Güncelleme, Ayarlar, Rehber)
│       │       ├── update/          # GitHub Releases kontrol, SemVer karşılaştırıcı ve APK indirici/kurucu
│       │       └── util/            # Gerçek uygulama ikonları, ağ izleyici, cihaz rehberi, CLI ayrıştırıcı
│       └── test/                    # JUnit birim testleri (DNS, CLI, profil ve DoH doğrulamaları)
├── CHANGELOG.md
└── README.md
```

---

## Açık Kaynak Bileşenler

OnyxDPI aşağıdaki açık kaynak projeleri yerel C kütüphaneleri olarak bünyesinde barındırır (orijinal lisans dosyaları `app/src/main/cpp/third_party/` altında korunur):

- **[ByeDPI (ciadpi)](https://github.com/hufrea/byedpi)** — MIT Lisansı
- **[hev-socks5-tunnel](https://github.com/heiher/hev-socks5-tunnel)** (`lwIP`, `hev-task-system`, `libyaml`) — MIT Lisansı

# Değişiklik Günlüğü

## 2026-12-11

- **v1.0.4 Play Protect İzin Temizliği & Akıllı Marka Seçici**:
  - Google Play Protect'in yanlış "zararlı/dropper" uyarısı vermesine yol açan `REQUEST_INSTALL_PACKAGES` ve kısıtlı `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` izinleri manifestten tamamen kaldırıldı; `usesCleartextTraffic="false"` etkinleştirildi.
  - Güncelleme indirimi sistem tarayıcısı/indirme yöneticisi üzerinden doğrudan GitHub Release APK bağlantısıyla güvenli şekilde açılır hale getirildi.
  - Samsung ve Xiaomi otomatik tespit edilemeyen cihazlarda belirgin **2 seçenekli (Samsung OneUI / Xiaomi HyperOS)** hızlı marka seçici kartı eklendi.
- **v1.0.3 İlk Kurulum İzin Akışı İyileştirmesi**:
  - `ON_RESUME` yaşam döngüsü gözlemcisi ile ayarlardan dönüldüğünde izin durumları anında yenilenir; tüm gerekli izinler (Yerel Tünel, Pil Koruması ve Android 13+ Bildirim) onaylandığında kalıcı olarak kaydedilir ve bir daha sorulmaz.
  - Android 8–12 cihazlarda bildirim izninin kurulum penceresini kilitlemesi engellendi.
- **v1.0.2 Yeni İkon, 10 Dil, Açık/Koyu Tema & Ultra Düşük RAM/CPU**:
  - Yeni minimalist ayrık halka OnyxDPI uygulama/bildirim ikonu tasarlandı (`ic_launcher_foreground.xml`, `ic_onyx_shield.xml`, `assets/onyxdpi-icon.png`).
  - Telefon ana ekranından OnyxDPI simgesine dokunarak açılış animasyonlu yeni tanıtım GIF'i ve 4 ekranlı vitrin görseli yenilendi.
  - 10 dil desteği (`Türkçe, English, Español, Deutsch, Français, Русский, العربية, Português, Italiano, Azərbaycanca`) + otomatik telefon dili algılama ve Ayarlar'dan anında değiştirme eklendi.
  - Koyu (Saf Siyah OLED) ve Açık tema desteği + otomatik sistem teması takibi eklendi.
  - Modern yüzen kapsül alt gezinme çubuğu (`OnyxFloatingNavBar`) tasarlandı.
  - Açılışta yalnızca eksik izinleri sırayla isteyen ve onaylandığında bir daha sormayan ilk kurulum izin akışı eklendi.
  - Otomatik marka algılama (Samsung / Xiaomi) ve tanınmayan cihazlarda hızlı marka seçici eklendi; Play Protect yanlış uyarılarını azaltmak için geniş `QUERY_ALL_PACKAGES` yerine kapsamlı `<queries>` tanımlandı.
  - Arka planda 15 saniyelik derin uyku sağlık kontrolü, `%0` bekleme GPU çizimi, düşürülmüş C tamponları (`max-session-count: 160`, `bfsize: 8192`) ve `LruCache` + `onTrimMemory` ile RAM/CPU/pil tüketimi en aza indirildi.
  - Depoya İngilizce (`README.en.md`) ve İspanyolca (`README.es.md`) dokümantasyon eklendi.
- **v1.0.1 Kararlılık ve Bellek Sertleştirmesi**:
  - `OnyxTunnelService.onDestroy()` kapanış temizliği ana iş parçacığından (main thread) arka plana alınarak ANR donma ihtimali sıfırlandı.
  - Android 12+ `ForegroundServiceDidNotStartInTimeException` çökmesini önleyen `EXTRA_STARTED_AS_FOREGROUND` garantisi eklendi.
  - Ağ izleyici yalnızca doğrulanmış (`NET_CAPABILITY_VALIDATED`) bağlantılarda sistem varsayılan ağını yenileyecek şekilde güvenli hale getirildi (ölü Wi-Fi'ye kilitlenme önlendi).
  - `LocalDohProxy` eşzamanlı sorgu limiti (`Semaphore(32)`), `hev-socks5-tunnel` oturum sınırı (`max-session-count: 256`) ve uygulama ikon önbellek sınırı (`72px`, maks. 150) ile RAM/pil tüketimi sınırlandırıldı.
- Uygulama seçiciye yüklü uygulamaların gerçek simgelerini (AdaptiveIcon dahil) önbellekli ve akıcı çekme özelliği eklendi.
- GitHub Releases tabanlı otomatik güncelleme denetleyicisi (`GitHubUpdateChecker`, `SemVerComparator`), uygulama açılışında yeni sürüm uyarısı + güncelleme bildirimi, uygulama içi ilerleme çubuklu APK indirme/kurulum (`FileProvider`) ve özel **Güncelleme** sekmesi eklendi.
- 4 sekmeli mobil uyumlu alt gezinme çubuğu (`Bağlantı`, `Uygulamalar`, `Güncelleme`, `Ayarlar`), canlı ağ türü göstergesi (`Wi-Fi` / `Mobil Veri`), ağ geçişlerinde otomatik tünel aktarımı (`NetworkCallback`) ve tek dokunuşla otomatik kurulum eklendi.
- Sürüm `v1.0.0` için imzalı ve R8 ile küçültülmüş evrensel release APK (`2.51 MB`) derlendi.
- Proje tanıtımı için animasyonlu demo GIF (`assets/onyxdpi-demo.gif`) ve 3 ekranlı vitrin görseli (`assets/onyxdpi-screens.png`) eklendi.
- Teknik mimari diyagramı, Türkiye ISS profil tablosu, Samsung/Xiaomi rehberi ve derleme adımlarını içeren kapsamlı Türkçe `README.md` hazırlandı.
- **OnyxDPI** Android projesi oluşturuldu (Kotlin + Jetpack Compose + Android NDK).
- Yerel C motorları entegre edildi: `ByeDPI v0.17.3` (DPI paket parçalama, disorder, OOB, sahte TTL, TLS kayıt bölme) ve `hev-socks5-tunnel 2.21.0` (`lwIP` kullanıcı alanı TUN köprüsü).
- Türkiye ISS DNS engellerini aşmak için otomatik UDP/53 yakalama, şifreli DoH (`Cloudflare`, `AdGuard`, `Google`, `Quad9` IP-SAN yedekli + `77.88.88.8:1253` acil yedek) ve QUIC (UDP/443) engelleme eklendi.
- Türkiye ISS hazır profilleri eklendi: Otomatik (Tüm Türkiye), Türk Telekom / TT Mobil, Superonline / Turkcell, Vodafone / TurkNet / Kablonet, Klasik TR ve Özel Komut Satırı.
- Modern minimalist saf siyah (OLED) arayüz, büyük Başlat/Durdur butonu, canlı veri/DNS sayaçları, ana ekranda **Bildirim Göster** aç/kapat anahtarı, bildirimden **Başlat/Kapat** aksiyonu ve **Hızlı Ayarlar (Quick Settings) kutucuğu** eklendi.
- Uygulama seçici (Tümü / Sadece Seçililer / Hariç Tut + tek tık Discord & Tarayıcı şablonu) ile Samsung OneUI / Xiaomi HyperOS arka plan koruması ve root'suz VPN ikonu gizleme rehberi eklendi.
- Komut satırı ayrıştırıcı, DNS paket ayrıştırıcı ve profil/DoH doğrulamaları için birim testleri eklendi ve debug APK derlendi.

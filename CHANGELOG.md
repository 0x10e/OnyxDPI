# Değişiklik Günlüğü

## 2026-12-11

- Proje tanıtımı için animasyonlu demo GIF (`assets/onyxdpi-demo.gif`) ve 3 ekranlı vitrin görseli (`assets/onyxdpi-screens.png`) eklendi.
- Teknik mimari diyagramı, Türkiye ISS profil tablosu, Samsung/Xiaomi rehberi ve derleme adımlarını içeren kapsamlı Türkçe `README.md` hazırlandı.
- **OnyxDPI** Android projesi oluşturuldu (Kotlin + Jetpack Compose + Android NDK).
- Yerel C motorları entegre edildi: `ByeDPI v0.17.3` (DPI paket parçalama, disorder, OOB, sahte TTL, TLS kayıt bölme) ve `hev-socks5-tunnel 2.21.0` (`lwIP` kullanıcı alanı TUN köprüsü).
- Türkiye ISS DNS engellerini aşmak için otomatik UDP/53 yakalama, şifreli DoH (`Cloudflare`, `AdGuard`, `Google`, `Quad9` IP-SAN yedekli + `77.88.88.8:1253` acil yedek) ve QUIC (UDP/443) engelleme eklendi.
- Türkiye ISS hazır profilleri eklendi: Otomatik (Tüm Türkiye), Türk Telekom / TT Mobil, Superonline / Turkcell, Vodafone / TurkNet / Kablonet, Klasik TR ve Özel Komut Satırı.
- Modern minimalist saf siyah (OLED) arayüz, büyük Başlat/Durdur butonu, canlı veri/DNS sayaçları, ana ekranda **Bildirim Göster** aç/kapat anahtarı, bildirimden **Başlat/Kapat** aksiyonu ve **Hızlı Ayarlar (Quick Settings) kutucuğu** eklendi.
- Uygulama seçici (Tümü / Sadece Seçililer / Hariç Tut + tek tık Discord & Tarayıcı şablonu) ile Samsung OneUI / Xiaomi HyperOS arka plan koruması ve root'suz VPN ikonu gizleme rehberi eklendi.
- Komut satırı ayrıştırıcı, DNS paket ayrıştırıcı ve profil/DoH doğrulamaları için birim testleri eklendi ve debug APK derlendi.

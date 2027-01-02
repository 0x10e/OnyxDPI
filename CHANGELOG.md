# Değişiklik Günlüğü

## 2027-01-02

- **v1.0.15** The app looks up new versions by the number of the repository at GitHub, because the account is called OxelDev now. All links use the new name.
- OnyxDPI is now released under the MIT License. The bundled components keep their own licenses.

## 2026-12-30

- **v1.0.14 Cloudflare DNS and reliability fixes**
  - **DNS:** Cloudflare is now the default, using only its own four addresses. The unencrypted Yandex fallback is gone, so lookups are never sent in clear text. Answers are now sent as soon as they are ready; before, each one could wait for the next query, which stalled pages for about 5 seconds. A silent server is overtaken after 0.5 seconds instead of stalling pages, "not found" answers are cached briefly, and the home screen warns when encrypted DNS stops responding.
  - **Tunnel:** Android's always-on VPN setting now works. A crashed engine is noticed in the background and restarted once, then reported. Quick stop/start no longer ends the new session, and the tunnel is rebuilt when IPv6 appears or disappears after a network change.
  - **Settings:** several quick changes cause one reconnect instead of one each. Custom arguments apply to the running tunnel with the new Apply button, and long options such as `--ip=` can no longer expose the local proxy.
  - **Interface:** the website filter is translated into all 10 languages, rotation keeps the open tab and no longer restarts a stopped tunnel, text contrast and button sizes are better, and screen readers announce selected options. The notification's start button works without VPN permission, and the quick tile updates live.
  - **Updates and builds:** a downloaded update must be a valid OnyxDPI package that is not older than the installed one. Release builds without the signing key are left unsigned instead of using the debug key.
- Pushes and pull requests now run the unit tests and a debug build.
- READMEs corrected: profile arguments, session limit, DNS behaviour, install permissions and the lwIP licence.
- The GitHub profile is also refreshed when a release is published.

## 2026-12-13

- Her push sonrasında GitHub profil kartındaki istatistikleri yenilemek için merkezi iş akışını tetikleyen GitHub Actions dosyası eklendi.

## 2026-12-12

- **v1.0.13 Özel DNS uyumluluğu**
  - Tünele giren Android Özel DNS bağlantıları (TCP 853), TLS el sıkışmasına paket işleme profili uygulanmadan seçilen sunucuya iletiliyor.

## 2026-12-11

- **v1.0.12 Sıfır Arka Plan Uyanması (Ultra Pil Koruması) & Günde 1 Kez (12:00) Güncelleme Kontrolü**:
  - **Sıfır arka plan güncelleme kontrolü**: Uygulama kapalıyken veya ekran kapalıyken hiçbir zaman güncelleme kontrolü yapmaz (`WorkManager` / `AlarmManager` / arka plan servisi yok). Yalnızca kullanıcı uygulamayı açtığında, günlük **12:00** penceresi başına en fazla 1 kez kontrol eder; Ayarlar'dan tamamen kapatılıp yalnızca manuel kontrole alınabilir.
  - **Ekran kapalıyken %0 CPU uyanması**: `OnyxTunnelService` istatistik döngüsündeki 15 saniyelik arka plan uyanması kaldırılıp tamamen olaya dayalı `uiVisibleFlow` beklemeye geçirildi; `MainScreen`'deki 1 saniyelik süre sayacı da uygulama arka plana alındığında tamamen durur.
- **v1.0.11 Web Sitesi Ekleme, Wi-Fi Hotspot Koruması & Web Sitesi Kararlılık Düzeltmeleri**:
  - **Web Siteleri Ekleme**: `Uygulama` sekmesine **Uygulamalar | Web Siteleri** seçicisi eklendi. Kullanıcılar alan adı (`discord.com`, `roblox.com`, `wattpad.com`, `turkiye.gov.tr` vb.) ekleyip **Sadece Ekli** veya **Hariç Tut** modunda yerel ByeDPI `-H` kuralıyla yönetebilir; hızlı ekleme çipleri eklendi.
  - **Wi-Fi Hotspot & Yerel Ağ Düzeltmesi**: Tünel `198.18.0.1/30` (RFC 2544) aralığına taşındı, `allowBypass()` etkinleştirildi ve tüm Hotspot/LAN alt ağları (`192.168.0.0/16`, `172.16.0.0/12`, `10.0.0.0/8`, `169.254.0.0/16`, multicast) ile Android tethering/hotspot sistem paketleri tünel dışında bırakıldı; diğer cihazlar hotspot'a sorunsuz bağlanır.
  - **Web Sitesi Açılma Hataları Giderildi**:
    - Sahte IPv6 tünelinin IPv4-only Wi-Fi/4.5G ağlarında oluşturduğu `ENETUNREACH` takılmaları gerçek global IPv6 algılamasıyla kaldırıldı.
    - `TUN_MTU` `8500 → 1500` olarak düzeltildi, ByeDPI tamponu `16 KB` (`max_open=512`), `hev-socks5-tunnel` oturum limiti `160 → 512` ve `LocalDohProxy` eşzamanlılık limiti `24 → 48` yapılarak çok sekmeli tarayıcı tıkanmaları önlendi.
    - Normal sitelerde `400 Bad Request` / bağlantı düşmesine yol açan `-Mh,d,r` başlık bozması varsayılan profillerden çıkarıldı; temiz `-s1` + `-T2` hızlı geçiş + `-An` doğrudan yedekleme eklendi.
    - Ağ değişiminde (Wi-Fi ↔ 4.5G) eski CDN IP'lerini önlemek için DNS önbelleği otomatik temizlenir.
- **v1.0.10 Eşmerkezli Kusursuz Liquid Navbar & Başlat/Durdur Geçiş Animasyonları**:
  - `OnyxLiquidNavBar` eğri geometrisi yeniden hesaplandı: 44dp yüzer küre ile içbükey Bezier yuvası arasında her açıda eşmerkezli `~6dp` temiz boşluk oluşturuldu, sol/sağ kenar sıkışması ve bulanık parlama taşması kaldırıldı, aktif ikon font ölçeğinden bağımsız olarak kürenin tam merkezine kilitlendi.
  - Ana **BAŞLAT / DURDUR** düğmesine akıcı geçiş animasyonları eklendi: başlatırken dışa doğru genişleyen zümrüt şok dalgası + saat yönünde kilitlenen çevre halkası + yaylı oturma, bağlanırken çevreleyen ışık yayı, durdururken geri sarılan halka + içe çekilen gevşeme dalgası ve yönlü metin geçişi (beklemede `%0` GPU).
- **v1.0.9 Rootsuz Uygulama İçi Güncelleme Kesin Düzeltmesi (Android 14+ BAL & Xiaomi/Samsung Uyumlu)**:
  - `PackageInstaller` onay penceresinin `BroadcastReceiver` üzerinden açılırken Android 14+ (*Background Activity Launch*) ve Xiaomi HyperOS/MIUI tarafından sessizce engellenmesi giderildi; artık doğrudan ön plandaki `MainActivity` üzerinden açılır.
  - Güncelleme paketi tarayıcı veya `İndirilenler` klasörü kullanılmadan tek seferde özel uygulama önbelleğine indirilir; `PackageInstaller.Session` 4.5 saniye içinde yanıt vermezse (MIUI/OEM kısıtı) ek indirme yapmadan anında yerel `FileProvider` güncelleme penceresi açılır.
  - Türkiye CGNAT mobil ağlarında `api.github.com` 403 kota sınırına takılmamak için kotasız `github.com/.../releases/latest` JSON yedeği ve doğru yönlendirme/Accept başlıkları eklendi.
- **v1.0.8 Akışkan Kavisli (Liquid-Notch) Yüzer Küre Navbar & Kusursuz Rootsuz Otomatik Güncelleme**:
  - Alt gezinme çubuğu sıfırdan `OnyxLiquidNavBar` bileşeniyle yenilendi: aktif sekme üzerinde yumuşak içbükey Bezier kavisli yuva, yuva içinde süzülen dairesel küre (*floating orb*), geçiş anında akışkan yay fiziği (*viscous-elastic spring*) ve sıfır yatay sekme kayması.
  - Rootsuz uygulama içi otomatik güncelleme (`PackageInstaller.Session` + `UPDATE_PACKAGES_WITHOUT_USER_ACTION`) akışı güçlendirildi: ilk seferde izin verildikten sonra geri dönüldüğünde güncelleme `ON_RESUME` ile kendiliğinden devam eder, `"Güncelleme uygulanıyor..."` canlı durum akışı eklendi ve tarayıcıya yönlendiren ikincil buton kaldırıldı.
- **v1.0.7 Sabit Genişlikli Kayan Navbar, Sade Başlat Düğmesi & Uygulama İçi Otomatik Güncelleme**:
  - Alt navbar (`OnyxFloatingNavBar`) sabit 4 eşit sütunlu `BoxWithConstraints` + arkada kayan kapsül (`animateDpAsState`) yapısına geçirildi; sekmeler arası geçişte ikon kayması ve metin taşması tamamen giderildi.
  - Ana Başlat/Durdur düğmesinin ortasındaki logo kaldırılıp yalnızca net **BAŞLAT / DURDUR** tipografisi bırakıldı (Onyx Prism logosu üst başlıkta ve uygulama simgesinde korunuyor).
  - Güncellemeler ekranında kullanıcıyı tarayıcıdan APK indirmeye yönlendirmek yerine doğrudan `PackageInstaller.Session` üzerinden uygulama içi otomatik güncelleme (`SelfUpdateReceiver` + `FileProvider` yedeği) eklendi.
- **v1.0.6 Yeni Onyx Prism Logosu, Modern Morphing Navbar & Akıcı Sekme Animasyonları**:
  - Sıfırdan tasarlanan **Onyx Prism** marka logosu (iki yuvarlatılmış platin/titanyum köşe çerçevesi + kesimli zümrüt elmas çekirdek) uygulama simgesi, bildirim/Quick Tile ve özel `OnyxPrismMark` Compose bileşeniyle ana güç düğmesine entegre edildi.
  - Bağlanırken nefes alıp dönen, bağlandığında yaylı kilitlenen ve beklemede `%0` GPU kullanan logo animasyonları eklendi.
  - Alt gezinme çubuğu (`OnyxFloatingNavBar`) tamamen yenilendi: pasif sekmelerde sadece minimal simgeler, aktif sekmede yaylı (*spring*) animasyonla genişleyen tam yuvarlak kapsül tasarım.
  - Sekmeler arası (`Bağlantı`, `Uygulamalar`, `Güncelleme`, `Ayarlar`) ve Cihaz Rehberi ekranı için `RTL` uyumlu yönlü kayma + solma (`AnimatedContent`) geçiş animasyonları eklendi.
  - Tanıtım GIF'i, 4 ekranlı vitrin görseli ve marka logosu yeni Onyx Prism ve modern navbar ile güncellendi.
- **v1.0.5 10 Dil Tam Yerelleştirme & Arapça RTL Desteği**:
  - Tema seçici (`Sistem / Koyu / Açık`) ve tüm ayar/güncelleme metinleri 10 dilin tamamında eksiksiz yerelleştirildi.
  - Arapça (`العربية`) seçildiğinde arayüz yönü otomatik sağdan sola (`RTL`) döner.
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

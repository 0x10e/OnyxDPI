<div align="center">

<img src="assets/onyxdpi-icon.png" alt="OnyxDPI Logo" width="96" height="96" />

# ONYX DPI

**Modern, Lightweight, Serverless Local DPI Bypass for Android 8.0 / 9.0+**

[**Türkçe**](README.md) · [**English**](README.en.md) · [**Español**](README.es.md)

<br />

![Android](https://img.shields.io/badge/Android-8.0%20%2F%209.0%2B%20(API%2026--37)-10B981?style=flat-square&logo=android&logoColor=white)
![Release](https://img.shields.io/github/v/release/OxelDev/OnyxDPI?style=flat-square&color=10B981&label=Latest)
![Size](https://img.shields.io/badge/APK-2.5%20MB-18181B?style=flat-square)
![Languages](https://img.shields.io/badge/Languages-10%20%2B%20Auto-18181B?style=flat-square)
![Theme](https://img.shields.io/badge/Theme-Dark%20OLED%20%7C%20Light-18181B?style=flat-square)
![Root](https://img.shields.io/badge/Root-Not%20Required-10B981?style=flat-square)

<br />

**[Download Latest APK (GitHub Releases)](https://github.com/OxelDev/OnyxDPI/releases/latest)**

<br />

![OnyxDPI Demo](assets/onyxdpi-demo.gif)

</div>

---

## Why OnyxDPI?

Traditional VPNs route all of your internet traffic through remote servers, lowering speed, raising latency, and increasing battery and mobile data usage. **OnyxDPI uses no external VPN server.**

It uses Android's local `VpnService` (TUN) strictly on-device to pass the initial handshake packet through a native C DPI-desync engine (`ByeDPI` + `lwIP`), sending all actual traffic directly over your own Wi-Fi or 4.5G/5G connection:

- **Zero speed loss, zero extra ping, no extra data consumption** — Videos, voice calls, and downloads flow directly with no VPN tunnel overhead.
- **Wide Android Compatibility** — Supports **Android 8.0 / 9.0 (Pie) through Android 17** (API 26–37) with 16 KB page-size alignment and universal `arm64-v8a`, `armeabi-v7a`, and `x86_64` native libraries.
- **Engineered for Low RAM, CPU & Battery** — 0% idle GPU redraws, a background health check that never wakes a sleeping phone, bounded native buffers (`max-session-count: 512`), and LRU icon caching with `onTrimMemory` cleanup.
- **No Root Required** — Works out of the box on Samsung OneUI, Xiaomi HyperOS/MIUI, and all other Android devices.

---

## Screenshots

<div align="center">

![OnyxDPI Screenshots](assets/onyxdpi-screens.png)

</div>

---

## Key Features

- **Dark OLED & Light Themes (Auto System Match)**: Automatically follows your device theme or switches instantly between *System / Dark / Light* in Settings.
- **10 Languages + Auto Device Locale**: Automatically matches your phone language and can be switched anytime in Settings (*English, Türkçe, Español, Deutsch, Français, Русский, العربية, Português, Italiano, Azərbaycanca*).
- **Modern Floating Pill Dock**: Clean one-handed navigation across *Connect*, *Apps*, *Updates*, and *Settings*.
- **GitHub Releases Auto-Updater**: Checks for new releases on launch, notifies you when an update is live, and downloads/installs the updated APK right from the **Updates** tab.
- **One-Time Smart Permissions**: Requests required permissions once on first setup and stops asking once granted.
- **Notification Controls & Quick Settings Tile**: Show or hide the notification toggle directly from the home screen, start/stop from the notification bar, or toggle via Android's Quick Settings tile.
- **Built-in Encrypted DNS (DoH) & QUIC Control**: Automatically intercepts UDP/53 queries and resolves them via IP-SAN HTTPS DoH (`Cloudflare` by default; `AdGuard`, `Google` and `Quad9` optional; never falls back to unencrypted DNS) with an in-memory TTL cache.
- **Real-Icon App Selector**: Loads real installed app icons with *All Apps*, *Selected Only* (one-tap *Discord & Browsers* preset), or *Exclude* modes.
- **Automatic Brand Detection**: Detects Samsung OneUI & Xiaomi HyperOS/MIUI automatically, or lets you pick your device brand manually for tailored background battery protection.

---

## Installation & Google Play Protect

1. Download `OnyxDPI-vX.Y.Z-universal.apk` from [GitHub Releases](https://github.com/OxelDev/OnyxDPI/releases/latest) (~2.5 MB).
2. Open the APK to install.

> **Why might Google Play Protect show a warning?**
> Because OnyxDPI is open-source and distributed free via GitHub rather than the Play Store, Android may display an *"Unrecognized app / Unsafe app blocked"* prompt during sideloading. OnyxDPI uses scoped `<queries>` instead of broad `QUERY_ALL_PACKAGES`, requests no root access, and collects zero telemetry. The `REQUEST_INSTALL_PACKAGES` and `UPDATE_PACKAGES_WITHOUT_USER_ACTION` permissions are only used to install the app's own updates, and can trigger this warning. Tap **More details → Install anyway**, or build your own APK directly from source below.

---

## Build from Source

```bash
./gradlew testDebugUnitTest assembleRelease
```

Requirements: **JDK 17+**, **Android SDK** (`compileSdk 37`, `minSdk 26`, NDK `28.x`). Without the `ONYX_KEYSTORE_*` signing variables, `assembleRelease` produces an unsigned APK; use `assembleDebug` to try the app.

---

## Open-Source Components

- **[ByeDPI (ciadpi)](https://github.com/hufrea/byedpi)** — MIT License
- **[hev-socks5-tunnel](https://github.com/heiher/hev-socks5-tunnel)** (`hev-task-system`, `libyaml`) — MIT License
- **lwIP** — BSD License

---

## License

OnyxDPI is released under the [MIT License](LICENSE). The components above keep their own licenses.

<div align="center">

<img src="assets/onyxdpi-icon.png" alt="OnyxDPI Logo" width="96" height="96" />

# ONYX DPI

**Bypass DPI Local, Ligero y Sin Servidor para Android 8.0 / 9.0+**

[**Türkçe**](README.md) · [**English**](README.en.md) · [**Español**](README.es.md)

<br />

![Android](https://img.shields.io/badge/Android-8.0%20%2F%209.0%2B%20(API%2026--37)-10B981?style=flat-square&logo=android&logoColor=white)
![Release](https://img.shields.io/github/v/release/OxelDev/OnyxDPI?style=flat-square&color=10B981&label=%C3%9Altima%20Versi%C3%B3n)
![Size](https://img.shields.io/badge/APK-2.5%20MB-18181B?style=flat-square)
![Languages](https://img.shields.io/badge/Idiomas-10%20%2B%20Auto-18181B?style=flat-square)
![Theme](https://img.shields.io/badge/Tema-Oscuro%20OLED%20%7C%20Claro-18181B?style=flat-square)
![Root](https://img.shields.io/badge/Root-No%20Requiere-10B981?style=flat-square)

<br />

**[Descargar Último APK (GitHub Releases)](https://github.com/OxelDev/OnyxDPI/releases/latest)**

<br />

![OnyxDPI Demo](assets/onyxdpi-demo.gif)

</div>

---

## ¿Por qué OnyxDPI?

Las VPN tradicionales envían todo tu tráfico a servidores externos, reduciendo tu velocidad y aumentando el ping y el consumo de datos móviles. **OnyxDPI no utiliza ningún servidor VPN externo.**

Aprovecha la interfaz local `VpnService` (TUN) de Android únicamente dentro del teléfono para aplicar técnicas DPI nativas en C (`ByeDPI` + `lwIP`) solo al primer paquete de conexión, manteniendo todo tu tráfico directamente sobre tu propia red Wi-Fi o 4.5G/5G:

- **Sin pérdida de velocidad, sin ping extra y sin consumo adicional de datos móviles.**
- **Amplia compatibilidad con Android** — Compatible desde **Android 8.0 / 9.0 (Pie) hasta Android 17** (API 26–37), con alineación de página de 16 KB y soporte nativo universal (`arm64-v8a`, `armeabi-v7a`, `x86_64`).
- **Mínimo uso de RAM, CPU y batería** — 0% de animación GPU en reposo, comprobación en segundo plano que no despierta el teléfono, límites estrictos de memoria (`max-session-count: 512`) y caché LRU para iconos.
- **No requiere Root** — Funciona en Samsung OneUI, Xiaomi HyperOS/MIUI y cualquier dispositivo Android moderno.

---

## Capturas de Pantalla

<div align="center">

![Capturas de OnyxDPI](assets/onyxdpi-screens.png)

</div>

---

## Características Principales

- **Tema Oscuro OLED y Tema Claro**: Se adapta automáticamente al tema de tu teléfono o se cambia al instante en Ajustes (*Sistema / Oscuro / Claro*).
- **10 Idiomas + Detección Automática**: Detecta el idioma del teléfono y permite cambiar manualmente entre *Español, English, Türkçe, Deutsch, Français, Русский, العربية, Português, Italiano y Azərbaycanca*.
- **Barra de Navegación Flotante Moderna**: Acceso cómodo con una sola mano a *Conexión*, *Apps*, *Actualizar* y *Ajustes*.
- **Actualizador Automático desde GitHub Releases**: Comprueba nuevas versiones al abrir la app, envía notificación y permite descargar e instalar el APK desde la pestaña **Actualizar**.
- **Permisos Iniciales Sin Molestias**: Solicita los permisos necesarios una sola vez al inicio y deja de preguntar al concederlos.
- **DNS Cifrado (DoH) Integrado y Control QUIC**: Intercepta automáticamente las consultas UDP/53 mediante DoH cifrado por IP-SAN (`Cloudflare` por defecto; `AdGuard`, `Google` y `Quad9` opcionales; nunca usa DNS sin cifrar) con caché TTL en memoria.
- **Selector de Apps con Iconos Reales**: Muestra los iconos reales de tus aplicaciones con modos *Todas*, *Solo Elegidas* (botón rápido *Discord y Navegadores*) o *Excluir*.
- **Detección Automática de Marca**: Reconoce Samsung y Xiaomi automáticamente, o muestra un selector rápido para otras marcas Android.

---

## Instalación y Aviso de Google Play Protect

1. Descarga `OnyxDPI-vX.Y.Z-universal.apk` desde [GitHub Releases](https://github.com/OxelDev/OnyxDPI/releases/latest) (~2.5 MB).
2. Abre el archivo APK e instálalo.

> **¿Por qué puede aparecer un aviso de Google Play Protect?**
> Al ser una aplicación de código abierto distribuida gratis en GitHub fuera de Play Store, Android puede mostrar *"Aplicación no reconocida"*. OnyxDPI utiliza consultas acotadas (`<queries>`) en lugar de `QUERY_ALL_PACKAGES`, no requiere root y no recopila datos. Los permisos `REQUEST_INSTALL_PACKAGES` y `UPDATE_PACKAGES_WITHOUT_USER_ACTION` solo se usan para instalar las actualizaciones de la propia app y pueden provocar este aviso. Pulsa **Más detalles → Instalar de todas formas**, o compila el APK directamente desde el código fuente.

---

## Compilar desde el Código Fuente

```bash
./gradlew testDebugUnitTest assembleRelease
```

Requisitos: **JDK 17+**, **Android SDK** (`compileSdk 37`, `minSdk 26`, NDK `28.x`). Sin las variables de firma `ONYX_KEYSTORE_*`, `assembleRelease` genera un APK sin firmar; usa `assembleDebug` para probar la app.

---

## Componentes de Código Abierto

- **[ByeDPI (ciadpi)](https://github.com/hufrea/byedpi)** — Licencia MIT
- **[hev-socks5-tunnel](https://github.com/heiher/hev-socks5-tunnel)** (`hev-task-system`, `libyaml`) — Licencia MIT
- **lwIP** — Licencia BSD

---

## Licencia

OnyxDPI se publica bajo la [Licencia MIT](LICENSE). Los componentes anteriores conservan sus propias licencias.

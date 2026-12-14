<div align="center">
  <h1>🛡️ WireGuard for Android · Expressive UI</h1>

  <p align="center">
    <a href="https://github.com/azagramac/wireguard-android-new-ui/releases/latest">
      <img src="https://img.shields.io/github/v/release/azagramac/wireguard-android-new-ui?sort=semver&style=for-the-badge&logo=github&label=Release&color=167C80" alt="Latest GitHub Release" />
    </a>
    <a href="https://github.com/azagramac/wireguard-android-new-ui/actions/workflows/release.yml">
      <img src="https://img.shields.io/github/actions/workflow/status/azagramac/wireguard-android-new-ui/release.yml?style=for-the-badge&logo=githubactions&logoColor=white&label=Release%20CI" alt="Release CI Status" />
    </a>
    <a href="https://github.com/azagramac/wireguard-android-new-ui/releases">
      <img src="https://img.shields.io/github/downloads/azagramac/wireguard-android-new-ui/total?style=for-the-badge&logo=android&logoColor=white&label=Downloads&color=2E7D32" alt="GitHub Downloads" />
    </a>
    <img src="https://img.shields.io/badge/Android%20%26%20TV-7.0%2B%20(API%2024--37)-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android & Android TV 7.0+ (API 24-37)" />
    <img src="https://img.shields.io/badge/ABI-Universal-0091BD?style=for-the-badge&logo=arm&logoColor=white" alt="Universal ABI" />
    <img src="https://img.shields.io/badge/UI-Compose%20%2B%20M3%20Expressive%201.5-6750A4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose + Material 3 Expressive 1.5.0" />
    <a href="COPYING">
      <img src="https://img.shields.io/badge/License-Apache--2.0-88171A?style=for-the-badge" alt="License Apache-2.0" />
    </a>
  </p>

  <p align="center">
    <a href="https://www.paypal.com/paypalme/AzagraMac">
      <img src="https://img.shields.io/badge/Donate-PayPal-00457C?style=for-the-badge&logo=paypal&logoColor=white" alt="Donate with PayPal" />
    </a>
  </p>

  <p align="center">
    A modern <b>Jetpack Compose</b> &amp; <b>Material 3 Expressive (<code>1.5.0</code>)</b> redesign of the official <a href="https://git.zx2c4.com/wireguard-android"><b>wireguard-android</b></a> client for <b>Mobile</b> and <b>Android TV</b>.<br>
    Keeps the untouched, battle-tested <code>:tunnel</code> core (<code>wireguard-go</code> userspace + <code>wg-quick</code> kernel backend) with live sparkline telemetry, AMOLED pitch-black theming, 10-foot D-Pad navigation, and smart network auto-connect.<br>
    Maintained by <a href="https://github.com/azagramac"><b>@azagramac</b></a> · Based on <code>wireguard-android 1.0.20260315</code>.
  </p>
</div>

---

## ✨ Highlights

### 🎨 Material 3 Expressive & AMOLED Interface (Mobile)
- **Material 3 Expressive (`1.5.0`) + Compose (`BOM 2026.12.00`):** Built with `MaterialExpressiveTheme`, `MotionScheme.expressive()`, generous expressive corner shapes (`20 / 28 / 36 dp`), and tabular numerals (`tnum`) so speeds, byte counters, IPs, and timers never jitter as they update.
- **Dynamic Material You & Pitch-Black AMOLED:** Uses system wallpaper dynamic colors on Android 12+ (with a curated `#167C80` teal fallback scheme) and an **AMOLED pure black (`#000000`)** mode with subtle primary-tinted surface containers.
- **Hero Connection Card & Floating Pill Navigation:** Toggle your primary tunnel from an expressive top hero card, filter tunnels instantaneously, long-press for multi-select deletion (*Select all* + confirmation), and navigate seamlessly via a floating bottom pill bar + quick-add FAB.

### 📺 Native 10-Foot Android TV Dashboard
- **Dedicated `LEANBACK_LAUNCHER` Experience:** Landscape overscan-safe layout (`48 dp × 27 dp`) tailored for TV remotes—no touch cursor required.
- **Ergonomic D-Pad Focus:** Crisp `3 dp` primary focus rings with smooth `1.03×` scale transitions, single-stop tunnel rows, an auto-switching `NavRail` (*Tunnels*, *Live status*, *Settings*) with `focusRestorer()`, and an expanded full-panel live telemetry view.
- **TV File-Picker Stub Detection:** Automatically detects stubbed Android TV `DocumentsUI` packages and falls back to the built-in TV tunnel manager when importing `.conf` / `.zip` files.

### 📈 Zero-Jank Real-Time Telemetry
- **Draw-Phase Cubic-Spline Sparklines:** Live download and upload `Mbps` graphs (60-sample circular history) read state directly inside the `Canvas` draw lambda—each 1-second tick invalidates only leaf metrics and the canvas without recomposing the screen tree.
- **Lifecycle-Aware Polling:** Handshake age, session uptime, RX/TX byte totals, and parallel IPv4/IPv6 ICMP endpoint latency badges (`ping` / `ping6` with hard OS-level process timeouts) pause automatically via `SharingStarted.WhileSubscribed(5000)` when the UI leaves the foreground.

### ⚡ Smart Auto-Connect & Full Upstream Feature Parity
- **Untouched `:tunnel` Engine:** 100% unmodified native `libwg-go.so` (Go `1.24.3`), `libwg.so`, and `libwg-quick.so` C/Go code—opportunistically uses the Linux kernel WireGuard module on rooted devices and falls back cleanly to non-root `VpnService`.
- **Network Auto-Connect Rules:** Optional automatic VPN activation on untrusted Wi-Fi networks (with configurable trusted SSID list) and/or mobile data transitions, debounced so it never fights manual toggles.
- **Complete Workflow Parity:**
  - Import from `.conf` files, `.zip` archives, camera QR codes, or **QR code images/screenshots** from storage.
  - Biometric / device-credential prompt (`BiometricPrompt`) protecting private key inspection and `.zip` tunnel exports.
  - Per-tunnel split tunneling (*Exclude / Include applications*), Quick Settings Tile, system Kill Switch (*Always-on VPN*) shortcut, live log viewer, and Tasker/automation intents (`SET_TUNNEL_UP` / `SET_TUNNEL_DOWN`).

### 🔒 Privacy & Distribution Hygiene
- **Zero External Lookups or Trackers:** No analytics, no ads, and no external *"what is my IP"* probes (displays the configured peer endpoint directly to prevent privacy leaks).
- **GitHub-Clean Release Builds:** Upstream's `download.wireguard.com` self-updater and `REQUEST_INSTALL_PACKAGES` permission are disabled by default (`wireguardSelfUpdater=false`) so signed GitHub builds never poll upstream servers or attempt incompatible signature overwrites.

---

## 📋 Compatibility & Requirements

| Requirement | Supported Specification |
| --- | --- |
| **Android & Android TV** | **Android 7.0+** (`minSdk = 24`, `compileSdk = 37.1`) |
| **CPU Architectures (ABI)** | **Universal** (`arm64-v8a`, `armeabi-v7a`, `x86_64`, `x86`) |
| **VPN Backends** | Non-root Userspace (`wireguard-go` `VpnService`) & Root Kernel (`wg-quick`) |
| **Locales** | Multilingual upstream translations + English & Spanish Compose UI |

---

## 📥 Download & Installation

- **GitHub Releases (Signed Universal APK + `.sha256`):** Download the latest release from [**GitHub Releases**](https://github.com/azagramac/wireguard-android-new-ui/releases/latest).
- **Automatic Updates via [Obtainium](https://github.com/ImranR98/Obtainium):** Add `https://github.com/azagramac/wireguard-android-new-ui` in Obtainium to track and install signed GitHub Releases automatically.
- **Android TV via ADB:**
  ```bash
  adb connect <TV_IP>:5555
  adb -s <TV_IP>:5555 install -r wireguard-v1.0.20260315-universal-release.apk
  ```

> [!IMPORTANT]
> **Migrating from Official WireGuard (`com.wireguard.android`):**  
> Because this APK uses the `com.wireguard.android` package ID (for seamless compatibility with automation intents and VPN profiles) but is signed with this repository's release key, **export your tunnels (`.zip`) first** and uninstall the Play Store build before installing. *(To install both side-by-side from source, change `wireguardPackageName` in [`gradle.properties`](gradle.properties)).*

---

## 🔨 Building from Source

### Prerequisites
- **Linux or macOS** host (`make`, `flock`, `curl`, `tar`, `patch`, and a host C/C++ compiler `cc` for `elf-cleaner`; Go `1.24.3` is fetched and verified automatically by `:tunnel`).
- **JDK 21** (Java 17+ target compatibility).
- **Android SDK `37.1`**, **Build-Tools `37.0.0`**, **NDK `28.2.13676358` (r28c)**, and **CMake `3.22.1`**.

### Clone & Compile
```bash
git clone --recurse-submodules https://github.com/azagramac/wireguard-android-new-ui.git
cd wireguard-android-new-ui

# Debug APK (ui/build/outputs/apk/debug/WireGuard-debug.apk)
./gradlew :ui:assembleDebug

# Release APK (signed if keystore.properties is present, unsigned otherwise)
./gradlew :ui:assembleRelease
```

### Release Signing (`keystore.properties`)
To build a signed release locally, create an untracked `keystore.properties` file in the repository root:
```properties
storeFile=/path/to/release.jks
storePassword=your_store_password
keyAlias=your_key_alias
keyPassword=your_key_password
```

### GitHub Actions CI/CD
[`.github/workflows/release.yml`](.github/workflows/release.yml) runs `:tunnel` unit tests, Android Lint (with a Markdown report in `GITHUB_STEP_SUMMARY`), builds and verifies the signed universal APK (`apksigner` + `aapt2`), publishes to **GitHub Releases** (stable on `v*` tags, `-testing.N` on pre-releases), and optionally delivers the APK to **Telegram** using repository secrets:
- Required: `KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_PASSWORD` *(and optional `KEY_ALIAS`, auto-detected if omitted)*.
- Optional: `TELEGRAM_BOT_TOKEN`, `TELEGRAM_CHAT_ID`.

For full architectural details of the Compose refactor, see [`REDISENO_UI.md`](REDISENO_UI.md).

---

## 🙏 Credits & License

- **Upstream Engine & Core App:** [WireGuard for Android](https://git.zx2c4.com/wireguard-android) — Copyright © 2017–2025 WireGuard LLC. All Rights Reserved.
- **Compose & Material 3 Expressive UI Refactor:** Maintained by [@azagramac](https://github.com/azagramac).
- Licensed under the [**Apache License, Version 2.0**](COPYING). *"WireGuard" and the "WireGuard" logo are registered trademarks of Jason A. Donenfeld.*

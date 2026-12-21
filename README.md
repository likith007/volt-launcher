<div align="center">

  <h1>VOLT Launcher</h1>
  <p><strong>Automotive Android Head-Unit Launcher for Allwinner K2501</strong></p>
</div>

<div align="center">

  <!-- Tech Stack Badges -->
  <a href="https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white">
    <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white">
  </a>
  <a href="https://img.shields.io/badge/Allwinner_K2501-0288D1?style=for-the-badge">
    <img alt="Allwinner K2501" src="https://img.shields.io/badge/Allwinner_K2501-0288D1?style=for-the-badge">
  </a>
  <a href="https://img.shields.io/badge/Native_Views-3DDC84?style=flat-square&logo=android&logoColor=black">
    <img alt="Native Views" src="https://img.shields.io/badge/Native_Views-3DDC84?style=flat-square&logo=android&logoColor=black">
  </a>
  <a href="https://img.shields.io/badge/Android-3DDC84?style=for-the-badge&logo=android&logoColor=black">
    <img alt="Android" src="https://img.shields.io/badge/Android-3DDC84?style=for-the-badge&logo=android&logoColor=black">
  </a>

</div>

<!-- Overview -->
## Overview

**VOLT Launcher** is a premium automotive Android head-unit launcher engineered specifically for Allwinner K2501 embedded head units (Android 10, 32-bit, 1024 × 600 landscape). Built with Kotlin and high-performance native Android Views, it provides a Midnight EV design system with seven named themes plus custom accent, real media-session control, GPS status, and navigation handoff.

### Key Features

- **Midnight EV Design System**: Dark-themed cockpit interface optimized for automotive environments
- **Seven Named Themes**: Pre-configured color schemes with custom accent support
- **Real Media-Session Control**: Proper Android media notification and session management
- **GPS Status Display**: Real-time GPS location and satellite signal quality
- **Navigation Handoff**: Seamless navigation app integration and handoff
- **Application Drawer**: Full-featured app launcher with search and organization
- **Custom Canvas Components**: Performance-critical UI drawn with native Views

## Tech Stack & Architecture

- **Language**: Kotlin
- **UI**: Native Android Views (XML layouts + custom Canvas components)
- **Platform**: Allwinner K2501 head unit (Android 10, API 29, armeabi-v7a)
- **Build System**: Gradle with Android Gradle Plugin
- **Architecture**: Model-View-ViewModel with native Android components

## Build & Installation

```bash
# Clone the repository
git clone https://github.com/likith007/volt-launcher.git

# Build the debug APK
cd volt-launcher
./gradlew assembleDebug

# Install on device
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Portfolio & Author Footer

<div align="center">

  <a href="https://github.com/likith007">
    <img src="https://img.shields.io/badge/Portfolio-likith007-0D1117?style=for-the-badge&logo=github&logoColor=white" alt="Portfolio"/>
  </a>
  <a href="https://likith007.github.io/volt-launcher">
    <img src="https://img.shields.io/Website-https://likith007.github.io/volt-launcher-087F5B?style=for-the-badge&logo=google-chrome&logoColor=58A6FF" alt="Website"/>
  </a>

</div>


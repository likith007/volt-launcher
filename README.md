# VOLT

**A premium automotive Android launcher for the Allwinner K2501 head unit (Android 10, API 29, armeabi-v7a).**

VOLT is a native-Views cockpit launcher with a midnight EV design system, real media-session
control, genuine connectivity and GPS status, navigation handoff, application drawer,
theme studio, driving modes, screensaver, optional ELM327 OBD-II diagnostics, and local-only
crash diagnostics.

> Status: under active development. Build and test evidence is recorded in
> [`docs/STATUS.md`](docs/STATUS.md) and updated with each release.

## Highlights

- 1024 × 600 landscape cockpit with left/right-hand-drive navigation rail.
- Seven themes plus custom accent, manual/automatic day-night, live preview.
- Media centre built on `MediaSessionManager` with honest permission diagnostics.
- Application drawer with search, sort, favourites, recents, pin/hide.
- GPS speed, heading and trip distance — always labelled GPS, never CAN.
- Connectivity centre using real framework state (Wi-Fi, Bluetooth audio, network, GPS).
- Navigation handoff to installed map applications.
- Driving modes, VOLT Focus, and a safe in-app screensaver.
- JSON backup/restore with schema validation.
- Optional Bluetooth ELM327 OBD-II reader: supported-PID detection, read-only DTCs.
- No root, no firmware changes, no fabricated telemetry.

## Build

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
./gradlew :app:assembleRelease
```

Requires JDK 17+, Android SDK with platform 37.1, and build-tools 36. On Termux/arm64,
set `android.aapt2FromMavenOverride` to a native aarch64 `aapt2`. See
[`BUILD_GUIDE.md`](BUILD_GUIDE.md).

## Install

Install the signed APK, then choose **VOLT** as the HOME application. Keep the stock
launcher installed. See [`INSTALL_AND_ROLLBACK.md`](INSTALL_AND_ROLLBACK.md).

## Safety and privacy

VOLT never intercepts the reverse camera, calls, projection, or system dialogs. It does not
upload telemetry. Crash logs stay local until the user exports them. Optional permissions
are requested only when the related feature is used.

## License

MIT — see [LICENSE](LICENSE).

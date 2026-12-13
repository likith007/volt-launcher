# VOLT

**A premium automotive Android launcher for the Allwinner K2501 head unit.**
Android 10 (API 29) · 1024 × 600 landscape · armeabi-v7a · `com.volt.launcher`

VOLT is a native-Views cockpit launcher built with Kotlin, XML layouts and custom Canvas
components. It provides a Midnight EV design system, seven named themes plus a custom
accent, real media-session control, genuine connectivity and GPS status, navigation
handoff, an application drawer, driving modes, Focus, a safe in-app screensaver, settings,
local backup/restore, and optional read-only ELM327 OBD-II diagnostics.

> **Status:** v1.1.0 is build- and test-verified on the build host and partially
> device-verified on one physical Allwinner K2501 (2026-12-13). Installation, launch, all six
> screens, Back, dock/widget persistence, notification/location states, theme contrast and
> reboot persistence passed. HOME takeover is pinned to the stock launcher by that firmware;
> real media, outdoor GPS, weather, map handoff, OBD data and the reverse/call/projection
> priority checks remain unverified. Every claim in these documents is tagged with its
> evidence level. See [`docs/STATUS.md`](docs/STATUS.md),
> [`docs/K2501_HARDWARE_FINDINGS.md`](docs/K2501_HARDWARE_FINDINGS.md) and
> [`docs/AUDIT.md`](docs/AUDIT.md).

## Highlights

- 1024 × 600 landscape cockpit with a left/right-hand-drive navigation rail.
- Seven named themes plus a custom accent, automatic day/night, live recolouring, and a
  WCAG contrast check for accessibility.
- Media centre built on `MediaSessionManager` with honest permission diagnostics and a
  preferred-player preference for multi-session setups.
- Application drawer with search, three sort modes, favourites, recents, pin and hide.
- GPS speed, heading and trip distance — always labelled GPS, never CAN; stale values are
  hidden rather than shown as live.
- Connectivity centre using real framework state (Wi-Fi, Bluetooth audio, network, GPS).
- Navigation handoff via a `geo:` intent to a user-selected map application.
- Driving modes (Park, Drive, Night, Passenger, Minimal), VOLT Focus and a screensaver.
- Dashboard customisation: widget order, card order and dock shortcuts.
- JSON backup/restore with schema validation; crash logs stay local until exported.
- Optional Bluetooth ELM327 OBD-II reader: supported-PID detection, read-only DTCs and
  bounded automatic reconnect.
- No root, no firmware changes, no fabricated telemetry, no analytics.

## Quick start

```bash
./gradlew :app:assembleDebug          # debug APK
./gradlew :app:testDebugUnitTest      # 70 JVM unit tests
./gradlew :app:lintDebug              # Android lint
./gradlew :app:assembleRelease        # signed release APK
```

Requires JDK 17+, Android SDK platform 37.1 and build-tools 36. On Termux/aarch64, set
`android.aapt2FromMavenOverride` to a native aarch64 `aapt2`. Full details are in
[`BUILD_GUIDE.md`](BUILD_GUIDE.md).

Install the signed APK and choose **VOLT** as the HOME application. Keep the stock launcher
installed. Some K2501 firmware (including the tested unit) still opens the stock launcher on
Home even when VOLT is selected; launch VOLT from the app list in that case. See
[`INSTALLATION.md`](INSTALLATION.md) and [`ROLLBACK.md`](ROLLBACK.md).

## Documentation

| Document | Purpose |
| --- | --- |
| [ARCHITECTURE.md](ARCHITECTURE.md) | Packages, state flow, threading, integrations |
| [DESIGN_SYSTEM.md](DESIGN_SYSTEM.md) | Midnight EV tokens, themes, components, RHD |
| [K2501_INTEGRATION.md](K2501_INTEGRATION.md) | Evidence-gated vendor integration policy |
| [HARDWARE_COMPATIBILITY.md](HARDWARE_COMPATIBILITY.md) | Device profile and known limits |
| [BUILD_GUIDE.md](BUILD_GUIDE.md) | Toolchain, commands, signing, troubleshooting |
| [INSTALLATION.md](INSTALLATION.md) | Install, HOME selection, first-run setup |
| [ROLLBACK.md](ROLLBACK.md) | Return to the stock launcher safely |
| [INSTALL_AND_ROLLBACK.md](INSTALL_AND_ROLLBACK.md) | One-page install/rollback sheet |
| [TEST_PLAN.md](TEST_PLAN.md) | Automated and on-device test matrix |
| [SECURITY.md](SECURITY.md) | Permissions, network use, data handling, signing |
| [CHANGELOG.md](CHANGELOG.md) | Release history |
| [docs/STATUS.md](docs/STATUS.md) | Current verified build evidence |
| [docs/AUDIT.md](docs/AUDIT.md) | Requirement-by-requirement audit |
| [docs/MASTER_AUDIT.md](docs/MASTER_AUDIT.md) | Consolidated v1.1.0 requirements audit |
| [docs/K2501_HARDWARE_FINDINGS.md](docs/K2501_HARDWARE_FINDINGS.md) | Device evidence log; vendor signals remain unverified |
| [docs/CHECKLIST.md](docs/CHECKLIST.md) | Implementation and verification checklist |
| [docs/IMPLEMENTATION_PLAN.md](docs/IMPLEMENTATION_PLAN.md) | Milestones and remaining work |
| [docs/COMPLETION_REPORT.md](docs/COMPLETION_REPORT.md) | Honest completion report |

## Safety and privacy

VOLT is a normal launcher activity. It does not intercept the reverse camera, phone calls,
screen projection, or system dialogs. It never changes firmware, partitions, or system
properties. Optional permissions are requested only when the related feature is used.
Weather uses Open-Meteo over HTTPS. Settings, trip data and cached weather stay on the
device. No analytics or telemetry are uploaded.

## License

MIT — see [LICENSE](LICENSE).

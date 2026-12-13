# Requirements Audit

This is a requirement-by-requirement audit of VOLT v1.1.0 against the stated goals. It
records what is implemented, what is verified by command output, and what remains unverified.

## Status legend

| Tag | Meaning |
| --- | --- |
| **Verified** | Reproduced by an automated command on the build host or by a recorded observation on the K2501 |
| **Designed** | Implemented and reviewed in source; not exercised on the target device |
| **Partial** | Implemented with a documented limitation, or only part of the path was exercised |
| **Blocked** | Depends on firmware or hardware that prevented the test |
| **Unsupported** | Deliberately not implemented, with a stated reason |
| **Not done** | Required work that has not been completed |

## 1. Product and platform

| Requirement | Status | Evidence / notes |
| --- | --- | --- |
| Buildable Android launcher | **Verified** | `assembleDebug` and `assembleRelease` pass |
| Tested app | **Partial** | 70 JVM tests pass; install, launch, screens and customisation exercised on one K2501; no instrumentation tests |
| Installable APK | **Verified** | Signed APK installed on a K2501 with `adb install -r` → `Success` |
| Package `com.volt.launcher` | **Verified** | `aapt dump badging` |
| Kotlin + native Views/XML | **Verified** | 52 Kotlin files, 12 XML layouts; no Compose/Flutter/RN |
| ViewBinding enabled | **Verified** | `buildFeatures { viewBinding = true }` |
| Custom Canvas UI | **Verified** | `ClockView`, `SpeedGaugeView`, `CompassView` |
| MVVM / repository structure | **Verified** | `AppContainer` repositories + screen classes |
| Coroutines / StateFlow | **Verified** | Repositories expose `StateFlow`; `appScope` in `MainActivity` |
| No WebView / JS core UI | **Verified** | Code search finds no WebView or JavaScript |
| minSdk / targetSdk 29 | **Verified** | `aapt` reports 29 / 29 |
| compileSdk 37, minor 1 | **Verified** | `compileSdk = 37`, `compileSdkMinor = 1` |
| armeabi-v7a only | **Verified** | `abiFilters += "armeabi-v7a"`; no `lib/` entries |
| No ARM64-only native deps | **Verified** | No native libraries or NDK dependencies |
| Android 10 target | **Verified** | API 29 configuration |

## 2. Design system and themes

| Requirement | Status | Evidence / notes |
| --- | --- | --- |
| Premium “Midnight EV” design | **Designed; partial device check** | Screens rendered at 1024 × 600; full visual review not completed |
| Seven named themes | **Verified in code; partial device check** | `ThemeId` catalogue and palette; contrast preview checked, all themes not visually cycled |
| Custom accent | **Designed** | `ThemeId.CUSTOM` with user-picked accent; resolver tested |
| RHD and LHD layouts | **Designed** | Rail/panel re-attachment in `applyRhdLayout()` |
| Quick strip | **Designed** | `QuickStripView` with clock, status, Focus, mode, screensaver, brightness, settings |
| Mini bar | **Designed** | `MiniBarView` with transport and shortcuts |
| Console-style dashboard | **Designed; partial device check** | Dashboard rendered at 1024 × 600; every card not individually exercised |
| Apps drawer | **Verified on device** | “31 installed”, search field and A–Z list rendered |
| Media UI | **Designed; permission states checked** | Session metadata/transport not exercised because no session was exposed |
| Navigation handoff | **Designed** | Preferred map + `geo:` intent; unit tests cover voice parsing |
| Connectivity centre | **Verified on device** | Wi-Fi, Bluetooth, GPS provider and internet state displayed from framework APIs |
| GPS gauge / compass / trip | **Designed; partial device check** | No-fix state shown honestly; real fix not available indoors |
| Driving modes | **Designed** | Park, Drive, Night, Passenger, Minimal |
| Focus mode | **Designed** | Hides information panel; media and controls remain |
| Screensaver | **Designed** | In-app clock/media overlay, drift, tap to dismiss, Reduce Motion |
| Settings | **Verified on device** | Appearance, layout, widgets, permissions, weather, OBD, backup, diagnostics rendered |
| Dashboard customisation | **Verified on device** | Widget order survived force-stop/relaunch; dock editor capped and persisted |
| Theme contrast check | **Verified on device** | Preview reported 18.1:1, 9.4:1 and 5.7:1 ratios |
| Preferred media player | **Designed** | Setting + deterministic `MediaSelectionPolicy` (unit-tested); two-session device test blocked |
| Backup / restore | **Verified in code** | `BackupCodec` tests: export, schema, rejection, mock stripping |

## 3. Data integrity

| Requirement | Status | Evidence / notes |
| --- | --- | --- |
| No fabricated telemetry | **Verified** | Unsupported signals return `Signal.Unavailable`; gauge draws `--` |
| GPS labelled honestly | **Verified in code** | UI labels “GPS SPEED”; no CAN/ECU claim |
| Stale GPS data hidden | **Verified in code** | `GpsFreshness` tests; >15 s fix or >40 m accuracy drops speed/heading |
| Stale media artwork cleared | **Verified in code** | Artwork reset on track/session change; ≤256 px decode |
| Stale OBD values hidden | **Verified in code** | `ObdConnectionPolicy.isValueFresh`; 12 s max age |
| No fake switches | **Verified** | Brightness opens real system settings; unsupported OBD/actions report errors |
| Missing permissions explained | **Designed** | Explicit permission states in media/GPS/OBD UI |
| Cached/offline weather labelled | **Verified in code** | `isCached` / stale state |
| OBD read-only DTCs | **Verified in code** | Only `03`; no clear-codes command |
| Debug mock isolation | **Verified** | Mock provider only when `BuildConfig.DEBUG && mockTelemetry`; stripped from backups |
| Real K2501 signals | **Unsupported** | No verified public interface; see K2501 policy |

Residual note: a debug build can display mock telemetry if a developer enables the debug-only
toggle. Release builds cannot reach that code path, and backups force the flag off. This is
documented rather than hidden.

## 4. Safety and priority preservation

| Requirement | Status | Evidence / notes |
| --- | --- | --- |
| Normal HOME activity, no overlays | **Verified on device** | Installed and launched as a normal activity; no overlay permission |
| Stock launcher preserved | **Verified on device** | Stock launcher still installed; restored as selected HOME app |
| Reverse camera priority preserved | **Designed / device-unverified** | VOLT never reserves or overlays the camera; physical reverse not triggered |
| Calls priority preserved | **Designed / device-unverified** | No telephony interception or audio-focus hijack; no incoming call tested |
| Projection priority preserved | **Designed / device-unverified** | No projection interception; no projection source tested |
| No root / `su` / system writes | **Verified in code** | No `Runtime.exec`, `ProcessBuilder`, `/system`, `setprop` |
| No firmware/partition changes | **Verified in code** | No such code paths |
| No accessibility abuse | **Verified in code** | No `AccessibilityService` |
| Least-privilege permissions | **Verified** | No mic, camera, storage, contacts, SMS, overlay, admin |
| Reverse-camera / call / projection tests | **Not done** | Requires the physical unit |

## 5. Build and release quality

| Requirement | Status | Evidence / notes |
| --- | --- | --- |
| `assembleDebug` | **Verified** | Pass |
| `testDebugUnitTest` | **Verified** | 70 / 70 pass |
| `lintDebug` | **Verified** | 0 errors, 222 warnings |
| `assembleRelease` | **Verified** | Pass |
| Signed release | **Verified** | APK Signature Scheme v2, RSA 4096 |
| APK identity verified | **Verified** | `aapt` package, SDK, label |
| ABI verified | **Verified** | No native libs; `armeabi-v7a` filter configured |
| SHA-256 recorded | **Verified** | Release `52aa0571…`, debug `d1b20924…` in `docs/STATUS.md` |
| Installed on target unit | **Verified** | K2501, 1024 × 600, Android 10; pulled APK byte-identical to release artifact |
| Device UI/screens | **Verified** | All six screens, rail, Back, app drawer and dock/widget controls exercised |
| HOME takeover | **Blocked by firmware** | VOLT selectable, but Home pinned to `com.android.launcher` |
| Release keystore excluded from Git | **Verified** | `keys/` and `keystore.properties` gitignored |
| Versioned release | **Verified** | versionCode 2, versionName 1.1.0 |
| Signing scheme v1/v3 | **Not present** | v2 only; expected AGP behaviour for minSdk 29 |

## 6. Documentation and open source

| Requirement | Status | Evidence / notes |
| --- | --- | --- |
| Public repository | **Verified** | `https://github.com/likith007/volt-launcher` |
| Public source | **Verified** | Full source, layouts, resources and tests |
| MIT license | **Verified** | `LICENSE` |
| Architecture documentation | **Done** | `ARCHITECTURE.md` |
| Design system documentation | **Done** | `DESIGN_SYSTEM.md` |
| K2501 policy | **Done** | `K2501_INTEGRATION.md` |
| Hardware compatibility | **Done** | `HARDWARE_COMPATIBILITY.md` |
| Build guide | **Done** | `BUILD_GUIDE.md` |
| Install / rollback | **Done** | `INSTALLATION.md`, `ROLLBACK.md`, `INSTALL_AND_ROLLBACK.md` |
| Test plan | **Done** | `TEST_PLAN.md` |
| Security | **Done** | `SECURITY.md` |
| Changelog | **Done** | `CHANGELOG.md` |
| Honest completion report | **Done** | `docs/COMPLETION_REPORT.md` |
| Consolidated audit | **Done** | `docs/MASTER_AUDIT.md` |
| K2501 evidence log | **Done** | `docs/K2501_HARDWARE_FINDINGS.md` records the 2026-12-13 session and remaining gaps |
| Device claims disclosed accurately | **Verified** | README, STATUS, findings and test plan separate device-verified from unverified |

## 7. Isolation from other projects

| Requirement | Status | Evidence / notes |
| --- | --- | --- |
| APK-Lab / Duesy untouched | **Verified** | VOLT lives in its own repository; no shared commits, keys or files |
| No reuse of Duesy signing key | **Verified** | Dedicated VOLT keystore generated outside Git |

## 8. Known gaps

1. **Partial physical device testing only.** Install, launch, all six screens, Back, app
   drawer, theme contrast, dock/widget persistence, permission states and reboot persistence
   passed on one K2501. HOME takeover is blocked by that firmware, and reverse camera, calls,
   projection, sleep/wake, media playback, outdoor GPS, weather, map handoff, OBD data and
   long-run stability were not verified.
2. **No instrumentation or UI tests.** All 70 tests are JVM unit tests; the build host has no
   emulator.
3. **Lint warnings.** 222 warnings remain, mostly `HardcodedText`, `UnusedResources` and
   `SetTextI18n`, plus `SmallSp`, `UseKtx` and `DrawAllocation`. Zero errors; reviewed as
   non-blocking for this release.
4. **English-only resources.**
5. **v2-only APK signing.** Fine for Android 10; older platforms are out of scope.
6. **Weather trust.** No certificate pinning; the API is public and unauthenticated.
7. **OBD variability.** Adapter, protocol and vehicle dependent. The paired adapter timed out
   during this session; reconnect bounds are unit-tested but the physical retry path is not.
8. **Vendor HOME pinning.** This K2501 firmware stores/accepts a default home but still
   launches the stock launcher on Home. A firmware override was not attempted.
9. **Customisation is basic.** Widget order uses arrows, not drag-and-drop, by design for a
   moving vehicle. There are no layout presets or per-screen themes.
10. **APK bytes are not reproducible.** SHA-256 identifies this artifact, not a deterministic
    rebuild.

## 9. Verdict

The **software engineering deliverables** — source, build, tests, lint, signed artifact,
documentation and open-source publication — are complete and verified. The **hardware
deliverable** — a validated installation on a K2501 head unit — is **partially** complete:
the core install/UI/customisation path is proven on one unit, but the full safety matrix,
HOME takeover and several real integrations remain unverified. VOLT is accurately described
as a build-verified, partially device-verified release.

# Requirements Audit

This is a requirement-by-requirement audit of VOLT v1.0.0 against the stated goals. It
records what is implemented, what is verified by command output, and what remains unverified.

## Status legend

| Tag | Meaning |
| --- | --- |
| **Verified** | Reproduced by an automated command or test on the build host |
| **Designed** | Implemented and reviewed in source; not exercised on the target device |
| **Partial** | Implemented with a documented limitation |
| **Unsupported** | Deliberately not implemented, with a stated reason |
| **Not done** | Required work that has not been completed |

## 1. Product and platform

| Requirement | Status | Evidence / notes |
| --- | --- | --- |
| Buildable Android launcher | **Verified** | `assembleDebug` and `assembleRelease` pass |
| Tested app | **Partial** | 48 JVM tests pass; no instrumentation or device tests |
| Installable APK | **Partial** | Signed, valid APK; no physical install performed |
| Package `com.volt.launcher` | **Verified** | `aapt dump badging` |
| Kotlin + native Views/XML | **Verified** | 46 Kotlin files, 12 XML layouts; no Compose/Flutter/RN |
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
| Premium “Midnight EV” design | **Designed** | Dark layered palette, Canvas components, dynamic recolouring |
| Seven named themes | **Verified in code** | `ThemeId` + `VoltTheme` catalogue (Midnight EV, Daylight, Night Vision, Electric Cyan, Graphite, Deep Purple, Aurora Green) |
| Custom accent | **Designed** | `ThemeId.CUSTOM` with user-picked accent; resolver tested |
| RHD and LHD layouts | **Designed** | Rail/panel re-attachment in `applyRhdLayout()` |
| Quick strip | **Designed** | `QuickStripView` with clock, status, Focus, mode, screensaver, brightness, settings |
| Mini bar | **Designed** | `MiniBarView` with transport and shortcuts |
| Console-style dashboard | **Designed** | Clock, weather, media, navigation, quick actions, GPS, connectivity, dock |
| Apps drawer | **Designed** | Search, sort, favourites, recents, pin, hide |
| Media UI | **Designed** | Session metadata, artwork, seek, transport |
| Navigation handoff | **Designed** | Preferred map + `geo:` intent; unit tests cover voice parsing |
| Connectivity centre | **Designed** | Wi-Fi, Bluetooth audio, mobile/ethernet, internet, GPS |
| GPS gauge / compass / trip | **Designed** | Canvas gauge/compass, haversine trip math tested |
| Driving modes | **Designed** | Park, Drive, Night, Passenger, Minimal |
| Focus mode | **Designed** | Hides information panel; media and controls remain |
| Screensaver | **Designed** | In-app clock/media overlay, drift, tap to dismiss, Reduce Motion |
| Settings | **Designed** | Appearance, layout, widgets, permissions, weather, OBD, backup, diagnostics |
| Backup / restore | **Verified** | `BackupCodec` tests: export, schema, rejection, mock stripping |

## 3. Data integrity

| Requirement | Status | Evidence / notes |
| --- | --- | --- |
| No fabricated telemetry | **Verified** | Unsupported signals return `Signal.Unavailable`; gauge draws `--` |
| GPS labelled honestly | **Verified in code** | UI labels “GPS SPEED”; no CAN/ECU claim |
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
| Normal HOME activity, no overlays | **Verified in code** | No `SYSTEM_ALERT_WINDOW`, no overlay windows |
| Reverse camera priority preserved | **Designed / device-unverified** | VOLT never reserves or overlays the camera |
| Calls priority preserved | **Designed / device-unverified** | No telephony interception or audio-focus hijack |
| Projection priority preserved | **Designed / device-unverified** | No projection interception |
| No root / `su` / system writes | **Verified in code** | No `Runtime.exec`, `ProcessBuilder`, `/system`, `setprop` |
| No firmware/partition changes | **Verified in code** | No such code paths |
| No accessibility abuse | **Verified in code** | No `AccessibilityService` |
| Least-privilege permissions | **Verified** | No mic, camera, storage, contacts, SMS, overlay, admin |
| Reverse-camera / call / projection tests | **Not done** | Requires the physical unit |

## 5. Build and release quality

| Requirement | Status | Evidence / notes |
| --- | --- | --- |
| `assembleDebug` | **Verified** | Pass |
| `testDebugUnitTest` | **Verified** | 48 / 48 pass |
| `lintDebug` | **Verified** | 0 errors, 220 warnings |
| `assembleRelease` | **Verified** | Pass |
| Signed release | **Verified** | APK Signature Scheme v2, RSA 4096 |
| APK identity verified | **Verified** | `aapt` package, SDK, label |
| ABI verified | **Verified** | No native libs; `armeabi-v7a` filter configured |
| SHA-256 recorded | **Verified** | Release/debug hashes in `docs/STATUS.md` |
| Release keystore excluded from Git | **Verified** | `keys/` and `keystore.properties` gitignored |
| Versioned release | **Verified** | versionCode 1, versionName 1.0.0 |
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
| No hardware testing disclosed | **Verified** | Stated in README, STATUS and every install document |

## 7. Isolation from other projects

| Requirement | Status | Evidence / notes |
| --- | --- | --- |
| APK-Lab / Duesy untouched | **Verified** | VOLT lives in its own repository; no shared commits, keys or files |
| No reuse of Duesy signing key | **Verified** | Dedicated VOLT keystore generated outside Git |

## 8. Known gaps

1. **No physical device testing.** Every runtime claim about HOME role, camera/call/projection
   priority, touch, media, GPS, weather, Bluetooth OBD and stability is unverified.
2. **No instrumentation or UI tests.** All 48 tests are JVM unit tests.
3. **Lint warnings.** 220 warnings remain, mostly `DrawAllocation` in Canvas `onDraw`,
   `ObsoleteSdkInt`, `DiscouragedApi` and version notices. Zero errors; reviewed as
   non-blocking for this release.
4. **English-only resources.**
5. **v2-only APK signing.** Fine for Android 10; older platforms are out of scope.
6. **Weather trust.** No certificate pinning; the API is public and unauthenticated.
7. **OBD variability.** Adapter, protocol and vehicle dependent; no hardware test.
8. **Widget order is stored but not user-reorderable.** No UI claims otherwise.
9. **APK bytes are not reproducible.** SHA-256 identifies this artifact, not a deterministic
   rebuild.

## 9. Verdict

The **software engineering deliverables** — source, build, tests, lint, signed artifact,
documentation and open-source publication — are complete and verified. The **hardware
deliverable** — a validated installation on a K2501 head unit — is **not** complete. VOLT is
accurately described as a build-verified, device-unverified release.

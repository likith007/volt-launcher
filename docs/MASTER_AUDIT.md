# VOLT v1.1.0 — Master Audit

A consolidated, requirement-level audit of the v1.1.0 reliability and customisation release.
It complements [`AUDIT.md`](AUDIT.md) (which follows the v1.0.0 product goals) and is limited
to claims that can be reproduced on the build host or reviewed in public source.

**Verdict:** software deliverables are complete and build-verified; the release is also
**partially device-verified** from a 2026-12-13 session on one K2501. The full safety matrix
and several real integrations remain unverified, and this firmware pins Home to the stock
launcher.

## Evidence levels

| Tag | Meaning |
| --- | --- |
| **Verified** | Reproduced by a command/test on the build host or by a recorded device observation |
| **Designed** | Implemented and reviewed in source; not exercised on the target device |
| **Partial** | Implemented, with only part of the device path exercised |
| **Blocked** | Firmware or hardware prevented the test |
| **Unverified** | Depends on the unit, firmware or a third-party app |
| **Unsupported** | Deliberately not implemented |

## 1. Release requirements

| Requirement | Status | Evidence |
| --- | --- | --- |
| Android 10 launcher, `minSdk`/`targetSdk` 29 | **Verified** | `aapt` reports 29 / 29 |
| `compileSdk` 37 minor 1 | **Verified** | `compileSdk = 37`, `compileSdkMinor = 1` |
| `armeabi-v7a`, no ARM64-only dependencies | **Verified** | ABI filter; 0 `lib/` entries |
| 1024 × 600 landscape target | **Verified on device** | Physical size 1024 × 600, density 160; all six screens rendered |
| Native Kotlin + Views/XML/ViewBinding + Canvas | **Verified** | No Compose, Flutter, RN or WebView in source |
| Existing functionality preserved | **Verified** | v1.0.0 screens and repositories retained |
| Version stable at 1.1.0 | **Verified** | versionName 1.1.0, versionCode 2 on device |
| Signed release APK | **Verified** | APK Signature Scheme v2, certificate unchanged |
| Installed release APK | **Verified** | `adb install -r` → `Success`; pulled APK byte-identical to the release artifact |
| SHA-256 recorded | **Verified** | `docs/STATUS.md` (`52aa0571…` release, `d1b20924…` debug) |
| No APK or signing material committed | **Verified** | `.gitignore`; `git status` clean of artifacts/keys |

## 2. Reliability work

| Requirement | Status | Evidence |
| --- | --- | --- |
| GPS stale speed/heading hidden | **Designed; no-fix path verified** | `GpsFreshness` (5 tests); device showed “Waiting for GPS fix” and `--` |
| GPS UI copy for stale/no-fix states | **Verified on device** | Vehicle/quick strip showed waiting state; no fake speed |
| Media artwork cleared on track/session change | **Designed** | `MediaRepository` resets artwork and cache key; no session available to test |
| Artwork bounded | **Designed** | Decode target 256 × 256 |
| Deterministic session selection | **Verified in code** | `MediaSelectionPolicy` (5 tests) |
| Preferred media player setting | **Designed** | `AppSettings.preferredMediaPlayer`, Settings picker; two-session device test not run |
| OBD explicit lifecycle states | **Designed; initialising state observed** | Selecting the adapter showed “Initialising adapter…”, then a timeout error |
| OBD serialised I/O and watchdog | **Designed** | Mutex + 25 s connect watchdog; timeout observed on device |
| OBD bounded reconnect | **Verified in code** | `ObdConnectionPolicy` (4 tests): max 2, 2 s/4 s |
| OBD stale values hidden | **Verified in code** | `isValueFresh`, 12 s max age |
| OBD auto-reconnect setting | **Designed** | `AppSettings.obdAutoReconnect`, Settings toggle |
| Screensaver lifecycle contained | **Designed** | `ScreensaverController`; stops on `onStop`/`onDestroy` |
| No duplicated screensaver timers | **Designed** | `handler.removeCallbacks` on every transition |

## 3. Customisation and premium UI

| Requirement | Status | Evidence |
| --- | --- | --- |
| Reorder dashboard widgets | **Verified on device** | Arrow controls changed order; survived force-stop/relaunch |
| Reorder navigation/quick-action cards | **Designed** | `DashboardScreen.reorderBottomRow`; not exercised |
| Dock shortcuts editor | **Verified on device** | Preselected five; save 4 and save 5 both reflected in the dock |
| Theme contrast feedback | **Verified on device** | Ratios 18.1:1 / 9.4:1 / 5.7:1 shown, all readable |
| Low-contrast custom accent warning | **Designed** | Toast with measured ratio; not exercised with a failing accent |
| Touch targets for reorder | **Verified on device** | Arrow controls responded on the 1024 × 600 touch panel |
| Honest, non-drag interaction | **Verified on device** | Arrow buttons; no drag-and-drop |

## 4. Tests and static checks

| Check | Result |
| --- | --- |
| `:app:assembleDebug` | Pass |
| `:app:testDebugUnitTest` | 70 tests, 0 failures, 0 skipped |
| `:app:lintDebug` | 0 errors, 222 warnings |
| `:app:assembleRelease` | Pass |
| Instrumentation / UI tests | Not implemented (no emulator) |
| Manual device matrix | **Partial** — one K2501 on 2026-12-13; see evidence below |

New test classes: `DashboardLayoutPolicyTest`, `GpsFreshnessTest`, `MediaSelectionPolicyTest`,
`ObdConnectionPolicyTest`, `ColorContrastTest`. `SettingsCodecTest` extended for the new
fields.

### Device evidence — one K2501, 2026-12-13

| Item | Result |
| --- | --- |
| Identity | K2501, `mercury_demo2`, Android 10 / API 29, `sun50iw9p1`, 1024 × 600 @ 160 dpi |
| Release install | `adb install -r` → `Success`; installed APK byte-identical to `52aa0571…` |
| Launch | MainActivity resumed; no `FATAL EXCEPTION` |
| Screens | Home, Media, Navigate, Apps, Vehicle and Settings rendered; rail and Back worked |
| Notification access | Denied state showed an explicit message; re-enabled successfully |
| Theme contrast | 18.1:1 text, 9.4:1 secondary, 5.7:1 accent |
| Dock editor | Five preselected; saving four removed one; restoring five matched again |
| Widget order | Persisted across force-stop/relaunch; restored afterwards |
| Reboot | App, listener, location mode and selected-home state persisted |
| HOME takeover | **Blocked** — firmware still opened `com.android.launcher` on Home |
| Media / GPS / OBD | Blocked or honest no-data states; no real session, satellite fix or adapter data |

Full command excerpts are in [`K2501_HARDWARE_FINDINGS.md`](K2501_HARDWARE_FINDINGS.md).

## 5. Safety and honesty

| Requirement | Status | Evidence |
| --- | --- | --- |
| No fabricated telemetry | **Verified in code and on device** | Unsupported signals remain `Unavailable`; no-fix GPS showed `--` |
| K2501 CAN/illumination/reverse/ignition | **Unsupported** | No verified public interface; package presence is not a contract |
| No root, firmware, MCU or system-property changes | **Verified** | No such code paths; no override attempted |
| No stock-launcher removal | **Verified on device** | Stock launcher installed; restored as selected HOME app |
| Reverse/call/projection priority | **Designed / device-unverified** | No overlays or interception; physical triggers not tested |
| Least-privilege permissions | **Verified** | No new permissions added in v1.1.0; notification/location granted for testing |
| Analytics / telemetry | **Unsupported** | None present |

## 6. Documentation

| Document | Status |
| --- | --- |
| `README.md`, `ARCHITECTURE.md`, `DESIGN_SYSTEM.md` | Updated |
| `HARDWARE_COMPATIBILITY.md`, `K2501_INTEGRATION.md` | Updated |
| `TEST_PLAN.md`, `SECURITY.md`, `CHANGELOG.md` | Updated |
| `docs/STATUS.md`, `docs/AUDIT.md`, `docs/MASTER_AUDIT.md` | Updated / created |
| `docs/IMPLEMENTATION_PLAN.md`, `docs/COMPLETION_REPORT.md` | Updated |
| `docs/K2501_HARDWARE_FINDINGS.md` | Updated with the 2026-12-13 device session and remaining gaps |
| `docs/CHECKLIST.md` | Updated |

## 7. Outstanding items

1. **Full physical K2501 matrix** — HOME takeover is firmware-blocked; reverse/call/projection,
   sleep/wake, real media, outdoor GPS, weather, map handoff, OBD data and soak tests remain.
2. **Instrumentation/UI tests** — blocked by the absence of an emulator.
3. **Lint warnings** — 222 remain (0 errors); largely localisation and resource cleanup.
4. **Vendor signals** — require reproducible interface evidence and review.

## 8. Verdict

VOLT v1.1.0 is a build-verified, test-verified and honest reliability release, partially
device-verified on one K2501. It is **not** fully device-verified: the safety matrix and
several hardware-dependent paths remain open, and this firmware pins Home to the stock
launcher. The documentation states that distinction explicitly.

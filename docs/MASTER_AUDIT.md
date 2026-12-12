# VOLT v1.1.0 — Master Audit

A consolidated, requirement-level audit of the v1.1.0 reliability and customisation release.
It complements [`AUDIT.md`](AUDIT.md) (which follows the v1.0.0 product goals) and is limited
to claims that can be reproduced on the build host or reviewed in public source.

**Verdict:** software deliverables are complete and build-verified; the physical K2501
installation remains **device-unverified**.

## Evidence levels

| Tag | Meaning |
| --- | --- |
| **Verified** | Reproduced by a command or automated test on the build host |
| **Designed** | Implemented and reviewed in source; not exercised on the target device |
| **Unverified** | Depends on the unit, firmware or a third-party app |
| **Unsupported** | Deliberately not implemented |

## 1. Release requirements

| Requirement | Status | Evidence |
| --- | --- | --- |
| Android 10 launcher, `minSdk`/`targetSdk` 29 | **Verified** | `aapt` reports 29 / 29 |
| `compileSdk` 37 minor 1 | **Verified** | `compileSdk = 37`, `compileSdkMinor = 1` |
| `armeabi-v7a`, no ARM64-only dependencies | **Verified** | ABI filter; 0 `lib/` entries |
| 1024 × 600 landscape target | **Designed** | Fixed landscape shell sized for 600 dp |
| Native Kotlin + Views/XML/ViewBinding + Canvas | **Verified** | No Compose, Flutter, RN or WebView in source |
| Existing functionality preserved | **Verified** | v1.0.0 screens and repositories retained |
| Version stable at 1.1.0 | **Verified** | versionName 1.1.0, versionCode 2 |
| Signed release APK | **Verified** | APK Signature Scheme v2, certificate unchanged |
| SHA-256 recorded | **Verified** | `docs/STATUS.md` |
| No APK or signing material committed | **Verified** | `.gitignore`; `git status` clean of artifacts/keys |

## 2. Reliability work

| Requirement | Status | Evidence |
| --- | --- | --- |
| GPS stale speed/heading hidden | **Designed** | `GpsFreshness` (5 tests); stale timer in `LocationRepository` |
| GPS UI copy for stale/no-fix states | **Designed** | Vehicle, quick strip and info panel updated |
| Media artwork cleared on track/session change | **Designed** | `MediaRepository` resets artwork and cache key |
| Artwork bounded | **Designed** | Decode target 256 × 256 |
| Deterministic session selection | **Verified in code** | `MediaSelectionPolicy` (5 tests) |
| Preferred media player setting | **Designed** | `AppSettings.preferredMediaPlayer`, Settings picker |
| OBD explicit lifecycle states | **Designed** | `ObdStatus` has 7 states incl. INITIALIZING/DISCOVERING_PIDS |
| OBD serialised I/O and watchdog | **Designed** | Mutex + 25 s connect watchdog |
| OBD bounded reconnect | **Verified in code** | `ObdConnectionPolicy` (4 tests): max 2, 2 s/4 s |
| OBD stale values hidden | **Verified in code** | `isValueFresh`, 12 s max age |
| OBD auto-reconnect setting | **Designed** | `AppSettings.obdAutoReconnect`, Settings toggle |
| Screensaver lifecycle contained | **Designed** | `ScreensaverController`; stops on `onStop`/`onDestroy` |
| No duplicated screensaver timers | **Designed** | `handler.removeCallbacks` on every transition |

## 3. Customisation and premium UI

| Requirement | Status | Evidence |
| --- | --- | --- |
| Reorder dashboard widgets | **Designed** | Up/down controls in Settings, persisted `widgetOrder` |
| Reorder navigation/quick-action cards | **Designed** | `DashboardScreen.reorderBottomRow` |
| Dock shortcuts editor | **Designed** | Multi-choice picker, capped at five |
| Theme contrast feedback | **Verified in code** | `ColorContrast` (4 tests), theme preview |
| Low-contrast custom accent warning | **Designed** | Toast with measured ratio |
| Touch targets for reorder | **Designed** | 34 dp icon buttons inside a 44 dp+ row |
| Honest, non-drag interaction | **Designed** | Arrow buttons; no drag-and-drop |

## 4. Tests and static checks

| Check | Result |
| --- | --- |
| `:app:assembleDebug` | Pass |
| `:app:testDebugUnitTest` | 70 tests, 0 failures, 0 skipped |
| `:app:lintDebug` | 0 errors, 222 warnings |
| `:app:assembleRelease` | Pass |
| Instrumentation / UI tests | Not implemented (no emulator or device) |
| Manual device matrix | Not executed |

New test classes: `DashboardLayoutPolicyTest`, `GpsFreshnessTest`, `MediaSelectionPolicyTest`,
`ObdConnectionPolicyTest`, `ColorContrastTest`. `SettingsCodecTest` extended for the new
fields.

## 5. Safety and honesty

| Requirement | Status | Evidence |
| --- | --- | --- |
| No fabricated telemetry | **Verified in code** | Unsupported signals remain `Unavailable` |
| K2501 CAN/illumination/reverse/ignition | **Unsupported** | No verified public interface |
| No root, firmware, MCU or system-property changes | **Verified** | No such code paths |
| No stock-launcher removal | **Verified** | VOLT is an additional HOME/LAUNCHER activity |
| Reverse/call/projection priority | **Designed / device-unverified** | No overlays or interception |
| Least-privilege permissions | **Verified** | No new permissions added in v1.1.0 |
| Analytics / telemetry | **Unsupported** | None present |

## 6. Documentation

| Document | Status |
| --- | --- |
| `README.md`, `ARCHITECTURE.md`, `DESIGN_SYSTEM.md` | Updated |
| `HARDWARE_COMPATIBILITY.md`, `K2501_INTEGRATION.md` | Updated |
| `TEST_PLAN.md`, `SECURITY.md`, `CHANGELOG.md` | Updated |
| `docs/STATUS.md`, `docs/AUDIT.md`, `docs/MASTER_AUDIT.md` | Updated / created |
| `docs/IMPLEMENTATION_PLAN.md`, `docs/COMPLETION_REPORT.md` | Updated |
| `docs/K2501_HARDWARE_FINDINGS.md` | Created; no device evidence yet |
| `docs/CHECKLIST.md` | Updated |

## 7. Outstanding items

1. **Physical K2501 validation** — every runtime claim, including the new reliability paths.
2. **Instrumentation/UI tests** — blocked by the absence of an emulator or device.
3. **Lint warnings** — 222 remain (0 errors); largely localisation and resource cleanup.
4. **Vendor signals** — require reproducible hardware evidence and review.

## 8. Verdict

VOLT v1.1.0 is a build-verified, test-verified and honest reliability release. It is **not**
device-verified. Any statement that it has been tested on a K2501 head unit would be false.

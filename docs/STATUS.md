# VOLT Build Status

> Authoritative record of verified build and device evidence. Build evidence was produced on
> the build host. Runtime evidence below was captured from one physical Allwinner K2501 unit
> on 2026-12-13. Anything not listed as device-verified remains unverified; it is not implied
> by a successful build.

## Release identity

| Field | Value |
| --- | --- |
| Version | 1.1.0 (versionCode 2) |
| Package | `com.volt.launcher` |
| Label | VOLT |
| minSdk / targetSdk | 29 / 29 (Android 10) |
| compileSdk | 37, minor 1 |
| ABI filter | `armeabi-v7a` |
| Native libraries | None in the APK |
| Signing | APK Signature Scheme v2, RSA 4096 |

## Build verification run

Command:

```bash
./gradlew --console=plain \
  :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:assembleRelease
```

Result:

```
BUILD SUCCESSFUL in 4m 21s
```

| Check | Result |
| --- | --- |
| `assembleDebug` | Pass |
| `testDebugUnitTest` | 70 tests, 0 failures, 0 skipped |
| `lintDebug` | 0 errors, 222 warnings (does not fail the build) |
| `assembleRelease` | Pass |
| `apksigner verify` | Verifies; v2 true, v1/v3/v4 false |
| `aapt dump badging` | package 1.1.0 / code 2, minSdk 29, targetSdk 29, label VOLT |
| Native libraries (`lib/`) | 0 entries |

## Artifacts

| Artifact | Size | SHA-256 |
| --- | --- | --- |
| `app/build/outputs/apk/release/app-release.apk` | 6,180,318 bytes | `52aa0571d2571b99666d743da053d0b6893764d921017b214ebe5306a86ceb2e` |
| `app/build/outputs/apk/debug/app-debug.apk` | 8,125,078 bytes | `d1b2092452e6ace4ae254819be3485ba42299f093347f1e8709bf7087cf7a7c7` |

Signing certificate (v2):

```
CN=VOLT Launcher, OU=VOLT, O=VOLT, L=Bengaluru, ST=Karnataka, C=IN
SHA-256: 65:E8:7C:69:ED:34:05:D4:6C:D5:63:6B:7C:1C:8A:CA:D7:C6:32:88:74:81:FF:0F:08:F9:8A:A1:03:D1:F8:93
Key size: 4096 bits
```

The installed K2501 `base.apk` was pulled back and compared byte-for-byte with the release
artifact above: **identical**, same SHA-256, same v2 certificate. APK outputs are not
committed. Rebuilding may produce different bytes.

## Device verification — K2501, 2026-12-13

| Field | Captured value |
| --- | --- |
| Connection | `adb connect 192.168.29.69:5555` |
| Model / product / device | K2501 / `mercury_demo2` / `mercury-demo` |
| Hardware / board / platform | `sun50iw9p1` / `mercury` / Allwinner |
| Android | 10 / API 29 |
| Build fingerprint | `Allwinner/mercury_demo2/mercury-demo:10/QP1A.191105.004/eng.zhucy.20260916.165915:user/test-keys` |
| Display / density | 1024 × 600 / 160 dpi |
| Stock launcher | `com.android.launcher/com.android.launcher2.Launcher` |
| Installed app | `com.volt.launcher`, versionCode 2, versionName 1.1.0 |
| Install method | `adb install -r app/build/outputs/apk/release/app-release.apk` → `Success` |
| Installed APK hash | `52aa0571d2571b99666d743da053d0b6893764d921017b214ebe5306a86ceb2e` |
| Installed signature | v2 verified, certificate `65:E8:7C:69:…:F8:93`, RSA 4096 |
| Notification access | VOLT listener enabled; revoked once to confirm the permission state, then re-enabled |
| Location | `location_mode=3`; GPS provider `useable=true`, `mStarted=true` |
| OBD adapter visible | Paired `OBDII` at `01:23:45:67:89:BA` |

### Exercised on the unit

| Area | Result | Evidence |
| --- | --- | --- |
| Release install | **Pass** | Streamed install returned `Success`; package reports 1.1.0 / code 2 |
| Launch and crash-free start | **Pass** | `am start` resumed `com.volt.launcher/.MainActivity`; no `FATAL EXCEPTION` in logcat |
| Six screens | **Pass** | Home, Media, Navigate, Apps, Vehicle, Settings rendered at 1024 × 600 |
| Back handling | **Pass** | Back from Settings returned to the dashboard; a second Back stayed on the dashboard |
| App drawer | **Pass** | Reported 31 installed apps, search and A–Z list rendered |
| Connection status | **Pass** | Wi-Fi connected; Bluetooth state and GPS provider state displayed honestly |
| Notification-access gate | **Pass** | Revoking access produced “Media sessions need notification access”; no fake track |
| No media session | **Pass** | Media screen showed “No active media session” with an explanation |
| Theme contrast preview | **Pass** | Text 18.1:1, secondary 9.4:1, accent 5.7:1, cyan 10.0:1; all “readable” |
| Dock editor | **Pass** | Preselected the effective five apps; saving four removed one from the dock; saving five restored it |
| Widget order | **Pass** | Moved Media player below Navigation shortcut; order survived force-stop and relaunch; restored afterwards |
| Reboot persistence | **Pass** | After reboot the app/version, notification listener, location mode and selected-home state were retained |
| Stock HOME restored | **Pass** | `set-home-activity com.android.launcher` returned `Success`; Default Home screen showed Launcher selected |
| HOME-role takeover | **Blocked by firmware** | VOLT was selected in Default Home and the selection persisted, but Home still resumed stock; see below |
| Media playback / transport | **Blocked** | No active `MediaSession`; the vendor local player loaded a track but published no session |
| GPS fix / speed / trip | **Blocked indoors** | Provider enabled and started, but no satellite fix; UI showed “Waiting for GPS fix” and `--`, never a fake speed |
| Weather download | **Blocked** | No city configured and no weather request was made; cached/empty state shown |
| Map handoff | **Not executed** | No destination/navigation run was performed |
| OBD communication | **Blocked** | Selecting the paired adapter ended in “Timed out waiting for adapter”; no PID or DTC data was shown |
| Reverse / call / projection priority | **Not executed** | Requires physical triggers and a projection/call source; VOLT does not intercept them by design |
| Long-run stability | **Not executed** | No 30-minute or 12-hour soak run was performed |

### HOME-role limitation (reproducible)

The Default Home screen (`android.settings.HOME_SETTINGS`) showed the **VOLT** radio selected,
and that selection survived a reboot. However:

```text
$ adb shell cmd package resolve-activity --brief \
    -a android.intent.action.MAIN -c android.intent.category.HOME
com.android.launcher/com.android.launcher2.Launcher

$ adb shell getprop persist.nwd.launcher.default
com.android.launcher
$ adb shell getprop ro.nwd.start.launcher.by.fw
true
$ adb shell getprop zj.launcher.mode
main_launcher_mode
```

Pressing Home resumed the stock launcher, not VOLT. `cmd package set-home-activity` returned
`Success` but did not override this firmware behaviour. VOLT therefore launches normally and
can be selected as the Android default home, but this K2501 firmware still pins the stock
launcher on Home. Do not remove or disable the stock launcher.

## Source and test inventory

| Item | Count |
| --- | --- |
| Kotlin source files (main) | 52 |
| Kotlin test files | 13 |
| Total Kotlin lines (main + test) | ~9,619 |
| Layouts | 12 |
| Vector drawables | 48 |
| Unit tests | 70 |

## Toolchain

| Tool | Version |
| --- | --- |
| Gradle wrapper | 9.9.3 |
| Android Gradle Plugin | 9.5.3 (built-in Kotlin) |
| JDK | 17 |
| Build tools | 34.0.0 used for APK checks (36.0.0 documented prerequisite) |
| SDK platforms | android-37.1 (also 34–36) |
| Build host | Termux / Android aarch64, native aarch64 `aapt2` override |
| Device ADB | Termux native `adb` 1.0.41 |

## What is verified

- The project compiles for debug and release; all four Gradle gates pass.
- All 70 JVM unit tests pass; lint completes with zero errors.
- The release APK is signed, the v2 signature verifies, and package/version/SDK/ABI are correct.
- The exact release APK installs and launches on a physical K2501.
- All six screens, Back handling, the app drawer, theme contrast preview, the dock editor and
  widget reordering were exercised on the unit.
- Dock and widget changes survive a force-stop and relaunch; app data and granted permissions
  survive a reboot.
- The notification-access denial state and the no-media-session state are honest.
- The stock launcher remains installed and was restored as the selected HOME app.

## What is NOT verified

- HOME-role takeover on this firmware; Home still opens the stock launcher.
- Reverse camera, phone call and projection priority; sleep/wake/ignition behaviour.
- Real media playback, transport, artwork and preferred-player behaviour with two sessions.
- Outdoor GPS speed, heading, trip accumulation and stale-fix transitions.
- Live weather download and cached-weather transitions.
- Navigation handoff to a map application.
- OBD adapter initialisation, PIDs, DTCs and reconnect on real hardware.
- RHD, font-scale and every-theme visual checks; long-run battery/memory stability.
- Any vendor/CAN signal (none are implemented; all remain `Unavailable`).

The correct description is **build-verified and partially device-verified on one K2501 unit**.
See [`docs/K2501_HARDWARE_FINDINGS.md`](K2501_HARDWARE_FINDINGS.md) for the evidence log and
[`TEST_PLAN.md`](../TEST_PLAN.md) for the remaining matrix.

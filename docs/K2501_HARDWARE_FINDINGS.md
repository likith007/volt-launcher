# K2501 Hardware Findings

This file records **only** evidence captured from physical K2501-class head units. A unit was
connected on 2026-12-13; the entries below are limited to what that session actually showed.
Do not promote a vendor signal to `Available` without the evidence described in
[`K2501_INTEGRATION.md`](../K2501_INTEGRATION.md).

## Session record

| Field | Value |
| --- | --- |
| Device connected | **Yes** — ADB over Wi-Fi, 2026-12-13 |
| Build fingerprint | `Allwinner/mercury_demo2/mercury-demo:10/QP1A.191105.004/eng.zhucy.20260916.165915:user/test-keys` |
| Manufacturer / model | Allwinner / K2501 |
| Product / device / board | `mercury_demo2` / `mercury-demo` / `mercury` |
| Hardware / platform | `sun50iw9p1` / Allwinner |
| Android version | 10 (API 29) |
| Display / density | 1024 × 600 / 160 dpi |
| Stock launcher | `com.android.launcher/com.android.launcher2.Launcher` |
| Installed release | `com.volt.launcher` 1.1.0 (versionCode 2) |
| Installed APK SHA-256 | `52aa0571d2571b99666d743da053d0b6893764d921017b214ebe5306a86ceb2e` |
| Signature | APK Signature Scheme v2; certificate `65:E8:7C:69:…:F8:93`; RSA 4096 |
| Evidence bundle | Commands and observations below; no screenshots committed |
| Tester | Project maintainer |
| Date | 2026-12-13 |

## Identity commands and results

```text
$ adb shell getprop ro.product.manufacturer        Allwinner
$ adb shell getprop ro.product.model               K2501
$ adb shell getprop ro.product.device              mercury-demo
$ adb shell getprop ro.hardware                    sun50iw9p1
$ adb shell getprop ro.board.platform              mercury
$ adb shell getprop ro.build.version.release       10
$ adb shell getprop ro.build.version.sdk           29
$ adb shell wm size                                Physical size: 1024x600
$ adb shell wm density                             Physical density: 160
$ adb shell pm path com.volt.launcher              /data/app/…/base.apk
```

The pulled `base.apk` was byte-identical to the built release APK (same SHA-256), so the
package identity, signature and runtime evidence refer to the published 1.1.0 artifact.

## Installed vendor packages observed

```text
com.android.launcher
com.nwd.activation
com.nwd.android.music.ui
com.nwd.android.phone
com.nwd.android.video.ui
com.nwd.appmall
com.nwd.audioset
com.nwd.backcar
com.nwd.bt.music
com.nwd.can.help
com.nwd.can.setting
com.nwd.check.appver
com.nwd.complete.test
com.nwd.cpumonitor
com.nwd.factory.setting
com.nwd.filemanager
com.nwd.guidebookskin
com.nwd.install.ex.service
com.nwd.kernel
com.nwd.media.scanner
com.nwd.mycar
com.nwd.radio
com.nwd.radio.service
com.nwd.setting.service
com.nwd.thememall2
com.nwd.toolallinone.app
com.nwd.vodka.factory
com.nwd.whole.machine
com.zjinnova.zlink
```

Presence of these packages is **not** evidence of a public or safe API. No vendor service,
binder interface, broadcast action or filesystem node was written to or relied upon.

## Home-role finding

The Android Default Home screen listed both launchers. Selecting **VOLT** made its radio
checked, launched VOLT once and persisted across reboot. Pressing Home afterwards still
resumed the stock launcher.

```text
$ adb shell cmd package set-home-activity com.volt.launcher/.MainActivity
Success
$ adb shell cmd package set-home-activity com.volt.launcher
Success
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

Interpretation: this firmware pins the stock launcher on Home. `set-home-activity` reports
success and the role selection is stored, but it does not override the vendor behaviour.
No root, `su`, system-property write or firmware change was attempted. The stock launcher was
restored as the selected HOME app after testing.

## Device test results

| Area | Result | Evidence |
| --- | --- | --- |
| Install release APK | **PASS** | `adb install -r …` → `Success`; package 1.1.0 / code 2 |
| Launch from app list | **PASS** | MainActivity resumed; no `FATAL EXCEPTION` in logcat |
| Six screens at 1024 × 600 | **PASS** | Home, Media, Navigate, Apps, Vehicle, Settings rendered; no clipping observed in UI dumps |
| Rail navigation | **PASS** | Taps on all six rail items opened the correct screen |
| Back handling | **PASS** | Settings → Back returned to dashboard; second Back stayed on dashboard |
| App drawer | **PASS** | “31 installed”; search field and A–Z list rendered |
| Theme contrast preview | **PASS** | Text 18.1:1, secondary 9.4:1, accent 5.7:1, cyan 10.0:1, all “readable” |
| Dock editor | **PASS** | Preselected five effective apps; saving four removed one; saving five restored it |
| Widget order | **PASS** | Arrow reorder changed order; survived force-stop/relaunch; restored |
| Reboot persistence | **PASS** | App/version, notification listener, location mode and selected-home state retained |
| Stock HOME restore | **PASS** | `set-home-activity com.android.launcher` → `Success`; Launcher radio checked |
| HOME takeover | **FAIL (firmware)** | VOLT selected, but Home opens stock launcher; see above |
| Notification access denied | **PASS** | Media screen showed “Media sessions need notification access”; no fake track |
| Notification access granted | **PASS** | Listener present in `enabled_notification_listeners` |
| No media session | **PASS** | “No active media session” with explanation |
| Media playback / transport | **BLOCKED** | No active session; vendor player loaded a track but exposed none |
| GPS no-fix state | **PASS** | Provider enabled/started; UI showed “Waiting for GPS fix” and `--` |
| GPS real fix / speed / trip | **BLOCKED** | No satellite fix available indoors |
| Weather | **BLOCKED** | No city configured; no download attempted |
| Map handoff | **NOT RUN** | No destination/map run performed |
| OBD adapter connection | **BLOCKED** | Paired adapter selected; “Timed out waiting for adapter”; no PID/DTC data |
| Reverse camera priority | **NOT RUN** | Requires physical reverse trigger |
| Phone-call priority | **NOT RUN** | Requires an incoming call |
| Projection priority | **NOT RUN** | Requires a projection source |
| Sleep / ignition | **NOT RUN** | Not exercised |
| Long-run stability | **NOT RUN** | No soak test performed |

## Signal status

| Signal | Status | Notes |
| --- | --- | --- |
| GPS speed | **Provided by Android GPS, not K2501** | Uses `LocationManager.GPS_PROVIDER`; no fix was available during this session |
| GPS heading | **Provided by Android GPS, not K2501** | Hidden when the fix is stale or has no bearing |
| Trip distance/time | **Computed locally from GPS** | Persisted in app-private storage; no fix, so no distance accumulated |
| Illumination | **Unavailable** | No verified Android API or vendor contract |
| Reverse gear | **Unavailable** | Stock camera priority left untouched |
| Ignition | **Unavailable** | Stock sleep/wake left untouched |
| Fuel level | **Unavailable** | No verified interface |
| CAN bus | **Unavailable** | No verified binder service or documented contract |
| Climate | **Unavailable** | Not implemented |
| Battery / charging | **Unavailable** | Only standard Android battery state is available |

No vendor signal was promoted by this session. The `com.nwd.*` package names alone are not a
contract, and no interface was exercised.

## What has been verified instead

| Item | Status | Evidence |
| --- | --- | --- |
| App builds for API 29 / armv7 | **Verified** | `assembleDebug`, `assembleRelease` |
| No native libraries | **Verified** | `unzip -l` shows no `lib/` entries |
| Declares no vendor permissions | **Verified** | Manifest review |
| Vendor signals return `Unavailable` | **Verified in code and on device** | Vehicle screen and diagnostics |
| K2501 detection uses public `Build` fields only | **Verified in code** | `K2501Detector` matched this unit from `Build` fields |
| Exact release APK installs and runs | **Verified on device** | Install, launch and screen matrix above |

## Evidence template for the next session

```text
Date:
Build SHA-256:
Device model / Build fingerprint:
ro.product.manufacturer:
ro.product.device:
ro.hardware:
ro.board.platform:
ro.build.version.release / sdk:
Display: wm size / wm density
MCU / vendor package versions:
Probe commands: getprop, service list, dumpsys activity services
Observed physical signal and how it was triggered:
Result per signal: PASS / FAIL / BLOCKED
Logcat excerpt:
Screenshots (no personal data):
```

## Rules for adding findings

1. Record the exact command or observation; screenshots alone are not enough.
2. Never record a guessed binder call, `/dev`, `/sys` or `/proc` write as a finding.
3. Never enable a signal from a single ambiguous observation.
4. Redact VINs, phone numbers, addresses and account identifiers.
5. Update `docs/STATUS.md` and `docs/AUDIT.md` only after the evidence is reproducible.

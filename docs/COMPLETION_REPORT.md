# VOLT v1.1.0 — Completion Report

## Summary

VOLT is a native Kotlin Android 10 automotive launcher built for an Allwinner K2501-class
1024 × 600 head unit. This report states exactly what was delivered in v1.1.0, what was
verified, and what was not.

**Bottom line:** the software is complete, builds cleanly, passes its test suite, produces a
signed release APK, is published as open source, and has now been installed and exercised on
one physical K2501 unit. That device session confirmed installation, launch, all six screens,
Back handling, the dock editor, widget-order persistence, permission states, theme contrast
and reboot persistence. It did **not** complete the full safety and hardware matrix: HOME
takeover is pinned to the stock launcher by this firmware, and real media playback, outdoor
GPS, weather, map handoff, OBD communication and the reverse/call/projection priority checks
remain unverified.

v1.1.0 is a reliability and customisation release: stale GPS and media data are no longer
presented as live, OBD reconnects are bounded, and dashboard/widget/dock/theme
customisation is now exposed in Settings.

## Delivered

### Application

- Cockpit shell: quick strip, navigation rail, content area, information panel, mini media
  bar, LHD/RHD layouts.
- Six screens: Dashboard, Media, Navigate, Apps, Vehicle, Settings.
- Seven named themes plus a custom accent; automatic day/night; Night dimming; live
  recolouring; WCAG contrast preview.
- Canvas clock, speed gauge and compass; custom quick strip, rail, cards, dock, media card,
  mini bar, minimal view and safe screensaver.
- Media control through `MediaSessionManager` with honest capability reporting, a preferred
  player preference, deterministic session selection and stale-artwork clearing.
- Applications drawer with discovery, search, three sort modes, favourites, recents, pin,
  hide and app info.
- Navigation handoff via `geo:` to a user-selected map app.
- Real connectivity status (Wi-Fi, Bluetooth audio, mobile/ethernet, validated internet,
  GPS provider).
- GPS speed, heading and trip distance/time with accuracy filtering and stale-value hiding.
- Dashboard customisation: widget order, card order and dock shortcuts.
- Driving modes (Park, Drive, Night, Passenger, Minimal), VOLT Focus and screensaver.
- Settings for appearance, layout, widgets, units, weather, navigation, media, OBD,
  permissions, hidden apps, backup/restore, diagnostics and reset.
- Versioned JSON backup/restore with schema validation.
- Optional read-only Bluetooth ELM327 OBD-II: supported-PID detection, PID polling, bounded
  automatic reconnect and stored DTC reading (never clears codes).
- Evidence-gated K2501 detection; every unverified vendor signal returns `Unavailable`.
- Local crash logging and a genuine diagnostics report.
- Voice commands via the system speech recognizer, parsed locally.

### Quality

- 52 Kotlin source files, 12 layouts, 48 vector drawables.
- Minimal dependencies: AndroidX Core KTX, Lifecycle Runtime/ViewModel, coroutines.
- No Compose, Flutter, React Native, WebView or native libraries.
- 70 JVM unit tests across settings, backup, themes, trip math, ELM327, voice, weather,
  sorting, layout policy, GPS freshness, media selection, OBD policy and contrast.

### Documentation

README, architecture, design system, K2501 policy, hardware compatibility, build guide,
installation, rollback, one-page install/rollback, test plan, security, changelog, status,
audit, master audit, checklist, implementation plan, K2501 hardware findings and this report.

## Verification evidence

Build command:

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
| Debug build | Pass |
| Unit tests | 70 tests, 0 failures, 0 skipped |
| Lint | 0 errors, 222 warnings |
| Release build | Pass |
| Signature | APK Signature Scheme v2 verified |
| Package | `com.volt.launcher`, versionCode 2, versionName 1.1.0 |
| SDK | minSdk 29, targetSdk 29 |
| Label | VOLT |
| ABI | `armeabi-v7a` filter; no native libraries in the APK |

### Artifacts

| Artifact | Size | SHA-256 |
| --- | --- | --- |
| Release APK | 6,180,318 bytes | `52aa0571d2571b99666d743da053d0b6893764d921017b214ebe5306a86ceb2e` |
| Debug APK | 8,125,078 bytes | `d1b2092452e6ace4ae254819be3485ba42299f093347f1e8709bf7087cf7a7c7` |

Signing certificate SHA-256:

```
65:E8:7C:69:ED:34:05:D4:6C:D5:63:6B:7C:1C:8A:CA:D7:C6:32:88:74:81:FF:0F:08:F9:8A:A1:03:D1:F8:93
```

The keystore and passwords are **not** in the repository. The release APK is not committed;
hashes identify the artifact produced during verification. Rebuilding can change the bytes.

## Device verification — one K2501, 2026-12-13

| Field | Value |
| --- | --- |
| Model / product / device | K2501 / `mercury_demo2` / `mercury-demo` |
| Hardware / platform | `sun50iw9p1` / Allwinner |
| Android | 10 / API 29 |
| Build fingerprint | `Allwinner/mercury_demo2/mercury-demo:10/QP1A.191105.004/eng.zhucy.20260916.165915:user/test-keys` |
| Display / density | 1024 × 600 / 160 dpi |
| Stock launcher | `com.android.launcher/com.android.launcher2.Launcher` |
| Installed release | 1.1.0 / versionCode 2, `adb install -r` → `Success` |
| Installed APK | Pulled back and byte-identical to the release artifact (`52aa0571…`) |
| Signature | v2 verified, certificate `65:E8:7C:69:…:F8:93`, RSA 4096 |
| ADB | `192.168.29.69:5555` |

### Verified on the unit

- Release APK installs, launches and remains crash-free during the exercised session.
- All six screens render at 1024 × 600; rail navigation works; Back returns to the dashboard
  and does not blank the screen.
- App drawer reports 31 installed applications and renders search/list state.
- Notification access is honest: revoking it shows a permission explanation and no fake
  track; re-enabling restores the listener.
- No active media session produces an explicit “No active media session” state.
- Theme contrast preview reports real WCAG ratios (18.1:1 text, 9.4:1 secondary, 5.7:1 accent).
- Dock editor preselects the effective five apps; saving four removes one from the dock, and
  saving five restores it.
- Widget order changes can be made with the arrows and survive a force-stop/relaunch.
- Reboot preserves the app, notification listener, location mode and selected-home state.
- Stock launcher remains installed and was restored as the selected HOME app.

### Not verified / blocked on the unit

- **HOME takeover is blocked by this firmware.** Default Home accepted and persisted VOLT,
  but Home still opens `com.android.launcher`; the firmware properties
  `persist.nwd.launcher.default=com.android.launcher`, `ro.nwd.start.launcher.by.fw=true`
  and `zj.launcher.mode=main_launcher_mode` explain the pinning. No root or property writes
  were attempted.
- Media playback, transport, artwork and preferred-player selection: no active media session
  was exposed, including by the vendor local player that loaded a track.
- GPS speed/heading/trip and stale-fix transitions: provider was enabled and started, but no
  satellite fix was available indoors; UI honestly showed “Waiting for GPS fix” and `--`.
- Weather download and cached-weather transitions: no city was configured and no request was
  made.
- Navigation handoff: no destination/map run was performed.
- OBD: the paired `OBDII` adapter timed out during initialisation; no PID or DTC data was
  shown and no code was cleared.
- Reverse camera, phone-call and projection priority; sleep/wake; long-run memory/battery
  stability: not executed.
- RHD, font-scale and every-theme visual checks were not completed on the unit.

## What was not done

1. **No full P0 device matrix.** Installation, launch and Back passed, but HOME takeover is
   blocked by firmware and reverse/call/projection/sleep-wake were not physically exercised.
2. **No instrumentation or UI tests.** All 70 tests are JVM unit tests; the build host has no
   emulator.
3. **No K2501 CAN/vendor integration.** Illumination, reverse, ignition, fuel and CAN remain
   `Unavailable` because no public interface was verified.
4. **No localisation.** Resources are English only.
5. **No OTA update path.** Installation is manual.
6. **Lint warnings remain.** 222 warnings, 0 errors; mostly hardcoded text, unused resources,
   string concatenation, small text sizes and KTX suggestions.

## Safety and integrity statements

- No root, `su`, firmware, partition or system-property modification.
- No overlays, accessibility interception, camera reservation or audio-focus hijack.
- No fabricated telemetry in release builds; unsupported values are explicitly unavailable.
- No analytics, telemetry, accounts or advertising.
- Cleartext traffic disabled; only two Open-Meteo HTTPS endpoints.
- Least-privilege permissions; `RECORD_AUDIO` was removed because the system recognizer is
  used.
- The Duesy / APK-Lab project was not touched; VOLT has its own repository and signing key.
- The stock launcher remains installed; it was restored as the selected HOME app after the
  test.

## Reproduce the verification

```bash
# Build and test
./gradlew --console=plain \
  :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:assembleRelease

# Artifact identity
BT=$ANDROID_HOME/build-tools/36.0.0
$BT/aapt dump badging app/build/outputs/apk/release/app-release.apk | head
$BT/apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
sha256sum app/build/outputs/apk/release/app-release.apk
unzip -l app/build/outputs/apk/release/app-release.apk | grep 'lib/'
```

## Remaining work before calling it fully device-ready

Execute the unexecuted P0/P1 rows in [`TEST_PLAN.md`](../TEST_PLAN.md), especially reverse
camera, calls, projection, real media/GPS/OBD, and the full boot/HOME behaviour if a firmware
override is available. Record each result in
[`docs/K2501_HARDWARE_FINDINGS.md`](K2501_HARDWARE_FINDINGS.md). Until then, the correct
description is:

> **VOLT v1.1.0 — build-verified and partially device-verified on one K2501.**

## Conclusion

The engineering deliverable is complete: a premium, native, honest automotive launcher with
tests, a signed artifact, full documentation and a public MIT-licensed repository. A physical
K2501 session now backs the core install/UI/customisation claims. The remaining gaps are
hardware- and firmware-dependent, and they are documented rather than hidden.

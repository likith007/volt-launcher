# VOLT v1.0.0 — Completion Report

## Summary

VOLT is a native Kotlin Android 10 automotive launcher built for an Allwinner K2501-class
1024 × 600 head unit. This report states exactly what was delivered, what was verified, and
what was not.

**Bottom line:** the software is complete, builds cleanly, passes its test suite, produces a
signed release APK, and is published as open source. It has **not** been installed or tested
on a physical head unit. Hardware-dependent behaviour is therefore unverified.

## Delivered

### Application

- Cockpit shell: quick strip, navigation rail, content area, information panel, mini media
  bar, LHD/RHD layouts.
- Six screens: Dashboard, Media, Navigate, Apps, Vehicle, Settings.
- Seven named themes plus a custom accent; automatic day/night; Night dimming; live
  recolouring.
- Canvas clock, speed gauge and compass; custom quick strip, rail, cards, dock, media card,
  mini bar, minimal view and safe screensaver.
- Media control through `MediaSessionManager` with honest capability reporting.
- Applications drawer with discovery, search, three sort modes, favourites, recents, pin,
  hide and app info.
- Navigation handoff via `geo:` to a user-selected map app.
- Real connectivity status (Wi-Fi, Bluetooth audio, mobile/ethernet, validated internet,
  GPS provider).
- GPS speed, heading and trip distance/time with accuracy filtering.
- Driving modes (Park, Drive, Night, Passenger, Minimal), VOLT Focus and screensaver.
- Settings for appearance, layout, widgets, units, weather, navigation, OBD, permissions,
  hidden apps, backup/restore, diagnostics and reset.
- Versioned JSON backup/restore with schema validation.
- Optional read-only Bluetooth ELM327 OBD-II: supported-PID detection, PID polling and
  stored DTC reading (never clears codes).
- Evidence-gated K2501 detection; every unverified vendor signal returns `Unavailable`.
- Local crash logging and a genuine diagnostics report.
- Voice commands via the system speech recognizer, parsed locally.

### Quality

- 46 Kotlin source files, 12 layouts, 46 vector drawables.
- Minimal dependencies: AndroidX Core KTX, Lifecycle Runtime/ViewModel, coroutines.
- No Compose, Flutter, React Native, WebView or native libraries.
- 48 JVM unit tests across settings, backup, themes, trip math, ELM327, voice, weather and
  sorting.

### Documentation

README, architecture, design system, K2501 policy, hardware compatibility, build guide,
installation, rollback, one-page install/rollback, test plan, security, changelog, status,
audit, checklist, implementation plan and this report.

## Verification evidence

Command:

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:assembleRelease \
  --no-daemon --console=plain
```

Result:

```
> Task :app:testDebugUnitTest
> Task :app:assembleDebug
> Task :app:assembleRelease
> Task :app:lintDebug
BUILD SUCCESSFUL in 2m 47s
```

| Check | Result |
| --- | --- |
| Debug build | Pass |
| Unit tests | 48 tests, 0 failures, 0 skipped |
| Lint | 0 errors, 220 warnings |
| Release build | Pass |
| Signature | APK Signature Scheme v2 verified |
| Package | `com.volt.launcher`, versionCode 1, versionName 1.0.0 |
| SDK | minSdk 29, targetSdk 29 |
| Label | VOLT |
| ABI | `armeabi-v7a` filter; no native libraries in the APK |

### Artifacts

| Artifact | Size | SHA-256 |
| --- | --- | --- |
| Release APK | 6,141,666 bytes | `30c818a707a17ba2e0e3d5947dfc3eddd90511f4b2b97b7a9c4b1be1e6eae37c` |
| Debug APK | 8,035,404 bytes | `24cc76e9b39e6072a5a5adb6659315d58984139f663303c76db90ad12e281031` |

Signing certificate SHA-256:

```
65:E8:7C:69:ED:34:05:D4:6C:D5:63:6B:7C:1C:8A:CA:D7:C6:32:88:74:81:FF:0F:08:F9:8A:A1:03:D1:F8:93
```

The keystore and passwords are **not** in the repository. The release APK is not committed;
hashes identify the artifact produced during verification. Rebuilding can change the bytes.

## What was not done

1. **No physical installation or device testing.** HOME selection, boot persistence, touch
   calibration, reverse camera, calls, projection, media, GPS, weather, Bluetooth OBD and
   long-run stability are unverified on the K2501.
2. **No instrumentation or UI tests.** All tests are JVM unit tests.
3. **No K2501 CAN/vendor integration.** Illumination, reverse, ignition, fuel and CAN remain
   `Unavailable` because no public interface was verified.
4. **No localisation.** Resources are English only.
5. **No OTA update path.** Installation is manual.
6. **Lint warnings remain.** 220 warnings, 0 errors; mostly `DrawAllocation`, `ObsoleteSdkInt`,
   `DiscouragedApi` and version notices.

## Safety and integrity statements

- No root, `su`, firmware, partition or system-property modification.
- No overlays, accessibility interception, camera reservation or audio-focus hijack.
- No fabricated telemetry in release builds; unsupported values are explicitly unavailable.
- No analytics, telemetry, accounts or advertising.
- Cleartext traffic disabled; only two Open-Meteo HTTPS endpoints.
- Least-privilege permissions; `RECORD_AUDIO` was removed because the system recognizer is
  used.
- The Duesy / APK-Lab project was not touched; VOLT has its own repository and signing key.

## Reproduce the verification

```bash
# Build and test
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:assembleRelease \
  --no-daemon --console=plain

# Artifact identity
BT=$ANDROID_HOME/build-tools/36.0.0
$BT/aapt dump badging app/build/outputs/apk/release/app-release.apk | head
$BT/apksigner verify --verbose --print-certs app/build/outputs/apk/release/app-release.apk
sha256sum app/build/outputs/apk/release/app-release.apk
unzip -l app/build/outputs/apk/release/app-release.apk | grep 'lib/'
```

## Next step before calling it device-ready

Execute the P0 matrix in [`TEST_PLAN.md`](../TEST_PLAN.md) on a real K2501 unit, record the
device fingerprint and APK SHA-256, and update [`STATUS.md`](STATUS.md). Until then, the
correct description is:

> **VOLT v1.0.0 — build-verified, device-unverified.**

## Conclusion

The engineering deliverable is complete: a premium, native, honest automotive launcher with
tests, a signed artifact, full documentation and a public MIT-licensed repository. The only
unfinished item is the one that cannot be done from the build host: proving it on the actual
head unit.

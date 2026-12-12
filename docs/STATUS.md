# VOLT Build Status

> Authoritative record of verified build evidence. Only command output produced on the build
> host is recorded here. Runtime behaviour on a physical head unit is **not** verified.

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

## Verification run

Command:

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:assembleRelease \
  --no-daemon --console=plain
```

Result:

```
BUILD SUCCESSFUL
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
| `app/build/outputs/apk/release/app-release.apk` | 6,179,046 bytes | `44e9dfc4ba0e20e13bf46e050bff1f0960bf7b1f93c04720710984f267e1c480` |
| `app/build/outputs/apk/debug/app-debug.apk` | 8,121,410 bytes | `a680d69bc8ec5e0cfe60e139f097f3b8ec05d7cc60f14fdc9a08e4a2e1f981ed` |

Signing certificate (v2):

```
CN=VOLT Launcher, OU=VOLT, O=VOLT, L=Bengaluru, ST=Karnataka, C=IN
SHA-256: 65:E8:7C:69:ED:34:05:D4:6C:D5:63:6B:7C:1C:8A:CA:D7:C6:32:88:74:81:FF:0F:08:F9:8A:A1:03:D1:F8:93
Key size: 4096 bits
```

APK outputs are not committed. The hashes identify the artifacts produced for this record;
rebuilding may produce different bytes.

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
| Build host | Termux / Android aarch64, `--no-daemon`, native aarch64 `aapt2` override |

## What is verified

- The project compiles for debug and release.
- All 70 JVM unit tests pass.
- Lint completes with zero errors.
- The release APK is signed and the signature verifies.
- Package identity, version, SDK levels, label and ABI configuration are correct.
- The APK contains no native libraries.
- Documentation and source are present in the public repository.

## What is NOT verified

- Installation on a physical K2501 head unit.
- HOME-role selection and persistence across reboot on the unit.
- Reverse camera, phone call and projection priority.
- Touch calibration and real 1024 × 600 rendering.
- Real media session discovery, preferred-player behaviour and transport.
- Real GPS speed, heading, stale-fix handling and trip accumulation.
- Real weather, navigation handoff and Bluetooth OBD behaviour, including reconnect.
- Battery, memory and long-running stability on the unit.
- Any vendor/CAN signal (none are implemented).

The app is therefore a **build-verified, device-unverified** release. See
[`docs/COMPLETION_REPORT.md`](COMPLETION_REPORT.md) for the honest completion statement and
[`TEST_PLAN.md`](../TEST_PLAN.md) for the manual matrix that must be executed.

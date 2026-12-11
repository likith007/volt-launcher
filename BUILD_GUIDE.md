# Build Guide

## Toolchain

| Tool | Version used | Notes |
| --- | --- | --- |
| JDK | 17 | `sourceCompatibility` / `targetCompatibility` are 17 |
| Gradle | 9.9.3 | Provided by the wrapper |
| Android Gradle Plugin | 9.5.3 | Built-in Kotlin support (no separate Kotlin plugin) |
| compileSdk | 37, minor 1 | `compileSdk = 37`, `compileSdkMinor = 1` |
| Build tools | 36.0.0 | SDK manager install |
| minSdk / targetSdk | 29 / 29 | Android 10 |
| ABI | `armeabi-v7a` | `ndk { abiFilters += "armeabi-v7a" }` |

The project has no product flavors and a single `:app` module.

## Prerequisites

1. **JDK 17** on `PATH` (`java -version` reports 17).
2. **Android SDK** with platform `android-37.1` and build-tools `36.0.0`.
3. **`local.properties`** pointing at the SDK (gitignored):

   ```properties
   sdk.dir=/path/to/android-sdk
   ```

4. **Network access** on the first build so Gradle can fetch AndroidX, coroutines and JUnit.

## Commands

From the repository root:

```bash
# Debug APK
./gradlew :app:assembleDebug

# JVM unit tests (48 tests)
./gradlew :app:testDebugUnitTest

# Android lint
./gradlew :app:lintDebug

# Signed release APK
./gradlew :app:assembleRelease
```

Full verification run:

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:assembleRelease \
  --no-daemon --console=plain
```

Outputs:

| Artifact | Path |
| --- | --- |
| Debug APK | `app/build/outputs/apk/debug/app-debug.apk` |
| Release APK | `app/build/outputs/apk/release/app-release.apk` |
| Unit test report | `app/build/reports/tests/testDebugUnitTest/index.html` |
| Lint report | `app/build/reports/lint-results-debug.html` |

`--no-daemon` is recommended on memory-constrained hosts (including Termux). The Gradle
daemon is optional on a desktop.

## Termux / aarch64 note

The Android Gradle Plugin downloads an x86-64 `aapt2` binary that cannot execute on
aarch64. Install a native aarch64 `aapt2` and point Gradle at it in
`~/.gradle/gradle.properties`:

```properties
android.aapt2FromMavenOverride=/absolute/path/to/aapt2
```

This is a host-only setting and is not part of the repository. If `aapt2` fails with
“Exec format error”, this override is missing.

## Release signing

Release signing is optional for local builds. If `keystore.properties` is absent, Gradle
produces an unsigned release APK. To sign:

1. Create a keystore **outside version control** (the repo ignores `keys/`, `*.jks` and
   `*.keystore`):

   ```bash
   keytool -genkeypair -v \
     -keystore keys/volt-release.jks \
     -alias volt \
     -keyalg RSA -keysize 4096 -validity 10000
   ```

2. Create `keystore.properties` in the repository root (gitignored):

   ```properties
   storeFile=keys/volt-release.jks
   storePassword=********
   keyAlias=volt
   keyPassword=********
   ```

3. Build and verify:

   ```bash
   ./gradlew :app:assembleRelease
   $ANDROID_HOME/build-tools/36.0.0/apksigner verify --verbose \
     app/build/outputs/apk/release/app-release.apk
   ```

Never commit the keystore or its passwords. Losing the keystore means future builds cannot
update an installed copy without uninstalling it first.

## APK inspection

```bash
BT=$ANDROID_HOME/build-tools/36.0.0

# Package identity and SDK levels
$BT/aapt dump badging app/build/outputs/apk/release/app-release.apk | head -20

# Signature schemes and certificate
$BT/apksigner verify --verbose --print-certs \
  app/build/outputs/apk/release/app-release.apk

# SHA-256 of the artifact
sha256sum app/build/outputs/apk/release/app-release.apk

# Confirm there are no native libraries
unzip -l app/build/outputs/apk/release/app-release.apk | grep 'lib/'
```

The current release uses **APK Signature Scheme v2 only** (v1 and v3 are false). This is the
AGP default for `minSdk = 29` and verifies successfully on Android 10.

## Lint

`lint { abortOnError = true; warningsAsErrors = false }`. The build fails on lint errors
only. As of v1.0.0 the report contains **0 errors** and 220 warnings, mostly
`DrawAllocation`, `ObsoleteSdkInt`, `DiscouragedApi` and dependency/version notices. These
are reviewed in [`docs/AUDIT.md`](docs/AUDIT.md); they do not block the build.

To regenerate the text report:

```bash
./gradlew :app:lintDebug
grep -c 'Error:' app/build/reports/lint-results-debug.txt
```

## Tests

Unit tests run on the JVM and do not need a device:

```bash
./gradlew :app:testDebugUnitTest --rerun-tasks
```

Results are in `app/build/test-results/testDebugUnitTest/TEST-*.xml`. A quick summary:

```bash
python3 - <<'EOF'
import glob, xml.etree.ElementTree as ET
t = f = s = 0
for path in glob.glob('app/build/test-results/testDebugUnitTest/TEST-*.xml'):
    r = ET.parse(path).getroot()
    t += int(r.get('tests', 0))
    f += int(r.get('failures', 0)) + int(r.get('errors', 0))
    s += int(r.get('skipped', 0))
print(f"tests={t} failures={f} skipped={s}")
EOF
```

## Troubleshooting

| Symptom | Cause | Fix |
| --- | --- | --- |
| `Unsupported class file major version` | Wrong JDK | Use JDK 17 |
| `Failed to find target android-37.1` | Missing platform | Install SDK platform 37.1 |
| `aapt2 ... Exec format error` | x86-64 aapt2 on aarch64 | Set `android.aapt2FromMavenOverride` |
| `SDK location not found` | No `local.properties` | Add `sdk.dir` |
| Release APK is unsigned | No `keystore.properties` | Add signing config or accept unsigned debug only |
| Lint failure on a new rule | `abortOnError = true` | Fix the error; do not blanket-suppress |
| Out of memory | Constrained host | `--no-daemon`, lower `org.gradle.jvmargs` |
| `Could not resolve org.json` in tests | Missing test dependency | Keep `testImplementation("org.json:json:…")` |

## Reproducibility notes

- Build outputs are not committed. The documented SHA-256 values identify the exact
  artifacts produced for v1.0.0, not a bit-for-bit reproducible build guarantee.
- Timestamps and signing metadata make APK bytes non-deterministic even with identical
  sources.
- Dependency versions are pinned in `app/build.gradle.kts`.

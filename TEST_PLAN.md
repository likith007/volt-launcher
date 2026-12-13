# Test Plan

## Status

| Layer | Status | Evidence |
| --- | --- | --- |
| JVM unit tests | **Passing** | 70 tests, 0 failures, 0 skipped |
| Kotlin compilation | **Passing** | `compileDebugKotlin`, `compileReleaseKotlin` |
| Android lint | **Passing** | 0 errors, 222 warnings |
| Debug APK build | **Passing** | `assembleDebug` |
| Release APK build and signing | **Passing** | `assembleRelease`, v2 signature verified |
| Physical device / K2501 runtime | **Partial** | One unit on 2026-12-13: install, launch, screens, Back, dock/widget persistence, permissions, theme contrast and reboot persistence passed; see the execution log |
| Automated UI / instrumentation | **Not implemented** | No emulator in the build environment |

This document separates what is actually verified from what must still be tested on hardware.
Nothing below is marked passing unless a command or a recorded device observation produced
that result. Device results refer to the single K2501 in
[`docs/K2501_HARDWARE_FINDINGS.md`](docs/K2501_HARDWARE_FINDINGS.md); they are not a claim
about every K2501 firmware.

## Automated test inventory

Run:

```bash
./gradlew :app:testDebugUnitTest --rerun-tasks
```

| Test class | Tests | What it proves |
| --- | --- | --- |
| `SettingsCodecTest` | 5 | JSON round-trip, defaults, malformed input, schema guard, sanitisation |
| `ThemeResolverTest` | 7 | Theme selection, automatic light/dark, night dimming, custom accent, RHD independence |
| `TripTrackerTest` | 8 | Haversine distance, speed conversion, accuracy rejection, implausible jump rejection, persistence |
| `Elm327ParserTest` | 8 | ELM327 line cleaning, supported-PID bitmap, PID decoding, DTC parsing, NO DATA, voltage |
| `BackupCodecTest` | 4 | Export format, schema, mock-telemetry stripping, foreign file rejection, newer-schema rejection |
| `VoiceCommandParserTest` | 7 | Transport, navigation, modes, open-app, Focus, screensaver, unknown input |
| `WeatherParserTest` | 5 | Open-Meteo parsing, units, missing data, code mapping, missing city |
| `AppSortEngineTest` | 4 | Alphabetical, usage, recent ordering and empty input |
| `DashboardLayoutPolicyTest` | 4 | Move/clamp, unknown ids, last-widget visibility guard, normalisation |
| `GpsFreshnessTest` | 5 | Fresh/stale speed, accuracy rejection, heading normalisation, implausible jumps |
| `MediaSelectionPolicyTest` | 5 | Empty input, preferred/previous/playing priority, fallback order |
| `ObdConnectionPolicyTest` | 4 | Busy states, bounded reconnect, backoff caps, value freshness |
| `ColorContrastTest` | 4 | WCAG extremes, identical colours, readability threshold, black/white choice |

Totals: **70 tests**. The XML result files are the source of truth:

```bash
grep -h 'testsuite ' app/build/test-results/testDebugUnitTest/TEST-*.xml
```

## Static checks

```bash
./gradlew :app:lintDebug
grep -c 'Error:' app/build/reports/lint-results-debug.txt    # expect 0
grep -c 'Warning:' app/build/reports/lint-results-debug.txt  # expect 222
```

Warnings are reviewed in [`docs/AUDIT.md`](docs/AUDIT.md). They must not be blanket-disabled
to reach zero; each new warning needs a reason.

## Artifact checks

```bash
BT=$ANDROID_HOME/build-tools/34.0.0

$BT/aapt dump badging app/build/outputs/apk/release/app-release.apk \
  | grep -E '^(package|sdkVersion|targetSdkVersion|application-label)'

$BT/apksigner verify --verbose --print-certs \
  app/build/outputs/apk/release/app-release.apk

sha256sum app/build/outputs/apk/release/app-release.apk app/build/outputs/apk/debug/app-debug.apk

unzip -l app/build/outputs/apk/release/app-release.apk | grep 'lib/'   # expect none
```

Expected v1.1.0 identity:

- package `com.volt.launcher`, versionCode 2, versionName 1.1.0
- minSdk 29, targetSdk 29, label `VOLT`
- APK Signature Scheme v2 verified, RSA 4096
- certificate SHA-256 `65:E8:7C:69:…:F8:93`
- release SHA-256 `52aa0571d2571b99666d743da053d0b6893764d921017b214ebe5306a86ceb2e`
- debug SHA-256 `d1b2092452e6ace4ae254819be3485ba42299f093347f1e8709bf7087cf7a7c7`
  (see [`docs/STATUS.md`](docs/STATUS.md) for the authoritative values)

## Manual device test matrix

Severity: **P0** blocks release, **P1** must fix before recommending, **P2** polish.
Rows without an entry in the execution log below remain **not executed**.

### A. Installation and launcher role

| ID | Test | Expected | Severity |
| --- | --- | --- | --- |
| A1 | Install release APK | Installs without ABI/SDK error | P0 |
| A2 | Launch from app list | Dashboard opens in landscape | P0 |
| A3 | Set as HOME, press Home | VOLT opens | P0 |
| A4 | Reboot, press Home | VOLT still opens; settings intact | P0 |
| A5 | Press Back from each screen | Returns to dashboard; never blank | P0 |
| A6 | Switch HOME back to stock | Stock launcher opens | P0 |

### B. Priority preservation (safety-critical)

| ID | Test | Expected | Severity |
| --- | --- | --- | --- |
| B1 | Engage reverse gear | Stock camera appears immediately above VOLT | P0 |
| B2 | Incoming phone call | Dialer/call UI takes priority; audio intact | P0 |
| B3 | Start Android Auto / projection | Projection takes over; VOLT does not intercept | P0 |
| B4 | System dialog or volume overlay | Appears above VOLT | P1 |
| B5 | Sleep / ignition off / on | Unit sleeps and wakes normally | P0 |

### C. Layout and input

| ID | Test | Expected | Severity |
| --- | --- | --- | --- |
| C1 | 1024 × 600 actual panel | No clipping; dashboard fits | P0 |
| C2 | Tap every rail item | Correct screen opens | P0 |
| C3 | Tap all dashboard cards | Correct destination/action | P1 |
| C4 | RHD toggle | Rail and panel swap; content intact | P1 |
| C5 | Font scale 1.3× | Text reflows; screens scroll | P1 |
| C6 | Long-press dock app | Pin/hide/info menu appears | P1 |
| C7 | Theme each of seven themes + custom accent | Readable contrast; no stale colours | P1 |
| C8 | Reorder panel widgets with up/down arrows | Order persists after reboot; buttons disable at ends | P1 |
| C9 | Reorder navigation/quick-action cards | Dashboard honours the stored order | P2 |
| C10 | Edit dock shortcuts (select 5, save) | Exactly five appear; clearing works | P1 |

### D. Media

| ID | Test | Expected | Severity |
| --- | --- | --- | --- |
| D1 | No notification access | Explicit permission prompt, not fake track | P0 |
| D2 | Grant access, play music | Real title/artist/session shown | P0 |
| D3 | Play/pause/next/previous | Commands affect the real player | P0 |
| D4 | Unsupported command | Button disabled or message; no pretend success | P1 |
| D5 | Lock screen / other app | Session updates continue | P1 |
| D6 | Track with no artwork | Neutral placeholder, no crash | P2 |
| D7 | Two active sessions, set preferred player | Preferred player wins; Automatic restores fallback order | P1 |
| D8 | Change track while artwork is visible | Old cover disappears immediately; no stale image | P1 |

### E. GPS and trip

| ID | Test | Expected | Severity |
| --- | --- | --- | --- |
| E1 | Permission denied | “GPS permission required”; no crash | P0 |
| E2 | GPS disabled | “GPS off”; no fake speed | P0 |
| E3 | Indoor, no fix | “Waiting for GPS fix”; gauge shows `--` | P0 |
| E4 | Outdoor drive | Real speed within reason; label says GPS | P0 |
| E5 | Stationary | Speed 0, trip distance does not grow | P1 |
| E6 | Trip reset | Distance/time reset with confirmation | P1 |
| E7 | Reboot | Persisted trip restored | P2 |
| E8 | Lose GPS fix while driving (tunnel/covered) | Speed/heading disappear after ~15 s; “GPS stale” shown | P1 |

### F. Weather and connectivity

| ID | Test | Expected | Severity |
| --- | --- | --- | --- |
| F1 | No city configured | Neutral “not configured” state | P1 |
| F2 | Valid city + internet | Real temperature and condition | P1 |
| F3 | Airplane mode | Cached data labelled cached; error shown | P1 |
| F4 | Wi-Fi on/off | Status strip reflects reality | P1 |
| F5 | Bluetooth audio connected | Device name shown | P2 |
| F6 | Invalid city | “No match” message | P2 |

### G. Navigation handoff

| ID | Test | Expected | Severity |
| --- | --- | --- | --- |
| G1 | No map app selected | “Choose” state | P1 |
| G2 | Select map app, navigate | Map opens with destination/`geo:` intent | P0 |
| G3 | No map app installed | Explanatory message; no crash | P1 |
| G4 | Home destination | Handoff uses configured home string | P2 |

### H. OBD-II (optional)

| ID | Test | Expected | Severity |
| --- | --- | --- | --- |
| H1 | No adapter paired | Clear instructions; no fake data | P1 |
| H2 | Adapter paired, ignition off | Connection error, not zeros | P1 |
| H3 | Adapter connected | Adapter name/version; supported PIDs only | P1 |
| H4 | Read DTCs | Read-only stored codes; never clears | P0 (safety) |
| H5 | Unsupported PID | Explicit “no data”, not 0 | P1 |
| H6 | Disconnect mid-session | Error state; UI returns to safe state | P1 |
| H7 | Enable auto-reconnect, pull adapter | At most two retries (2 s/4 s), then error; no loop | P1 |

### I. Settings, backup, Focus and screensaver

| ID | Test | Expected | Severity |
| --- | --- | --- | --- |
| I1 | Change theme/layout, reboot | Persisted | P1 |
| I2 | Export backup | JSON share sheet; valid file | P1 |
| I3 | Import own backup | Settings restored; confirmation shown | P1 |
| I4 | Import foreign/newer JSON | Rejected with message; settings unchanged | P1 |
| I5 | Reset settings | Confirmation; defaults restored | P1 |
| I6 | Hide all panel widgets | Panel collapses; content expands | P2 |
| I7 | Focus on/off | Panel hides/returns; media and controls remain | P1 |
| I8 | Screensaver idle / tap | Appears after timeout; tap dismisses | P1 |
| I9 | Reduce Motion | Screensaver drift stops | P2 |
| I10 | Minimal mode | Shell replaced; return control works | P1 |
| I11 | Theme preview | Contrast ratios shown; low-contrast custom accent warns | P2 |

### J. Stability and performance

| ID | Test | Expected | Severity |
| --- | --- | --- | --- |
| J1 | 30-minute session with media/GPS | No leak, ANR or crash | P0 |
| J2 | Rapid screen switching | No crash; state stays correct | P1 |
| J3 | Low memory warning | App survives; icons reload | P2 |
| J4 | Crash injection (debug) | Local log written; app restarts | P2 |
| J5 | 12-hour idle | No visible battery/animation drain | P2 |

## Execution log — K2501, 2026-12-13

Device: Allwinner K2501, `mercury_demo2`, Android 10 / API 29, 1024 × 600 @ 160 dpi.
Release artifact: `52aa0571d2571b99666d743da053d0b6893764d921017b214ebe5306a86ceb2e`.
The installed APK was pulled back and compared; it was byte-identical to the release artifact.

| ID | Result | Evidence / note |
| --- | --- | --- |
| A1 | **PASS** | `adb install -r` → `Success`; package 1.1.0 / versionCode 2 |
| A2 | **PASS** | MainActivity resumed; no `FATAL EXCEPTION` |
| A3 | **FAIL (firmware)** | VOLT selected in Default Home, but Home resumed the stock launcher |
| A4 | **FAIL (firmware)** | Selection persisted across reboot, but Home still resumed stock |
| A5 | **PASS** | Settings → Back returned to dashboard; second Back stayed on dashboard |
| A6 | **PASS** | `set-home-activity com.android.launcher` → `Success`; Launcher radio checked |
| B1–B5 | **NOT RUN** | Requires physical reverse, incoming call, projection and sleep/ignition |
| C1 | **PASS** | All six screens rendered at 1024 × 600; no clipping observed in the UI dumps |
| C2 | **PASS** | Each rail item opened its screen |
| C3 | **NOT RUN** | Every dashboard card was not individually exercised |
| C4 | **NOT RUN** | RHD toggle not exercised in this session |
| C5 | **NOT RUN** | Font scale not changed |
| C6 | **NOT RUN** | Long-press menu not exercised |
| C7 | **PARTIAL** | Theme contrast preview passed; all seven themes were not visually checked |
| C8 | **PASS** | Media player moved below Navigation shortcut; order survived force-stop/relaunch; restored |
| C9 | **NOT RUN** | Card reorder not exercised |
| C10 | **PASS** | Five preselected; saving four removed one from the dock; saving five restored it |
| D1 | **PASS** | Revoking notification access showed an explicit permission state, no fake track |
| D2–D8 | **BLOCKED** | No active media session; the vendor local player exposed none |
| E1 | **NOT RUN** | Permission-denied path was not exercised |
| E2 | **NOT RUN** | GPS-disabled path was not exercised |
| E3 | **PASS** | Provider enabled/started, no fix indoors; UI showed “Waiting for GPS fix” and `--` |
| E4–E8 | **BLOCKED / NOT RUN** | No satellite fix; stale-fix and trip transitions not exercised |
| F1 | **PASS** | No city configured; neutral “Add a weather location” state |
| F2–F6 | **NOT RUN** | No city, offline/online weather or invalid-city test was performed |
| G1 | **PASS** | Navigation screen showed “Not selected / Choose” |
| G2–G4 | **NOT RUN** | No map app selection or destination handoff was performed |
| H1 | **N/A** | A paired `OBDII` adapter was already present |
| H2 | **PASS (error path)** | Selecting the adapter ended in “Timed out waiting for adapter”; no zeros or invented data |
| H3–H7 | **BLOCKED** | No adapter initialisation, PIDs, DTC read or reconnect was reached |
| I1 | **PARTIAL** | App, notification listener, location mode and selected-home state survived reboot; theme/layout change was not cycled |
| I2–I5 | **NOT RUN** | Backup/restore/reset not exercised |
| I6–I10 | **NOT RUN** | Panel/Focus/screensaver/minimal-mode checks not repeated |
| I11 | **PASS** | WCAG preview reported text 18.1:1, secondary 9.4:1, accent 5.7:1 |
| J1–J5 | **NOT RUN** | No 30-minute or 12-hour soak; no rapid-switch or low-memory run |

Observed device identity and command excerpts are recorded in
[`docs/K2501_HARDWARE_FINDINGS.md`](docs/K2501_HARDWARE_FINDINGS.md).

## Evidence log template

For each manual run, record:

```text
Date:
Build SHA-256:
Device model / Build fingerprint:
Android version / SDK:
Display / density:
Tester:
Result per ID: PASS / FAIL / BLOCKED
Notes, screenshots, logcat excerpt:
```

## Release gate

A build may be described as **release-candidate verified** only when:

1. All four Gradle tasks pass.
2. Unit tests pass with 0 failures.
3. Lint has 0 errors.
4. APK identity, signature and SHA-256 are recorded.
5. The P0 manual matrix has been executed on the target unit without failures.

As of v1.1.0, items 1–4 are satisfied. Item 5 is **partially** satisfied: install, launch,
Back, layout, dock/widget persistence and several honest-state checks passed on one K2501, but
A3/A4 are blocked by the firmware's stock-launcher pin and the safety-critical B1–B5 checks
were not executed. The release is therefore **not** fully device-verified. Instrumentation and
UI tests remain absent because the build host has no emulator; adding them without executing
them would not be evidence.

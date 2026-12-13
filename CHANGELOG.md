# Changelog

All notable changes to VOLT are documented here. The project follows a simple
`MAJOR.MINOR.PATCH` scheme. Dates are ISO 8601.

## [1.1.0] — 2026-12-12, updated 2026-12-13

Reliability and customisation release. Build-verified and **partially device-verified** on
one K2501 (2026-12-13).

### Added

- **Dashboard customisation** — move widgets up/down from Settings, reorder the dashboard
  navigation/quick-action cards, and choose up to five dock shortcuts from an app picker.
- **Preferred media player** — when several sessions exist, the chosen player wins;
  “Automatic” keeps the previous deterministic behaviour.
- **OBD auto-reconnect** — optional bounded reconnect (two attempts, 2 s / 4 s backoff) plus
  explicit `INITIALIZING`, `DISCOVERING_PIDS` and `RECONNECTING` states.
- **Theme contrast check** — a theme preview reports WCAG 2.1 contrast for text,
  secondary text and accent colours, and warns when a custom accent falls below 4.5:1.
- **New pure policies with unit tests** — `DashboardLayoutPolicy`, `GpsFreshness`,
  `MediaSelectionPolicy`, `ObdConnectionPolicy`, `ColorContrast`.

### Changed

- **GPS honesty** — speed and heading are dropped when the fix is stale (> 15 s) or
  implausible, and a timer clears live values if no fresh fix arrives. The UI says
  “GPS stale” instead of showing an old speed.
- **Media artwork** — the previous track’s cover is cleared immediately when the track
  changes or the new track has no artwork; artwork is decoded at ≤ 256 × 256.
- **Media session selection** — deterministic order (preferred → previous active → playing
  with metadata → first) instead of controller-map ordering.
- **OBD reliability** — serialised socket I/O, a 25 s connect watchdog, interruptible reads,
  stale-value timestamps, a faster PID timeout and guarded connection attempts.
- **Screensaver lifecycle** — timer and visibility moved into `ScreensaverController`, which
  stops cleanly on `onStop`/`onDestroy` and never double-starts.
- **Settings** — new `preferredMediaPlayer` and `obdAutoReconnect` fields with backward
  compatible JSON decoding.

### Fixed

- Stale GPS speed could remain on screen after the fix was lost.
- Media artwork from the previous track could remain after a track or session change.
- OBD could retry endlessly and reset its attempt counter; busy states could race.
- Widget order was stored but had no user interface.
- **Device-found:** `InfoPanelView` could crash while re-inflating its children
  (“specified child already has a parent”); reordering now happens inside the inflated
  container.
- **Device-found:** the dock editor did not preselect the effective fallback dock; it now
  shows the same five apps the dashboard actually uses.

### Verification

- `:app:assembleDebug` — pass
- `:app:testDebugUnitTest` — 70 tests, 0 failures, 0 skipped
- `:app:lintDebug` — 0 errors, 222 warnings
- `:app:assembleRelease` — pass, signed (APK Signature Scheme v2)
- Package `com.volt.launcher` 1.1.0 (versionCode 2), minSdk 29, targetSdk 29, `VOLT`
- Release APK SHA-256 `52aa0571d2571b99666d743da053d0b6893764d921017b214ebe5306a86ceb2e`
- Debug APK SHA-256 `d1b2092452e6ace4ae254819be3485ba42299f093347f1e8709bf7087cf7a7c7`

### Device evidence

- Installed and launched on a K2501 (Android 10, 1024 × 600, `armeabi-v7a`). The pulled
  `base.apk` was byte-identical to the release artifact above.
- Passed: six-screen rendering, rail navigation, Back, app drawer, notification-access
  denial state, no-session media state, theme contrast preview, dock editor save/restore,
  widget-order persistence, reboot persistence, honest GPS no-fix and OBD timeout states.
- Blocked/failed: this firmware pins Home to `com.android.launcher` even after VOLT is
  selected; real media, outdoor GPS, weather, map handoff and OBD data were not exercised.
- Full evidence: [`docs/K2501_HARDWARE_FINDINGS.md`](docs/K2501_HARDWARE_FINDINGS.md).

### Known limitations

- **Partial physical device testing only.** Home takeover is firmware-blocked; reverse
  camera, calls, projection, sleep/wake, media playback, outdoor GPS, weather, map handoff,
  OBD data and long-run stability remain unverified.
- Instrumentation and UI tests are still absent: the build host has no emulator. All 70 tests
  are JVM unit tests.
- K2501 CAN, illumination, reverse, ignition and fuel signals remain unimplemented because no
  public interface has been verified.
- English-only resources; no OTA update channel; release uses v2 APK signing only.

## [1.0.0] — 2026-12-11

First complete, build-verified release. Not yet tested on a physical head unit.

### Added

- **Cockpit shell** — 1024 × 600 landscape HOME activity with quick strip, navigation rail,
  content area, information panel and mini media bar; LHD and RHD layouts.
- **Midnight EV design system** — seven named themes (Midnight EV, Daylight High-Contrast,
  Night Vision, Electric Cyan, Graphite, Deep Purple, Aurora Green) plus a custom accent,
  automatic day/night, Night-mode dimming and live recolouring of XML and custom views.
- **Dashboard** — clock, weather, media card, navigation shortcut, quick actions, GPS speed
  and trip, connectivity summary and application dock; per-widget visibility.
- **Application drawer** — `LauncherApps` discovery, search, alphabetical/usage/recent sort,
  favourites, recents, pin to dock, hide and app-info actions.
- **Media centre** — notification-listener gateway, `MediaSessionManager` discovery, real
  metadata and artwork, seek bar, transport controls with honest capability reporting,
  session selection and manual refresh.
- **Navigation handoff** — preferred map app selection, `geo:` intent handoff, optional home
  destination, GPS status that never blocks the handoff.
- **Vehicle screen** — Canvas speed gauge, compass, GPS trip distance/time, driving-mode
  chips, connectivity state, evidence-gated capability cards, diagnostics.
- **Connectivity centre** — Wi-Fi, Bluetooth (including audio device), mobile/ethernet,
  validated internet and GPS provider state from public framework APIs.
- **Driving modes** — Park, Drive, Night, Passenger and Minimal, plus VOLT Focus.
- **Screensaver** — safe in-app clock/media overlay with slow drift, tap to dismiss and
  Reduce Motion support.
- **Settings** — appearance, custom accent, RHD, layout/widget visibility, driving mode,
  screensaver, units, weather geocoding/current location, navigation, dock, hidden apps,
  permissions, diagnostics, backup/restore, reset and about.
- **Backup and restore** — versioned JSON export/import with schema validation and
  debug-telemetry stripping.
- **Diagnostics** — device profile, display metrics, permission state, capability report,
  media/GPS/OBD state and local crash logs (never uploaded).
- **Optional OBD-II** — Bluetooth SPP ELM327 client, adapter initialisation, supported-PID
  detection, read-only PID polling and read-only stored DTCs.
- **K2501 detection** — public `Build` field inspection with explicit `Unavailable` results
  for every unverified vendor signal.
- **Unit tests** — 48 JVM tests across settings, themes, trip math, ELM327, backup, voice
  parsing, weather and app sorting.
- **Documentation** — architecture, design system, hardware compatibility, K2501 policy,
  build guide, install/rollback, test plan, security, audit, checklist and status.

### Verification

- `:app:assembleDebug` — pass
- `:app:testDebugUnitTest` — 48 tests, 0 failures, 0 skipped
- `:app:lintDebug` — 0 errors, 220 warnings
- `:app:assembleRelease` — pass, signed (APK Signature Scheme v2)
- Package `com.volt.launcher` 1.0.0, minSdk 29, targetSdk 29, `VOLT`
- Release APK SHA-256 `30c818a707a17ba2e0e3d5947dfc3eddd90511f4b2b97b7a9c4b1be1e6eae37c`
- Debug APK SHA-256 `24cc76e9b39e6072a5a5adb6659315d58984139f663303c76db90ad12e281031`

### Known limitations

- **No physical device testing.** Boot, HOME selection, camera/call/projection priority,
  touch calibration, audio routing and real media/GPS/OBD behaviour are unverified.
- K2501 CAN, illumination, reverse, ignition and fuel signals are not implemented because no
  public interface has been verified.
- English-only resources.
- No instrumentation or UI tests.
- No OTA update channel; manual APK install only.
- Release uses v2 APK signing only (v1/v3 false).

### Security

- No root, firmware or system-property changes.
- Cleartext traffic disabled; only two Open-Meteo HTTPS endpoints.
- No analytics, telemetry, accounts or trackers.
- `RECORD_AUDIO` intentionally absent; voice input uses the system recognizer intent.
- App data excluded from Android cloud backup.
- `armeabi-v7a` ABI filter added as a guard for future native dependencies.

## [0.1.0] — 2026-12-11

- Initial scaffold: Gradle/AGP project, manifest HOME/LAUNCHER entry, base resources,
  theme/settings/domain foundations and repository structure. Superseded by 1.0.0 before
  any public release.

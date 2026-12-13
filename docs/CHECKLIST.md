# Implementation and Verification Checklist

`[x]` = completed and verified where possible. `[ ]` = not done or not verifiable on this
build host. A K2501 unit was used on 2026-12-13; checked device items below refer to that one
unit only.

## Project foundation

- [x] Separate Git repository at `POCO-DEV/VOLT`
- [x] Gradle wrapper 9.9.3, AGP 9.5.3, JDK 17
- [x] Single `:app` module, namespace `com.volt.launcher`
- [x] `minSdk = 29`, `targetSdk = 29`, `compileSdk = 37`, `compileSdkMinor = 1`
- [x] `armeabi-v7a` ABI filter
- [x] Minimal pinned dependencies (Core KTX, Lifecycle, coroutines)
- [x] ViewBinding and BuildConfig enabled
- [x] Lint `abortOnError = true`
- [x] Release signing via gitignored `keystore.properties` + `keys/`
- [x] MIT license
- [x] Public GitHub repository

## Manifest and safety

- [x] `MAIN` + `HOME` + `LAUNCHER` activity, landscape, singleTask
- [x] Notification listener service with system bind permission
- [x] FileProvider for backup/crash-log sharing, `exported=false`
- [x] Package visibility queries for launcher, `geo:`, HTTPS, speech
- [x] No overlay, accessibility, admin, camera, storage or mic permissions
- [x] `RECORD_AUDIO` removed (system recognizer used instead)
- [x] `allowBackup=false`, cleartext traffic disabled
- [x] No root, `su`, system-property or firmware code
- [x] Reverse camera / calls / projection not intercepted

## Resources and design

- [x] Base colors, strings, dimens, themes, dialog theme
- [x] 48 vector drawables and launcher icons
- [x] `activity_main.xml` shell with quick strip, rail, content, panel, mini bar
- [x] Six screen layouts, widget layouts, item layout
- [x] Every `R.id.*` reference resolves to a real view
- [x] Seven named themes + custom accent
- [x] Automatic day/night and Night dimming
- [x] Live recolouring of XML and custom views
- [x] LHD/RHD re-attachment
- [x] Canvas clock, speed gauge, compass
- [x] Quick strip, mini bar, nav rail, info panel, dock, media card
- [x] Minimal mode view and safe screensaver
- [x] Consistent spacing, radii, typography and state colours

## Core logic

- [x] Immutable `AppSettings` with `sanitized()` repair
- [x] Pure JSON `SettingsCodec` with schema guard
- [x] `SettingsRepository` with `StateFlow` + persistence
- [x] `BackupCodec` export/import with validation
- [x] Trip persistence separate from settings reset
- [x] Weather parser, geocoding and offline cache
- [x] GPS permission/provider/fix state and honest speed
- [x] `TripTracker` with accuracy and jump rejection
- [x] Media session discovery and transport capability mapping
- [x] Connectivity monitor (Wi-Fi, Bluetooth, mobile/ethernet, internet, GPS)
- [x] ELM327 parser, SPP client, supported PIDs, read-only DTCs
- [x] Evidence-gated vehicle provider and K2501 detector
- [x] Voice command parser
- [x] Diagnostics and local crash logger
- [x] Manual dependency container
- [x] `AppSortEngine` extracted for tests
- [x] `DashboardLayoutPolicy` (order, move, visibility guard, normalise)
- [x] `GpsFreshness` (stale/implausible speed and heading)
- [x] `MediaSelectionPolicy` (preferred/previous/playing order)
- [x] `ObdConnectionPolicy` (busy states, reconnect bounds, value freshness)
- [x] `ColorContrast` (WCAG ratio and readable text choice)
- [x] `ScreensaverController` (timer and visibility lifecycle)
- [x] Bounded OBD auto-reconnect with explicit lifecycle states
- [x] Media artwork cleared on track/session change

## Screens and shell

- [x] `MainActivity` wiring, observers, immersive mode, Back handling
- [x] Theme/RHD/shell-mode application
- [x] Screen cache and lazy creation
- [x] Deep actions: app launch, map handoff, dialogs, permissions, backup, reset
- [x] Dashboard with real state and widget visibility
- [x] Dashboard widget/card ordering and dock-shortcut editor
- [x] Preferred media player picker
- [x] Theme contrast preview
- [x] Apps screen with search, sort, pin, hide, info
- [x] Media screen with seek and honest states
- [x] Navigation screen with preferred map and destination
- [x] Vehicle screen with GPS, OBD, connectivity, capabilities, diagnostics
- [x] Settings screen with all documented controls
- [x] Focus, driving modes, minimal mode, screensaver timer
- [x] Media keys and voice results handled
- [x] Notification access request path
- [x] Diagnostics report

## Tests

- [x] `SettingsCodecTest`
- [x] `BackupCodecTest`
- [x] `ThemeResolverTest`
- [x] `TripTrackerTest`
- [x] `Elm327ParserTest`
- [x] `VoiceCommandParserTest`
- [x] `WeatherParserTest`
- [x] `AppSortEngineTest`
- [x] `DashboardLayoutPolicyTest`
- [x] `GpsFreshnessTest`
- [x] `MediaSelectionPolicyTest`
- [x] `ObdConnectionPolicyTest`
- [x] `ColorContrastTest`
- [x] 70 tests pass, 0 failures, 0 skipped
- [ ] Instrumentation tests
- [ ] UI / screenshot tests

## Build and release

- [x] `:app:assembleDebug` passes
- [x] `:app:testDebugUnitTest` passes
- [x] `:app:lintDebug` passes (0 errors, 222 warnings)
- [x] `:app:assembleRelease` passes
- [x] Release APK signed, v2 verified
- [x] Package/SDK/label verified with `aapt`
- [x] No native libraries in APK
- [x] Release/debug SHA-256 recorded
- [x] Certificate SHA-256 recorded
- [x] Installed on a K2501; pulled APK byte-identical to release artifact
- [x] Device-found `InfoPanelView` reinflate crash fixed
- [x] Device-found dock-editor preselection fixed
- [x] Keystore and passwords excluded from Git
- [x] Version 1.1.0 / versionCode 2

## Documentation

- [x] `README.md`
- [x] `ARCHITECTURE.md`
- [x] `DESIGN_SYSTEM.md`
- [x] `K2501_INTEGRATION.md`
- [x] `HARDWARE_COMPATIBILITY.md`
- [x] `BUILD_GUIDE.md`
- [x] `INSTALLATION.md`
- [x] `ROLLBACK.md`
- [x] `INSTALL_AND_ROLLBACK.md`
- [x] `TEST_PLAN.md`
- [x] `SECURITY.md`
- [x] `CHANGELOG.md`
- [x] `docs/STATUS.md` with real command output
- [x] `docs/AUDIT.md`
- [x] `docs/MASTER_AUDIT.md`
- [x] `docs/K2501_HARDWARE_FINDINGS.md`
- [x] `docs/CHECKLIST.md`
- [x] `docs/IMPLEMENTATION_PLAN.md`
- [x] `docs/COMPLETION_REPORT.md`

## Repository hygiene

- [x] No APK, keystore, password or local SDK path committed
- [x] `.gitignore` covers build outputs, IDE files, keys and captures
- [x] Initial scaffold pushed to `origin/main`
- [x] Final feature work committed and pushed
- [x] Duesy / APK-Lab untouched

## On-device verification (K2501, 2026-12-13)

- [x] Install release APK on a K2501 unit
- [x] Launch without a crash; all six screens render at 1024 × 600
- [x] Verify rail navigation and Back handling
- [x] Verify app drawer and connectivity status
- [x] Verify theme contrast preview
- [x] Verify widget-order persistence after force-stop
- [x] Verify dock editor preselect, save-4 and restore-5
- [x] Verify notification-access denial/allow states
- [x] Verify no-fix GPS state is honest (`--`, “Waiting for GPS fix”)
- [x] Verify OBD timeout is an error, not zeros
- [x] Verify app/permission/selected-home state survives reboot
- [x] Record device fingerprint and installed APK SHA-256
- [x] Restore the stock launcher as the selected HOME app
- [ ] Select VOLT as HOME and have Home open VOLT — **blocked by firmware pinning**
- [ ] Verify reverse camera priority
- [ ] Verify phone-call priority
- [ ] Verify projection priority
- [ ] Verify sleep / ignition behaviour
- [ ] Verify real media session discovery and transport
- [ ] Verify GPS speed, heading and trip with a real fix
- [ ] Verify weather online and cached
- [ ] Verify map handoff
- [ ] Verify Bluetooth OBD connection, PIDs and DTC read
- [ ] Verify RHD, font scale and all seven themes on the real panel
- [ ] Verify preferred media player with two sessions
- [ ] Verify stale GPS hiding and bounded OBD reconnect on hardware
- [ ] Run the full manual matrix in `TEST_PLAN.md`
- [ ] Run 30-minute and 12-hour stability tests

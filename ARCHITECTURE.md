# VOLT Architecture

## Design constraints

| Constraint | Decision |
| --- | --- |
| Android 10 automotive head unit | `minSdk = 29`, `targetSdk = 29` |
| 1024 × 600 landscape | Fixed landscape activity, dp-based layout, scrollable detail screens |
| armeabi-v7a / 32-bit memory | No native dependencies, bitmap caches, no heavyweight UI toolkit |
| Launcher priority | One HOME/LAUNCHER activity; no overlays or accessibility interception |
| Genuine data only | Framework APIs, GPS, Open-Meteo and an optional ELM327 adapter |
| Native UI | Kotlin + XML + custom `View`/Canvas; no Compose, Flutter, RN or WebView |

The app is a single Gradle module (`:app`). It has no third-party runtime libraries beyond
AndroidX Core, Lifecycle and Kotlin coroutines.

## Package map

```
com.volt.launcher
├── MainActivity.kt              Cockpit shell, navigation, lifecycle, deep actions
├── VoltApp.kt                   Application, crash logger, dependency container
├── applications/                LauncherApps discovery, icons, sorting
├── connectivity/                Wi-Fi, Bluetooth, network and GPS framework state
├── core/
│   ├── common/                  Signal, Capability, drawing and formatting helpers
│   ├── config/                  Settings model, JSON codec, persistence, layout policy
│   ├── diagnostics/             Local crash logging and diagnostics collection
│   └── navigation/              Destination enum for the six main screens
├── dashboard/                   Open-Meteo client, parser and weather state
├── data/                        Manual dependency container
├── design/
│   ├── components/              ClockView, SpeedGaugeView, CompassView, UiKit
│   └── theme/                   Palette catalogue, resolver, XML recolouring, contrast
├── integration/obd/             ELM327 parser, SPP client, repository and reconnect policy
├── media/                       Notification listener, session selection policy, bridge
├── settings/                    Voice command parser
├── ui/                          Screen base class, six screens and ScreensaverController
├── vehicle/                     GPS trip tracker, freshness policy, vehicle-provider registry
└── widgets/                     Quick strip, rail, dock, cards, mini bar, screensaver
```

## Runtime composition

`VoltApp` creates one `AppContainer`. The container owns the long-lived repositories:

- `SettingsRepository` — JSON settings in `SharedPreferences`, exposed as `StateFlow`.
- `ApplicationsRepository` — launchable app list and 96 px icon cache.
- `MediaRepository` — active `MediaController`, transport commands, artwork cache.
- `WeatherRepository` — Open-Meteo fetch, geocoding and cached snapshot.
- `LocationRepository` — GPS updates, trip accumulation and persisted trip state.
- `ConnectivityMonitor` — Wi-Fi, Bluetooth profile, network and GPS provider state.
- `ObdRepository` — optional ELM327 connection, PID polling and read-only DTCs.
- `VehicleProviderRegistry` — capability reporting and K2501 detection.

Repositories expose immutable state through `StateFlow`. `MainActivity` collects each flow
in its own `CoroutineScope` (`appScope`, main dispatcher) and pushes the newest snapshot to
the shell widgets and the active screen. Repositories do blocking work on `Dispatchers.IO`.

Decision logic that must be deterministic is extracted into small pure objects so it can be
unit-tested without Android: `DashboardLayoutPolicy` (widget order/visibility),
`GpsFreshness` (speed/heading plausibility and staleness), `MediaSelectionPolicy` (which
session is active), `ObdConnectionPolicy` (busy states, reconnect bounds, value freshness)
and `ColorContrast` (WCAG ratios). The screensaver timer and visibility live in
`ScreensaverController` rather than in the activity.

`MainActivity.appScope` is cancelled in `onDestroy`. It is intentionally not a
`lifecycleScope` inside `repeatOnLifecycle` because the shell must keep its state while
another app (navigation, media, phone) is in front.

## Screen model

`ui/Screen.kt` is a small base class:

```kotlin
abstract class Screen(host, container, layoutRes) {
    val root: View = host.layoutInflater.inflate(layoutRes, host.contentFrame, false)
    open fun applyPalette(palette: VoltPalette)
    open fun onSettings(settings: AppSettings)
    open fun onMedia(state: MediaUiState)
    open fun onApps(apps: List<InstalledApp>)
    open fun onConnectivity(state: ConnectivityState)
    open fun onGps(state: GpsState)
    open fun onWeather(state: WeatherUiState)
    open fun onObd(state: ObdState)
    open fun onResume()
    open fun onPause()
}
```

Screens are created lazily in `MainActivity.open()` and cached in a map. Opening a screen
adds its `root` to `contentFrame`, then immediately supplies the latest snapshot of every
state. No screen performs its own network or sensor access.

The shell is composed of:

```
FrameLayout root
└── LinearLayout shellRoot            (hidden in Minimal mode)
    ├── QuickStripView                44 dp status strip
    ├── LinearLayout body
    │   ├── NavRailView               76 dp rail (left or right)
    │   ├── FrameLayout contentFrame  active Screen
    │   └── InfoPanelView             268 dp clock/weather/connectivity/vehicle/dock
    └── MiniBarView                   52 dp media bar
├── MinimalScreenView                 Minimal driving mode
└── ScreensaverView                   safe in-app clock overlay
```

The information panel rebuilds its child order from `widgetOrder`, and the dashboard swaps
the navigation and quick-action cards when their stored order changes. Both use simple
up/down controls in Settings rather than drag-and-drop, which is unreliable in a moving
vehicle and hard to operate with a poorly calibrated touch panel.

`applyRhdLayout()` re-attaches the rail, content and information panel in the requested
order. `applyShellMode()` hides the information panel for Focus/Drive/MINIMAL, hides the
whole shell for MINIMAL, and hides the panel when the user has hidden every panel widget.

## Settings and persistence

`AppSettings` is an immutable data class. `SettingsCodec` is a pure-JSON codec with a
schema number. `sanitized()` repairs malformed data:

- unknown widget ids are removed and missing ids appended;
- widget order is normalised to the known set with duplicates removed;
- duplicate dock and recent entries are removed;
- empty widget visibility falls back to all widgets;
- the screensaver timeout is clamped to 30–1800 seconds.

`preferredMediaPlayer` is optional (`null` means automatic). `obdAutoReconnect` is a boolean
that only bounds retries; it never enables a connection without a configured adapter.

`BackupCodec` wraps the same settings JSON with `format = "volt-backup"`, a schema number,
`appVersion` and `exportedAt`. Debug-only mock telemetry is stripped from backups.
Imports reject foreign files, newer schemas and missing settings.

Trip distance and duration are stored separately in `SharedPreferences`, so a settings
reset does not silently destroy a trip record unless the user confirms the reset.

## Data sources

### Media

`MediaNotificationListener` is a `NotificationListenerService` used only as the permission
gateway for `MediaSessionManager`. The service does not display notification content.
`MediaRepository` finds active sessions, registers callbacks, polls playback position while
playing, decodes artwork off the main thread, and maps transport capabilities honestly.
Commands that the active session does not advertise return a visible message instead of
pretending to work. Session choice is deterministic (`MediaSelectionPolicy`): the user's
preferred player, then the previous active session, then a genuinely playing session with
metadata, then the first candidate. Artwork is cleared as soon as the track or session
changes so a previous cover can never be mistaken for the current track.

### GPS

`LocationRepository` requests `GPS_PROVIDER` at 1 Hz. Speed is accepted only when the fix
has a valid speed, a plausible range and reasonable accuracy. `GpsFreshness` drops speed or
heading when the fix is older than 15 s, accuracy is worse than 40 m, or the values are
non-finite/out of range. A timer clears live values if no fresh fix arrives, so the UI can
show “GPS stale” instead of an old speed. `TripTracker` uses the haversine distance and
rejects inaccurate fixes, sub-second segments, tiny movements and physically implausible
jumps. A GPS speed of zero is never interpreted as “parked”.

### Weather

`WeatherRepository` uses Open-Meteo (no API key) over HTTPS. The last successful raw JSON
response is cached with a timestamp, so the panel can show labelled cached data offline.
Geocoding uses the Open-Meteo geocoding endpoint. No location is sent unless the user has
configured a weather location.

### OBD-II

`Elm327Client` opens a Bluetooth SPP socket, runs AT initialisation, reads supported PIDs,
polls a fixed list of read-only PIDs and can request stored DTCs with `03`. It never sends a
clear-codes command. A missing adapter, unsupported PID or “NO DATA” response is reported
as an error, not as zero. `ObdRepository` exposes explicit `INITIALIZING`, `DISCOVERING_PIDS`
and `RECONNECTING` states, serialises socket I/O behind a mutex, closes a stalled connect
after a 25 s watchdog, timestamps values so stale readings are hidden, and retries at most
twice (2 s, then 4 s) when the user has enabled automatic reconnect.

### Vehicle provider

`VehicleProvider` returns `Signal.Available`, `Signal.PermissionRequired` or
`Signal.Unavailable` for every signal. The standard provider implements only GPS speed.
Illumination, reverse, ignition, fuel level and CAN status return `Unavailable` with a
reason. `K2501Detector` reports the real `Build` fields it inspected, but detection alone
never enables a vendor signal. See [`K2501_INTEGRATION.md`](K2501_INTEGRATION.md).

## Threading rules

- Main thread: views, StateFlow collection, dialogs, settings mutations.
- IO dispatcher: app discovery and icon decode, media artwork, weather HTTP, OBD socket.
- GPS callbacks arrive on the main looper; stale-expiry timers run on the main dispatcher.
- OBD socket reads/writes are serialised by a per-repository mutex; the watchdog cancels a
  stalled connect instead of blocking forever.
- Shared settings writes are guarded by a lock and written with `SharedPreferences.apply()`.
- UI lists are rebuilt only from the latest state snapshot; no background thread touches views.

## Failure behaviour

- A missing permission produces an explanatory state, not a crash or a fake value.
- A network or Bluetooth failure leaves the last genuine value visible and labels the error.
- A malformed settings or backup file falls back to defaults or is rejected with a message.
- Crash logs are written locally by `CrashLogger`; they are never uploaded.
- The launcher stays on the HOME screen when Back is pressed; Back never blanks the display.

## Deliberate non-goals

- No root, firmware, partition or system-property modification.
- No overlay over the reverse camera, dialogs, calls or projection.
- No invented K2501/CAN API, no simulated fuel gauge, no fake network state.
- No cloud account, analytics, advertising or remote configuration.

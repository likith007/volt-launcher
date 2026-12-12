# Security

## Scope

VOLT is a local, offline-first launcher. It has no account system, no backend, no analytics
and no remote configuration. This document describes the implemented security posture and
its limits. It is not a claim of formal certification.

## Permissions

| Permission | Why | Runtime request |
| --- | --- | --- |
| `INTERNET` | Weather over HTTPS | Install-time (normal) |
| `ACCESS_NETWORK_STATE` | Connectivity state | Install-time (normal) |
| `ACCESS_WIFI_STATE` | Wi-Fi state | Install-time (normal) |
| `BLUETOOTH`, `BLUETOOTH_ADMIN` | Bluetooth status and ELM327 SPP | Install-time on API 29 |
| `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` | GPS speed, compass, trip, current-location weather | Runtime, only when the feature is used |

Not requested: microphone, camera, storage, contacts, phone, SMS, overlay, accessibility,
device administrator, `WRITE_SECURE_SETTINGS`, `SYSTEM_ALERT_WINDOW`, package install or
system-level media-button capture.

`RECORD_AUDIO` was removed because voice input uses the system `RecognizerIntent`; VOLT never
records audio itself. On Android 10 the speech recognizer app holds the microphone.

## Exported components

| Component | Exported | Protection |
| --- | --- | --- |
| `MainActivity` | Yes | Intent filters for `MAIN`/`HOME`/`LAUNCHER` only; it is meant to be started by the system |
| `MediaNotificationListener` | Yes | `android:permission="android.permission.BIND_NOTIFICATION_LISTENER_SERVICE"`; only the system can bind |
| `FileProvider` | No | `exported=false`, `grantUriPermissions=true`; URIs are shared explicitly with `FLAG_GRANT_READ_URI_PERMISSION` |

No other components are declared. There are no exported broadcast receivers, no bound
services other than the notification listener, and no deep-link entry points beyond HOME and
LAUNCHER.

## Data handling

| Data | Storage | Leaves the device? |
| --- | --- | --- |
| Settings, theme, dock, widget order, preferred player, hidden apps | `SharedPreferences` (`volt_settings`), app-private | No |
| Trip distance/time | `SharedPreferences` | No |
| Cached weather JSON | `SharedPreferences` | No |
| Media metadata and artwork | Memory cache only | No |
| Crash logs | App-private `files/crashlogs/` (max 10 files) | Only when the user taps Share |
| Backup JSON | User-chosen destination via the share sheet | Only when the user exports |
| OBD PID values and DTCs | Memory only | No |

`android:allowBackup="false"` and `android:fullBackupContent="false"` prevent Android cloud
backup of app data. VOLT provides its own explicit, user-driven backup instead.

Exported backups never contain media libraries, crash logs, OBD history or third-party app
data. Debug-only mock telemetry is forced off in exports and imports.

## Network use

Two HTTPS endpoints, both Open-Meteo, both without an API key:

- `https://api.open-meteo.com/v1/forecast?…` — current weather.
- `https://geocoding-api.open-meteo.com/v1/search?…` — city lookup.

`android:usesCleartextTraffic="false"` blocks plain HTTP for the app. No query is sent unless
the user has configured a location or used “current location”. No device identifier, account
or advertising ID is attached. Weather responses are cached locally for offline display and
labelled as cached.

There is no certificate pinning. A system-trusted CA compromise or a hostile network could
observe or alter weather requests. The impact is limited to weather display; no credential
or personal data is transmitted. This is an accepted trade-off for a no-key public API.

## Signing and distribution

- Release builds are signed with a dedicated RSA 4096 key created for VOLT.
- The keystore (`keys/volt-release.jks`) and `keystore.properties` are gitignored and never
  published. Losing them prevents in-place updates; the app must be uninstalled first.
- Only APK Signature Scheme v2 is present (AGP default for `minSdk 29`). v2 is supported by
  Android 10.
- No update channel exists. Users install APKs manually and should verify the SHA-256
  published with each release.
- The debug keystore is standard and must never be used for a distributed build.

Recorded certificate SHA-256 for v1.0.0 and v1.1.0 (same key):

```
65:E8:7C:69:ED:34:05:D4:6C:D5:63:6B:7C:1C:8A:CA:D7:C6:32:88:74:81:FF:0F:08:F9:8A:A1:03:D1:F8:93
```

## Threat model and mitigations

| Threat | Mitigation |
| --- | --- |
| Malicious app binds to VOLT components | Notification listener requires the system bind permission; FileProvider is not exported |
| Path traversal through FileProvider | Only `files/crashlogs/` and `cache/` are exposed; URIs are generated internally |
| Malicious backup file | Schema and `format` validation; unknown/newer schema rejected; mock flag stripped; no code execution |
| Corrupt settings crash the launcher | `SettingsCodec.decode` falls back to defaults in `runCatching`; `sanitized()` repairs ranges |
| Cleartext interception | Cleartext traffic disabled; only HTTPS endpoints |
| Injected UI (WebView, JS bridge) | No WebView, no JavaScript, no dynamic code loading |
| Silent microphone/camera capture | No microphone, camera or storage permission; recognizer is a user-initiated system intent |
| Fake vehicle telemetry | Unsupported signals are explicitly `Unavailable`; debug mocks are debug-only and stripped from backups |
| Reverse camera / call interference | No overlays, no audio-focus hijack, no accessibility or projection interception |
| Privilege escalation | No root, `su`, system-property writes, `/system` changes or hidden vendor binder calls |
| Log data leakage | Crash logs stay app-private, capped at 10 files, shared only by explicit user action |

## Supply chain

- Runtime dependencies: AndroidX Core KTX, AndroidX Lifecycle Runtime/ViewModel, Kotlin
  coroutines. Versions are pinned in `app/build.gradle.kts`.
- No third-party SDKs, ad libraries, analytics or crash-reporting services.
- Unit-test-only dependencies: JUnit 4, `org.json`, coroutines-test.
- The Gradle wrapper is pinned to 9.9.3. Review dependency updates before accepting them.
- Builds fetch from Google Maven and Maven Central only.

## Privacy summary

- No account, telemetry, advertising ID or analytics.
- No location is sent unless the user configures weather.
- GPS stays on the device; trip data is local.
- Media metadata stays in memory and is never uploaded.
- Crash logs are local until the user shares one.
- Uninstalling removes app-private settings, trip data, cache and logs.

## Reporting a vulnerability

Open a private security advisory or a minimal issue at
<https://github.com/likith007/volt-launcher>. Do not include personal data, VINs, addresses,
keys or credentials. Include the build SHA-256, Android version, device model and
reproduction steps.

## Known limitations

1. No hardware security testing; the app has not run on the target unit.
2. No certificate pinning for the weather API.
3. The debug build is debuggable by design; distribute only the release APK.
4. Settings are not encrypted at rest. They contain preferences, not secrets.
5. There is no remote wipe or device management, by design.

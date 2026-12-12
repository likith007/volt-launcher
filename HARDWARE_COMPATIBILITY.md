# Hardware Compatibility

## Target device

| Property | Target |
| --- | --- |
| Head unit | Allwinner K2501-class Android automotive unit |
| Android version | 10 (API 29) |
| Display | 1024 × 600 landscape, roughly 7–9 inch |
| CPU ABI | `armeabi-v7a` (32-bit ARM) |
| Package | `com.volt.launcher` |
| Input | Capacitive touch; no hardware keyboard required |

VOLT is compiled for `armeabi-v7a` only. It contains no native libraries, so the ABI filter is
a guard against future native dependencies rather than a runtime requirement today. The APK
will install on 64-bit-capable devices that still support 32-bit apps; it will not install on
a device that exposes only `arm64-v8a`.

## Evidence levels

Every compatibility claim below carries an evidence tag:

- **Verified** — reproduced by an automated command on the build host.
- **Designed** — implemented against public Android APIs and reviewed in source, but not
  exercised on the target device.
- **Unverified** — depends on the specific unit, firmware or third-party app.
- **Unsupported** — deliberately not implemented.

| Area | Status | Notes |
| --- | --- | --- |
| Builds for API 29 / armv7 | **Verified** | Debug and release APKs build; `aapt` reports minSdk 29, targetSdk 29 |
| Release APK signature | **Verified** | APK Signature Scheme v2, RSA 4096 |
| Launcher HOME role | **Designed** | `MAIN` + `HOME` + `LAUNCHER` intent filters; user selects VOLT as HOME |
| 1024 × 600 layout | **Designed** | Fixed landscape shell sized for 600 dp height |
| Touch interaction | **Designed** | 44–60 dp touch targets; no hover or keyboard dependency |
| Media sessions | **Designed** | `MediaSessionManager`, requires notification access |
| GPS speed / trip | **Designed** | `GPS_PROVIDER`, requires location permission and outdoor fix |
| Wi-Fi / Bluetooth status | **Designed** | Public framework APIs |
| Navigation handoff | **Designed** | `geo:` intent to a user-selected installed map app |
| OBD-II over Bluetooth | **Designed** | ELM327-compatible SPP adapter; adapter and vehicle dependent |
| Weather | **Designed** | Open-Meteo over HTTPS; requires internet |
| Stock reverse camera | **Preserved by design** | VOLT never overlays or reserves the camera |
| Phone calls / projection | **Preserved by design** | VOLT does not intercept calls, audio focus or projection |
| K2501 CAN / illumination / reverse signals | **Unsupported** | No verified public interface; see [K2501_INTEGRATION.md](K2501_INTEGRATION.md) |
| Hardware installation on a real unit | **Unverified** | **No physical device testing has been performed** |

## Display and layout assumptions

- The activity is locked to landscape and configures itself for orientation, screen size,
  density and UI-mode changes without recreation.
- The shell is: 44 dp status strip, 76 dp navigation rail, flexible content area, 268 dp
  information panel, 52 dp mini bar. At 1024 × 600 this leaves roughly 660 dp of content
  width in LHD.
- Detail screens scroll vertically. The dashboard is laid out to fit without scrolling at
  600 dp height, but will still scroll if the system font scale is very large.
- Very low-density panels (below ~160 dpi) are not a target; text may feel large. Very high
  density panels are supported through dp/sp units and vector icons.
- If the panel reports a different aspect ratio (for example 1280 × 720), the layout still
  works; the content area simply gains width.

## Input assumptions

- A working touchscreen is required. There is no D-pad focus model, rotary controller or
  hardware-key navigation.
- The system Back gesture/button is handled: Back returns to the dashboard, then stays on
  the dashboard rather than blanking the screen.
- Media transport keys are handled while the activity is resumed (play/pause, next,
  previous). System-wide media-button capture is not used.

## Media compatibility

- Works with any app that publishes a `MediaSession` and exposes a `MediaController`.
- Requires the user to grant notification access to VOLT.
- Transport buttons are enabled only when the active session advertises the action. A
  disabled button is honest: the session cannot perform that command.
- When several sessions are active, a preferred player can be chosen in Settings; otherwise
  the previous active session wins, then a genuinely playing session with metadata.
- Artwork is decoded at reduced size (≤ 256 × 256) and cached. The previous cover is cleared
  immediately when the track or session changes, so a stale image is never shown.
- Some vendor media apps publish incomplete metadata. VOLT shows what the session reports
  and never invents a title or duration.

## GPS compatibility

- Uses `LocationManager.GPS_PROVIDER`; it does not request network or fused location.
- Speed is shown only when the fix carries a valid speed and is less than 15 s old.
  Otherwise the gauge shows `--` and the UI says “GPS stale” or “waiting”.
- Heading is hidden when the fix is stale or the bearing is invalid.
- Trip distance requires accurate fixes. A stationary or poor-accuracy fix does not
  accumulate distance.
- GPS is not required for navigation handoff, media, apps or settings.
- Head units with no GPS antenna will show “Waiting for a GPS fix” indefinitely, which is
  the honest state.

## Bluetooth OBD compatibility

- Requires a paired **ELM327-compatible** adapter exposing Bluetooth Serial Port Profile
  (SPP, UUID `00001101-…`). BLE-only adapters are not supported.
- Wi-Fi OBD adapters are not supported.
- Supported PIDs are read from the vehicle. Read-only mode requests stored DTCs (`03`); it
  never clears codes.
- Adapter quality, vehicle protocol and ignition state strongly affect reliability. A
  failure is reported as an error, not as a zero value.
- Automatic reconnect is optional and bounded: at most two retries (2 s and 4 s) after a
  dropped connection. It never loops indefinitely and never connects without a stored
  adapter address.
- Adapter values are timestamped; readings older than ~12 s are treated as stale and hidden.
- OBD is optional. No screen requires it.

## Connectivity compatibility

- Wi-Fi, Bluetooth and mobile/ethernet state come from public framework APIs.
- “Internet validated” reflects the system’s validated-network capability and can be false
  on captive portals or vendor-restricted networks.
- Some vendor firmware hides Bluetooth profile state; VOLT then shows fewer details rather
  than guessing.
- The app opens the system Wi-Fi, Bluetooth and location settings; it does not toggle
  radios itself.

## Known limitations

1. **No device testing yet.** Runtime behaviour on a K2501 unit — boot, HOME selection,
   camera priority, audio routing, touch calibration — is unverified.
2. **No CAN data.** Fuel, range, climate, illumination, reverse and ignition are not shown
   as vehicle values. Only GPS speed is available.
3. **English-only resources.** `resourceConfigurations` is limited to `en`.
4. **No widgets, shortcuts or notification dots.** The app is a purpose-built cockpit, not
   a general-purpose launcher clone.
5. **No multi-window or split-screen support guarantees.** The activity is designed for
   full-screen automotive use.
6. **No over-the-air updates.** Manual APK installation only.
7. **Some vendor units restrict background services.** Media discovery depends on the
   notification listener remaining enabled.

## If your unit differs

VOLT should still install and run on any Android 10+ landscape device that supports
`armeabi-v7a`, but only the K2501 profile is the design target. For a different unit:

- Check `adb shell getprop ro.product.cpu.abilist` for `armeabi-v7a`.
- Check the real display resolution and density with `adb shell wm size` and `wm density`.
- Confirm the HOME intent still resolves to the stock launcher before changing defaults.
- Report results with the evidence bundle described in
  [K2501_INTEGRATION.md](K2501_INTEGRATION.md).

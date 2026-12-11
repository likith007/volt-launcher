# Installation

> **No physical device testing has been performed.** These steps are written from the Android
> platform behaviour and the app's manifest. Follow them on a unit you can recover. Keep the
> stock launcher installed and do not disable it.

## What you need

- A built and signed APK: `app/build/outputs/apk/release/app-release.apk` (see
  [`BUILD_GUIDE.md`](BUILD_GUIDE.md)).
- ADB access to the head unit, or a file manager able to install APKs.
- The stock launcher package name, recorded **before** changing the HOME app.
- Optionally: a paired ELM327 Bluetooth adapter, a GPS antenna and an internet connection.

## Before you install

Record the current HOME app so rollback is trivial:

```bash
adb shell cmd package resolve-activity --brief \
  -a android.intent.action.MAIN \
  -c android.intent.category.HOME
```

The last line is the current launcher component, for example
`com.vendor.launcher/.LauncherActivity`. Save it somewhere off the device.

Also record the device profile:

```bash
adb shell getprop ro.build.version.release      # expect 10
adb shell getprop ro.product.cpu.abilist        # must include armeabi-v7a
adb shell wm size
adb shell wm density
```

## Install via ADB

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

Or copy the APK to the unit and open it with a file manager. Android will ask you to allow
installation from that source; allow it only for the file manager you trust.

If installation fails:

| Error | Meaning |
| --- | --- |
| `INSTALL_FAILED_NO_MATCHING_ABIS` | Device does not support `armeabi-v7a` |
| `INSTALL_FAILED_OLDER_SDK` | Device is below Android 10 |
| `INSTALL_PARSE_FAILED_NO_CERTIFICATES` | APK is unsigned or corrupt |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | A copy signed with a different key is installed; uninstall it first (this deletes app settings) |

## First launch

1. Open **VOLT** from the app list (do not set it as HOME yet).
2. The dashboard appears. Confirm the layout, touch response and that the status strip shows
   real network/GPS state.
3. Open **Settings** and work through the setup below.
4. Only after the app behaves correctly, set VOLT as the HOME app.

## Make VOLT the HOME app

### On the unit

- **Android 10 Settings → Apps → Default apps → Home app → VOLT**
  (the exact path varies by vendor; some units use *Settings → Home* or a dedicated
  “Default launcher” item).
- Press Home. If a chooser appears, select **VOLT** and choose **Always**.

### Via ADB

```bash
adb shell cmd package set-home-activity com.volt.launcher/.MainActivity
```

If the command is unavailable on your firmware, open the HOME settings screen directly:

```bash
adb shell am start -a android.settings.HOME_SETTINGS
```

Then choose VOLT. A reboot is not normally required, but some vendor firmware caches the
HOME role until reboot.

## Recommended first-run setup

| Feature | Steps | Permission |
| --- | --- | --- |
| Media | Settings → Permissions → Notification access → enable VOLT | Notification listener |
| GPS speed / trip | Settings → Permissions → Location → allow while using | Fine location |
| Weather | Settings → Weather → search a city or “Use current location” | Location or internet |
| Preferred map | Settings → Navigation → choose an installed map app; set a home destination | None |
| Dock | Long-press an app in the drawer → Pin to dock | None |
| Hidden apps | Long-press an app → Hide, or Settings → Hidden applications | None |
| Theme | Settings → Appearance → choose one of seven themes or a custom accent | None |
| RHD | Settings → Appearance → Right-hand drive | None |
| OBD (optional) | Settings → OBD-II → pair the adapter in system Bluetooth, then select it | Bluetooth |
| Backup | Settings → Backup & restore → Export | None |

Notifications access on Android 10 is under **Settings → Apps & notifications → Special app
access → Notification access**. Some vendor builds move it to **Settings → Notifications →
Notification access**.

## Permissions explained

| Permission | Used for | Required? |
| --- | --- | --- |
| `INTERNET` | Open-Meteo weather over HTTPS | Only for weather |
| `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE` | Connectivity status | No (status is just less detailed) |
| `BLUETOOTH`, `BLUETOOTH_ADMIN` | Bluetooth status and ELM327 connection | Only for OBD |
| `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` | GPS speed, compass, trip, “current location” weather | Only for GPS features |
| Notification listener access | Media session discovery | Only for media control |

VOLT does not request storage, contacts, phone, SMS, camera, microphone, overlay,
accessibility or “modify system settings” permissions.

## Post-install checks

```bash
# Package is installed and the HOME role resolves to VOLT
adb shell cmd package resolve-activity --brief \
  -a android.intent.action.MAIN -c android.intent.category.HOME

# App is running
adb shell dumpsys activity activities | grep -i volt | head

# Crash log (VOLT writes logs locally; export from Settings → Diagnostics)
adb logcat -d | grep -i 'com.volt.launcher' | tail -50
```

On the device, verify:

- [ ] Home opens VOLT and Back does not leave a blank screen.
- [ ] Touch targets respond; no clipped text at the panel’s real density.
- [ ] Notification access shows the real current track, or an explicit permission message.
- [ ] GPS shows “searching” indoors and a real speed outdoors; no fabricated 0 km/h.
- [ ] Weather loads over Wi-Fi and labels cached data when offline.
- [ ] The preferred map app opens with a `geo:` handoff.
- [ ] Reverse camera, phone calls and projection still take priority.
- [ ] Settings survive a reboot.
- [ ] Back, Home, media keys and the screensaver behave as expected.

## Things not to do

- Do not uninstall or disable the stock launcher until VOLT has been verified on the unit.
- Do not grant device-owner, root or accessibility privileges; VOLT does not need them.
- Do not install a build signed with a different key over an existing install; uninstall
  first and accept losing settings.
- Do not flash firmware or modify system partitions to install VOLT.

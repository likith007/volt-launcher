# Install and Rollback — One Page

> **Not tested on a physical K2501 unit.** Keep the stock launcher installed. Record its
> component first.

## Record the stock launcher

```bash
adb shell cmd package resolve-activity --brief \
  -a android.intent.action.MAIN -c android.intent.category.HOME
```

Save the result (for example `com.vendor.launcher/.LauncherActivity`).

## Install

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

Open **VOLT** from the app list. Check the layout, then configure:

- **Settings → Permissions → Notification access** for media.
- **Settings → Permissions → Location** for GPS.
- **Settings → Weather** for a city.
- **Settings → Navigation** for the preferred map app.
- **Settings → Appearance** for theme, RHD and custom accent.

## Set as HOME

Settings → Apps → Default apps → Home app → **VOLT**, or:

```bash
adb shell cmd package set-home-activity com.volt.launcher/.MainActivity
adb shell am start -a android.settings.HOME_SETTINGS   # fallback
```

Press Home and confirm. Reboot once to confirm it persists.

## Verify before relying on it

- [ ] Home opens VOLT; Back never blanks the screen.
- [ ] Notification access shows the real track, or an explicit permission message.
- [ ] GPS shows “searching” then a real fix; no fake 0 km/h.
- [ ] Weather loads and labels cached data offline.
- [ ] Map handoff opens the chosen app.
- [ ] Reverse camera, calls and projection still take priority.
- [ ] Settings survive a reboot.
- [ ] Media keys and screensaver behave correctly.

## Rollback

Settings → Apps → Default apps → Home app → **stock launcher**, or:

```bash
adb shell cmd package set-home-activity com.vendor.launcher/.LauncherActivity
adb shell reboot
```

If the stock component is unknown:

```bash
adb shell cmd package query-activities --brief \
  -a android.intent.action.MAIN -c android.intent.category.HOME
```

Uninstall VOLT:

```bash
adb uninstall com.volt.launcher
```

Uninstalling removes VOLT settings, trip data, cached weather and crash logs. It does **not**
remove exported backup files, the Bluetooth OBD pairing, or anything belonging to the stock
launcher.

## Recovery notes

- Do not disable the stock launcher before VOLT is verified.
- Do not modify `/system`, partitions or system properties.
- If the unit boots but shows no launcher, connect ADB and restore the HOME component.
- A factory reset erases user data and is a last resort, not part of VOLT.

Full details: [INSTALLATION.md](INSTALLATION.md) and [ROLLBACK.md](ROLLBACK.md).

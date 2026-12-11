# Rollback

VOLT is a normal user application. Rolling back means restoring the stock launcher as the
HOME app, then optionally uninstalling VOLT. No firmware, partition or system change is
required.

## Before you need this

Record the stock launcher component **before** changing the HOME app:

```bash
adb shell cmd package resolve-activity --brief \
  -a android.intent.action.MAIN -c android.intent.category.HOME
```

Example output: `com.vendor.launcher/.LauncherActivity`. Keep it available off the device.

## Rollback while the unit is responsive

### Option A — system settings

1. **Settings → Apps → Default apps → Home app**.
2. Select the stock launcher.
3. Press Home. Confirm the stock launcher appears.
4. Optionally uninstall VOLT:

   ```bash
   adb uninstall com.volt.launcher
   ```

   or **Settings → Apps → VOLT → Uninstall**.

### Option B — ADB

```bash
# Restore the stock HOME app (replace with your recorded component)
adb shell cmd package set-home-activity com.vendor.launcher/.LauncherActivity

# Open the HOME chooser if the command is unavailable
adb shell am start -a android.settings.HOME_SETTINGS

# Reboot to clear vendor HOME caching
adb shell reboot
```

### Option C — uninstall

```bash
adb uninstall com.volt.launcher
```

If VOLT is still the selected HOME app when it is uninstalled, Android normally falls back
to another installed HOME activity. If no other HOME app is enabled, the unit may show a
chooser or no launcher. This is why the stock launcher must stay installed.

## Rollback if the unit boots into a bad state

The K2501 camera, calls and projection are system-level and are not replaced by VOLT. A
launcher problem should not prevent boot, but a misconfigured vendor HOME preference can.

1. **Wait for boot to finish**, then connect ADB over USB or Wi-Fi.
2. Set the HOME app back:

   ```bash
   adb shell cmd package set-home-activity com.vendor.launcher/.LauncherActivity
   adb shell am start -a android.intent.action.MAIN -c android.intent.category.HOME
   ```

3. If you do not know the stock component, list HOME activities:

   ```bash
   adb shell cmd package query-activities --brief \
     -a android.intent.action.MAIN -c android.intent.category.HOME
   ```

4. If ADB is unavailable and the screen is unusable, use the unit’s recovery/reset
   procedure (factory reset) as a last resort. **A factory reset erases user data.** VOLT
   itself does not require or trigger a reset.

Do not disable system packages, modify `/system`, or use root to “fix” the launcher. Those
changes are outside VOLT’s scope and can make the unit harder to recover.

## What rollback does and does not remove

| Item | Removed by uninstall? |
| --- | --- |
| VOLT settings (`SharedPreferences`) | Yes |
| VOLT trip record | Yes |
| Cached weather | Yes |
| Exported backup JSON | No — it lives where you saved it |
| Local crash logs | Yes (app-private storage) |
| Notification access grant | Yes, with the app |
| Location permission | Yes, with the app |
| Paired Bluetooth OBD adapter | No — it is a system Bluetooth pairing |
| Stock launcher, camera, calls, projection | Never modified by VOLT |

Export a backup before uninstalling if you want to restore settings later:

**Settings → Backup & restore → Export backup**, then save the JSON file somewhere outside
the app.

## Reinstalling later

Install the same signed APK, then restore the backup:

**Settings → Backup & restore → Import backup → choose the JSON file**.

Backups are schema-checked. A backup from a newer schema is rejected with a message rather
than partially applied. Debug-only mock telemetry is stripped on import and export.

## Quick reference

| Goal | Command / action |
| --- | --- |
| Find current HOME app | `adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME` |
| Set HOME app | `adb shell cmd package set-home-activity <pkg>/<activity>` |
| Open HOME settings | `adb shell am start -a android.settings.HOME_SETTINGS` |
| List HOME activities | `adb shell cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME` |
| Uninstall VOLT | `adb uninstall com.volt.launcher` |
| Start VOLT directly | `adb shell am start -n com.volt.launcher/.MainActivity` |

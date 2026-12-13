# K2501 Integration Policy

## Summary

VOLT treats the Allwinner K2501 as **unverified hardware**. The app detects a K2501-class
device from public `Build` fields and reports that evidence in Diagnostics and on the
Vehicle screen. Detection does **not** enable any vendor signal. Illumination, reverse gear,
ignition, fuel level and CAN status remain explicitly `Unavailable` until an interface is
verified from real device evidence and a safe implementation is reviewed.

A physical K2501 was inspected on 2026-12-13. Its model, fingerprint and vendor package list
are recorded in [`docs/K2501_HARDWARE_FINDINGS.md`](docs/K2501_HARDWARE_FINDINGS.md). That
session did **not** establish a public vendor contract, so no signal was promoted.

This is deliberate. A launcher can look complete while displaying invented fuel, climate or
CAN data. VOLT does not do that.

## What is actually used today

| Signal | Source | Status |
| --- | --- | --- |
| Speed | `LocationManager.GPS_PROVIDER` | Available when a valid GPS fix exists |
| Heading | GPS bearing | Available when the fix carries a bearing |
| Trip distance/time | GPS fixes + haversine | Available, persisted locally |
| Illumination | — | Unavailable (`No verified Android API`) |
| Reverse gear | — | Unavailable; stock camera priority preserved |
| Ignition | — | Unavailable; stock sleep/wake preserved |
| Fuel level | — | Unavailable |
| CAN bus | — | Unavailable |

The UI labels GPS-derived speed as **GPS SPEED** everywhere. It never labels it CAN, ECU or
vehicle speed. The optional OBD-II reader talks to a user-supplied ELM327 Bluetooth adapter;
it does not read the K2501 CAN bus or any vendor service.

## Detection

`K2501Detector` inspects only standard Android values:

```kotlin
val manufacturer = Build.MANUFACTURER
val device = Build.DEVICE
val hardware = Build.HARDWARE
val board = Build.BOARD
val model = Build.MODEL

val detected =
    manufacturer.contains("allwinner", ignoreCase = true) ||
    device.contains("mercury", ignoreCase = true) ||
    hardware.contains("sun50", ignoreCase = true) ||
    board.contains("exdroid", ignoreCase = true)
```

The raw strings are shown in Diagnostics. The detector is a hint, not proof. If a device
does not match, VOLT uses the standard Android provider. If it does match, VOLT still uses
the standard provider and only changes the capability descriptions and provider label.

### Observed profile (2026-12-13)

```text
ro.product.manufacturer = Allwinner
ro.product.model        = K2501
ro.product.device       = mercury-demo
ro.hardware             = sun50iw9p1
ro.board.platform       = mercury
ro.build.fingerprint    = Allwinner/mercury_demo2/mercury-demo:10/QP1A.191105.004/eng.zhucy.20260916.165915:user/test-keys
```

Vendor packages such as `com.nwd.can.help` and `com.nwd.can.setting` were present. Package
names alone do not define a safe API, so this profile is evidence of detection only.

## Why no vendor API is shipped

The following are **not** claimed or implemented:

- undocumented binder services, hidden AIDL interfaces or reflection into vendor packages;
- reading/writing `/dev`, `/sys`, `/proc` nodes for CAN, illumination or reverse;
- starting vendor activities or broadcasts with guessed action names;
- shell commands, root, `su`, or system-property writes;
- intercepting the reverse camera or overlay windows;
- changing sleep, ignition or MCU behaviour.

Without reproducible evidence from the target unit, such code is unsafe and unmaintainable.
It can also break reverse-camera priority, calls or projection.

## Evidence required to promote a signal

A vendor signal may only be enabled when all of the following exist:

1. **Reproducible hardware evidence** — model, build fingerprint, MCU/vendor package
   versions, and the exact interface name from `dumpsys`, `service list`, package dumps or
   vendor documentation.
2. **A documented, stable contract** — units, ranges, update cadence, threading rules and
   error behaviour. Screenshots alone are not sufficient.
3. **A safe read path** — read-only first, no writes, no privileged permissions.
4. **A fallback** — the UI must remain correct when the signal disappears or returns
   garbage.
5. **Review** — the change must be reviewable in public source, with tests for parsing and
   range validation.
6. **Device validation** — a recorded test on the target unit and a rollback path.

Until then, `K2501VendorVehicleProvider` returns `Signal.Unavailable` with a reason and
links the user to this policy.

## Reverse camera, calls and projection

VOLT is a normal HOME activity. It does not reserve the camera, create overlays, request
audio focus, or intercept media buttons at the system level. The stock reverse camera,
phone and projection flows keep their normal Android priority. The app also avoids
`FLAG_SHOW_WHEN_LOCKED`, accessibility services and screen-capture APIs.

## How to contribute evidence

Open an issue at <https://github.com/likith007/volt-launcher> with:

- the exact head-unit model and Android build fingerprint;
- `adb shell getprop` output relevant to `ro.product.*`, `ro.board.*`, `ro.hardware`;
- `adb shell dumpsys activity services` or vendor package listings if publicly available;
- any vendor SDK/documentation that can be redistributed;
- a description of the physical signal and how it was observed.

Do not post VINs, phone numbers, addresses or other personal data. A redacted evidence bundle
is enough to decide whether integration is possible.

## Diagnostics wording

The Vehicle screen and Diagnostics use this wording:

> K2501-class hardware detected, but no public vendor API has been verified. Feature remains
> disabled. See docs/K2501_INTEGRATION.md.

If the hardware is not detected:

> K2501 hardware was not detected.

Both are honest outcomes. Neither pretends a signal exists.

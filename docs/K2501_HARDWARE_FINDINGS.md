# K2501 Hardware Findings

This file records **only** evidence captured from a physical K2501-class head unit. No device
has been connected, so every entry below is explicitly unverified. Do not promote a signal to
`Available` without the evidence described in
[`K2501_INTEGRATION.md`](../K2501_INTEGRATION.md).

## Session record

| Field | Value |
| --- | --- |
| Device connected | **No** |
| Build fingerprint | Not captured |
| Android version | Not captured |
| Display / density | Not captured |
| MCU / vendor packages | Not captured |
| Evidence bundle | None |
| Tester | — |
| Date | — |

## Signal status

| Signal | Status | Notes |
| --- | --- | --- |
| GPS speed | **Provided by Android GPS, not K2501** | Uses `LocationManager.GPS_PROVIDER` |
| GPS heading | **Provided by Android GPS, not K2501** | Hidden when the fix is stale |
| Trip distance/time | **Computed locally from GPS** | Persisted in app-private storage |
| Illumination | **Unavailable** | No verified Android API or vendor contract |
| Reverse gear | **Unavailable** | Stock camera priority left untouched |
| Ignition | **Unavailable** | Stock sleep/wake left untouched |
| Fuel level | **Unavailable** | No verified interface |
| CAN bus | **Unavailable** | No verified binder service or documented contract |
| Climate | **Unavailable** | Not implemented |
| Battery / charging | **Unavailable** | Only standard Android battery state is available |

## What has been verified instead

| Item | Status | Evidence |
| --- | --- | --- |
| App builds for API 29 / armv7 | **Verified** | `assembleDebug`, `assembleRelease` |
| No native libraries | **Verified** | `unzip -l` shows no `lib/` entries |
| Declares no vendor permissions | **Verified** | Manifest review |
| Vendor signals return `Unavailable` | **Verified in code** | `K2501VendorVehicleProvider` |
| K2501 detection uses public `Build` fields only | **Verified in code** | `K2501Detector` |

## Evidence template for the first real session

```text
Date:
Build SHA-256:
Device model / Build fingerprint:
ro.product.manufacturer:
ro.product.device:
ro.hardware:
ro.board.platform:
ro.build.version.release / sdk:
Display: wm size / wm density
MCU / vendor package versions:
Probe commands: getprop, service list, dumpsys activity services
Observed physical signal and how it was triggered:
Result per signal: PASS / FAIL / BLOCKED
Logcat excerpt:
Screenshots (no personal data):
```

## Rules for adding findings

1. Record the exact command or observation; screenshots alone are not enough.
2. Never record a guessed binder call, `/dev`, `/sys` or `/proc` write as a finding.
3. Never enable a signal from a single ambiguous observation.
4. Redact VINs, phone numbers, addresses and account identifiers.
5. Update `docs/STATUS.md` and `docs/AUDIT.md` only after the evidence is reproducible.

# Implementation Plan

## Purpose

This plan records how VOLT was built, what remains, and the evidence required before any
unverified claim becomes a supported one. Milestones 0–8 and 10 are complete. Milestone 9,
physical K2501 validation, is **in progress**: one unit was exercised on 2026-12-13, with the
full safety matrix still open.

## Milestones

| # | Milestone | Status | Notes |
| --- | --- | --- | --- |
| 0 | Repository, toolchain, manifest, base resources | **Complete** | AGP 9.5.3, SDK 37.1, API 29, armv7 |
| 1 | Settings model, codecs, persistence, backup | **Complete** | `SettingsCodec`, `BackupCodec`, `SettingsRepository` |
| 2 | Theme engine, palettes, XML recolouring | **Complete** | 7 themes + custom accent, auto day/night |
| 3 | Domain logic and repositories | **Complete** | GPS/trip, weather, media, connectivity, apps, OBD |
| 4 | Canvas components and widgets | **Complete** | Clock, gauge, compass, strip, rail, panel, dock, mini bar |
| 5 | Cockpit shell and six screens | **Complete** | Dashboard, Media, Navigation, Apps, Vehicle, Settings |
| 6 | Integration polish and honest states | **Complete** | Permissions, caching, errors, read-only OBD, K2501 gate |
| 7 | Tests, lint, build verification | **Complete** | 70 tests, 0 lint errors, four tasks pass |
| 8 | Signing, release artifact, documentation, publication | **Complete** | v1.0.0 and v1.1.0 signed, documented and published |
| 9 | Physical K2501 validation | **In progress** | 2026-12-13: install, launch, six screens, dock/widget persistence, permissions and reboot checks passed; HOME takeover blocked by firmware; safety matrix open |
| 10 | v1.1.0 reliability and customisation | **Complete** | GPS/media freshness, bounded OBD reconnect, widget/dock/theme UI, 70 tests |

## Milestone 9 — device validation

### Entry criteria

- Signed release APK and recorded SHA-256.
- Stock launcher component recorded.
- ADB access and a recoverable unit.
- A GPS fix outdoors, Wi-Fi/internet, a map app and a paired ELM327 adapter (optional).

### Work items

1. Install and launch from the app list.
2. Run the P0 matrix in [`TEST_PLAN.md`](../TEST_PLAN.md): install, HOME role, Back,
   reverse camera, calls, projection, sleep/wake.
3. Run the P1 matrix: layout, RHD, themes, media, GPS, weather, navigation, OBD, backup,
   Focus, screensaver, minimal mode.
4. Record screen photos and `logcat` for any failure.
5. Measure memory and stability over a 30-minute and a 12-hour idle session.
6. Decide: ship a v1.1.x fix, or promote v1.1.0 to device-verified.

### Session result (one K2501, 2026-12-13)

- Install, launch, all six screens, Back, app drawer, notification-access states, no-session
  media state, theme contrast, dock editor, widget-order persistence and reboot persistence
  passed.
- HOME takeover returned `Success` but the firmware still opened the stock launcher.
- Media, outdoor GPS, weather, map handoff, OBD data, reverse/call/projection priority and
  soak testing were not completed.
- Two device-found defects (info-panel reinflate crash, dock-editor preselection) were fixed
  and rebuilt; see `docs/K2501_HARDWARE_FINDINGS.md`.

### Exit criteria

- All P0 tests pass.
- No P1 failure without a documented workaround.
- Device fingerprint, build SHA-256 and results are published in `docs/STATUS.md`.
- Any fix is committed, retested and given a new SHA-256.

## Evidence required to promote a vendor signal

A K2501 CAN/illumination/reverse/ignition/fuel signal may only move from `Unsupported` to
`Designed`/`Verified` when all of the following exist:

1. Reproducible hardware evidence: model, build fingerprint, vendor package versions, exact
   interface name.
2. A documented contract: units, ranges, cadence, threading, error behaviour.
3. A read-only implementation with least privilege.
4. A correct fallback when the signal is absent or invalid.
5. Unit tests for parsing and range validation.
6. Review in public source.
7. A recorded on-device test and rollback path.

No guessed binder calls, `/dev`/`/sys` reads, hidden broadcasts or reflection into vendor
packages. See [`K2501_INTEGRATION.md`](../K2501_INTEGRATION.md).

## Backlog (evidence-driven, not commitments)

| Item | Why | Prerequisite |
| --- | --- | --- |
| Instrumentation/UI tests | Catch regressions the JVM tests cannot | Emulator or device |
| Screenshot baseline | Protect the 1024 × 600 layout | Device/emulator |
| Reduce lint warnings | Quality | Careful, per-rule fixes |
| Richer connectivity | If vendor firmware exposes it | Public API evidence |
| K2501 vendor signals | Genuine vehicle data | Evidence bundle above |
| Localisation | Non-English users | Translation review |
| OTA/update path | Safer updates | Hosting + signing design |

## Non-goals

- Root, firmware, partition or system-property modification.
- Overlays over the camera, calls, dialogs or projection.
- Invented CAN, climate, fuel or battery data.
- Accounts, cloud sync, analytics or advertising.
- A general-purpose launcher clone (widgets, notification dots, split screen).

## Decision log

| Date | Decision | Reason |
| --- | --- | --- |
| 2026-12-11 | Separate VOLT repository, not Duesy/APK-Lab | Independent product and history |
| 2026-12-11 | Framework `GridView`/`ListView` instead of RecyclerView | Fewer dependencies on a constrained device |
| 2026-12-11 | AGP built-in Kotlin, no Kotlin plugin | Simpler, supported toolchain |
| 2026-12-11 | Dedicated release keystore outside Git | Supply-chain hygiene; never reuse another key |
| 2026-12-11 | `appScope` instead of `lifecycleScope` | Settings work survives tab switches |
| 2026-12-11 | Evidence-gated K2501 integration | Honesty and safety over apparent completeness |
| 2026-12-11 | Remove `RECORD_AUDIO` | System recognizer does not need it |
| 2026-12-11 | Debug-only mock telemetry, stripped from backups | Developer testing without release risk |
| 2026-12-12 | Arrow-based widget reordering instead of drag-and-drop | Reliable in a moving vehicle and on poor touch panels |
| 2026-12-12 | Drop stale GPS speed/heading after 15 s | Never present an old value as live |
| 2026-12-12 | Bound OBD reconnect to two attempts | Prevent an infinite retry loop; surface a real error |
| 2026-12-12 | Explicit preferred media player | Multi-session selection becomes predictable |
| 2026-12-12 | WCAG contrast preview, not automatic palette rewriting | Warn the user without overriding a deliberate custom accent |

## Definition of done for the current release

- [x] Source complete for all stated features.
- [x] Four Gradle tasks pass.
- [x] 70 unit tests pass; lint 0 errors.
- [x] Signed APK (v1.1.0), identity/ABI/SHA-256 verified.
- [x] Documentation and honest completion report.
- [x] Public repository and MIT license.
- [x] Device install, launch, six screens, dock/widget persistence and reboot checks.
- [ ] Full physical device validation (HOME takeover, safety matrix, real integrations, soak).

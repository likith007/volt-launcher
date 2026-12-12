# VOLT Design System — “Midnight EV”

A calm, high-contrast cockpit designed for glanceable use on a 1024 × 600 automotive
display. The visual language is dark, layered and restrained: deep blue-black surfaces,
one saturated accent per theme, thin dividers, soft rounded cards and generous numeric
typography.

> This document describes the implemented system. Colour values are generated from
> [`VoltTheme.kt`](app/src/main/java/com/volt/launcher/design/theme/VoltTheme.kt). No
> device screenshots exist yet because hardware validation is still pending.

## Principles

1. **Glanceable first.** Speed, media and navigation are readable in under a second.
2. **One accent at a time.** Each theme has a single accent family; status colours are
   reserved for meaning (success, warning, error).
3. **Quiet chrome.** Thin dividers, low-contrast labels and no decorative gradients.
4. **Honest states.** Missing data is shown as `--`, “Waiting for GPS”, “GPS stale” or an
   explicit permission message — never as a fabricated zero.
5. **Touch-safe.** Primary actions are at least 44–56 dp tall, with 8–16 dp separation.
6. **Driver-safe motion.** Motion is optional, slow and never required to understand state.

## Colour roles

| Token | Role | Midnight EV |
| --- | --- | --- |
| `background` | App background | `#080D18` |
| `surface` | Cards, panel | `#101A2B` |
| `surfaceElevated` | Nested cards | `#17243A` |
| `primary` | Deep brand blue | `#176BCE` |
| `accent` | Interactive accent | `#258BFF` |
| `cyan` | Secondary accent / labels | `#36C8FF` |
| `text` | Primary text | `#F3F7FF` |
| `textSecondary` | Meta text | `#A6B6CC` |
| `divider` | Borders and tracks | `#26364C` |
| `success` | Connected / healthy | `#38D99B` |
| `warning` | Attention / unverified | `#FFBD59` |
| `error` | Failure | `#FF6176` |

Derived tones:

- `accentSoft` — accent blended 78% toward the background; used for selected chips.
- `accentGlow` — accent blended 55% toward the background; used for subtle emphasis.
- `surfaceSoft` — surface blended 35% toward the background; used for alternating rows.

## Theme catalogue

| # | Theme | Character | Light? |
| --- | --- | --- | --- |
| 1 | **Midnight EV** | Deep blue-black with electric blue accent | No |
| 2 | **Daylight High-Contrast** | Paper background, dark text, blue accent | Yes |
| 3 | **Night Vision** | Near-black with warm amber accent | No |
| 4 | **Electric Cyan** | Teal-black with cyan accent | No |
| 5 | **Graphite** | Neutral graphite with silver accent | No |
| 6 | **Deep Purple** | Violet-black with orchid accent | No |
| 7 | **Aurora Green** | Green-black with mint accent | No |
| + | **Custom Accent** | Midnight EV surfaces with a user-picked accent | No |

Behaviour:

- **Appearance mode**: Dark, Light or Automatic. Automatic switches at 07:00 and 18:30
  local time. Daylight and Night Vision keep their intended character regardless of mode.
- **Night driving mode** dims the whole palette by 22% without changing the theme identity.
- **Custom accent** recolours surfaces, accent-soft chips, focus rings and status hues that
  are derived from the accent. Semantic success/warning/error colours remain independent.
- Changing a theme triggers a full palette pass over the active screen and the shell; static
  XML text colours are remapped by semantic role in `ThemeApplier`.

## Typography

The app uses the platform `sans-serif` family to avoid shipping font binaries.

| Role | Size | Weight / family | Notes |
| --- | --- | --- | --- |
| Screen title | 24–26 sp | `sans-serif-medium` | One per screen |
| Card title | 17–18 sp | `sans-serif-medium` | Media title, preferred map |
| Large numeric | 30–58 sp | `sans-serif-light` | Clock, temperature, speed |
| Body | 13–15 sp | regular | Rows and buttons |
| Meta | 10–12 sp | regular | Units, captions, package names |
| Section label | 9 sp | `sans-serif-medium`, letterSpacing 0.14–0.18 | Uppercase |

Numeric values use tabular-width platform figures where available. Units are always shown
next to a value (`km/h`, `mph`, `°C`, `°F`, `m`, `km`, `mi`).

## Spacing and geometry

| Token | Value |
| --- | --- |
| Rail width | 76 dp |
| Information panel | 268 dp |
| Quick strip | 44 dp |
| Mini bar | 52 dp |
| Card radius | 16–18 dp |
| Chip radius | 12–16 dp |
| Card padding | 12–16 dp |
| Screen gutter | 10 dp |
| Minimum touch height | 44–56 dp |

Cards use `surface` with a 1 dp `divider` stroke. Selected chips use `accentSoft` with a
1 dp accent-tinted stroke. Ripple colour is the accent at roughly 40–60 alpha.

## Components

- **ClockView** — Canvas clock with hours, minutes, seconds, date and an accent progress
  arc. Compact mode is used in the quick strip.
- **SpeedGaugeView** — Canvas arc gauge, 0–200 km/h or 0–125 mph, with a digital speed,
  unit and source label. It draws `--` rather than 0 when no valid speed exists.
- **CompassView** — Canvas compass ring with cardinal labels and a heading pointer.
- **QuickStripView** — clock, date, genuine network/GPS summary, Focus, driving mode,
  screensaver, brightness and settings.
- **NavRailView** — six destinations with icon + label; selected state uses accent-soft.
- **InfoPanelView** — clock, weather, connectivity, GPS speed/trip and the dock. Individual
  widgets can be hidden in Settings.
- **MediaCardView / MediaScreen** — artwork, title/artist/album, seek bar, transport
  controls, permission and no-session states.
- **DockView** — up to five application shortcuts plus an app-drawer entry. Long-press
  opens pin/hide/info actions.
- **MiniBarView** — persistent transport controls, context label, Focus, screensaver and
  settings.
- **MinimalScreenView** — clock, track and transport for Minimal driving mode.
- **ScreensaverView** — black background, large clock, current track, slow drift. Tapping
  anywhere dismisses it. Reduce Motion disables the drift.
- **Badges** — count and favourite markers use the accent and error colours with a compact
  pill shape.
- **Settings order controls** — each dashboard widget has 34 dp up/down arrow buttons and a
  visibility switch. This replaces drag-and-drop so reordering remains reliable while the
  vehicle is moving.
- **Dock editor** — a multi-choice list of installed apps, capped at five, with explicit save
  feedback.
- **Preferred media player** — a single-choice list of active sessions and installed media
  apps, with an “Automatic” option.

## Layout behaviour

The fixed shell is deliberately simple:

```
[ quick strip 44 dp ]
[ rail 76 ][ content weight 1 ][ info panel 268 ]   ← body
[ mini bar 52 dp ]
```

- **LHD**: rail → content → panel.
- **RHD**: panel → content → rail.
- In **Focus**, **Drive** and **Minimal**, the information panel is hidden. In **Drive**,
  the remaining content uses the full width.
- **Passenger** hides the dashboard shortcut row so the media card expands.
- **Minimal** replaces the shell with a full-screen clock/media view.
- If every information-panel widget is hidden, the panel itself collapses and the content
  expands.
- Detail screens use a `ScrollView`; the dashboard is laid out to fit 600 dp height without
  scrolling.

## State language

| State | Visual treatment |
| --- | --- |
| Live / healthy | `success` colour on the icon or value |
| Waiting / unverified | `warning` colour plus a reason |
| Failure | `error` colour plus a reason |
| Disabled / unavailable | `textSecondary`, explicitly labelled |
| Selected | `accentSoft` fill, accent text, accent-tinted stroke |
| Pressed | accent ripple |

Examples of honest copy: “GPS permission required”, “Waiting for a GPS fix”, “GPS stale —
live speed and heading are hidden”, “Adapter connected, but no supported vehicle PIDs have
returned data yet”, “No verified vehicle interface”.

## Accessibility

- Primary controls have content descriptions (transport, navigation, dock, quick actions).
- Text contrast is designed around the WCAG AA threshold (4.5:1 for normal text). The Theme
  Studio preview measures the actual ratios for primary text, secondary text, accent, cyan
  and text-on-surface, and warns when a custom accent falls below 4.5:1. Decorative colours
  are exempt and labelled as such.
- Touch targets are 38–56 dp; the rail items are 60 dp tall.
- Colour is never the only signal: status text always names the state.
- Tile/order controls use arrows plus a text label, so the action is legible without colour.
- The app respects system font scaling through `sp` units; layouts are scrollable where
  content can grow.
- Reduce Motion stops the screensaver drift and cancels it immediately when enabled.

## Motion

- Chip and card state changes are instantaneous or use the platform ripple.
- The screensaver drift is a 12-second translation of up to ±26 dp × ±14 dp, repeating
  every 22 seconds. It is disabled by Reduce Motion and when the view detaches.
- No animation is required to understand speed, media or navigation state.

## Iconography

Forty-eight vector drawables cover navigation, media, connectivity, vehicle, weather, status
and settings. Icons are single-colour vectors tinted at runtime, so they remain legible in
every palette and at every density.

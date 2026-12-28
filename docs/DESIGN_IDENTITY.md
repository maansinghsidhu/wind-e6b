# WindE6B — Design Identity & Visual System

## 1. Design Archetype
**Avionics Night-Cockpit Instrument** (*Tactile Instrument* + *Darkroom Studio* fusion, paired with a high-contrast *Daylight Kneeboard* light theme).

WindE6B is crafted to feel like a physical anodized aluminum E6B circular slide rule mounted beside a modern glass-cockpit vector HUD. Every numeric readout uses tabular monospace figures (`tnum`) aligned to aviation instrument precision, while rotary touches emit crisp `TextHandleMove` haptics.

---

## 2. Navigation Paradigm: Cockpit Rotary Bezel & Vector HUD
Rather than a generic card-feed or bottom-nav clone, WindE6B uses a **Cockpit Rotary Bezel & Vector HUD**:
- **Top Telemetry Strip (`statusBarsPadding`)**: Compact avionics status bar showing active aircraft POH profile (`C172S • 115 KTAS • 9.2 GPH`), instant `PRO` / `Upgrade` pill, and Settings/Sync trigger (`>= 48dp`).
- **4-Bay Rotary Instrument Bezel**: High-contrast tactile selector switching seamlessly between the four cockpit bays:
  1. **E6B Wind**: Interactive Rotary E6B Bezel & Live Vector Wind-Triangle Canvas + True/Magnetic heading, WCA, GS, ETE, Fuel Burn & Aviation Signed Keypad.
  2. **Crosswind**: 360-degree Runway Crosswind Compass Rose Canvas + ISA Pressure/Density Altitude & Takeoff Factor Calculator.
  3. **METAR / TAF**: Offline ICAO METAR & TAF regex/AST decoder with VFR/MVFR/IFR/LIFR flight category badges, 1-tap E6B wind/temp load, Glance widget sync, and Pro Gemini 2.5 Flash Pre-Flight Weather & Checkride Oral Briefer.
  4. **Navlog**: Flight plan leg table, Aircraft POH Performance Matrix, CSV/Plain-text share, and Pro Branded PDF Navlog Briefing export + Cloud Sync.

---

## 3. Verified WCAG AA Color System (`>= 4.5:1` Contrast)

### Night-Cockpit Dark Palette (Default Signature)
| Token | Hex | Contrast Note |
|---|---|---|
| `background` / `surface` | `#080C12` | Deep cockpit matte black |
| `surfaceContainerLow` | `#0F151E` | Recessed instrument bay |
| `surfaceContainer` | `#151D29` | Primary instrument housing |
| `surfaceContainerHigh` | `#1C2738` | Elevated control bezel |
| `onSurface` / `onBackground` | `#EEF2F7` | > 15.5:1 on `#080C12` |
| `onSurfaceVariant` | `#A8B6C8` | > 7.4:1 on `#151D29` |
| `primary` (Avionics Amber) | `#FF8F00` | `onPrimary = #140B00` (> 8.8:1) |
| `primaryContainer` | `#3D2400` | `onPrimaryContainer = #FFD699` (> 11:1) |
| `secondary` (Vector Cyan) | `#00ACC1` | `onSecondary = #001B20` (> 7.5:1) |
| `secondaryContainer` | `#00363E` | `onSecondaryContainer = #99F0FC` (> 11:1) |
| `tertiary` (VFR Emerald) | `#34D399` | `onTertiary = #002114` (> 9.8:1) |
| `error` (IFR Alert Red) | `#FF6B6B` | `onError = #2B0000` (> 6.0:1) |
| `outline` | `#2C3A4E` | Crisp hairline bezel dividers |

### Daylight Kneeboard Light Palette
| Token | Hex | Contrast Note |
|---|---|---|
| `background` / `surface` | `#F2F4F7` | Non-glare aviation chart paper |
| `surfaceContainerLow` | `#FFFFFF` | High-legibility card face |
| `surfaceContainer` | `#E8ECF2` | Secondary telemetry tray |
| `surfaceContainerHigh` | `#DCE2EC` | Bezel control well |
| `onSurface` / `onBackground` | `#0E1622` | > 15:1 on `#F2F4F7` |
| `onSurfaceVariant` | `#435166` | > 7.1:1 on `#F2F4F7` |
| `primary` (Daylight Amber-Ink) | `#A65100` | >= 4.95:1 on `#F2F4F7`; `onPrimary = #FFFFFF` (5.5:1); `#FF8F00` used for instrument ring arcs |
| `primaryContainer` | `#FFE0B2` | `onPrimaryContainer = #331800` (> 11:1) |
| `secondary` (Daylight Teal-Ink) | `#007685` | >= 4.82:1 on `#F2F4F7`; `onSecondary = #FFFFFF` (5.35:1); `#00ACC1` used for vector lines |
| `secondaryContainer` | `#CCF4FA` | `onSecondaryContainer = #002B33` (> 11:1) |
| `tertiary` (VFR Forest) | `#047857` | >= 5.1:1 on `#F2F4F7`; `onTertiary = #FFFFFF` |
| `error` (IFR Crimson) | `#B91C1C` | >= 5.8:1 on `#F2F4F7`; `onError = #FFFFFF` |
| `outline` | `#94A3B8` | Precision instrument tick marks |

Material You dynamic color is available as an **optional toggle in Settings** (default `false` so the Avionics Night-Cockpit palette leads).

---

## 4. Typography & `150%` `fontScale` Resilience
- **Display / Headers / Labels**: `Barlow Condensed` (`Medium`, `SemiBold`, `Bold`) bundled in `res/font/` for compact cockpit scannability.
- **Numeric Telemetry / Calculators / METAR Raw**: `JetBrains Mono` (`Regular`, `Medium`, `Bold`) bundled in `res/font/` with `fontFeatureSettings = "tnum"` on all numeric values so digits never jitter during rotary drags.
- **150% Font Scale**: Every label uses `maxLines` with graceful wrapping or `FlowRow` / `horizontalScroll` / `verticalScroll` containers and `heightIn(min = 48.dp)` touch targets so 1.5x scaling never clips text or overlaps buttons.

---

## 5. Signature Interactive `Canvas` & Native Android Superpower
- **Signature Compose `Canvas` Engine**:
  1. `E6BRotaryCanvas`: 360-degree touch-rotatable circular E6B bezel with degree tick rings, wind-dot vector plotting, True Course arrow, Wind arrow, and True Heading resultant vector drawn dynamically in real time with `TextHandleMove` detent haptics.
  2. `RunwayCompassCanvas`: 360-degree runway compass rose showing reciprocal runway numbers (`27 / 09`), directional wind barb, crosswind tolerance arc, and headwind/crosswind decomposition legs.
- **Native Android Superpower**:
  - **Jetpack Glance 4x2 Cockpit Quick-Ref Widget (`WindE6BWidget`)**: Displays the last decoded METAR station ID, flight category badge (`VFR`/`MVFR`/`IFR`/`LIFR`), surface wind, altimeter, and computed Density Altitude right on the home screen, plus a 1-tap deep link to launch directly into WindE6B.
  - **App Shortcuts (`shortcuts.xml`)**: Quick jump actions for *Wind Triangle*, *Runway Crosswind*, and *Decode METAR*.

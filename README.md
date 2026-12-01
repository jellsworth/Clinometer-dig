# Clinometer-dig

A digital sighting clinometer for laying out trail, available as native **iPhone** and
**Android** apps with identical features. You aim the camera at a mark at your own
eye (lens) height, either on an assistant or on a ribbon tied to a tree, and the app reads
the slope as **percent grade** and **degrees**.

The interface is styled after a field optical clinometer: a matte black housing,
an off-white rolling scale drum (degrees on the left, percent on the right), and
a single safety-orange hairline.

## Repository layout

| Path | What |
|---|---|
| `ios/` | iPhone app (Swift, SwiftUI): [ios/README.md](ios/README.md) |
| `android/` | Android app (Kotlin, Jetpack Compose): [android/README.md](android/README.md) |
| `shared/design-tokens.json` | Colors and tuning constants used by both apps |
| `shared/test-vectors/` | Math test cases both apps' unit tests must pass |
| `tools/check_parity.py` | Fails if either app drifts from the shared tokens |
| `PARITY.md` | Feature-by-feature status on each platform, and known differences |
| `CLAUDE.md` | Working rules for Claude, including "change both apps together" |

## Features (v0.1, both platforms)

- Live camera sighting scope with a center reticle and a hairline that crosses the scale
- Tilt from the phone's motion sensors, accurate to roughly 0.1–0.2° once zeroed
- Rolling scale drum plus large digital readouts
- Smoothed display with a steadiness indicator (STEADY / SETTLING)
- **HOLD** freezes the average of the last 0.5 s. The **volume buttons** also toggle it
- **ZERO** calibration, saved between launches
- 1× / 2× / 4× zoom, a roll guide, and the screen stays awake

## Using it in the field

**Calibrating your target (as you were taught):**
- *With an assistant:* stand side by side on level ground, hold the phone in your
  sighting posture, and note which feature of their face is at lens height (eyebrow, nose, chin).
- *Alone:* stand at the tree in your sighting posture and tie the ribbon at lens height.

Always hold the phone the same way, at the same height. The lens has replaced your eye.

**Zeroing the instrument** (do this once per phone, and redo it if a case changes the grip):
1. On level ground, with your assistant beside you, sight their calibrated mark from
   a few meters away. Or use the reciprocal check below.
2. Tap **ZERO → Set zero on current sight**.

*Reciprocal check (works on any slope):* read the grade A→B, then have your assistant
stand at A while you read B→A. The two readings should be equal and opposite. Half
their sum is the remaining zero error.

**Taking a reading:** put the hairline on the mark, wait for **STEADY**, and press a
volume button to HOLD. Press again to release.

**Validate against your physical clinometer** on a few shots before relying on it.

## How it works

The phone reports a gravity vector `g` in its own axes. The back camera looks along −z,
so the line of sight's angle above the horizon is `atan2(g.z, √(g.x² + g.y²))`, which
doesn't depend on how the phone is rolled. Percent grade is `tan(angle) × 100`.

## Roadmap

See the roadmap table in [PARITY.md](PARITY.md). Each item is built on both platforms together.

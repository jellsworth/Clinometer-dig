# Feature parity: iOS ⇄ Android

Both apps must behave the same. Every user-visible feature is listed here with
its status on each platform. **A feature is not done until both columns say ✅**
(or a platform difference is recorded below with a reason).

| ID | Feature | iOS | Android |
|----|---------|-----|---------|
| F1 | Live rear-camera sighting scope, center reticle, full-width orange hairline | ✅ | ✅ |
| F2 | Elevation from gravity vector; percent grade = tan(angle) × 100 | ✅ | ✅ |
| F3 | Rolling scale drum: degrees left, percent right, shared axis | ✅ | ✅ |
| F4 | Large readouts: GRADE (%) and ANGLE (°), signed, fixed width | ✅ | ✅ |
| F5 | Display smoothing (low-pass, 0.12 per 1/60 s) | ✅ | ✅ |
| F6 | Steadiness indicator STEADY / SETTLING (σ < 0.15° over 0.5 s) | ✅ | ✅ |
| F7 | HOLD = average of last 0.5 s; tap button or press volume key | ✅ | ✅ |
| F8 | ZERO button: one tap sets zero from current sight (button turns blue, reads CLEAR); tap again clears. No dialog; persisted. Status strip shows the offset as grade % / angle ° | ✅ | ✅ |
| F9 | Zoom 1× / 2× / 4× | ✅ | ✅ |
| F10 | Roll guide (dashed amber horizon line when rolled > 0.5°) | ✅ | ✅ |
| F11 | Keep screen awake; hide system bars; portrait | ✅ | ✅ |
| F12 | Haptic tick on HOLD / RELEASE and ZERO / CLEAR | ✅ | ✅ |
| F13 | Camera-denied / no-camera placeholder messages (kept clear of the scale drum) | ✅ | ✅ |
| F14 | App icon (brass trail-building clinometer) | ✅ | ✅ |
| F15 | Info (i) button, upper left under the status strip, opens a how-to panel (replacing a mechanical clinometer for trail grade); checkmark button dismisses | ✅ | ✅ |

## Roadmap (build on both platforms together)

| ID | Feature | iOS | Android |
|----|---------|-----|---------|
| R1 | Target-grade mode (reticle turns green when on grade) | ⬜ | ⬜ |
| R2 | Station log with GPS, flag #, notes; CSV/GPX export | ⬜ | ⬜ |
| R3 | Guided reciprocal (A→B / B→A) zero calibration | ⬜ | ⬜ |
| R4 | Distance via LiDAR / ARCore depth | ⬜ | ⬜ |
| R5 | Optional face-landmark target snapping | ⬜ | ⬜ |

## How parity is enforced

1. **Shared design tokens**: `shared/design-tokens.json` holds every color and
   tuning constant. `tools/check_parity.py` fails if either app drifts from it.
2. **Shared test vectors**: `shared/test-vectors/grade-math.csv` is checked by
   the unit tests of *both* apps (`GradeMathTests.swift` in the `ClinometerTests`
   target, `GradeMathTest.kt`), which proves the angle math is identical.
3. **Mirrored file structure**: each iOS file has an Android counterpart with
   the same responsibility (table below). Each Swift/Kotlin file's first line is
   `// PARITY: twin of <path>`; `tools/check_parity.py` fails if a header is
   missing, points at a file that doesn't exist, or isn't named back by its twin.
4. **CI** (`.github/workflows/`): runs the parity check, builds both apps and
   runs both test suites whenever their code changes.
5. **Process**: `CLAUDE.md` tells Claude (in any tool) to change both apps
   together and update this file.

| Responsibility | iOS (`ios/Clinometer/`) | Android (`android/app/src/main/java/dev/trailtools/clinometer/`) |
|---|---|---|
| Angle math | `GradeMath.swift` | `GradeMath.kt` |
| Sensors, smoothing, hold, zero | `InclinometerModel.swift` | `InclinometerModel.kt` |
| Camera | `CameraController.swift` | `CameraPreview.kt` |
| Scale drum | `ScaleTapeView.swift` | `ScaleTape.kt` |
| Reticle | `ReticleView.swift` | `Reticle.kt` |
| Main screen | `ClinometerView.swift` | `ClinometerScreen.kt` |
| Colors, type, formatting | `Theme.swift` | `Theme.kt` |
| App entry, volume keys | `ClinometerApp.swift` + `ClinometerView.swift` | `MainActivity.kt` |
| Shared-vector tests | `ios/ClinometerTests/GradeMathTests.swift` | `android/app/src/test/.../GradeMathTest.kt` |

## Known platform differences

| Area | iOS | Android | Why / status |
|---|---|---|---|
| Sensor axes | Core Motion gravity points **down** | `TYPE_GRAVITY` points **up** | Android negates before the shared math (`GradeMath.downFromAndroidGravity`). Covered by tests. |
| Sample rate | Fixed 60 Hz | Device-dependent | Android scales smoothing and the 0.5 s window by real elapsed time. |
| Volume-key HOLD | `onCameraCaptureEvent` (also Camera Control button) | `onKeyUp` volume keys | Same behavior: toggles on release. |
| Zoom lens | Always the main wide camera, digital zoom | CameraX may switch to a telephoto lens at higher zoom on some phones | **Verify in field**: if 4× readings differ from 1× on a given phone, re-zero at the zoom you use. |
| Orientation lock | Honored | Android 16+ ignores it on large screens (sw ≥ 600dp: tablets, unfolded foldables); no opt-out when targeting API 37 | Angle math is orientation-independent; layout may differ on large screens. |
| Model lifetime | `@State` in the view; survives everything short of process death | `InclinometerModel` is an Android `ViewModel`, so HOLD survives Activity recreation (dark-mode switch, fold/unfold) | Same user-visible behavior; different platform mechanism. |
| App icon | Full-bleed square, rounded by iOS | Adaptive icon: same art inset into the visible 72dp area on a matching wood background, plus a monochrome silhouette for Android 13+ themed icons | Android launchers crop the outer edge of icon layers to their own shape. |

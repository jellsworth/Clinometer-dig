# Clinometer-dig — instructions for Claude

A sighting clinometer for trail layout, built as two native apps that must stay
**feature-identical**: `ios/` (Swift/SwiftUI) and `android/` (Kotlin/Jetpack Compose).

## Parity rules (always)
- Any feature, behavior, UI, or tuning change must be made in **both** apps in
  the same change, unless the user explicitly says otherwise. If one side can't
  be done, say so and record it in `PARITY.md` under "Known platform differences".
- Colors and tuning constants live in `shared/design-tokens.json`. Change them
  there first, then in `ios/Clinometer/Theme.swift`, `InclinometerModel.swift`
  and the Android `Theme.kt`, `InclinometerModel.kt`.
- Angle math changes: update `shared/test-vectors/grade-math.csv` (regenerate
  with an independent calculation) so both test suites verify it.
- Update the feature table in `PARITY.md`.
- Keep the mirrored file structure (table in `PARITY.md`); start each file with
  a `PARITY:` comment naming its twin.

## Checks before finishing
- `python3 tools/check_parity.py`
- `cd android && ./gradlew :app:testDebugUnitTest :app:assembleDebug :app:lintDebug`
  (if no `java` is on PATH: `export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"`)
- iOS: `xcodebuild test -project ios/Clinometer.xcodeproj -scheme Clinometer -destination 'platform=iOS Simulator,name=<an iPhone>'`
  needs full Xcode 16+ (not just Command Line Tools); otherwise rely on CI (`.github/workflows/ios.yml`).

## Conventions
- iOS: SwiftUI, iOS 18+, Swift 5 language mode, `@Observable`. The Xcode project
  uses folder-synchronized groups, so new files in `ios/Clinometer/` are picked up
  automatically.
- Android: Kotlin, Compose, CameraX, minSdk 26, version catalog in
  `android/gradle/libs.versions.toml`.
- The user is an experienced architect returning to coding: explain platform-specific
  concepts briefly when they come up.

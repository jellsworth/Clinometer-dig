# Clinometer — iOS

SwiftUI app, iOS 18+. See the [root README](../README.md) for the overview and
[PARITY.md](../PARITY.md) for how it stays in sync with Android.

## Running it on your iPhone

You need a Mac with **Xcode 16 or later** (free from the Mac App Store).

1. Clone this repo and open `ios/Clinometer.xcodeproj`.
2. In the project navigator, select **Clinometer**, open the **Signing & Capabilities** tab, and set
   **Team** to your Apple ID. A free account works; choose *Add an Account…* if needed.
3. Change **Bundle Identifier** to something unique, e.g. `com.yourname.clinometer`.
4. Connect your iPhone by cable and choose it as the run destination at the top of Xcode.
   - The first time, turn on **Settings → Privacy & Security → Developer Mode** on the phone and restart it.
   - With a free account you'll also need to trust the developer under
     **Settings → General → VPN & Device Management**. Free-account installs expire after 7 days; just run it again from Xcode.
5. Press **Run** (⌘R) and allow camera access.

The simulator has no camera or motion sensors, so it is only useful for checking layout.

> If Xcode won't open the project, regenerate it: `cd ios && brew install xcodegen && xcodegen`
> (uses `ios/project.yml`).

## Unit tests (shared with Android)

`ClinometerTests/GradeMathTests.swift` checks the math against
`shared/test-vectors/grade-math.csv`, the same file Android's tests use. It's in
the `ClinometerTests` target, which the shared `Clinometer` scheme runs: pick an
iPhone simulator and press ⌘U (Product → Test). CI runs the same tests on every
iOS change (`.github/workflows/ios.yml`).

New files in `ClinometerTests/` are picked up automatically, like the app folder.

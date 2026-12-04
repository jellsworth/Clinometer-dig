# Clinometer — Android

Kotlin + Jetpack Compose + CameraX. minSdk 26 (Android 8.0), targetSdk 37.
See the [root README](../README.md) for the overview and [PARITY.md](../PARITY.md)
for how it stays in sync with iOS.

## One-time setup

1. Install **Android Studio** (free; macOS, Windows or Linux): https://developer.android.com/studio
   It includes the Android SDK, an emulator, and a bundled JDK. Your Mac is fine.
2. **File → Open…** and choose this repo's **`android/`** folder (not the repo root).
   Let Gradle sync finish. The first sync downloads several hundred MB.
   If it asks to install a missing SDK platform (Android 37.2), accept.

## Running on a phone

1. On the phone: **Settings → About phone**, tap **Build number** 7 times to enable
   Developer options. Then **Settings → System → Developer options → USB debugging** on.
   (Menu names vary a little by manufacturer.)
2. Connect by USB, accept the "Allow USB debugging?" prompt on the phone.
3. In Android Studio pick the phone in the device dropdown and press **Run ▶**.

No developer account or signing setup is needed to run on your own phone.

**Emulator:** *Device Manager → Create device*. In the running emulator, **⋯ → Extended
controls → Virtual sensors** lets you tilt the virtual phone and watch the reading
change. The emulated camera shows a virtual room. It's good for UI work; do accuracy
testing on a real phone.

## Command line

Gradle needs a JDK to start. If `java` isn't on your PATH (macOS says "Unable to
locate a Java Runtime"), use the one bundled with Android Studio, e.g. in `~/.zshrc`:

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
```

Gradle then runs its daemon on the JDK named in `gradle/gradle-daemon-jvm.properties`
(downloading it the first time if needed).

```bash
cd android
./gradlew :app:testDebugUnitTest   # unit tests, incl. shared test vectors
./gradlew :app:assembleDebug       # APK at app/build/outputs/apk/debug/
./gradlew :app:bundleRelease       # Play Store bundle (.aab), needs signing below
python3 ../tools/check_parity.py   # iOS/Android token parity
```

## Release signing (for Google Play)

1. Create an **upload key** once (keep the file and passwords safe, outside the repo):
   ```bash
   keytool -genkeypair -v -keystore ~/keys/clinometer-upload.jks \
     -alias upload -keyalg RSA -keysize 4096 -validity 10000
   ```
   Android Studio can do the same via **Build → Generate Signed App Bundle → Create new…**.
2. Create `android/keystore.properties` (git-ignored, never commit it):
   ```properties
   storeFile=/Users/you/keys/clinometer-upload.jks
   storePassword=…
   keyAlias=upload
   keyPassword=…
   ```
3. `./gradlew :app:bundleRelease` writes `app/build/outputs/bundle/release/app-release.aab`.

Google Play App Signing holds the real app-signing key. Your upload key only proves
uploads come from you, and Google can reset it if it's lost.

## Before your first Play upload

- **Confirm the permanent app ID.** `applicationId` in `app/build.gradle.kts` is
  `com.jerryellsworth.clinometer`, matching the iOS bundle ID. It can never change after
  publishing. (The Kotlin package `dev.trailtools.clinometer` is internal and doesn't matter.)
- Bump `versionCode` (an integer) for every upload; `versionName` is what users see.
- The launcher icon is the same artwork as iOS (`res/drawable-nodpi/ic_launcher_art.png`),
  inset so Android's icon masks don't crop it, with a monochrome version
  (`res/drawable/ic_launcher_monochrome.xml`) for themed icons.
  The Play listing also needs a 512×512 PNG icon and a 1024×500 feature graphic.

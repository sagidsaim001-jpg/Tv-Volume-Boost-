# TV Volume Boost

An Android TV starter app that attempts to apply a **global output** LoudnessEnhancer effect where the device's audio HAL and Android build permit it.

## Important compatibility note

Android does not guarantee that third-party apps can process audio from every other app. This project uses Android's global output audio session (session ID `0`) through `LoudnessEnhancer`. Many TV boxes disable, restrict, or ignore global effects. If the device rejects the effect, the app will show an error; it cannot force system-wide amplification.

The app does not promise "10x" loudness. Excessive amplification can cause clipping, speaker damage, or hearing damage. Start at a low setting.

## Build

Open this repository in Android Studio (Hedgehog or newer), allow Gradle sync, then select **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

The GitHub Actions workflow also builds a debug APK on pushes and lets you download it from the workflow run's Artifacts section.

## Device test

1. Install the debug APK on the Android TV box.
2. Open the app and enable the effect.
3. Increase the boost gradually while playing media in another app.
4. If the effect is unsupported or has no audible effect, the box firmware does not expose a usable global audio effect. Use the TV/box audio settings or an external speaker instead.

## Tech

- Kotlin
- Android SDK 23+
- Android `LoudnessEnhancer` attached to output mix session 0
- Remote-friendly native controls

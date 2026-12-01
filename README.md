# Muslim Day — Muslim Daily Planner

A personal project by Orozbii Gadaev from Kyrgyzstan for prayer-centred daily planning, habits, reminders and Quran recitation playback.

## Source layout

- `app/`: Android app in Kotlin and Jetpack Compose, with Room and DataStore for local storage.
- `ios/`: separate SwiftUI app and Swift package for its core logic.
- `web/`: web interface and download portal.
- `PLATFORMS.md`: platform-specific commands and architecture.

The Android app requests internet access for recitation playback. Local signing keys, passwords, databases, machine-specific settings, build outputs and release archives are not included in this public source snapshot.

## Android

Open the repository in Android Studio and install the Android SDK required by `app/build.gradle.kts`. Create your own `local.properties` if needed. The build uses a Java 17 toolchain.

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

Release signing requires your own keystore and local signing configuration. Never commit signing keys or passwords.

## iOS

See `ios/README.md`. Core tests:

```sh
swift test --package-path ios/MuslimPlannerCore
```

Building the iOS app requires macOS and Xcode. Android, iOS and web implementations are separate; feature parity is not guaranteed.

## License and media

See `LICENSE` for the source-code license. Third-party recitations, images and dependencies retain their respective rights and licenses; the source-code license does not grant additional rights to those materials. Recitation sources referenced by the app include Quranify and Quran Central.

This publication packages existing source files. Android/iOS builds and tests have not been rerun as part of publication.

GitHub Actions workflow files are omitted from this publication; the application source and test sources are included.


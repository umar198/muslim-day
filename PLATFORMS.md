# Карта платформ проекта Muslim Daily Planner

В этом репозитории живут **две строго разделённые нативные версии** приложения **Muslim Daily Planner** — **Android** и **iOS**. Они никогда не смешиваются по исходному коду, системе сборки или аудиоресурсам.

| Параметр | Android-версия | iOS-версия | Web / PWA (облачный деплой) |
|---|---|---|---|
| **Корневая папка кода** | `app/` | `ios/` | `web/` |
| **Язык и UI** | Kotlin + Jetpack Compose (Material 3 / Apple HIG) | Swift 6 + SwiftUI (нативный iOS 16+) | HTML5 + CSS + JS PWA (`Service Worker` + `manifest.webmanifest`) |
| **Bundle / Application ID** | `com.muslimplanner` | `com.muslimplanner.ios` | HTTPS Web-App («На экран Домой» iOS / Android) |
| **Система сборки** | Gradle (`.\gradlew.bat` + `app/build.gradle.kts`) | SwiftPM (`ios/MuslimPlannerCore`) + XcodeGen (`ios/project.yml`) |
| **Формат офлайн-аудио (43 суры)** | `app/src/main/assets/recitations/surah_*.ogg` (Opus) | `ios/Resources/Recitations/surah_*.m4a` (AAC для AVFoundation) |
| **Аудиоплеер** | AndroidX Media3 `ExoPlayer` + `MediaSessionService` | `AVPlayer` + `AVAudioSession` + `MPNowPlayingInfoCenter` |
| **Локальная база / хранение** | Room SQLite + DataStore Preferences | Локальное JSON-хранилище в `Application Support` + `UserDefaults` |
| **Формат резервной копии** | SHA-256 конверт `BackupCodec.kt` | Тот же SHA-256 конверт `BackupCodec.swift` (совместимы между собой) |
| **CI / Автосборка** | `.github/workflows/android.yml` | `.github/workflows/ios.yml` (macOS + Xcode Simulator + IPA) |

---

## Быстрые команды (чтобы не перепутать)

### Только Android (`app/`)
```powershell
# Модульные тесты и сборка APK на Windows
.\gradlew.bat testDebugUnitTest assembleDebug

# Запуск на эмуляторе Android (Pixel_36)
schtasks /run /tn AG_Emulator
adb -s emulator-5554 install -r app\build\outputs\apk\debug\app-debug.apk
adb -s emulator-5554 shell am start -n com.muslimplanner/.MainActivity
```

### Только iOS (`ios/`)
```powershell
# Проверка ядра и тестов iOS прямо на Windows (Swift 6 Toolchain)
swift test --package-path ios/MuslimPlannerCore
```
```bash
# Генерация Xcode-проекта и запуск на Mac / в облачном macOS CI
cd ios && xcodegen generate && open MuslimDailyPlanner.xcodeproj
```

### Только Web / Публичный портал скачивания (`web/`)
```powershell
# Деплой публичного портала скачивания (.APK + iOS PWA) в облако ShipStatic
npx.cmd --yes @shipstatic/ship ./web --no-color
```


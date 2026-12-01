# Muslim Daily Planner — iOS-версия (Swift 6 + SwiftUI)

Полная нативная версия **Muslim Daily Planner** для iPhone (iOS 16+), изолированная в папке `ios/` и полностью независимая от Android-сборки (`app/`). См. также [../PLATFORMS.md](../PLATFORMS.md).

## Архитектура `ios/`
- **`MuslimPlannerCore/`** — чистый пакет Swift 6 без зависимости от UIKit (проходит `swift test` на Windows, macOS и Linux):
  - `Models.swift` — модели намазов, городов, задач, привычек и тем (`Светлая / Тёмная / Системная`);
  - `PrayerCalculator.swift` — точный офлайн астрономический расчёт 5 намазов (MWL + Ханафи/Шафии);
  - `RecitationCatalog.swift` — все **43 полные суры Махди аш-Шишани (`@mahldi_`)**: **30 коротких сур** + **13 сур до 20 минут**;
  - `BackupCodec.swift` — конверт резервных копий с проверкой целостности `SHA-256`.
- **`App/`** — нативное приложение **SwiftUI** в эталонном стиле Apple HIG:
  - 5 вкладок: **Сегодня**, **Коран**, **Планы**, **Привычки**, **Настройки**;
  - `RecitationAudioPlayer.swift` — фоновое воспроизведение на `AVPlayer` + `AVAudioSession(.playback)` + управление с экрана блокировки и Dynamic Island (`MPNowPlayingInfoCenter` / `MPRemoteCommandCenter`), регулировка громкости, скорости `0.85×–1.3×`, повтор и перемешивание;
  - `PrayerNotificationManager.swift` — локальные уведомления о намазах через `UNUserNotificationCenter`;
  - полная калибровка светлой и OLED-тёмной темы iOS.
- **`Resources/`** — портрет чтеца `reciter_mahdi.jpg` и папка `Recitations/surah_*.m4a` (все 43 суры в нативном для iOS кодеке AAC).

## Проверка и сборка
- **На Windows (проверка ядра и модульных тестов):**
  ```powershell
  swift test --package-path ios/MuslimPlannerCore
  ```
- **На macOS или в облачном GitHub Actions (`.github/workflows/ios.yml`):**
  ```bash
  brew install xcodegen
  cd ios && xcodegen generate
  open MuslimDailyPlanner.xcodeproj
  ```

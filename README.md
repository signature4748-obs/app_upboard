# UP Board Arena (Android)

Native Android (Kotlin + Jetpack Compose + Material 3) bilingual Hindi & English quiz arena and board exam preparation app for **UP Board Class 10th & Class 12th** students.

## Features

- **Bilingual Student Arena (Hindi / English)**: Seamless `अ/A` toggle across live quiz rooms, 143 syllabus chapters, 51 pre-bundled NCERT Q&A chapters, and 11 official UPMSP 2026-27 model question papers.
- **Live Quiz Rooms & Real-Time Leaderboards**: Join scheduled or live rooms by code with countdown timers, speed bonuses, audio feedback, anti-spoiler hints, and live Firestore leaderboards.
- **Daily Study Streak & Analytics**: 7-day study streak tracker, chapter bookmarks, recent quiz history, and interactive progress charts.
- **Native Model Paper PDF Exam Mode**: Downloads and renders UPMSP model papers natively via `PdfRenderer` with zoom controls and a 195-minute board exam timer.
- **Firebase AI Logic (`Firebase.ai`)**: Generates bilingual UP Board MCQs and NCERT in-text/exercise solutions on demand with App Check protection.
- **Protected Teacher Admin Studio**: Live room builder, 3-Pass Line-by-Line NCERT Auto-Builder, chapter bank editor, 1-click live launch, and bulk JSON uploader.

## Explore the content

कक्षा 10 और 12 के प्रश्नों में कोई गलती दिखे तो विषय, अध्याय और प्रश्न की ID के साथ [रिपोर्ट करें](CONTRIBUTING.md)। विद्यार्थी की निजी जानकारी साझा न करें।

The bundled [assets](app/src/main/assets) include 86 indexed quiz chapters and seven seed rooms. To check the catalogs without Android or Firebase, run the following from the repository root with Python 3.9 or later.

```sh
python3 tools/check_assets.py
```

The check compares chapter and NCERT index keys with filenames. GitHub Actions also checks JSON syntax. Neither check verifies answer accuracy.

## Android development setup

1. Use Android Studio with JDK 17, Android SDK 37 and an API 26+ device or emulator. The project uses Android Gradle Plugin 9.1.1. A Gradle wrapper is currently missing, so configure a compatible local Gradle distribution.
2. Register `com.aistudio.upboardarena.kmpqrz` in a separate development Firebase project. Save your own configuration as `app/google-services.json`. Configure the services needed for your test, including Authentication, Firestore and App Check. Use synthetic accounts.
3. The debug build expects a standard Android debug keystore at the repository root. If you already have one, copy it locally with `cp ~/.android/debug.keystore ./debug.keystore`. Never use a release key.
4. Sync the project and run `gradle :app:assembleDebug`. This setup still needs a clean-machine build test. Live rooms and AI features depend on backend configuration.

## Project priorities

- Verify a reproducible Android build and add a Gradle wrapper.
- Test student and teacher workflows in an isolated Firebase environment.
- Review bilingual answers and document the sources and permissions for bundled content.

See [contributing](CONTRIBUTING.md) and [private reporting](SECURITY.md). No open-source license is declared here. Public access alone does not grant permission to redistribute the code or bundled educational material.

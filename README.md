# Python Master

**LEARN. CODE. PRACTICE. BUILD.**

A native Android Python learning and development environment built with Kotlin and Jetpack Compose. The product direction is offline-first, bilingual (Bangla and English), and designed around a real embedded Python runtime.

## Current status

Phase 1 foundation is being established. The current repository contains the Android application shell, Gradle version catalog, Compose theme, and five-destination navigation. Screens are intentionally marked as under development; no Python execution, lesson completion, quiz scoring, or progress tracking is claimed yet.

## Technology direction

- Kotlin + Jetpack Compose + Material 3
- Clean Architecture / MVVM
- Room + SQLite and DataStore
- Hilt dependency injection
- Chaquopy embedded Python runtime (Phase 2)
- CodeMirror 6 in a local Android WebView (Phase 4)

## Build

Open this repository in a compatible Android Studio installation with JDK 17. Allow Gradle to sync, then run:

```bash
./gradlew :app:assembleDebug
```

The Gradle wrapper and CI build workflow will be added after the Android build configuration is validated. Do not treat this initial foundation as a release-ready APK.

## Minimum platform

Android 10 (API 29).

## Security note

An embedded Python interpreter is not a secure sandbox. The initial product is intended as a trusted personal coding environment. Strong isolation requires a separately designed process or service.

## Roadmap

1. Foundation: Android project, theme, navigation, DI and persistence.
2. Python runtime: Chaquopy bridge and real execution tests.
3. Learning engine: structured bilingual curriculum and lesson progress.
4. Editor: local CodeMirror assets, WebView bridge and console.
5. Practice and quiz engines.
6. Project workspace and file import/export.
7. Dashboard, analytics, achievements and settings.
8. QA and release packaging.

## Development policy

Never claim a feature, test, build, or APK is complete until it has actually been implemented and verified.

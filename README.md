# Python Master

**LEARN. CODE. PRACTICE. BUILD.**

A native Android Python learning and development environment built with Kotlin and Jetpack Compose. The product direction is offline-first, bilingual (Bangla and English), and designed around a real embedded Python runtime.

## Current status

Phase 1 foundation, the first Phase 2 runtime implementation, and the Phase 3 curriculum foundation have been pushed to `main`.

Implemented:
- Kotlin + Jetpack Compose + Material 3 application shell.
- Five-destination navigation.
- Hilt dependency injection.
- Initial Room profile persistence and DataStore preferences.
- Chaquopy 17.2.0 with embedded Python 3.12.
- Kotlin execution interface and serialized runtime manager.
- Python stdout, stderr, traceback, standard-input capture and output-size cap.
- A local WebView code editor connected to the actual embedded interpreter.
- Bundled bilingual curriculum JSON with eight learning levels and five starter lessons.
- A curriculum repository and lesson viewer with definitions, explanations, syntax, examples, expected output, real-world use, common mistakes, exercises, solutions and quick-check quizzes.
- Bangla / English lesson-content switching.
- Room-backed lesson completion records with a version 1 to 2 database migration.
- Dashboard counters and recent-completion records sourced from the local database.
- Android instrumentation tests for Room lesson persistence and duplicate completion updates.
- Room-backed quiz attempt history with attempt and correct-answer counters, plus a version 2 to 3 migration.
- CodeMirror 6 editor source with Python syntax highlighting, autocomplete, bracket matching, line numbers, undo/redo and a local WebView bridge.
- Session-only multi-file editor tabs with create, rename and close actions.
- Android Storage Access Framework import and export actions for Python source files (active editor content).
- App-private persistent project folders with project creation, project listing, opening, and explicit save of `main.py`.

Not yet verified:
- A completed Android Gradle build (CI verification in progress).
- Runtime execution on a physical Android device.
- CodeMirror editor integration.
- Runtime cancellation or strong isolation.

## Technology

- Kotlin + Jetpack Compose + Material 3
- Clean Architecture / MVVM
- Room + SQLite and DataStore
- Hilt dependency injection
- Chaquopy 17.2.0 / Python 3.12
- CodeMirror 6 bundled into a local Android WebView

## Build

Open this repository in Android Studio with JDK 17 and allow Gradle to sync. The repository does not yet include a Gradle wrapper, so the following command requires a locally installed compatible Gradle 8.13:

```bash
./gradlew :app:assembleDebug
```

GitHub Actions runs the debug build on pushes. No release APK or successful build is currently claimed until the latest workflow completes.

## Supported runtime ABIs

- `arm64-v8a` for current Android devices.
- `x86_64` for compatible emulators.

The Python interpreter is packaged into the application, so supported code execution does not require a separate Python installation or an internet connection.

## Runtime behavior and limitations

The first execution bridge supports multiline source, standard input supplied as newline-separated text, stdout, stderr, Python tracebacks, execution duration and a bounded captured-output size. Execution requests are serialized to avoid concurrent access to the embedded interpreter.

This is not a secure sandbox. Python code runs within the app process and may access resources available to that process. Do not run untrusted code. Hard execution timeouts and safe interruption of arbitrary Python code are not provided by this first implementation.

Third-party Python packages will be evaluated individually for Android wheel availability and compatibility before being advertised as supported.

## Roadmap

1. Foundation: Android project, theme, navigation, DI and persistence.
2. Python runtime: Chaquopy bridge and real execution tests.
3. Learning engine: structured bilingual curriculum foundation added; persistent lesson completion tracking and DAO instrumentation tests have been added; device execution and broader analytics remain.
4. Editor: CodeMirror 6 source integration, session-only file tabs, SAF import/export, and app-private project folders with persistent `main.py` save/open added; persistent multi-file tabs and build/device verification remain.
5. Practice and quiz engines.
6. Durable multi-file project workspace, tab restoration, and project-wide import/export.
7. Dashboard, analytics, achievements and settings.
8. QA and release packaging.

## Development policy

Never claim a feature, test, build, or APK is complete until it has actually been implemented and verified.


### Editor workspace update
- Added an offline local WebView editor surface with line numbers, synchronized Kotlin state, and four-space Tab indentation.
- The editor communicates changes through a narrow JavaScript interface and keeps Python execution in the existing Chaquopy runtime.
- CodeMirror 6 is now integrated in the editor source and bundled by the Android CI workflow. File tabs currently live only in the editor session; persistent project storage and Android file import/export remain pending. The Android build and on-device behavior still require verification.

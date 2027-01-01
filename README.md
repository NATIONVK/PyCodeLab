# PYTHON MASTER

**LEARN. CODE. PRACTICE. BUILD.**

PYTHON MASTER is a native Android Python learning and development app built with Kotlin, Jetpack Compose, MVVM/Clean Architecture, and an embedded Chaquopy Python runtime.

The project is designed around offline-first learning, Bangla and English lesson content, and a mobile-friendly Python coding workspace.

## Project status

The repository contains the Android application foundation, embedded Python execution, a 10-level learning curriculum, an evolving full-screen IDE, and an upgraded learner dashboard and profile.

### Implemented foundations

- Native Android application using Kotlin, Jetpack Compose and Material 3.
- MVVM/Clean Architecture structure and Hilt dependency injection.
- Room persistence and DataStore preferences.
- Chaquopy 17.2.0 with embedded Python 3.12.
- Offline Python execution with captured standard output, standard error, standard input and tracebacks.
- Bounded console output to reduce accidental memory growth.
- Serialized interpreter access through a coroutine mutex.
- Local CodeMirror 6 editor bundled into the app and displayed in a WebView.
- Python syntax highlighting, line numbers, autocomplete suggestions, bracket matching and auto-closing brackets.
- Editor undo/redo, search and replace, code folding, indentation tools, font-size controls and editor themes.
- Editor to Android bridge for source updates, clipboard actions and debugger breakpoint toggles.
- Project workspace with project creation, nested Python files, file search, duplicate, rename, delete, save and multi-file execution.
- Android Storage Access Framework import and export for Python source files.
- Execution output panels, terminal input, execution history and trace inspection.
- Trace replay controls, breakpoint navigation, current-line highlighting, variable snapshots, call-stack view and watch list.
- Bilingual learning-content infrastructure and local lesson progress persistence.
- Ten curriculum levels containing 53 lessons and 311 code examples.
- Animated Home dashboard with learning progress, daily and weekly activity, streak and recent lesson summaries.
- Profile improvements including learner details, achievement progress and learning analytics.

### Debugger scope

The current debugger is a **recorded execution-trace inspector**. It can replay captured trace events and navigate between recorded lines and breakpoints. It is not yet a live interactive debugger: it does not pause arbitrary running code at a breakpoint or provide true runtime pause/resume and instruction stepping.

### Runtime and security limitations

- Python code runs inside the Android app process. This runtime is not a secure sandbox. Do not execute untrusted code.
- Hard execution timeouts and safe interruption of arbitrary Python code are not provided.
- Trace collection is bounded to protect the app from unbounded trace growth.
- Console output is capped.
- Third-party Python packages must be evaluated individually for Android compatibility and wheel availability.
- Device-level behavior still requires testing on physical Android hardware.

## Technology stack

| Area | Technology |
|---|---|
| Android UI | Kotlin, Jetpack Compose, Material 3 |
| Architecture | MVVM, Clean Architecture, Hilt |
| Local data | Room / SQLite, DataStore |
| Python runtime | Chaquopy 17.2.0, Python 3.12 |
| Code editor | CodeMirror 6, JavaScript, local WebView |
| Build | Gradle 8.13, GitHub Actions |

## Build locally

Requirements:

- JDK 17
- Gradle 8.13
- Node.js 20 and npm

This repository currently does not include the Gradle wrapper. From the repository root:

```bash
npm install --no-audit --no-fund
npm run build
gradle :app:testDebugUnitTest :app:assembleDebug --stacktrace
```

The editor build bundles CodeMirror assets into `app/src/main/assets/editor`. The Gradle command runs Android unit tests and assembles the debug APK.

## Automated checks

GitHub Actions runs the following checks on pushes and pull requests targeting `main`:

1. Validate the learning curriculum.
2. Run Python runtime regression tests with `unittest`.
3. Install dependencies and build the offline CodeMirror bundle.
4. Run Android debug unit tests.
5. Assemble the debug APK.
6. Upload the APK as a workflow artifact when the build succeeds.

### Latest verified CI result

- Workflow: Android Build, run #289.
- Result: **Success** on 1 January 2027.
- Commit: `3c3cdf6f456c10149c0ee6cfd889d7b343811110`.
- Completed steps include curriculum validation, Python runtime regression tests, CodeMirror asset build, Android debug build and APK upload.
- Artifact: `python-master-debug`, approximately 36 MB. It is a debug APK artifact, not a Play Store release.
- Artifact expiry: 1 April 2027.
- Physical-device installation and testing have not yet been verified.

A commit being pushed does not mean the Android build has passed. Check the latest workflow run for its final result and artifact availability.

## Supported runtime ABIs

- `arm64-v8a`
- `x86_64`

The embedded interpreter is packaged with the app. Supported Python execution therefore does not require a separate Python installation or an internet connection.

## Python runtime regression tests

Run the host-side runtime tests from the repository root:

```bash
python -m unittest discover -s tests -v
```

The regression suite covers standard input/output, syntax-error reporting, output limits, nested project imports, rejection of parent-directory traversal, and bounded trace collection. These tests do not yet establish that all 311 curriculum examples produce their declared expected output.

## Profile and settings

The Profile screen includes:

- A locally stored learner display name (up to 40 characters).
- Beginner, Intermediate and Advanced experience-level preferences.
- Persistent language preference (English or Bangla). The preference is stored; complete app-wide localization is still in progress.
- Persistent System, Dark and Light appearance selection. Dark/Light selection is applied to the app theme.
- Daily learning goal selection (15, 30, 45 or 60 minutes).
- A learning progress summary based on completed lessons.
- Eight selectable learner avatars stored locally in DataStore.
- Six achievement milestones with progress bars, unlocked from persisted lesson completion and quiz results.
- Five selectable app-wide accent palettes (Purple, Blue, Green, Pink and Amber), saved locally and applied through Material 3 colour schemes.
- Current learning streak, active days, and weekly/monthly lesson-completion analytics derived from saved completion dates.
- A seven-day activity breakdown and a Home dashboard streak summary.
- Offline JSON backup and restore for learner profile, lesson progress, quiz history, Python project source files and app preferences through Android's Storage Access Framework.
- Backup schema versioning, a 5 MB input/output limit, record-count limits, field validation, and restore confirmation before replacing existing progress.

Profile fields are stored in Room. App preferences are stored with DataStore. Backup export reads the current persisted records and Python project files. Restore validates the JSON schema and record fields before replacing lesson and quiz records in a Room transaction, stages Python projects before swapping the project directory, then applies validated preferences. Room and filesystem changes cannot share one cross-storage transaction, so keep an untouched copy of the backup. Backups are local files selected by the user and are not uploaded to a server.

## Roadmap

### Completed

- [x] Native Android application foundation and local persistence.
- [x] Embedded Python execution bridge and core runtime regression tests in CI.
- [x] CodeMirror editor integration and offline asset bundling.
- [x] Project workspace and multi-file execution path.
- [x] Execution history and trace replay foundation.
- [x] Ten curriculum levels, 53 lessons and 311 examples.
- [x] Expanded Bangla and English explanations across the curriculum.
- [x] Learner avatar selection and persistence.
- [x] Learning streak and weekly/monthly completion analytics.
- [x] Home dashboard learning activity summary and animations.
- [x] Progress-based achievement milestones and quiz reward tests.
- [x] App-wide accent palette customization.
- [x] Offline profile, progress, quiz and preference backup export.
- [x] Validated backup restore with confirmation, transactional Room replacement and staged Python project replacement.
- [x] Android debug CI build and APK artifact upload verified on 1 January 2027.

### Remaining

- [ ] Run every one of the 311 curriculum examples and compare actual output with its expected output.
- [ ] Complete app-wide Bangla/English localization; current language preference is persisted but not yet applied to every screen.
- [ ] Verify editor, lessons, profile and Python execution on physical Android devices.
- [ ] Expand automated UI, project-workspace, profile and lesson-flow coverage.
- [ ] Improve Python runtime timeout and safe interruption strategy.
- [ ] Review editor bridge and execution safety limitations.
- [ ] Improve animation consistency, accessibility and performance on mid-range devices.
- [ ] Complete release signing, packaging and release artifact verification.
- [ ] Review and merge the current feature pull request after validation.

## Development policy

Features, tests, builds and APKs are only described as complete after they have been implemented and their relevant checks have passed. A successful source commit alone is not proof of a successful Android build.

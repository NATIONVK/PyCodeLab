# Changelog

## Unreleased

### Added
- Native Android Kotlin and Jetpack Compose foundation.
- Material 3 cosmic dark and light color schemes.
- Five primary navigation destinations.
- Hilt dependency injection.
- Initial Room profile entity, DAO and database.
- DataStore preferences for language, theme and daily goal.
- Chaquopy 17.2.0 with embedded Python 3.12.
- Python execution abstraction and singleton runtime implementation.
- Serialized execution requests on an IO dispatcher.
- Standard input, stdout, stderr and traceback capture.
- Captured-output size limit.
- Temporary Compose code editor surface connected to the interpreter.
- Initial runtime result model tests.
- GitHub Actions debug-build workflow.

### Limitations
- Android build and on-device Python execution are awaiting CI/device verification.
- The temporary Compose editor will be replaced by CodeMirror 6 in Phase 4.
- Arbitrary Python execution is not sandboxed and cannot yet be safely interrupted.
- Full lesson curriculum, assessment engines, projects and analytics remain pending.

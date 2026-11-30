# Videos — Project Status

Last updated: 2026-11-30

## Product baseline
- Android-native app named Videos
- Kotlin + Jetpack Compose
- Material 3 Expressive design direction with expressive shape scale
- Android Dynamic Color on Android 12+
- LibVLC 3.7.8 playback engine
- No music player, music library, or music navigation

## Milestones
| Phase | Scope | Status |
|---|---|---|
| 1 | Project structure and foundation | Scaffold committed |
| 1.1 | Dependency resolution, compile, debug APK | CI workflow added; first run pending |
| 2 | Video Manager / MediaStore | Not started |
| 3 | LibVLC Video Player | Not started |
| 4 | Advanced playback | Not started |
| 5 | UI polish and QA | Not started |
| 6 | Release and licensing review | Not started |

## Phase 1.1 work
- Added GitHub Actions Android build workflow.
- Selected AGP 8.11.1 with Gradle 8.13 to stay within the documented Kotlin 2.2.21 compatibility range.
- Pinned Compose BOM to 2026.09.00 for the API 36 foundation.
- Fixed pre-Android 12 dark-theme fallback.
- Added an expressive rounded shape scale to the app theme.
- CI will generate a Gradle wrapper on the runner, compile the debug APK, and upload it as an artifact.

## Validation policy
Do not mark Gradle sync, dependency resolution, compilation, device testing, or APK generation as complete until logs or artifacts prove success. Keep each failure and its fix documented here.

## Current limitations
- Gradle wrapper scripts/JAR are not committed yet; the CI runner generates them during validation.
- The initial screen is a UI scaffold; it does not scan or play media yet.
- Material 3 Expressive UI components, motion, and final typography will be introduced during UI implementation and polish.

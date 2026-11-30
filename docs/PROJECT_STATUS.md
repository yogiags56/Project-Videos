# Videos — Project Status

Last updated: 2026-11-30

## Product baseline
- Android-native app named Videos
- Kotlin + Jetpack Compose
- Material 3 Expressive design direction with expressive shape scale
- Android Dynamic Color on Android 12+
- LibVLC 3.7.8 playback engine
- No music player, music library, or audio-library navigation

## Milestones
| Phase | Scope | Status |
|---|---|---|
| 1 | Project structure and foundation | Scaffold committed |
| 1.1 | Dependency resolution, compile, debug APK | CI workflow committed; first verified result pending |
| 2 | Video Manager / MediaStore | Initial implementation committed; build/device validation pending |
| 3 | LibVLC Video Player | Not started |
| 4 | Advanced playback | Not started |
| 5 | UI polish and QA | Not started |
| 6 | Release and licensing review | Not started |

## Phase 2 implementation
- MediaStore video discovery and metadata model.
- Runtime permission handling for Android 13+ and Android 14 selected-video access.
- Legacy storage read permission for Android 12L and below.
- Adaptive thumbnail grid with thumbnail loading on Android 10+.
- Filename search and sorting by date, name, size, and duration.
- Folder list and folder-to-video navigation.
- No audio/music permission or music player UI is included.

See [Phase 2 implementation notes](PHASE_2_VIDEO_MANAGER.md).

## Phase 1.1 work
- Added GitHub Actions Android build workflow.
- Selected AGP 8.11.1 with Gradle 8.13 to stay within the documented Kotlin 2.2.21 compatibility range.
- Pinned Compose BOM to 2026.09.00 for the API 36 foundation.
- Fixed pre-Android 12 dark-theme fallback.
- Added an expressive rounded shape scale to the app theme.

## Validation policy
Do not mark Gradle sync, dependency resolution, compilation, device testing, or APK generation as complete until logs or artifacts prove success. Keep each failure and its fix documented here.

## Current limitations
- Gradle wrapper scripts/JAR are not committed yet; CI generates them on its runner.
- Phase 2 is an initial functional source implementation, not yet build-verified.
- Video card tap does not launch playback; player integration belongs to Phase 3.
- File operations, favorites, and watch history remain pending.
- Material 3 Expressive components, motion, and final typography will be expanded during UI polish.

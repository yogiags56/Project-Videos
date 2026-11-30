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
| 1.1 | Dependency resolution, compile, debug APK | CI validation runs; latest run in progress |
| 2 | Video Manager / MediaStore | Initial feature set committed; CI/device validation pending |
| 2.1 | Video details and sharing | Source committed; validation pending |
| 2.2 | File operations | Not started |
| 2.3 | Favorites and watch history | Not started |
| 3 | LibVLC Video Player | Not started |
| 4 | Advanced playback | Not started |
| 5 | UI polish and QA | Not started |
| 6 | Release and licensing review | Not started |

## Phase 2 implementation
- MediaStore video discovery and metadata model.
- Video-only runtime permissions, including Android 14 selected-video access.
- Legacy storage read permission for Android 12L and below.
- Adaptive thumbnail grid with thumbnail loading on Android 10+.
- Filename search and sorting by date, name, size, and duration.
- Folder list and folder-to-video navigation.
- Video details dialog with resolution, MIME type, duration, size, folder, and date.
- Android Sharesheet integration.
- No audio/music permission or music player UI is included.

See [Phase 2 implementation notes](PHASE_2_VIDEO_MANAGER.md).

## Validation policy
Do not mark Gradle sync, dependency resolution, compilation, APK generation, or device testing as complete until logs or artifacts prove success. Record failures and fixes.

## Current limitations
- Gradle wrapper scripts/JAR are generated on the CI runner, not committed yet.
- Latest source is not yet build-verified.
- Video card tap does not launch playback; player integration belongs to Phase 3.
- Rename, move, copy, delete, favorites, and watch history remain pending.
- Material 3 Expressive components, motion, and final typography will be expanded during UI polish.

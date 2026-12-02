# Videos

Android-native video manager and video player powered by LibVLC.

## Product decisions
- Application name: **Videos**
- Platform: Android native
- Language: Kotlin
- UI: Jetpack Compose + Material 3 Expressive
- Theme: Android Dynamic Color (wallpaper-derived on Android 12+)
- Playback engine: LibVLC
- Music player, music library, and audio-library screens: intentionally excluded

## Scope
### Video Manager
- Discover local videos through Android MediaStore
- Unified Videos library with Video/Folder modes, grid/list layouts, folder visibility filters, thumbnails, search, and sorting
- File metadata and file actions
- Watch history is opened from the Videos screen and is not a bottom-navigation tab; favorites are not part of the product UI
- Folder visibility settings filter the library contents, folder browser, and watch history

### Video Player
- Broad container/codec support through LibVLC
- Embedded and external subtitles, subtitle selection and synchronization
- Multiple audio tracks, audio delay, playback speed, aspect ratio and zoom
- Gesture controls, resume playback, Picture-in-Picture, A-B repeat, sleep timer

## Roadmap
1. **Phase 1 — Foundation:** project structure, Gradle/Kotlin/Compose setup, Material 3 Expressive theme, initial navigation, LibVLC dependency declaration.
2. **Phase 1.1 — Foundation validation:** Gradle sync, dependency resolution, compilation, and first debug APK.
3. **Phase 2 — Video Manager:** MediaStore access, thumbnails, library, search, sorting, folders, and file management.
4. **Phase 3 — Video Player:** LibVLC playback surface, transport controls, subtitles, audio tracks, gestures, and playback settings.
5. **Phase 4 — Advanced playback:** PiP, resume, playlists, streaming, A-B repeat, and sleep timer.
6. **Phase 5 — UI polish and QA:** adaptive layouts, accessibility, performance, and device testing.
7. **Phase 6 — Release:** license review, ABI/build validation, documentation, and release APK.

## Current status
Phase 1 scaffold and Phase 2 Video Manager implementation are committed. The latest library and launcher-icon changes are awaiting CI validation. The project has CI coverage for unit tests and debug APK assembly; physical-device playback validation is still pending. See [project status](docs/PROJECT_STATUS.md) and [Phase 2 notes](docs/PHASE_2_VIDEO_MANAGER.md).

## Repository as source of truth
Track source code, design decisions, technical notes, validation results, and milestone status in this repository. Each meaningful development step should be committed so work can resume independently of chat history.

## License and distribution note
Review LibVLC and VLC component licensing obligations before distributing binaries. Keep notices and source-offer/compliance materials appropriate to the exact libraries and build configuration used.

# Phase 2 — Video Manager

## Implemented in the initial slice
- Query the Android MediaStore video collection.
- Represent local video entries with content URIs and metadata.
- Request video-only media access at runtime.
- Support Android 14+ selected-video access through READ_MEDIA_VISUAL_USER_SELECTED.
- Use RELATIVE_PATH on Android 10+ and legacy DATA path on older supported versions.
- Render a responsive adaptive thumbnail grid.
- Load thumbnails through ContentResolver.loadThumbnail on Android 10+.
- Search by filename.
- Sort by newest, name, file size, and duration.
- Browse folders and return to the full video library.
- Show file duration and approximate file size.

## Not implemented yet
- Tap-to-play integration (Phase 3).
- Video details sheet and metadata inspector.
- Rename, move, copy, delete, and share.
- Favorites and watch history.
- Manual folder inclusion/exclusion.
- Thumbnail cache and incremental MediaStore observer.
- Empty/permission state instrumentation tests.

## Permission behavior
- Android 13+: READ_MEDIA_VIDEO.
- Android 14+: READ_MEDIA_VIDEO and READ_MEDIA_VISUAL_USER_SELECTED.
- Android 12L and below: READ_EXTERNAL_STORAGE (max SDK 32).
- The app requests video access only; it does not request audio/music access.

## Validation
This source change has not yet been confirmed by a successful Gradle build or device test. Keep CI and device validation pending until evidence is available.

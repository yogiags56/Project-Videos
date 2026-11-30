# Phase 2 — Video Manager

## Implemented
- Discover local videos through Android MediaStore.
- Video metadata model uses content URIs and records name, duration, size, date added, folder, MIME type, and dimensions.
- Runtime video-only media access, including Android 14+ selected-video access.
- Legacy storage read permission for Android 12L and below.
- Responsive adaptive thumbnail grid with Android 10+ thumbnail loading.
- Filename search.
- Sorting by newest, name, file size, and duration.
- Folder browser and folder-to-video navigation.
- Video details dialog: resolution, MIME type, duration, size, folder, and date added.
- Android Sharesheet integration with a read-granted content URI.

## Not implemented yet
- Tap-to-play integration (Phase 3).
- Rename, move, copy, and delete.
- Favorites and watch history.
- Manual folder inclusion/exclusion.
- Thumbnail cache and incremental MediaStore observer.
- Automated instrumentation tests and device validation.

## Permission behavior
- Android 13+: READ_MEDIA_VIDEO.
- Android 14+: READ_MEDIA_VIDEO and READ_MEDIA_VISUAL_USER_SELECTED.
- Android 12L and below: READ_EXTERNAL_STORAGE (max SDK 32).
- No audio/music permission is requested.

## Validation
The latest CI run is in progress. Do not declare build or device validation successful until the run completes and the app is tested on a physical/emulated device.

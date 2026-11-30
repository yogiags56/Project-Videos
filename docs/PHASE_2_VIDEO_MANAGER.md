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


## Phase 2.2 — File management (source implementation)
- Added per-video overflow menu actions for Rename and Delete.
- Added confirmation dialogs before destructive deletion.
- Added rename dialog.
- Added MediaStore write/delete consent requests on Android 11+ using `MediaStore.createWriteRequest` and `MediaStore.createDeleteRequest`.
- On older Android versions, the app attempts the ContentResolver operation directly; permission failures must be surfaced and tested on the supported device matrix.
- After a successful consent result, the library is reloaded.

Validation status: source implementation committed; compilation and on-device behavior still require CI and device testing. Move/copy operations are not yet implemented.


## Phase 2.1 — Thumbnail reliability improvement
- Keep MediaStore `loadThumbnail()` as the fast first choice on Android 10+.
- If the MediaStore thumbnail is absent or nearly black, attempt frame extraction through `MediaMetadataRetriever`.
- Probe multiple early/middle timestamps and select a frame with better sampled luminance.
- Use the MediaStore image as fallback if extracted frames are unusable; otherwise let the UI show its video-file placeholder.
- Use scaled frame extraction on API 27+ to reduce memory pressure.
- Validation: source committed; CI compilation and device checks are pending. Brightness is only a heuristic; intentionally dark scenes may still have dark thumbnails.


Implementation note: a rejected black MediaStore bitmap is recycled and is not reused as the final fallback. If all extracted frames are also unusable, the composable displays the neutral video-file placeholder instead of a black thumbnail.


## Phase 2.3 — Favorites (initial implementation)
- Added a Favorites destination to the bottom navigation.
- Added a per-video favorite toggle on each video card.
- Persisted favorite content URIs in app-private SharedPreferences.
- Favorites are filtered against the current MediaStore scan, so removed/unavailable videos do not appear in the favorites list.
- Search and sort controls are available in both the Video and Favorites destinations.
- Validation: source committed; CI compilation and on-device interaction testing pending.

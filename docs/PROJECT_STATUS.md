# Videos — Project Status

Last updated: 2026-11-30

## Product baseline
- Android-native app named Videos
- Kotlin + Jetpack Compose
- Material 3 Expressive design direction; expressive shape and typography polish remains ongoing
- Android Dynamic Color on Android 12+
- LibVLC 3.7.8 playback engine declared as a dependency
- No music player, music library, or audio-library navigation

## Milestones
| Phase | Scope | Status |
|---|---|---|
| 1 | Project structure and foundation | Source scaffold committed |
| 1.1 | Dependency resolution, compile, debug APK | **CI passed; first debug APK artifact produced** |
| 2 | Video Manager / MediaStore | Initial implementation committed; runtime/device testing pending |
| 2.1 | Video details and sharing | Source committed; runtime/device testing pending |
| 2.2 | File operations | Initial rename/delete source committed; CI and device validation pending |
| 2.3 | Favorites | Initial implementation committed; CI/device validation pending |
| 3 | LibVLC Video Player | Initial player screen and library launch integration committed; CI/device validation pending |
| 3.9.7 | Playback position policy tests | Source and CI workflow committed; latest CI result not confirmed |
| 3.9.8 | Playback lifecycle/resource audit | **Audit plan committed; implementation and device tests pending** |
| 4 | Advanced playback | Not started |
| 5 | UI polish and QA | Not started |
| 6 | Release and licensing review | Not started |

## First successful build
- Workflow: [#46336381218](https://github.com/yogiags56/Project-Videos/actions/runs/46336381218)
- Commit: `3901c4ed036694e0edb478e46bc8fc070b712764`
- Job: Assemble debug APK — success
- JDK 17, Gradle 8.13, Android SDK 36 setup — success
- `:app:assembleDebug` — success
- Artifact: `Videos-debug-apk`
- Artifact ID: `15340241772`
- SHA-256: `67b9fd69833be5f140ea9d5aef0717bf72fe50a3b0814a70faea148337435a2c`
- Artifact retention expiry: 2026-12-14

The successful CI run proves that the current source compiles and that a debug APK artifact was uploaded. It does not yet prove successful installation, runtime behavior, playback, or device compatibility.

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
Keep CI compilation validation separate from runtime/device validation. Do not claim that playback, permission UX, file operations, or device compatibility work until they are tested on an emulator or physical device.

## Current limitations
- CI invokes the installed Gradle distribution directly; Gradle wrapper scripts/JAR are not yet committed.
- No complete device/emulator test evidence yet.
- Initial video card tap launches the LibVLC player screen; playback behavior still requires device validation.
- Rename/delete and favorites source flows are implemented; move/copy and watch history remain pending.
- Material 3 Expressive components, motion, and final typography will be expanded during UI polish.

## Device smoke test update
The project owner confirmed the first debug APK installs and runs normally on their Android device. This is a user-reported install/launch smoke test; detailed MediaStore, permission, and playback tests remain outstanding.

## Phase 2.2 update
- Per-video action menu now exposes Rename and Delete.
- Confirmation dialogs are implemented.
- Android 11+ uses MediaStore consent requests before mutating shared media.
- CI validation for the latest source commits is pending.

## Latest successful thumbnail build
- Workflow: [#46339928723](https://github.com/yogiags56/Project-Videos/actions/runs/46339928723)
- Commit: `e003d586`
- Job: Assemble debug APK — success
- Build and artifact upload steps — success
- Artifact: `Videos-debug-apk` (artifact ID `15342410022`, approx. 91 MB archive)
- This verifies compilation/package only; the thumbnail fix still needs device verification against the videos that previously showed black/missing thumbnails.

## Favorites implementation
- Added Favorites bottom-navigation destination.
- Favorite state stored in app-private SharedPreferences keyed by MediaStore content URI.
- Search/sort controls are shared between Video and Favorites views.
- Source commits: `7df74975`, `5c9dd1c8`, `c07c0992`.
- CI/device validation for the latest Favorites commits is pending.

## Favorites CI validation
- Workflow #46340664293 (commit `7df74975`) — success.
- Workflow #46340677653 (commit `5c9dd1c8`) — success.
- Workflow #46340685740 (commit `c07c0992`) — success.
- All three source milestones assembled and uploaded the debug APK successfully.

## Phase 3 — initial LibVLC integration
- Added `VideoPlayerScreen.kt` using LibVLC 3.7.8 and `VLCVideoLayout`.
- Connected video-card tap to player screen, preserving the selected content URI and title.
- Added seek bar, elapsed/total playback time, and play/pause.
- Added speed presets from 0.5x through 2.0x.
- Added external subtitle file picker and LibVLC subtitle attachment.
- Player source commits: `9d2012a7`, `14448431`, `259e4214`, `990c3177`.
- CI workflows for the initial player integration are running/pending; no successful player build is claimed yet.
- Embedded track selection, gestures, aspect ratio, immersive fullscreen, PiP, error states, and device playback tests remain.

## Phase 3.1 — Embedded track selection validated by CI
- Workflow [#46341765566](https://github.com/yogiags56/Project-Videos/actions/runs/46341765566), commit `71c76036` — success.
- Workflow [#46341777561](https://github.com/yogiags56/Project-Videos/actions/runs/46341777561), documentation commit `57df96ae` — success.
- Audio track menu, embedded subtitle menu, subtitle disable action, and external subtitle picker are included.
- Runtime selection on multi-track media remains untested on physical devices.

## Phase 3.2 — Gesture controls CI passed
- Commit `c1036a25` adds double-tap ±10-second seek, horizontal drag seek, left-side vertical brightness, and right-side vertical media-volume adjustment.
- Workflow [#46342200289](https://github.com/yogiags56/Project-Videos/actions/runs/46342200289), commit `c1036a25` — success.
- Workflow [#46342225973](https://github.com/yogiags56/Project-Videos/actions/runs/46342225973), commit `fee1b078` — success.
- Workflow [#46342239565](https://github.com/yogiags56/Project-Videos/actions/runs/46342239565), commit `cc768b13` — success.
- Gestures remain pending physical-device validation.

## Phase 3.3 — Advanced playback controls
- Commit `498a0bf8`: immersive fullscreen, aspect ratio selection, orientation selection, and PiP entry UI.
- Commit `28533d0a`: manifest PiP capability and configuration changes.
- CI workflows [#46342587166](https://github.com/yogiags56/Project-Videos/actions/runs/46342587166), [#46342597524](https://github.com/yogiags56/Project-Videos/actions/runs/46342597524), [#46342613016](https://github.com/yogiags56/Project-Videos/actions/runs/46342613016), and [#46342623223](https://github.com/yogiags56/Project-Videos/actions/runs/46342623223) — success.
- Fullscreen, aspect ratio, orientation, and PiP code compiled and packaged in CI. Device/runtime validation remains outstanding.

## Phase 3.4 — Playback History & Resume
- Commit `5ced7db6` adds app-private SharedPreferences persistence for playback position and last played video metadata.
- Saves playback progress periodically and when leaving the player.
- Restores position only when it is meaningfully away from the start/end of the media.
- Workflow [#46342897055](https://github.com/yogiags56/Project-Videos/actions/runs/46342897055), feature commit — success.
- Runtime resume testing, especially after force-stop/process recreation, remains outstanding.

## Phase 3.5 — Subtitle customization
- Subtitle delay remains supported; unsupported subtitle text scaling UI was removed.
- CI for correction commit `c0ebeb9c` passed: [workflow #46343652247](https://github.com/yogiags56/Project-Videos/actions/runs/46343652247).
- Text size customization is deferred until an API supported by the pinned LibVLC version is verified.

## Phase 3.6 — Playback reliability foundations
- Loading indicator, bounded open timeout, guarded initialization, native LibVLC playback events, background handling, audio focus, headset disconnect handling, and progress persistence were implemented in incremental commits.
- Recent playback history and Continue Watching were added, with recovery handling for end-of-stream and invalid media URIs.
- CI successes for representative milestones are recorded in repository history; device lifecycle and recovery tests remain outstanding.

## Phase 3.7 — Subtitle persistence and recovery
- Per-video subtitle delay, appearance preferences, embedded track selection, external subtitle URI persistence, language preference, MIME compatibility, and permission cleanup were implemented incrementally.
- Subtitle behavior remains subject to real-device validation across embedded and external SRT/ASS/SSA/VTT sources and document providers.

## Phase 3.8 — Network streaming and recovery
- HTTP(S) URL validation, buffering progress, network availability awareness, manual retry, bounded automatic reconnect, and HLS-oriented cache/seek recovery were added.
- Retry budget is capped and hardened against rapid error/Playing flapping.
- The bounded reconnect implementation and stability fix passed CI, including [workflow #46355223672](https://github.com/yogiags56/Project-Videos/actions/runs/46355223672).
- Before declaring Phase 3.8 complete, validate direct HTTP MP4, HTTPS MP4, HLS VOD/live, server outage, Wi-Fi/mobile handover, captive portal, and retry exhaustion/manual retry on device.

## Phase 3.9.1–3.9.6 — Playback state and cleanup hardening
- Persist selected audio track and per-video speed/aspect-ratio preferences.
- Gate resume/seek operations on LibVLC seekability so live streams do not inherit stale VOD positions.
- Centralize safe checkpoint capture across pause, periodic save, lifecycle, headset, reconnect, and disposal paths.
- Make resume-position reads and audio-focus abandonment defensive during teardown.
- These changes reduce known edge-case risks but do not establish native resource leak freedom.

## Phase 3.9.7 — Automated playback position policy tests
- Extracted seekability/position normalization into `PlaybackPositionPolicy.kt`.
- Added five JUnit tests covering seekable positive positions, negative clamping, non-seekable/live streams, and zero position.
- Added JUnit 4.13.2 and made Android CI run `:app:testDebugUnitTest` before assembling the debug APK.
- Source/test commits: `d55e9df5`, `bf3f3570`; integration commits: `89b63a76`, `3728dfb6`, `14841f4d`.
- CI result for the latest test-enabled workflow is not yet confirmed.

## Phase 3.9.8 — Playback lifecycle and resource audit
- Reviewed `VideoPlayerScreen.kt` and bound LibVLC/MediaPlayer creation to `uriText`, preventing a reused composable from retaining a native player released for a previous URI.
- Hardened teardown so checkpoint persistence, listener removal, orientation reset, stop, view detachment, and native releases are isolated from one another.
- Commits: `de833265`, `2055beb5`; audit notes: `5682f15a`.
- Added pure `runCleanupActions` policy and wired it into the player teardown so every cleanup step is attempted in order even when a prior step throws.
- Added three JUnit regression tests: cleanup continues after an exception, cleanup preserves action order, and empty cleanup is safe.
- Commits: `c67eef26`, `ba4916ea`, `d2fb5245`.
- Added `LifecyclePlaybackPolicy.kt` to make background/PiP pause and resume decisions deterministic and unit-testable.
- Background resume intent is now retained if audio focus is denied, rather than being cleared before playback actually resumes.
- Added six JUnit tests covering normal background pause, already-paused playback, PiP continuity, focus-granted resume, focus-denied retention, and no-op resume.
- Commits: `2afd3817`, `bfcca4e8`, `0be1464b`.
- Phase 3.9.11: delayed reconnect seek is stored as a Job, cancelled before a subsequent retry and before player teardown, and checks coroutine activity before native player access. Source commit: `a6f29680`.
- Phase 3.9.12: added pure audio-focus and noisy-output policies, eight JUnit regression tests, and integrated the decisions into the Android focus listener/headset receiver. Commits: `6ad9ffc2`, `dec43ce6`, `954944fd`.
- Phase 3.9.13: added `PlayerStatePolicy.kt` reducer and nine JUnit transition tests; integrated OPENING, PLAYING, PAUSED, BUFFERING, ENDED, ERROR, STOPPED, and RELEASED updates into `VideoPlayerScreen`. Retry and audio-focus denial now produce explicit state transitions. Commits: `52e8fd0f`, `a29ea053`, `61b538ef`, `71eef368`.
- Phase 3.9.14: added pure network callback guards and six JUnit tests; `VideoPlayerScreen` now invalidates callback updates before unregistering on disposal, unregisters only after successful registration, and uses validated-internet capability checks. Commits: `acbf08c6`, `41b762ca`, `ea162f1f`.
- CI for network callback integration and physical-device Wi-Fi/mobile handover validation are pending. This does not yet prove Android callback ordering or real network recovery behavior.

- Phase 3.9.15: added typed playback-error classification for local media failure, unavailable/unvalidated network, and validated-network stream failure. Automatic retry now depends on the classification and enforces a bounded attempt count; local media and unavailable network do not auto-retry. Added five JUnit tests. Commits: `1e08d3fe`, `9c6d7280`, `2cf11b4c`.
- CI and device validation for codec failures, unreachable servers, captive portals, and recovery remain pending.

- Phase 3.9.16: added a per-native-player-pair one-shot release gate using `AtomicBoolean.compareAndSet`; teardown now claims ownership before checkpoint/stop/detach/release actions, preventing duplicate cleanup execution for the same MediaPlayer/LibVLC pair. Added three JUnit tests for first claim, repeated claims, and already-claimed gates. Commits: `5c8eabcc`, `89e84e2e`, `b0394d5d`.
- CI and device validation for repeated navigation, rapid URI switching, configuration changes, PiP exit, and native allocation/release behavior remain pending.
- Phase 3.9.17: added retry-generation validation and six unit tests. Delayed reconnect requests are now rejected when the URI/state generation changes, media is local, validated network disappears, the error is cleared, playback resumes, or the native player has been released. Stop and teardown invalidate pending retries. Commits: `a33c3509`, `3b2dbc8e`, `10a8fcd4`.
- CI and physical-device validation for repeated failures, rapid URI switching, Stop during retry delay, and network handover remain pending.

- Phase 3.9.18: playback progress now uses a SHA-256 URI key instead of `String.hashCode()`. Existing `position_<hashCode>` values are read and migrated to the canonical key on resume; normal checkpoints write the canonical key and remove the legacy key. Added six JUnit tests for stable keys, distinct URIs, key shape, canonical precedence, migration fallback, and negative/missing values. Commits: `34263b5c`, `19c2875f`, `40e0a4ef`.
- CI and device validation for process death, force-stop/relaunch, URI permission expiry, and resume accuracy remain pending.

- Phase 3.9.19: external subtitle grants now use a SHA-256-derived media key, with legacy hashCode lookup and migration on successful restore. Replacing a subtitle releases the previous persisted grant only after the new subtitle was accepted and its read permission persisted; failed/non-persistable replacements retain the previous saved reference. Added five JUnit tests for replacement ownership. Commits: `d22ec0d9`, `a020aa02`, `03a555ac`, `4ee98a62`.
- CI and device validation for Storage Access Framework providers, process recreation, subtitle replacement, revoked grants, and LibVLC subtitle track behavior remain pending.

- Phase 3.9.20: per-video preference keys for playback speed, preferred subtitle language, aspect ratio, subtitle font size/color/background opacity, audio track, subtitle track, and subtitle delay now use SHA-256-derived keys. Added typed canonical-first readers and a one-time legacy `hashCode()` migration that preserves supported SharedPreferences value types and removes old keys after migration. Five key-policy regression tests were added. External subtitle URI keeps its separately audited migration path. Commits: `255f3361`, `44d69452`, `0cd1eb50`.
- CI and device validation for preference restoration, legacy migration, and settings isolation between media remain pending.

- Phase 3.9.21: periodic 2-second playback checkpoints now write only the SHA-256 resume-position key instead of rebuilding recent-history JSON and rewriting last-video metadata on every tick. Added a pure checkpoint cadence policy with four unit tests. Pause/stop/end/disposal paths continue using the full history record writer. Commits: `e9a2d650`, `447305fe`, `ca66765b`.
- CI and device validation for background transitions, process termination, checkpoint durability, and race ordering remain pending.

- Phase 3.9.22: audio and embedded subtitle restoration now share a tested track matcher. It normalizes case/whitespace and matches by track name first (to tolerate LibVLC track-ID changes), then supports legacy numeric IDs; preferred-language aliases are matched without selecting arbitrary tracks. Added seven unit tests. Commits: `985223c1`, `047e46aa`, `88c870ff`.
- CI and physical-device validation for real LibVLC track list timing, audio switching, subtitle switching, reconnect, and media recreation remain pending.

- Phase 3.9.23: added generation-aware callback acceptance and lifecycle recovery snapshots. LibVLC events queued by an older retry/media generation are ignored, and callbacks after native resource release are rejected. Background recovery resumes only if the snapshot was actively playing/buffering, the media generation still matches, audio focus is granted, and the app is not in PiP. Reconnect seek positions are clamped to valid media duration. Added seven unit tests. Commits: `009d4594`, `2002a10a`, `b03ef974`, `99025482`.
- CI and device validation for callback ordering, background/foreground transitions, PiP, audio focus, process recreation, and real streaming reconnect remain pending.

- Follow-up hardening: lifecycle observer now reads the latest Compose playback state and retry generation through `rememberUpdatedState`, avoiding stale values captured when the observer was first registered. Commit: `7776c6a3`.

- Phase 3.9.24: added deterministic newest-first recent-history merging (blank/duplicate removal and bounded 20-item list) and serialized position-only/full-record SharedPreferences edits through one process-wide monitor. This prevents concurrent read-modify-write history updates and interleaving between checkpoint and full-record preference edits within the app process. Added four pure unit tests. Commits: `c72050f4`, `4be3626d`, `ee689e1f`, `4ca11990`, `38447693`.
- CI for Phase 3.9.24 is running. This synchronization does not provide cross-process locking, synchronous disk durability, or protection against a stale position captured earlier but submitted later; those remain explicit validation/follow-up items. Device/process-death testing is pending.

- Phase 3.9.25: introduced per-URI monotonically increasing playback-position write tickets. Checkpoint sampling now issues its ticket before reading the LibVLC position; player-driven full-record saves do the same. Both position-only and full-record writers reject tickets superseded by a newer sample. Ticket issuance and commit checks share the persistence monitor so a newer sample cannot be issued in the middle of an older commit. Added four sequencer unit tests. Commits: `b366c49f`, `81cb38ca`, `6ad5576d`, `baa0c4ea`, `7e57f8c9`.
- Phase 3.9.25 CI is running. Phase 3.9.24: main integration and cleanup workflows passed; one intermediate refactor workflow failed at unit tests before the subsequent cleanup commit passed. Device and process-death validation remain pending.


## 2026-12-02 — Playback callback generation correction and launcher icon
- Investigated the user-reported local video startup timeout showing LibVLC `Opening (1)`, with a known duration and seekable source.
- Found a lifecycle hazard in the retry coordinator: its `LaunchedEffect` incremented the native-player callback generation whenever ordinary playback state changed. Since the listener is bound to that generation, state transitions could unnecessarily detach/re-attach the listener during Opening/Buffering/Playing.
- Corrected the coordinator so Compose effect cancellation handles ordinary state changes; the generation now changes only for explicit retry and native teardown paths.
- Added a glossy yellow/orange stacked-screen Play launcher icon in Android vector resources and wired it into the application manifest.
- CI is required to validate the icon resources and Kotlin change. Physical-device playback is still required; this source correction is not proof that the reported MP4 now plays.


## 2026-12-03 — Current repository continuation audit

- Current source head at audit start: `c273479163ce68086f35b90cefd74e242c0a54d0` (`fix: use lazy list items in video list layout`).
- The current library UI has two bottom-navigation destinations only: Videos and Pengaturan. Watch History is opened from the top-app-bar history action and is not a bottom-navigation tab.
- The old Favorites destination is no longer present in the current library screen. Watch History is backed by the existing playback-history preference store.
- The selected-folder visibility preference is applied to the video library and watch-history results. Hidden-folder videos are therefore excluded from those views while the folder remains available in Settings so it can be re-enabled.
- Grid/list layout is persisted. Folder browsing and video rows use the appropriate lazy-list item extension; the latest source correction aliases the LazyColumn `items` extension to avoid collision with LazyVerticalGrid's extension.
- The player currently opens provider-backed `content://` media through an AssetFileDescriptor and retains that descriptor for the native playback lifetime. The player surface is wrapped in `safeDrawingPadding()` outside its header/video/controls column to respect system bars outside fullscreen.
- Recent CI runs #353 (`8a8822c`) and #354 (`3878484`) completed successfully, including unit tests, debug APK assembly, and artifact upload. They do not validate the later HEAD `c273479`; its commit status had no checks at the time of this audit.
- User-reported playback failure remains the highest-priority unresolved issue. A green compile is not evidence that a local MediaStore video plays on the user's device. Do not mark playback or status-bar behavior fixed without device confirmation.
- Next gate: run unit tests and assemble a debug APK from the current HEAD, then perform a physical-device playback smoke test with a local MP4 selected from MediaStore. Capture the exact player error/native state if it still fails before changing LibVLC initialization again.


## 2026-12-03 — Build #355 failure diagnosis and correction check

- Workflow run #355 checked out source commit `151440ca44926e0a33176cdf325f3bdb94d4b0ea` and failed during Kotlin compilation, before unit tests could execute.
- Exact compiler diagnostics pointed to `VideoLibraryScreen.kt`: the list-layout branch inside `LazyColumn` called the `gridItems` extension. That produced unresolved lambda/type references and prevented Compose row content from compiling.
- The current `main` source was re-inspected at the time of this note: its `LazyColumn` list branch uses the `lazyItems` extension, while `gridItems` is used only inside `LazyVerticalGrid`. The faulty call from run #355 is not present in current `main`.
- This is a source-level correction check, not a successful build. Trigger a fresh CI run against current `main`; only after it passes may a debug APK be considered available. Physical-device playback validation remains outstanding.

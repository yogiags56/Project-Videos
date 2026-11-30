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
- No device/emulator test evidence yet.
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

## Phase 3.2 — Initial gesture controls
- Commit `c1036a25` adds double-tap ±10-second seek, horizontal drag seek, left-side vertical brightness, and right-side vertical media-volume adjustment.
- CI workflow [#46342200289](https://github.com/yogiags56/Project-Videos/actions/runs/46342200289) was triggered; result pending at documentation update.
- Device validation and gesture sensitivity tuning remain required.


## Phase 3.2 — Gesture controls CI passed
- Workflow [#46342200289](https://github.com/yogiags56/Project-Videos/actions/runs/46342200289), commit `c1036a25` — success.
- Workflow [#46342225973](https://github.com/yogiags56/Project-Videos/actions/runs/46342225973), commit `fee1b078` — success.
- Workflow [#46342239565](https://github.com/yogiags56/Project-Videos/actions/runs/46342239565), commit `cc768b13` — success.
- Gestures remain pending physical-device validation.

## Phase 3.3 — Advanced playback controls
- Commit `498a0bf8`: immersive fullscreen, aspect ratio selection, orientation selection, and PiP entry UI.
- Commit `28533d0a`: manifest PiP capability and configuration changes.
- Documentation commit `57ad6c60`.
- CI/device validation pending. PiP entry and lifecycle behavior have not yet been tested on device.


## Phase 3.3 — Advanced playback CI passed
- Workflow [#46342587166](https://github.com/yogiags56/Project-Videos/actions/runs/46342587166), commit `498a0bf8` — success.
- Workflow [#46342597524](https://github.com/yogiags56/Project-Videos/actions/runs/46342597524), commit `28533d0a` — success.
- Workflow [#46342613016](https://github.com/yogiags56/Project-Videos/actions/runs/46342613016), docs commit `57ad6c60` — success.
- Workflow [#46342623223](https://github.com/yogiags56/Project-Videos/actions/runs/46342623223), status commit `24518dd3` — success.
- Fullscreen, aspect ratio, orientation, and PiP code compiled and packaged in CI. Device/runtime validation remains outstanding.

## Phase 3.4 — Playback history and resume
- Commit `5ced7db6` adds app-private SharedPreferences persistence for playback position and last played video metadata.
- Saves playback progress periodically and when leaving the player.
- Restores position only when it is meaningfully away from the start/end of the media.
- Workflow [#46342897055](https://github.com/yogiags56/Project-Videos/actions/runs/46342897055) was queued at the time of writing; validation pending.
- Device testing is required, including force-stop/reopen and permission/access changes.


## Phase 3.4 — Playback History & Resume CI passed
- Workflow [#46342897055](https://github.com/yogiags56/Project-Videos/actions/runs/46342897055), feature commit `5ced7db6` — success.
- Workflow [#46342916553](https://github.com/yogiags56/Project-Videos/actions/runs/46342916553), docs commit `101f2f23` — success.
- Workflow [#46342930412](https://github.com/yogiags56/Project-Videos/actions/runs/46342930412), status commit `702fe853` — success.
- Runtime resume testing, especially after force-stop/process recreation, remains outstanding.

## Phase 3.5 — Subtitle customization
- Commit `f79feee2` adds subtitle text scaling and subtitle synchronization controls to the player.
- Scale range: 50%–200%.
- Delay range: -10,000 ms to +10,000 ms, in 250 ms increments, plus reset.
- Workflow [#46343200609](https://github.com/yogiags56/Project-Videos/actions/runs/46343200609) was still running at the time of this update.
- Documentation commit `537a2a7b`.


## Phase 3.5 — Subtitle API correction
- CI for the correction commit `c0ebeb9c` passed: workflow [#46343652247](https://github.com/yogiags56/Project-Videos/actions/runs/46343652247).
- Documentation commit `0c825ee0` also passed workflow [#46343670921](https://github.com/yogiags56/Project-Videos/actions/runs/46343670921).
- Unsupported subtitle text scaling UI was removed; subtitle delay remains. Text size customization is deferred until an API supported by the pinned LibVLC version is verified.

## Phase 3.6 — Initial player reliability
- Commit `621750ea` adds a loading indicator, bounded open timeout, and guarded media/view initialization with user-facing fallback error text.
- Workflow [#46343961462](https://github.com/yogiags56/Project-Videos/actions/runs/46343961462) was running at the time of this update.
- This does not yet subscribe to LibVLC native error events; codec-specific errors and physical-device playback still need validation.


## Phase 3.6.2 — Background lifecycle handling

- Commit `a50a3cbe` adds pause-and-resume behavior across app background/foreground transitions and saves playback progress on backgrounding.
- PiP mode is excluded from automatic pause handling.
- CI workflow [#46344621807](https://github.com/yogiags56/Project-Videos/actions/runs/46344621807) is pending.
- Device validation remains required.


## Phase 3.6.3 — Native LibVLC playback events

- Commit `9cc772ac` adds native LibVLC event handling for opening, buffering, playing, pause, end-of-stream, and encountered-error states.
- CI workflow [#46344950235](https://github.com/yogiags56/Project-Videos/actions/runs/46344950235) is pending.
- Previous background lifecycle commit `a50a3cbe` passed workflow [#46344621807](https://github.com/yogiags56/Project-Videos/actions/runs/46344621807).
- Device validation remains required.


## Phase 3.6.4 — Android audio focus management

- Commits `96afda3b` and `a39119df` implement Android audio focus request/abandon behavior, pause/resume on transient/permanent focus changes, ducking, and correct handling of denied startup focus.
- CI workflows [#46345342106](https://github.com/yogiags56/Project-Videos/actions/runs/46345342106) and [#46345359091](https://github.com/yogiags56/Project-Videos/actions/runs/46345359091) are pending.
- Native LibVLC event handling passed workflow [#46344950235](https://github.com/yogiags56/Project-Videos/actions/runs/46344950235).
- Physical-device audio interruption and headset tests remain outstanding.


## Phase 3.6.5 — Headset disconnect safety

- Commit `f48ab40b` adds handling for Android's `ACTION_AUDIO_BECOMING_NOISY`: pause playback, save progress, and do not auto-resume after audio output disconnects.
- CI workflow [#46345698487](https://github.com/yogiags56/Project-Videos/actions/runs/46345698487) is pending.
- Audio focus implementation and follow-up correction passed CI workflows [#46345342106](https://github.com/yogiags56/Project-Videos/actions/runs/46345342106) and [#46345359091](https://github.com/yogiags56/Project-Videos/actions/runs/46345359091).
- Wired/Bluetooth device validation remains outstanding.


## Phase 3.6.6 — Playback recovery and continue watching

- Commit `33eefe02` persists last-video URI/title and playback position on player disposal; its CI workflow [#46346086070](https://github.com/yogiags56/Project-Videos/actions/runs/46346086070) passed.
- Commit `0fc86e5e` adds a Continue Watching card to the Video Library for the last-played item still present in MediaStore.
- CI workflow [#46346261096](https://github.com/yogiags56/Project-Videos/actions/runs/46346261096) is pending.
- Existing periodic position saves and restore-on-open logic remain in place. Force-stop/relaunch and process-death recovery require device validation.


## Phase 3.6.7 — Recent playback history and cleanup

- Commit `382a573b` adds a bounded, ordered recent-video URI history (up to 20 entries) to app-private SharedPreferences while retaining per-video resume positions and last-played metadata.
- Commit `b0caf307` adds a horizontally browsable "Baru ditonton" row to the Video Library and a "Hapus riwayat" action that clears recent entries and their saved positions.
- Recent history is resolved against the current MediaStore video index; removed or inaccessible items are omitted from the visible list.
- CI workflows [#46346781071](https://github.com/yogiags56/Project-Videos/actions/runs/46346781071) and [#46346813451](https://github.com/yogiags56/Project-Videos/actions/runs/46346813451) were running when this entry was written.
- Force-stop/relaunch, process recreation, deleted-file handling, and storage permission revocation still require on-device validation.


## Phase 3.6.8 — Recovery edge cases and history state

- Commit `35118471` resets the stored resume position when LibVLC reports EndReached, and prevents a nearly completed video from reopening at its final seconds.
- Commit `9b30c834` makes the recent-history UI refresh from an explicit revision state and clears history plus per-item resume positions in one preference edit.
- Recent history remains backed by app-private SharedPreferences, so entries survive ordinary process recreation; only URIs still present in the current MediaStore index are shown.
- CI workflows [#46347418145](https://github.com/yogiags56/Project-Videos/actions/runs/46347418145) and [#46347422939](https://github.com/yogiags56/Project-Videos/actions/runs/46347422939) were pending when this note was added.
- Android force-stop/process-kill, permission revocation, and missing-file behavior still require device validation. A process killed without a final lifecycle callback relies on the periodic five-second save.


## Phase 3.6.9 — Invalid media URI validation

- Commit `55a0f6a3` validates the media source before attaching it to LibVLC.
- Content URIs are probed through ContentResolver and report a permission-specific message for SecurityException; file URIs are checked for existence and readability; HTTP(S) sources remain eligible for network playback; unsupported or empty schemes receive a clear error.
- The player does not attempt VLC initialization when a local source is already inaccessible, reducing avoidable native-player errors.
- CI workflow [#46347670182](https://github.com/yogiags56/Project-Videos/actions/runs/46347670182) was running when this note was added.
- Process recovery remains backed by the existing five-second playback-position persistence. Force-stop, process recreation, deleted/moved files, revoked URI permission, and network-source failure still require device validation.


## Phase 3.6.10 — Process death recovery checkpoints

- Commit `cb2ceb14` strengthens playback persistence for process recreation: checkpoints are saved on Activity `ON_PAUSE`, every two seconds during active playback, when the user pauses, after seeking, on background stop, and when the player is disposed.
- The existing app-private SharedPreferences record remains the recovery source, and the library's Continue Watching entry can reopen the last indexed video at its saved position.
- CI workflow [#46348002530](https://github.com/yogiags56/Project-Videos/actions/runs/46348002530) was running when this note was added.
- This reduces the potential progress-loss window but does not guarantee a final callback when Android force-stops or kills the process. Validate by backgrounding under memory pressure, force-stop/relaunch, and reopening the same video on a physical device.


## Phase 3.7.1 — Per-video subtitle synchronization

- Commit `f1f2622b` stores subtitle delay independently for each video URI in app-private playback preferences.
- Subtitle delay is restored after the VLC media duration becomes available, then applied through LibVLC's subtitle delay API.
- Delay adjustments remain bounded between -10,000 ms and +10,000 ms in 250 ms steps; reset is persisted as zero.
- CI workflow [#46348676323](https://github.com/yogiags56/Project-Videos/actions/runs/46348676323) was running when this note was added.
- Validate with external SRT and embedded subtitle tracks on a device; confirm delay persists after leaving and reopening the same video, and remains independent between two videos.


## Phase 3.7.2 — Persistent subtitle appearance controls

- Commit `2b924512` adds per-video subtitle appearance preferences: font size (16–48), text color presets, and background opacity (0–255).
- VLC media options are applied when the media is loaded; the settings screen notes that appearance changes take effect after reloading the video.
- Commit `f92ad868` corrects the yellow and cyan RGB preset mapping.
- Preferences are stored in app-private SharedPreferences using a per-video key. The existing subtitle delay preference remains independent.
- CI workflow [#46349017161](https://github.com/yogiags56/Project-Videos/actions/runs/46349017161) was running when this note was added.
- Verify option support and visual output with embedded and external subtitle files on supported Android devices. Subtitle position customization is not implemented in this increment.


## Phase 3.7.3 — Persist embedded subtitle selection

- Commit `47d5dbdc` remembers the selected embedded subtitle track per video URI, including an explicit disabled-subtitle choice.
- When VLC exposes subtitle tracks, the player attempts to restore the saved selection by track name. If a matching track is unavailable, the player leaves VLC's default selection unchanged.
- Earlier subtitle appearance work is committed at `2b924512`, with RGB preset correction at `f92ad868`; associated CI workflows passed: [#46349017161](https://github.com/yogiags56/Project-Videos/actions/runs/46349017161), [#46349045454](https://github.com/yogiags56/Project-Videos/actions/runs/46349045454).
- Validate track naming consistency, external subtitle behavior, and settings persistence on device; CI does not validate VLC rendering.


## Phase 3.7.4 — External subtitle URI persistence

- Commit `db38d101` adds per-video external subtitle URI persistence and attempts to reattach the selected subtitle when the same video is reopened.
- Commit `80539b46` hardens the permission flow: an external subtitle URI is persisted only when the document provider grants persistable read access and LibVLC accepts the subtitle. Temporary-only access is reported without saving a broken recovery reference.
- The subtitle menu reports whether the external subtitle loaded and whether it can be remembered across sessions.
- Embedded subtitle selection and subtitle appearance preferences remain stored separately per video.
- Device validation is still required for SRT/ASS/SSA/VTT providers, process recreation, revoked permissions, and LibVLC subtitle loading behavior. CI verifies compilation, not actual subtitle rendering.


## Phase 3.7.5 — Per-video subtitle language preference

- Commit `5330d056` adds a per-video subtitle language preference: Automatic, Indonesian, English, Japanese, and Arabic.
- When VLC exposes embedded subtitle track names, the player matches common language aliases and selects a matching track. A previously saved explicit track selection takes precedence; an explicitly disabled subtitle remains disabled.
- Choosing a language preference is saved per video. If no matching track is exposed, the player leaves the current/default selection unchanged rather than selecting an unrelated track.
- CI workflow [#46350099019](https://github.com/yogiags56/Project-Videos/actions/runs/46350099019) was running when this note was added.
- Track-name metadata and language aliases vary by media/container. Validate on real files with language metadata and test external subtitle files separately; this selection currently relies on VLC's exposed track names and does not parse subtitle file contents.


## Phase 3.7.5 — Subtitle language preference build fix

- The initial language-preference commit `5330d056` failed Kotlin compilation because `playbackPrefs` was referenced before its declaration in Compose state initialization.
- Commit `189d599d` moves the SharedPreferences declaration before all subtitle preference state that reads it. No feature behavior or saved preference keys were intentionally changed.
- Validation workflow: [#46350988674](https://github.com/yogiags56/Project-Videos/actions/runs/46350988674).


## Phase 3.7.6 — External subtitle document picker compatibility

- Commit `107cf9e6` expands the Android OpenDocument MIME filter to include SubRip, ASS, SSA, WebVTT, plain-text, wildcard text, and generic binary providers.
- This improves file discoverability in Storage Access Framework providers; it does not itself guarantee that every selected format is supported by the bundled LibVLC build.
- The Kotlin build after the declaration-order fix `189d599d` completed successfully: [workflow #46350988674](https://github.com/yogiags56/Project-Videos/actions/runs/46350988674).
- Validate SRT/ASS/SSA/VTT decoding and subtitle rendering on device. The latest MIME-filter commit requires its own CI confirmation.


## Phase 3.7.7 — External subtitle recovery and permission cleanup

- Commit `39abd021` adds cleanup for external subtitle document permissions and stale per-video URI references.
- If LibVLC rejects a newly selected subtitle, any persistable read permission granted for that document is released instead of being leaked.
- If a saved subtitle URI cannot be reattached, the stale preference is removed, its persisted read permission is released where present, and the player asks the user to select the subtitle again.
- The subtitle menu now offers an explicit action to remove a saved external subtitle reference and release its permission.
- The MIME filter support from `107cf9e6` passed CI: [workflow #46351360505](https://github.com/yogiags56/Project-Videos/actions/runs/46351360505).
- The permission-cleanup commit still requires CI and on-device validation, including provider revocation and process recreation.


## Phase 3.8.1 — HTTP(S) stream foundation

- Commit `af45f631` adds HTTP(S) URL validation: a host is required and URLs containing embedded user-info credentials are rejected with a clear message.
- HTTP(S) media receives explicit LibVLC network/live caching options (1500 ms network, 3000 ms live) to reduce startup instability on variable connections.
- LibVLC playback errors now report a network-specific message for HTTP(S) streams rather than a generic local-file/codec error.
- This is the initial stream foundation, not full adaptive streaming or automatic reconnection. Verify HTTPS/HTTP sources, redirects, authentication-free URLs, buffering behavior, and live streams on devices.
- Latest commit requires CI confirmation.


## Phase 3.8.2 — Buffering progress feedback

- Commit `73d9d8b8` consumes LibVLC's Buffering event percentage and displays a user-facing progress label while a stream buffers.
- The player distinguishes initial HTTP(S) connection ("Menghubungkan ke streaming…"), local video opening, and active buffering percentage.
- Buffer state resets on playback, pause, end-of-stream, and playback error events.
- The HTTP(S) foundation from `af45f631` passed CI: [workflow #46351983833](https://github.com/yogiags56/Project-Videos/actions/runs/46351983833). Documentation workflows for that milestone also passed.
- The buffering UI commit still needs its own CI result and device tests on slow networks and live streams.


## Phase 3.8.3 — Network availability awareness

- Commit `89e406b8` adds a ConnectivityManager default-network callback for HTTP(S) playback sessions.
- The player checks for INTERNET and VALIDATED capabilities and shows a non-blocking connection-lost banner while the stream screen is open.
- The callback is unregistered when the player screen leaves composition. Local-file playback does not register the network monitor.
- This detects system network availability only; it does not prove the remote media host is reachable and does not automatically reconnect or resume playback.
- Validate on device by toggling Wi-Fi/mobile data and testing captive portals, network handover, and server-side outages. CI for this commit is pending.


## Phase 3.8.4 — Manual network retry and position recovery

- Commit `9a697d6f` adds a manual retry action for HTTP(S) playback errors.
- Retry checks that Android currently reports validated internet, recreates the LibVLC media instance with network/live caching options, requests audio focus, and attempts to restore the previous position for finite-duration media.
- Retry is user-triggered; no background retry loop is started. Position restoration is best-effort and depends on the stream exposing a seekable duration.
- Live streams without a meaningful duration restart from their available live position. Server reachability, authentication, expiring URLs, and device-level playback behavior still require real-device tests.
- CI for this commit is pending.


## Phase 3.8.5 — Bounded automatic reconnect

- Commit `320e1a9c` adds a bounded automatic retry path for HTTP(S) playback errors.
- When LibVLC reports a network-stream playback error and Android reports validated internet, the player waits briefly and attempts recovery up to two times.
- Successful playback resets the automatic retry counter. The manual retry action resets the counter so the user can explicitly try again after the automatic attempts are exhausted.
- This is bounded recovery, not a guarantee of server reachability. URL expiry, authentication, non-seekable/live streams, and transient server errors still need device testing.
- Manual retry build passed: [workflow #46353165913](https://github.com/yogiags56/Project-Videos/actions/runs/46353165913). Automatic reconnect commit CI is pending.


## Phase 3.8.5 follow-up — Stable playback retry budget

- Follow-up commit `e56dc788` hardens the bounded reconnect counter: a LibVLC Playing event no longer resets the retry budget immediately.
- The counter now resets only after playback remains active for 15 seconds, preventing rapid error/Playing flapping from repeatedly restoring the two-attempt budget and creating an effectively unbounded loop.
- The automatic reconnect implementation passed CI at [workflow #46354506301](https://github.com/yogiags56/Project-Videos/actions/runs/46354506301). The follow-up fix requires its own CI confirmation.


## Phase 3.8.5 verification update and next validation gate

- Verification refresh (2026-11-30): the bounded reconnect feature commit `320e1a9c`, retry-budget hardening commit `e56dc788`, and their documentation workflows all completed successfully. In particular, workflow [#46355223672](https://github.com/yogiags56/Project-Videos/actions/runs/46355223672) passed for the stability fix.
- The current confirmed CI state is green for the latest code and documentation changes in this milestone. CI confirms compilation/workflow success only; it does not establish successful playback against real streaming servers or device/network handover behavior.
- Before declaring Phase 3.8 complete, validate: direct HTTP MP4, HTTPS MP4, HLS VOD, HLS live, server outage, Wi-Fi/mobile handover, captive portal, and retry exhaustion/manual retry.
- For finite seekable media, confirm the resume position is restored after retry. For live/non-seekable media, confirm retry does not force a stale seek position.
- Phase 3.8.6 is focused on live/HLS behavior and Phase 3.8.7 is the device/network validation gate. Do not mark either complete based on CI alone.


## Phase 3.8.6 — HLS caching and seek-safe recovery foundation

- Commit `28efe38f` detects URL paths ending in `.m3u8` (case-insensitive, query suffix excluded) and applies a more conservative HLS-oriented cache configuration: 3000 ms network caching and 5000 ms live caching. Other HTTP(S) sources retain 1500/3000 ms.
- Retry position restoration now checks LibVLC `isSeekable` before capturing or restoring a timestamp. Non-seekable/live streams restart without forcing an old finite-media position.
- This is a URL-extension heuristic, not a complete HLS manifest/protocol detector. HLS served from extensionless URLs and redirects still need validation; caching values require device testing and may need tuning.
- CI for this implementation is pending. No claim of HLS VOD/live playback validation is made yet.


## Phase 3.8.6 follow-up — Restore subtitle state after retry

- Follow-up commit `b2a5b1e2` resets the per-media subtitle/audio track restoration guards before recreating LibVLC media during a network retry.
- This allows the existing playback-state polling to rediscover tracks and reapply saved subtitle selection, external subtitle URI, and subtitle delay after reconnect.
- The HLS foundation commit `28efe38f` passed CI: [workflow #46356743903](https://github.com/yogiags56/Project-Videos/actions/runs/46356743903). The follow-up recovery fix requires its own CI run and real-device validation.


## Phase 3.9.1 — Persist selected audio track

- Commit `9d52204e` stores the user's selected audio track by track name (with track ID as fallback) per video URI and reapplies it when tracks become available.
- The audio-track restoration guard is reset whenever retry rebuilds the LibVLC media instance, alongside subtitle restoration state.
- This improves continuity across reconnects and reopening the same video. Track names/IDs can vary across different encodes or stream variants, so restoration is best-effort and requires device validation.
- CI for this commit is pending.


## Phase 3.9.2 — Per-video playback preferences

- Commit `1acad4fc` persists playback speed (0.5x–2.0x) and aspect-ratio preference per video URI using SharedPreferences.
- Preferences are loaded when the player opens and playback speed is reapplied once media tracks/duration become available. Retry resets the speed-restoration guard so the rate is reapplied to recreated media.
- Aspect ratio supports the existing Auto option (stored as no forced ratio) and the explicit presets already exposed in the player.
- CI is pending. Real-device verification is still required for codec/stream combinations and whether the selected aspect preference is applied consistently to the rendered video surface.


## Build correction — Playback preferences initialization order

- CI for `1acad4fc` exposed a Kotlin compile error: `playbackPrefs` was referenced before its declaration in `VideoPlayerScreen.kt`.
- Commit `df033af9` moves the SharedPreferences declaration above the state initializers that read it. No playback behavior or persisted key format is changed.
- Rebuild is required before treating Phase 3.9.2 as CI-passed. See prior failed build: [workflow #46358178850](https://github.com/yogiags56/Project-Videos/actions/runs/46358178850).


## Phase 3.9.3 — Seek-safe playback position recovery

- Commit `9165825a` gates saved-position restoration on LibVLC `player.isSeekable`.
- Non-seekable/live media now starts with UI position zero and does not receive a stale VOD timestamp. Seekable media retains the existing resume and near-end replay behavior.
- The prior SharedPreferences declaration-order correction `df033af9` passed its Android build workflow: [#46365970767](https://github.com/yogiags56/Project-Videos/actions/runs/46365970767).
- CI for this seek-safety change is pending. Device tests are still required for live HLS, VOD resume, process death, and playback lifecycle/resource release.


## Phase 3.9.4 — Live-stream position and seek safety

- Commit `57c426ea` centralizes safe resume-position capture: non-seekable media records position zero rather than a stale live timestamp.
- The seek bar is disabled unless LibVLC reports the media as seekable; double-tap seeking and horizontal seek gestures are guarded the same way.
- Background, headset-disconnect, periodic checkpoint, pause, and player-disposal checkpoints use the safe position helper.
- This reduces invalid live-stream seeking. It does not prove the full lifecycle is leak-free; CI and device testing remain required.


## Phase 3.9.5 — Consistent seek-safe checkpoints

- Commit `05e5e38d` replaces the remaining direct position writes in reconnect capture, seek-bar completion, and manual pause with `MediaPlayer.safeResumePosition()`.
- The helper returns zero for non-seekable media, keeping the playback-history value consistent across pause, periodic save, lifecycle, headset, reconnect, and disposal paths.
- CI is pending. This change is a targeted checkpoint consistency fix, not a completed resource-leak or device stress audit.


## Phase 3.9.6 — Defensive resource cleanup

- Commit `b69c3e15` makes `safeResumePosition()` defensive: if LibVLC position/seekability access fails during teardown, it safely returns zero instead of throwing.
- Audio-focus abandonment is wrapped so cleanup continues even if the platform rejects or races the focus-release call; the local resume-after-focus flag is always cleared.
- This hardens two teardown paths. It is not a substitute for device-level leak, rotation, background, and repeated-open/close tests.
- CI for this commit is pending.


## Phase 3.9.7 — Automated playback position policy tests

- Extracted the seekability/position normalization rule into `PlaybackPositionPolicy.kt` so it can be tested without constructing LibVLC.
- Added five JUnit tests for seekable positive positions, negative clamping, non-seekable/live streams, and zero position.
- Added JUnit 4.13.2 and made the Android CI workflow run `:app:testDebugUnitTest` before assembling the debug APK.
- Source/test commits: `d55e9df5`, `bf3f3570`; integration commits: `89b63a76`, `3728dfb6`, `14841f4d`.
- CI is pending; this is automated unit coverage for the position policy, not device-level VLC stress testing.

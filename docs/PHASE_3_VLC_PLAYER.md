# Phase 3 — LibVLC Video Player

## Initial integration committed
- Added a dedicated Compose player screen backed by `org.videolan.android:libvlc-all:3.7.8`.
- Connected video-card tap to open the player with the selected MediaStore content URI.
- Added VLCVideoLayout surface attachment and playback resource cleanup.
- Added seek slider, elapsed/total time, and play/pause control.
- Added playback speed selection: 0.5x, 0.75x, 1.0x, 1.25x, 1.5x, and 2.0x.
- Added external subtitle document picker and LibVLC subtitle slave attachment.
- Player is video-only; no music library or music navigation is introduced.

## Not yet complete
- Embedded audio-track and subtitle-track selection menus.
- Subtitle styling, delay adjustment, and format compatibility tests.
- Brightness/volume/seeking gestures.
- Aspect ratio, rotation, immersive fullscreen, and Picture-in-Picture.
- Playback resume/history and robust error/loading states.
- Physical-device playback tests across codecs, containers, and Android versions.

## Validation
- Source commits: `9d2012a7`, `14448431`, `259e4214`, `990c3177`.
- CI compilation is pending for this first player integration.
- A successful APK build does not establish successful playback; physical-device tests are required.


## Phase 3.1 — Embedded track selection
- Added an audio-track menu populated from LibVLC `audioTracks`.
- Added an embedded subtitle-track menu populated from LibVLC `spuTracks`.
- Added explicit subtitle disable action via `setSpuTrack(-1)`.
- Kept external subtitle file picker in the same subtitle menu.
- CI validation pending; track enumeration and switching require playback-device tests on files containing multiple tracks.


## Phase 3.2 — Gesture controls (initial implementation)
- Added double-tap seeking: left half rewinds 10 seconds; right half advances 10 seconds.
- Added horizontal drag seeking with an on-screen position indicator.
- Added vertical drag brightness adjustment on the left half of the video surface.
- Added vertical drag system media-volume adjustment on the right half.
- Brightness adjustment is scoped to the current Activity window; system volume is changed through Android AudioManager.
- Source commit: `c1036a25`.
- CI and physical-device validation pending. Gesture arbitration, sensitivity, and overlay behavior must be tested on device before this milestone is considered complete.


## Phase 3.3 — Advanced playback controls (initial implementation)
- Added immersive fullscreen mode using AndroidX WindowInsetsControllerCompat; controls are hidden while fullscreen.
- Added selectable display aspect ratios: automatic, 16:9, 4:3, 1:1, 21:9, and 9:16.
- Added orientation choices: sensor/default, portrait, landscape, and full sensor.
- Added Android Picture-in-Picture entry on API 26+ with a 16:9 PiP aspect ratio.
- Declared `supportsPictureInPicture` and relevant configuration changes on MainActivity.
- Source commits: `498a0bf8` (player controls), `28533d0a` (manifest).
- CI and device validation pending. PiP behavior, rotation lifecycle, and video surface resizing must be checked on physical Android devices.


## Phase 3.3 — Advanced playback controls CI passed
- Workflow [#46342587166](https://github.com/yogiags56/Project-Videos/actions/runs/46342587166), commit `498a0bf8` — success.
- Workflow [#46342597524](https://github.com/yogiags56/Project-Videos/actions/runs/46342597524), commit `28533d0a` — success.
- Workflow [#46342613016](https://github.com/yogiags56/Project-Videos/actions/runs/46342613016), documentation commit `57ad6c60` — success.
- Workflow [#46342623223](https://github.com/yogiags56/Project-Videos/actions/runs/46342623223), status update `24518dd3` — success.
- These results confirm source compilation/packaging in CI, not device-level PiP, orientation, or fullscreen behavior.

## Phase 3.4 — Playback history and resume
- Commit `5ced7db6` persists each video's last playback position and most recently played video metadata in app-private SharedPreferences.
- Position is periodically saved during playback and saved again when the player is disposed.
- Resume is skipped near the beginning or end of a video to avoid surprising restarts/completion behavior.
- CI workflow [#46342897055](https://github.com/yogiags56/Project-Videos/actions/runs/46342897055) was queued at the time of this update.
- Resume behavior and process-death recovery still require device testing.


## Phase 3.5 — Subtitle customization
- Added an in-player subtitle settings dialog.
- Added subtitle text scale control (50%–200%) using LibVLC's subtitle text scaling API.
- Added subtitle synchronization adjustment in 250 ms steps, bounded from -10,000 ms to +10,000 ms.
- Added one-tap synchronization reset.
- Delay is passed to LibVLC in microseconds, matching its API unit.
- Source commit: `f79feee2`.
- CI workflow [#46343200609](https://github.com/yogiags56/Project-Videos/actions/runs/46343200609) was in progress at documentation time.
- Subtitle appearance and timing must still be verified with real subtitle files on physical devices.


## Phase 3.5 — CI failure investigation and correction
- The initial subtitle customization commit `f79feee2` failed compilation because LibVLC 3.7.8 does not expose `MediaPlayer.setSpuTextScale`.
- Removed the unsupported text-scale call and UI control in commit `c0ebeb9c`.
- Subtitle synchronization remains implemented with `setSpuDelay` (microseconds).
- Subtitle text size is deferred until a verified LibVLC API or supported subtitle-rendering approach is selected.
- Rebuild after correction is required before Phase 3.5 can be considered build-green.


## Phase 3.6 — Initial player reliability work
- Added a visible opening indicator while the player is waiting for media readiness.
- Added a bounded opening timeout with a user-facing fallback message if media does not become ready.
- Wrapped initial VLC view/media setup in guarded error handling and ensure the temporary Media object is released.
- Source commit: `621750ea`.
- CI workflow [#46343961462](https://github.com/yogiags56/Project-Videos/actions/runs/46343961462) was running when this note was written.
- This is an initial UI-level fallback, not a complete LibVLC error-event integration. Codec-specific errors and device playback still need testing.


## Phase 3.6.1 — Player readiness polling correction
- Initial reliability commit `621750ea` passed CI (workflow [#46343961462](https://github.com/yogiags56/Project-Videos/actions/runs/46343961462)).
- Follow-up review found the polling loop slept for five seconds, so a 40-iteration open timeout could take roughly 200 seconds instead of the intended ~10 seconds.
- Commit `7208cadb` changes readiness polling to 250 ms and throttles SharedPreferences progress writes independently to once every five seconds using monotonic elapsed realtime.
- CI workflow [#46344286566](https://github.com/yogiags56/Project-Videos/actions/runs/46344286566) is pending.
- Native LibVLC error-event handling, buffering-specific states, and device playback tests remain future work.


## Phase 3.6.2 — Background lifecycle handling

- Commit `a50a3cbe` adds a LifecycleEventObserver to the player screen.
- On app background (ON_STOP), playback position and last-video metadata are saved; active playback is paused to avoid unintended background playback.
- On return (ON_START), playback resumes only if it had been playing before backgrounding.
- When Android PiP is active, the observer avoids pausing playback.
- CI workflow [#46344621807](https://github.com/yogiags56/Project-Videos/actions/runs/46344621807) was queued at documentation time.
- Physical-device tests are required for Home/Recents, screen lock, PiP entry/exit, and process recreation.


## Phase 3.6.3 — Native LibVLC playback events

- Commit `9cc772ac` subscribes to `MediaPlayer.EventListener`.
- UI state now reacts to native Opening, Buffering, Playing, Paused, EndReached, and EncounteredError events.
- Buffering and opening indicators are driven by LibVLC events; codec/media failures receive a specific user-facing message.
- CI workflow [#46344950235](https://github.com/yogiags56/Project-Videos/actions/runs/46344950235) was queued at documentation time.
- Verify listener API compatibility against the pinned LibVLC 3.7.8 artifact in CI, then test local files, network streams, corrupt media, and PiP on device.


## Phase 3.6.4 — Android audio focus management

- Commit `96afda3b` adds Android audio focus requests for video playback using movie/media audio attributes.
- Permanent focus loss pauses playback; transient focus loss pauses and resumes only when playback was active before interruption; transient ducking reduces LibVLC output volume; focus gain restores volume.
- Audio focus is requested before initial playback and explicit play/resume actions, and abandoned when the player screen is disposed.
- Commit `a39119df` fixes the startup denial branch so a denied focus request is not overwritten by the loading state.
- CI workflows [#46345342106](https://github.com/yogiags56/Project-Videos/actions/runs/46345342106) and [#46345359091](https://github.com/yogiags56/Project-Videos/actions/runs/46345359091) were in progress at documentation time.
- Device tests still required: incoming call, notification/navigation prompts, competing music app, ducking, wired/Bluetooth headset disconnect, and return to playback.


## Phase 3.6.5 — Headset disconnect safety

- Commit `f48ab40b` registers a scoped receiver for `AudioManager.ACTION_AUDIO_BECOMING_NOISY`.
- When Android reports that the audio route is becoming noisy (for example, wired headset unplug or Bluetooth audio disconnect), playback pauses and the current position plus last-video metadata are persisted.
- Playback is deliberately not resumed automatically after a headset disconnect, preventing unexpected audio from the phone speaker.
- CI workflow [#46345698487](https://github.com/yogiags56/Project-Videos/actions/runs/46345698487) was running when this note was added.
- Physical-device tests are required for wired headsets, Bluetooth A2DP disconnect, Bluetooth reconnect, and false-positive behavior.


## Phase 3.6.6 — Playback recovery and continue watching

- Commit `33eefe02` ensures the player persists the current position and last-video URI/title when the player screen is disposed, including a zero position so stale resume data is cleared.
- Commit `0fc86e5e` adds a Continue Watching card to the Video Library when the last-played MediaStore item is still present in the indexed library.
- The card reopens the selected video; existing player resume logic restores the saved position when media duration becomes available.
- CI workflow [#46346086070](https://github.com/yogiags56/Project-Videos/actions/runs/46346086070) passed for the player persistence change.
- CI workflow [#46346261096](https://github.com/yogiags56/Project-Videos/actions/runs/46346261096) was running after the library card change.
- Recovery across process death is supported by app-private SharedPreferences persistence in principle, but must be verified by force-stop/relaunch and process recreation on a real device. If the content URI permission is revoked or the file disappears, the library card is intentionally not shown.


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

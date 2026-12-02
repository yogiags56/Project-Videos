# Phase 3.9.8 — Playback lifecycle and resource audit

Status: source-level lifecycle corrections committed; CI and device execution are pending.

## Goal

Establish explicit ownership and teardown expectations for LibVLC resources and Android audio focus before adding more playback features. This document is a test plan, not evidence that the current implementation is leak-free.

## Resource ownership checklist

Review the player implementation and record the exact owner and release point for each resource:

- LibVLC engine instance.
- MediaPlayer instance.
- Per-open Media instance.
- VLCVideoLayout / native video surface attachment.
- LibVLC event listener or callback registration.
- Android audio-focus request/listener.
- Audio becoming-noisy receiver.
- ConnectivityManager network callback.
- Lifecycle observer and coroutine/ticker jobs used for progress checkpoints.
- Persisted external subtitle URI permissions (these are app-managed permissions, not LibVLC objects).

For every item, verify that acquisition and release are paired, release is idempotent, callbacks cannot update disposed UI state, and one failed release does not prevent the remaining cleanup.

## Required lifecycle scenarios

| ID | Scenario | Expected result |
|---|---|---|
| L-01 | Open a local video, then leave the player | Playback stops; media/player/engine and listeners are released in documented ownership order |
| L-02 | Open and close the same video repeatedly (at least 20 cycles) | No crash, stale audio, growing native resource count, or callbacks into a disposed screen |
| L-03 | Background and foreground during playback | Playback follows the existing background policy; no duplicate observers or checkpoint loops |
| L-04 | Rotate/change configuration during playback | No duplicate player, leaked surface, or orphaned playback session |
| L-05 | Enter and leave Picture-in-Picture | Player remains alive only while the playback session is legitimately active; cleanup occurs on final exit |
| L-06 | Trigger audio-focus loss/gain and disconnect wired/Bluetooth output | Pause/resume behavior follows policy; focus and receiver are released at session end |
| L-07 | Toggle network while an HTTP(S) stream is open | Network callback is registered once and unregistered on exit; no stale retry job |
| L-08 | Force-stop/process death, then relaunch | Last safe checkpoint is restored for seekable media; live/non-seekable media does not inherit a stale VOD position |
| L-09 | Cause an exception during one cleanup operation | Remaining cleanup steps still execute; repeated cleanup is safe |

## Automated test boundaries

Unit tests should cover pure policies without constructing LibVLC:

- Safe resume-position normalization for seekable and non-seekable media.
- Retry budget and reset timing.
- Whether a playback checkpoint should be written for each lifecycle event.
- Idempotent cleanup coordination, if extracted into a pure coordinator.

Do not attempt to claim native resource release is proven by a pure JVM unit test. Native lifecycle behavior requires instrumentation or physical-device testing.

## Device test evidence to record

For each scenario record: device model, Android version, app commit SHA, media type, exact steps, expected/actual result, logcat excerpt, and pass/fail. Include local MP4, a seekable network VOD, and a non-seekable live stream where available.

Useful diagnostics include repeated open/close cycles, Android Studio Memory Profiler, logcat for VLC/native errors, and confirmation that audio/network/lifecycle callbacks stop after leaving the player.

## Exit criteria

Phase 3.9.8 is complete only when:

1. Source review identifies a single, documented owner for each native resource and callback.
2. Teardown ordering and idempotency are verified in code.
3. Automated tests cover extracted pure lifecycle/cleanup policies.
4. L-01 through L-09 have recorded device or instrumentation results; any unavailable scenario is explicitly marked blocked, not passed.

## Current limitation

The latest repository status documents defensive position reads and guarded audio-focus abandonment, but the full player source was not available to this audit pass. No implementation change or device test result is claimed here.

## Source review — 2026-11-30

Reviewed `app/src/main/java/com/meongdev/videos/ui/VideoPlayerScreen.kt` at commit `2055beb5`.

Implemented source-level corrections:

- Bind `LibVLC` and `MediaPlayer` creation to `uriText` as well as the application context. When the same composable is reused for a different media URI, Compose now disposes the previous native player pair and creates a new pair instead of retaining a player that the prior URI's cleanup has released.
- Isolate persisted checkpoint capture, orientation reset, event-listener removal, stop, view detachment, player release, and LibVLC release with `runCatching` so an exception in one teardown operation does not skip subsequent cleanup operations.
- Keep teardown order explicit: checkpoint, abandon audio focus, stop playback, restore orientation, detach video views, release MediaPlayer, release LibVLC.
- Existing receiver, network callback, lifecycle observer, and event-listener registrations each have corresponding disposal paths; native behavior still needs device validation.

Commits: `de833265` (URI-bound native ownership), `2055beb5` (failure-isolated teardown).

## Validation status

The source changes are committed. CI status has not yet been confirmed for these commits. No emulator or physical-device lifecycle scenario has been executed in this pass. In particular, repeated open/close, configuration changes, PiP transitions, and native memory/resource behavior remain unverified.

## Phase 3.9.9 — automated cleanup policy regression

Extracted `runCleanupActions` into the pure Kotlin policy file and wired the native player teardown to use it. Added JUnit coverage for continuation after a thrown cleanup action, deterministic order, and empty action lists. This tests orchestration behavior only; it does not prove that Android/LibVLC native resources are leak-free.

Commits: `c67eef26`, `ba4916ea`, `d2fb5245`.

## Phase 3.9.10 — background playback lifecycle policy

Added pure lifecycle decisions for ON_STOP and ON_START. Normal backgrounding pauses only active playback and records a resume request; PiP playback is not paused. On foreground return, resume intent is cleared only after audio focus is granted and playback is allowed to resume. If focus is denied, the resume request remains pending. Six JUnit tests cover these decision branches.

Source/test commits: `2afd3817`, `bfcca4e8`, `0be1464b`.

## Phase 3.9.11 — reconnect seek coroutine cancellation

The delayed resume-position seek started after a successful streaming retry is now retained as a Job tied to the current `uriText`. Starting another retry cancels and clears the previous seek job before touching the player. Player disposal cancels the pending seek job before checkpointing and releasing native resources. The coroutine also checks its active state before accessing seekability/length/time.

Source commit: `a6f29680`.

Validation: CI workflow triggered by this commit; await unit-test and APK-build result. This is coroutine ownership hardening; physical-device network-loss/retry/close behavior still requires device testing.

## Phase 3.9.12 — audio focus regression policy

Added pure decisions for permanent focus loss, transient focus loss, ducking, focus gain, and noisy-output disconnect. The Android `OnAudioFocusChangeListener` now applies the tested decision object; headset disconnect uses a separate decision that pauses active playback and never creates an automatic resume request. Eight JUnit tests cover these transitions.

Commits: `6ad9ffc2` (policy), `dec43ce6` (tests), `954944fd` (player integration).

CI and physical device checks for wired/Bluetooth disconnect and competing audio applications remain pending.

## Phase 3.9.13 — player state transition reducer

Added a pure `reducePlayerPlaybackState` state reducer and nine JUnit tests. Integrated state updates into the native LibVLC event listener and player setup/retry paths. The state model includes IDLE, OPENING, PLAYING, PAUSED, BUFFERING, ENDED, ERROR, STOPPED, and RELEASED. RELEASED is terminal so late native callbacks cannot resurrect the logical player state. Retry sets STOPPED before replacing media and OPENING after media assignment; denied audio focus and startup failures enter ERROR. Device validation remains required.

Commits: `52e8fd0f` (policy), `a29ea053` (tests), `61b538ef` and `71eef368` (integration/hardening).

## Phase 3.9.14 — network callback lifecycle

Added a pure callback guard (`shouldApplyNetworkCallback`) and validated-internet policy (`isValidatedInternet`) with six JUnit tests. The network `DisposableEffect` is now keyed to the application context and media URI, marks its subscription inactive before unregistering, ignores queued callbacks after disposal, and unregisters only when registration succeeded. Network availability still requires both INTERNET and VALIDATED capabilities; `onAvailable` alone is not treated as internet readiness.

Commits: `acbf08c6` (policy), `41b762ca` (tests), `ea162f1f` (integration).

CI and device validation for URI switching, callback races, Wi-Fi/mobile handover, and captive portals remain pending.

## Phase 3.9.15 — playback error recovery policy

Added `PlaybackErrorPolicy.kt` to classify failures into local-media-unplayable, network-unavailable/unvalidated, and stream-failed-with-validated-network. The LibVLC error callback now displays the classified actionable message. Automatic recovery is gated by the classification and bounded attempt counter; local media failures and unavailable networks do not trigger reconnect attempts. Five JUnit tests cover classification and retry boundaries.

Commits: `1e08d3fe` (policy), `9c6d7280` (tests), `2cf11b4c` (integration).

CI and device validation remain necessary for real decoder/codec failures, DNS/server timeouts, captive portals, and successful recovery after network restoration.

## Phase 3.9.16 — native resource release ownership

Added `claimNativeResourceRelease(AtomicBoolean)` as a one-shot ownership gate for each exact MediaPlayer/LibVLC pair. `VideoPlayerScreen` remembers the gate with the player pair and claims it before running the ordered cleanup sequence (cancel reconnect seek, checkpoint, abandon focus, stop, reset orientation, detach views, release MediaPlayer, release LibVLC). A repeated cleanup path cannot run the sequence a second time. Three JUnit tests cover initial claim, repeated claim rejection, and an already-claimed gate.

Commits: `5c8eabcc` (policy), `89e84e2e` (tests), `b0394d5d` (integration).

This guards duplicate teardown calls at the application level; it does not by itself prove absence of native leaks or thread-safety inside LibVLC. Device validation remains required for rapid URI changes, navigation, configuration changes, PiP transitions, and repeated open/close cycles.

## Phase 3.9.17 — streaming retry state hardening

Added `isRetryRequestCurrent` and six JUnit tests. The retry coroutine captures a generation token and revalidates it after the 1.5-second delay. Its request is rejected if the generation changed, the source is not a network stream, validated network is unavailable, the error has cleared, playback is active, the state is STOPPED/RELEASED, or the native release gate has been claimed. Stop and teardown explicitly invalidate the generation and clear pending retry state. The existing retry budget remains capped at two attempts and is reset only after stable playback.

Commits: `a33c3509` (policy), `3b2dbc8e` (tests), `10a8fcd4` (integration).

CI and device validation are still required for real callback ordering, Stop during the delay window, rapid URL changes, and Wi-Fi/mobile transitions.

## Phase 3.9.18 — playback persistence key audit

The progress key previously used `String.hashCode()`, which has a 32-bit collision domain. Added `playbackPositionKey(uri)` using SHA-256 and `legacyPlaybackPositionKey(uri)` for backward compatibility. Resume first checks the canonical key, falls back to the legacy key only when canonical data is absent, then migrates the legacy value. Checkpoints write the canonical key and remove the legacy key. Six unit tests cover stable/different URI keys, 64-hex digest shape, canonical precedence, legacy fallback, and safe missing/negative values.

Commits: `34263b5c` (policy), `19c2875f` (tests), `40e0a4ef` (integration).

Remaining audit items: persistence writes are still SharedPreferences `apply()` checkpoints; force-stop/process-death behavior, checkpoint cadence, URI permission revocation, and resume accuracy need physical-device tests. Other per-media preferences still use hashCode-based keys and are outside this progress-key migration.

## Phase 3.9.19 — external subtitle URI ownership

Added `SubtitleResourceOwnershipPolicy.kt` and five unit tests. External subtitle references now use a SHA-256-derived per-video preference key; older `external_subtitle_uri_<hashCode>` values remain readable and are migrated after LibVLC successfully restores the subtitle. When replacing a persisted subtitle, the previous URI grant is released only after the replacement is accepted by LibVLC and the new persisted read grant is confirmed. If the new subtitle is accepted only for the current session, the previous persisted reference/grant is preserved. Failed subtitle additions do not overwrite the previous saved reference. The remove action releases the persisted grant and clears both canonical and legacy keys.

Commits: `d22ec0d9` (policy), `a020aa02` (tests), `03a555ac` (ownership integration), `4ee98a62` (legacy migration).

Device validation remains necessary across document providers, process recreation, URI grant revocation, replacement/removal flows, and actual LibVLC subtitle loading. Subtitle track ID persistence and remaining per-video preference keys still require a separate audit.

## Phase 3.9.20 — per-video preference key migration

Added `MediaPreferenceKeyPolicy.kt` with SHA-256-derived namespaced keys, typed canonical-first readers (String/Int/Long/Float), and a one-time migration routine for supported SharedPreferences primitive types. Migrated per-video settings: playback speed, subtitle language, aspect ratio, subtitle font size, subtitle color, subtitle background opacity, audio track, subtitle track, and subtitle delay. Legacy hashCode values are copied only when the canonical key is absent, then legacy keys are removed. The external subtitle URI preference remains on its separate URI-grant-aware migration path.

Added seven pure policy tests for stable keys, media isolation, namespace isolation, legacy key shape, canonical precedence, fallback, and missing values.

Commits: `255f3361` (policy), `44d69452` (tests), `0cd1eb50` (player integration).

Device validation remains required for settings restoration, migration of existing installs, and ensuring settings remain isolated across different videos. The migration currently targets SharedPreferences primitive types used by this player; it does not change global app settings or library metadata.

## Phase 3.9.21 — playback checkpoint reliability and write amplification

Audit found the 2-second playback checkpoint called the full `savePlaybackRecord()` routine, which also parsed/rebuilt recent-video JSON and rewrote last-video URI/title metadata on every tick. Added `savePlaybackPosition()` to write only the canonical SHA-256 position key and remove its legacy position key. The periodic loop now gates writes through `shouldWritePlaybackCheckpoint()` and uses the lightweight position-only writer. Full history metadata remains updated on meaningful transitions (pause, end, lifecycle stop, disposal). Added four unit tests for interval boundaries, reversed/invalid elapsed clock, non-positive interval, and custom intervals.

Commits: `e9a2d650` (policy), `447305fe` (tests), `ca66765b` (integration).

This reduces unnecessary preference writes but does not make `SharedPreferences.apply()` synchronously durable. Android process-death behavior and actual persistence latency still require device testing; abrupt force-stop cannot be guaranteed to preserve the last few seconds of progress.

## Phase 3.9.22 — audio and subtitle track restoration

Extracted track matching into `TrackRestorationPolicy.kt`. Saved track names are normalized for case and whitespace and matched against currently available tracks first, allowing track IDs to change between media recreation or stream sessions. Legacy numeric IDs remain a fallback. Preferred subtitle-language aliases use a separate matcher that never chooses an arbitrary track when no alias matches. Integrated the policy into saved audio track and embedded subtitle restoration paths; explicit subtitle-disabled preference remains unchanged. Added seven unit tests for changed IDs, numeric fallback, invalid IDs, language aliases, Japanese native-name matching, missing language, and empty aliases.

Commits: `985223c1` (policy), `047e46aa` (tests), `88c870ff` (player integration).

The current player discovers tracks through its existing polling loop. Validation against actual LibVLC event timing and providers is still required; no claim is made that every streaming source exposes stable track names or immediate track lists.

## Phase 3.9.23 — player state recovery and stale callback protection

Added `PlayerStateRecoveryPolicy.kt` and seven unit tests. `VideoPlayerScreen` now binds the LibVLC event listener to the current retry/media generation and checks the generation plus native-release gate inside the dispatched UI coroutine. Queued callbacks from an older generation or after resource teardown are ignored. On a lifecycle background pause, the player captures a recovery snapshot (generation, observable playback state, position, and whether it was playing). Foreground recovery resumes only when the snapshot still belongs to the active generation, playback was previously active/buffering, audio focus is granted, and the app is not in PiP. Reconnect delayed seeks use a bounded position helper to avoid seeking beyond the new media duration.

Commits: `009d4594` (policy), `2002a10a` (tests), `b03ef974` (listener/lifecycle integration), `99025482` (seek bounds).

This is in-process lifecycle recovery, not a guarantee of seamless process-death restoration. The snapshot position is retained as recovery context; the same native player instance is paused/resumed across ordinary background transitions, so foreground recovery does not force a redundant seek. Process recreation still relies on persisted resume position. Real-device validation is required for PiP, focus loss, event queue ordering, and reconnect behavior.

- Follow-up hardening: lifecycle observer now reads the latest Compose playback state and retry generation through `rememberUpdatedState`, avoiding stale values captured when the observer was first registered. Commit: `7776c6a3`.

## Phase 3.9.24 — persistence race-condition hardening

The recent-history update previously performed a read/modify/write of `recent_video_uris` without a shared synchronization boundary. Added `mergeRecentPlaybackUris()` to promote the current URI, remove blank/duplicate entries, preserve newest-first order, and cap the list at 20. Added a process-wide `PlaybackPersistenceLock` monitor and use it for both position-only checkpoints and full playback-record writes, serializing SharedPreferences editor creation/application and the history read/modify/write section within this app process. Four pure unit tests cover promotion, duplicate/blank cleanup, maximum size, and invalid input.

Commits: `c72050f4` (policy), `4be3626d` (tests), `ee689e1f` (writer integration), `4ca11990` and `38447693` (policy/test cleanup).

Limitations: `SharedPreferences.apply()` remains asynchronous; the monitor is process-local and does not coordinate multiple Android processes. It also cannot determine that a position sampled earlier is stale if that write is submitted later. Do not treat this as a guarantee against force-stop/process death. CI and real-device race/process-death tests remain pending.

## Phase 3.9.25 — stale playback-position write protection

Added `PlaybackPositionWriteSequencer`, issuing monotonically increasing tickets per media URI. A newer sampled position supersedes older pending writes; writers check the ticket before updating preferences and mark the ticket committed afterward. The 2-second checkpoint issues its ticket before sampling `player.safeResumePosition()`. Player-driven full-record saves use a helper that also issues the ticket before sampling. Ticket issuance is synchronized on the same process-wide persistence monitor as the commit path, preventing a new sample from being issued during an older write commit. Both position-only and full-record writes share the same per-URI sequencer. Four unit tests cover invalidation of pending older writes, ticket reuse, subsequent commits, and late stale submissions.

Commits: `b366c49f` (sequencer), `81cb38ca` (tests), `6ad5576d` (writer integration), `baa0c4ea` (sample-before-ticket ordering), `7e57f8c9` (atomic issue/commit synchronization).

Limitations: tickets coordinate writes within this application process only; they are not persisted across process death and do not coordinate another process. `SharedPreferences.apply()` remains asynchronous. A position that is newer in wall-clock playback time but is only sampled after a later callback has already issued a ticket cannot be recognized as older by this sequence alone; UI/player generation checks and device stress testing remain important. CI and physical-device validation are pending.

## Phase 3.9.26 — playback write-registry lifetime audit

A follow-up source review of `VideoPlayerScreen.kt` found that `PlaybackPositionWriteRegistry` stores one `PlaybackPositionWriteSequencer` in a process-wide `ConcurrentHashMap` for every distinct media URI. No removal or bounded-retention path is present. In a long-lived process that plays many distinct videos, the registry therefore grows with the number of unique URIs and retains those URI strings (which may contain signed query parameters) until process death. This is a bounded-per-entry but unbounded-over-session memory/privacy-retention concern; it is not evidence of a native LibVLC leak.

No code change is claimed in this audit entry. The next implementation step is to replace the unbounded per-URI registry with a lifecycle-safe bounded design that preserves stale-write rejection across player replacement and delayed callbacks. Add deterministic tests for URI churn, same-URI reopen, older delayed tickets, and concurrent issue/commit ordering before integrating it. Do not simply evict a sequencer on player disposal: resetting ticket numbering can allow a delayed ticket from an earlier session to collide with a newly issued ticket for the same URI.

Validation status: source finding only. CI, instrumentation, and physical-device stress testing remain pending.

## Phase 3.9.27 — bounded playback write registry integration

Replaced the unbounded URI-to-sequencer `ConcurrentHashMap` in `VideoPlayerScreen.kt` with `BoundedPlaybackPositionWriteRegistry`. The registry keeps at most 256 in-flight URI fingerprints in access-order LRU storage and stores SHA-256 URI fingerprints rather than raw URI strings. Tickets are globally monotonic within the registry; eviction invalidates pending tickets, and reopening an evicted URI receives a newer ticket, preventing a delayed callback from an earlier session from colliding with the reopened session. Successful commits remove their entry, so completed writes do not occupy registry capacity.

Added/retained seven unit tests covering capacity, eviction rejection, URI reopen, committed-ticket reuse, newer-ticket invalidation, stale mark-committed behavior, and independent URI tickets. The player integration continues to serialize ticket issuance and preference commits through `PlaybackPersistenceLock`.

Implementation commit: `7951bfc6`.

Validation limits: this is source integration plus unit-test source coverage; no test execution, CI success, APK build, or device stress result is claimed. Next verify that the bounded registry tests compile and pass, then run same-URI reopen and high-URI-churn tests under concurrent issue/commit load. The 256-entry limit is a conservative in-flight bound, not a measured optimum.

### Phase 3.9.27 cleanup note

Removed the superseded unbounded `PlaybackPositionWriteSequencer` implementation and its four-test suite after the player switched to the bounded registry. The seven bounded-registry tests are now the relevant regression suite. Removal commits: `b7ed6ff1` and `9ee5e552`.

## Phase 3.9.28 — concurrent registry stress coverage

Expanded `BoundedPlaybackPositionWriteRegistryTest` with three concurrent tests using coordinated worker start barriers and bounded future timeouts:

- Eight workers issue 4,000 tickets against one URI; only the globally highest ticket remains committable.
- Eight workers churn 3,200 distinct URIs against a 32-entry registry; capacity is asserted throughout the run.
- Eight workers interleave issue/check/commit operations across 16 URIs; stale commits are accepted only as rejected outcomes, and each URI's final highest ticket is either already committed or remains the only committable ticket.

Test source commit: `dc1941fe`. GitHub Actions run `46665692837` completed successfully, including unit tests, debug APK assembly, and artifact upload. The documentation-only follow-up run `46665773672` also completed successfully. These are deterministic concurrency regression tests and CI build evidence, not a claim of physical-device stress validation.

CI history note: an intermediate cleanup commit `b7ed6ff1` failed unit-test compilation because the old test file still referenced the removed sequencer after its production source was deleted in a separate commit. The following cleanup commit removed that obsolete test, and workflow `46529513516` completed successfully on `ec28688d`. Future multi-file removals should be performed in one atomic Git tree/commit to avoid transient broken commits.


## Phase 3.9.29 — native player teardown concurrency coverage

Extended `NativeResourceLifecycleTest` with a 32-worker simultaneous teardown race. All workers wait behind a shared start barrier and attempt to claim the same per-player-pair `AtomicBoolean` release gate; the test asserts exactly one winner. Added a 1,000-pair isolation check to ensure each fresh player-pair gate can be claimed once and cannot be claimed a second time.

Test source commit: `a4229354`. This strengthens the pure ownership-policy regression suite. It does not instantiate LibVLC/MediaPlayer, measure native allocations, or prove Android lifecycle behavior. CI for this commit must complete before marking the new tests green; repeated URI switching, activity recreation, PiP transitions, and native resource monitoring still require emulator/physical-device instrumentation.


## Phase 3.9.30 — playback recovery state-matrix coverage

Expanded `PlayerStateRecoveryPolicyTest` with a complete enum-state matrix for foreground recovery. Only snapshots in PLAYING or BUFFERING may resume when generation, audio focus, and PiP conditions permit; IDLE, OPENING, PAUSED, ENDED, ERROR, STOPPED, and RELEASED must not resume. Added explicit negative coverage for snapshots whose `wasPlaying` flag is false, even when their recorded state is PLAYING or BUFFERING.

Test source commit: `9654fe74`. This validates the pure recovery decision policy, not Android Activity recreation or native LibVLC behavior. CI must pass before this test addition is considered validated. The next device/instrumentation stage should exercise repeated media navigation, lifecycle recreation, PiP transitions, and native resource release on supported Android API levels.


## Playback bug investigation — December 2026

User-reported symptoms: local videos show an indefinite loading state, a black video surface, or a generic unsupported-video message. The player was creating LibVLC media directly from MediaStore `content://` URIs. Provider-backed content must be handed to LibVLC through an Android file descriptor; the descriptor must remain open while native playback consumes it. Updated media creation to use `Media(libVlc, AssetFileDescriptor)` for content URIs, retain the descriptor for the active media lifetime, and close it only after stopping/replacing the player media. HTTP(S) and file URIs retain their URI-based path.

This follows the LibVLC Android Media API, which exposes constructors for both `Uri` and `AssetFileDescriptor`, and the native libVLC FD API's documented descriptor lifetime requirements. References: [LibVLC Media API](https://javadoc.io/static/org.videolan.android/libvlc-all/4.0.0-eap29/org/videolan/libvlc/Media.html) and [VideoLAN native media FD API](https://github.com/videolan/vlc/blob/master/include/vlc/libvlc_media.h).

Code commit: `314d3384`. CI is required to confirm compilation. No successful on-device playback has yet been observed; verify with representative MP4 (H.264/AAC), MKV, and a codec-heavy sample on the target Android device. If playback still fails, capture the exact LibVLC logcat output and media codec/container metadata rather than broadening format claims.


## Playback diagnostics hardening — December 2, 2026

Added Logcat diagnostics under tag `ProjectVideosPlayer` for LibVLC Opening, Playing, EncounteredError, initialization exceptions, and startup timeout. The timeout message now distinguishes a failed startup from a generic endless loading state and points testers to the diagnostic tag. Logs intentionally avoid printing full media URIs, which may contain private paths or signed streaming credentials.

Commit: `5557de65`. CI run: `46903866261` (check current run status before treating this commit as validated). This instrumentation improves failure visibility; it does not itself resolve codec incompatibility or establish successful playback. Next device test should capture the first LibVLC error around the attempted MP4 playback and confirm whether the player receives Opening, Playing, or EncounteredError.

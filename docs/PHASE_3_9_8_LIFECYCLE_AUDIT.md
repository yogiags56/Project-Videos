# Phase 3.9.8 — Playback lifecycle and resource audit

Status: audit plan committed; implementation review and device execution are still pending.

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

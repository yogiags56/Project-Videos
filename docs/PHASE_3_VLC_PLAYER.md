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

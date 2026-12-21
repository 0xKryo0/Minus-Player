# Minus Player

A local-first, desktop-class Android media player for Android 17+.

## Project goals

- Kotlin + Jetpack Compose
- Android 17+ / API 37
- Media3 playback foundation
- Hardware decoding by default, with FFmpeg fallback through NextLib
- Adaptive phone, tablet and large-screen UI
- Local media library, playback history and resume
- Offline subtitle support
- Build and unit-test validation through GitHub Actions

## Media targets

- Video: H.264/AVC, H.265/HEVC, VP8, VP9 and AV1 where supported
- Audio: MP3, AAC, Opus, Vorbis, FLAC, WAV/PCM and other device/decoder-supported formats
- Containers: MP4, MKV, WebM, MOV, AVI, TS/M2TS, FLV, OGG/OGM and common audio containers

Codec support is device and decoder dependent. The app should expose capabilities honestly rather than claim universal compatibility.

## Offline subtitles

Minus Player does not use online subtitle providers, subtitle APIs or API keys.

- Embedded subtitle tracks are exposed through the in-player subtitle selector.
- Matching sidecar files are discovered in the video's directory.
- Supported sidecar formats: SRT, ASS, SSA, WebVTT and TTML/XML.
- Matching names include `Film.srt`, `Film.en.srt`, `Film.eng.ass`, and language-tagged variants such as `Film.es.srt`.
- English is preferred and selected automatically when available. Untagged matching sidecars are treated as English.
- Other matching language tracks remain available in the subtitle selector.
- A manual local subtitle-file picker is retained as a fallback.

No subtitle file is downloaded, copied into the app's private storage, or sent to a remote service.

## Current implementation

The app currently includes a Media3 playback service/controller, decoder fallback integration, local media-library scanning, playback history/resume, adaptive Compose screens, audio/subtitle track selection, and offline sidecar discovery.

## Build and test

The GitHub Actions workflow runs:

```bash
gradle --no-daemon testDebugUnitTest assembleDebug
```

Use Android Studio with JDK 17 and Android SDK 37 for local development.

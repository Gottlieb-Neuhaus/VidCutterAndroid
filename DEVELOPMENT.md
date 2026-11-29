# Android development contract

This is a new native Android application inspired by upstream VidCutter (https://github.com/ozmartian/vidcutter), not a direct port of its Python/Qt code. GPL-3.0.

## Non-negotiable requirements
- Default cut/join: copy compressed streams, preserving container, codec, resolution, frame rate, HDR and compatible audio/subtitle streams. Never silently re-encode, drop streams or change format.
- Never overwrite source media. All processing is offline, with no ads, accounts, cloud processing or subscriptions.
- Ordinary stream-copy edits may need keyframe-aligned boundaries. Show actual boundaries and explain trade-offs; frame-accurate re-encoding or physical crop is explicitly opt-in only.
- No fixed clip-count limit. Test 5, 6, 10, 25, 50, 100 and 250 clips.
- Preserve simplicity, maximize preview space, support portrait and landscape, and use standard Android file pickers.

## Milestone 1: Android editing foundation
Native Compose UI, Media3 local video playback, system document picker, seek, mark in/out, clip ordering and deletion, automated unit tests and APK build. Export deliberately disabled until validated native stream-copy engine is integrated. Millisecond seeks are not guaranteed frame steps. Restore edit state through activity recreation; durable projects are later.

## Milestone 2: Native processing
Evaluate building pinned upstream FFmpeg with Android NDK; audit GPL/LGPL configuration, dependency notices and corresponding source, 16 KB page alignment and arm64 ABI. No dependency on retired FFmpegKit binaries. Establish structured argument handling, file-descriptor/staging strategy for content URIs, ffprobe stream checks, keyframe constraints, error reporting, cancellation and temporary cleanup. No unverified export fallback.

## Milestone 3: Quality and reliability
Compare decoded frame/audio hashes where appropriate, track metadata, duration, stream counts and order; check source hashes. Include MP4, MKV, MOV, AVI, WebM and TS fixtures as supported; test HEVC, HDR, VFR and multiple audio streams. Unsupported combinations must fail clearly. Test 4K and large files on a real device.

## Milestone 4: Usability
Frame navigation, timeline thumbnails/zoom, saved projects, destination selection, sharing, progress and cancellation, aspect-ratio cropping with explicit consent if re-encoding is required.

## Builds
Initial CI uses JDK 17, Gradle 8.13 and Android SDK 36. Local command: gradle :app:testDebugUnitTest :app:assembleDebug :app:lintDebug.
Debug APKs are temporary until a permanent development signing key is configured. Never store private signing keys in this public repository. No device release until signing and playback tests are checked.

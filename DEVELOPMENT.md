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

## Device feedback: preview 0.1.0 (November 30, 2026)
Galaxy S25 Ultra user confirmed loading video, selecting up to seven clips and reordering selections. Live preview only sought on finger release; vertical video was small; clip list needed representative images; playback needed higher speed options.

## Preview 0.1.1 manual acceptance checks
- Drag the scrubber slowly and quickly in either direction, while paused and while playing. Frames should update during the gesture and the final seek should use normal exact seek parameters; playback resumes only if it was playing before the gesture. Decoder speed and source keyframes may affect responsiveness.
- Drag the split handle in both orientations; expand/restore the preview. Check aspect ratio, video surface and unchanged clip list; portrait clips should have more viewing space when expanded.
- Select seven or more distinct ranges. Verify midpoint thumbnails match their clips after reorder and deletion, including duplicate ranges, very short ranges, switching source and rotation. Unavailable thumbnails show a placeholder. The bounded cache is per source; thumbnail extraction is offline.
- Cycle 1x → 2x → 3x → 4x → 1x. Confirm media position and clip duration remain in original source time. Test audio playback and device performance with high-resolution video.
- Confirm export is still disabled. These UI changes do not implement frame-accurate export or change source files.
- Existing unit tests and lint must pass. Real device playback, UI resizing and scrubbing remain manual checks until instrumented tests are added.

## Permanent development signing (0.1.2 onward)
Distributed CI APKs require GitHub Actions repository secrets `VIDCUTTER_KEYSTORE_B64` (base64-encoded PKCS12 keystore) and `VIDCUTTER_KEY_PASSWORD` (store and key password). Key alias: `vidcutter-dev`. Never commit or share these credentials. Create the key once, retain an encrypted offline backup of it and its password, and reuse it for every development update. The CI build fails rather than distributing a transiently signed APK if credentials are missing. APK signature verification prints the public signing certificate fingerprint in the build log. The package ID remains org.vidcutter.android; transitioning from the old temporary debug-signed builds may require a one-time uninstall, which clears app-private data. Do not uninstall before noting any clip selections to retain.

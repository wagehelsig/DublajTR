# DublajTR

Android prototype for capturing eligible app playback audio for a future Turkish live-dubbing pipeline.

## Alpha 0.1.0
- Kotlin Android app, minSdk 29.
- Explicit Android MediaProjection consent flow.
- Foreground media-projection service using AudioPlaybackCapture.
- Captures eligible media/game playback audio for pipeline validation.

Not yet implemented: speech-to-text, automatic language detection, translation, Turkish text-to-speech, original-audio ducking, and end-to-end app compatibility. Android only permits capture when the source app allows playback capture; protected/excluded audio cannot be captured.

## Build
GitHub Actions builds a debug APK on pushes to main and manual workflow dispatch. Download the DublajTR-Alpha-debug artifact from the Actions run.

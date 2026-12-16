# DublajTR

Android alpha that captures eligible playback audio and runs English speech recognition, language identification, Turkish translation, and Turkish text-to-speech.

## Alpha 0.2.0
- Android MediaProjection consent and foreground service.
- Offline English speech recognition with the Vosk small English model.
- ML Kit language identification and on-device translation to Turkish (translation model downloads on first use).
- Android TextToSpeech reads translated phrases in Turkish.
- Minimum Android 10 (API 29).

## Build
GitHub Actions downloads the Vosk English model during CI, builds a debug APK, and publishes the installable APK artifact.

## Known limits
- Speech recognition model bundled in this build is English-only. Other source languages are not yet reliably recognized.
- Android only exposes playback capture for apps that allow it; protected/excluded streams cannot be captured.
- Translation models require an initial download.
- Original app audio is not automatically muted; translated speech may overlap it.
- This is an alpha prototype; device-level playback, latency, and battery testing is still required.

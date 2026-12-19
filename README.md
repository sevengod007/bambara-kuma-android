# Bambara Kuma — Android

Android adaptation of the Bambara Kuma translator. The app is written in Kotlin with Jetpack Compose; the earlier single-page prototype is archived under `legacy/`.

## What it does

- Translate typed or spoken French/English into Bambara (Bamanankan).
- Record Bambara speech, transcribe it, then translate the transcript into French or English.
- Read Bambara text aloud with Djelia's documented Moussa voice; tap playback again to stop.
- Copy results, switch languages, and configure the Djelia API key in the app.

## API setup and security

The current client uses Djelia's OpenAI-compatible API (`https://api.djelia.cloud/openai/v1`): `banjugu-1` for translation, `sunjata-1` for Bambara transcription, and `jifili-1` for speech synthesis. See [Djelia's API reference](https://docs.djelia.cloud/api), [migration guide](https://docs.djelia.cloud/migration/), [models](https://docs.djelia.cloud/models/), and [extensions](https://docs.djelia.cloud/extensions/).

The app does **not** include an API key. On first launch, enter a Djelia key; it is encrypted locally using Android Keystore. This prevents accidental exposure in source and APK resources, but any credential used directly by a mobile app can ultimately be extracted from a compromised device or runtime. For a public release or multiple users, put Djelia calls behind an authenticated server and issue revocable, rate-limited user credentials. Rotate any key previously embedded in the old web prototype.

The current Djelia docs describe Bambara transcription at `audio/transcriptions`, translation at `chat/completions`, and speech at `audio/speech`; the client uses those current routes instead of the retired prototype endpoints. Voice recognition for French/English dictation uses Android's system recognition service, which may send audio to the speech provider configured on the device.

## Build

- Android Studio with JDK 17 or newer (Gradle wrapper configured for Gradle 8.11.1).
- Android SDK Platform 35 and matching Android Gradle Plugin dependencies.
- Open this directory in Android Studio and run the `app` configuration, or use `./gradlew assembleDebug` in an SDK-equipped environment.

Minimum Android version: Android 8.0 (API 26). Microphone permission is requested only when a voice feature is used. Moving the app to the background stops capture and playback; input and completed translations survive activity recreation. API-key preferences are excluded from cloud backups and device transfer.

### Verification

Run `./gradlew testDebugUnitTest lintDebug` for offline HTTP contract tests and Android static checks. See [TESTING.md](TESTING.md) for the device regression checklist. Compilation and simulated HTTP responses do not verify the live paid API, microphone hardware or native UI rendering.

For this Android-hosted Alpine ARM64 sandbox, use JDK 17, a real ARM64 AAPT2 executable and `-Pandroid.aapt2FromMavenOverride=/path/to/aapt2`. Use `--no-daemon -Pkotlin.compiler.execution.strategy=in-process` across chat sessions: reusing a daemon created in another session can read that session's isolated workspace. These are local environment switches, not portable project defaults.

## Project layout

- `app/src/main/java/.../MainActivity.kt` — Compose interface and Android speech/recording integration.
- `app/src/main/java/.../data/DjeliaClient.kt` — current Djelia HTTP calls.
- `app/src/main/java/.../data/SecretStore.kt` — encrypted local API-key storage.
- `legacy/index.html` — archived prototype; its embedded credential was removed.

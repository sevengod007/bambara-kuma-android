# Local verification

## Automated checks

With JDK 17, Android SDK Platform 35 and Build Tools 35 installed:

```sh
./gradlew testDebugUnitTest lintDebug assembleDebug
```

`DjeliaClientTest` uses a local MockWebServer and synthetic credentials/audio. It must not call the production API or spend Djelia credit. These contract tests validate the client's request/response handling, not the live service's translation quality.

## Last verified: 2026-12-02 — fixed-side conversation inputs

- Kotlin debug compilation: passed in the current session workspace.
- JVM tests: 32 run, 0 failures, 0 errors, 0 skipped (24 client contract tests and 8 conversation routing tests).
- New coverage includes Bambara text to French/English request payloads, all four fixed-side language directions, immutable request directions and Bambara-only speech playback.
- Android lint: 0 errors; 5 dependency-version update warnings retained deliberately.
- `git diff --check`: passed.
- For this fixed-side revision, APK assembly, app installation, native UI rendering and paid/live API requests: not run. The earlier `70a59fb` APK does not include these uncommitted changes.

The ARM64 Alpine check used JDK 17, Gradle 8.11.1, Platform/Build Tools 35, native ARM64 AAPT2, `--no-daemon`, `-Pkotlin.compiler.execution.strategy=in-process` and an explicit `android.aapt2FromMavenOverride` path. Keeping these switches outside project defaults preserves normal Android Studio builds.

## Device checks before release

Use a test Djelia account/key, with explicit permission to spend its credit.

- Fresh install: cancel key setup; reopen it; reject an empty or malformed key; save a valid key; relaunch and confirm it remains configured.
- Verify that the conversation history is above the bottom controls: a French/English dropdown on the left, fixed Bambara on the right, with one microphone and one keyboard entry per side. There must be no swap button or separate French/English selector row.
- Open the left keyboard entry, type French, translate to Bambara, copy the result, play Moussa audio, and tap playback again to stop. Select English from the dropdown and repeat.
- Open the right keyboard entry, type Bambara and translate to the selected French/English language. Cancel/reopen both editors and rotate to confirm independent drafts survive. A failed translation must retain its draft and show its error in the editor.
- Deny microphone permission: both keyboard entries must still work. Grant permission and retry each microphone; the permission result must start the originally selected side.
- Test left-side French/English system dictation, including tapping Stop to submit the final recognition result. If no system speech provider is installed, display a recoverable error rather than crash.
- Record a short Bambara utterance with the right microphone; stop; show the Bambara transcript separately from the French/English translation. Never substitute the transcript for a failed translation. Speech playback must only appear for Bambara text, including the source text of a reverse translation.
- End recording immediately: display a recoverable short-recording error. Start and stop repeatedly.
- While recording or listening, the opposite microphone, both keyboard entries and the language dropdown must be unavailable. Moving the app to the background must release the microphone and stop playback; stale speech callbacks must not start translation afterward.
- Change language or open an editor while audio is playing: playback must stop and its status must reset.
- Rotate the device: both input drafts and completed results should survive; an active capture/request may be interrupted safely.
- Offline mode, invalid key, exhausted credit, rate limiting and an unavailable service: show useful errors without displaying credentials.
- Android 8+ and Android 15+: test system bars, gesture navigation, keyboard visibility, a small screen and larger font sizes.

Live API calls, installation, microphone capture, actual translation quality and native UI rendering require separate device testing; successful compilation or JVM tests do not establish them.

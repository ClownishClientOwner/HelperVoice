# HelperVoice

Offline-first assistant prototype for Minecraft Java Edition 1.21.11 (Fabric).

## Available now

- Fabric client mod entrypoint and `/helpervoice` command.
- Assistant screen with text input, command history, and local command execution.
- Local commands: `help`, `time`, `coordinates`, `health`, and `close`.
- Desktop microphone adapter using Vosk offline speech recognition.
- Wake phrase: `Hey HelperVoice`; say the phrase before a command, or say both together.
- Recognition uses a local model and does not send audio to a cloud API.

## Offline speech model

1. Download a Vosk English model while online.
2. Extract its contents directly into `config/helpervoice/model`.
3. Grant microphone permission to the launcher/host application.
4. Open `/helpervoice` and press **Start voice**.

The model is not bundled in the mod JAR because it is large. Once installed, recognition runs locally. The initial model download is a separate manual step.

## Platform status

- **Desktop:** initial Java Sound microphone adapter is included.
- **Android:** voice capture is not implemented in this prototype yet. The screen now detects Android and disables the desktop-only microphone control, avoiding an attempt to load Java Sound classes on Android. A native Android `AudioRecord` adapter and Android-compatible Vosk packaging are still required. The launcher must also grant microphone permission.

Text commands work independently of microphone support.

## Build

Requires Java 21 and Gradle 8.14 or compatible. Run `gradle build`; the mod JAR should be generated in `build/libs/`.

## Not implemented yet

Android microphone capture, spoken text-to-speech responses, a feminine voice selection setting, user-defined custom commands, and continuous wake-word tuning. This repository has source code and a build workflow; do not treat it as a verified release until GitHub Actions completes successfully.

# HelperVoice

Offline-first voice assistant for Minecraft Java Edition 1.21.11 (Fabric), targeting desktop and Android-based Java launchers.

## Implemented prototype features

- Fabric client mod entrypoint and `/helpervoice` command.
- Assistant screen with a command field and short history.
- Local text commands: `help`, `time`, `coordinates`, and `health`.
- Desktop microphone capture using Vosk offline speech recognition.
- Wake phrase: `Hey HelperVoice`; the phrase must be spoken before a command.
- Recognition model is read from `config/helpervoice/model`. Recognition itself does not call a cloud API.

## Install an offline model

1. Download a Vosk English model before going offline.
2. Extract the model so its files are directly inside `config/helpervoice/model`.
3. Grant microphone permission to the launcher/host application.
4. Open `/helpervoice` and press **Start voice**.

The model is not bundled in the mod JAR because model files are large. Internet is only needed if you choose to download a model; speech recognition after installation is local.

## Platform status

- **Desktop:** initial Java Sound microphone adapter is included.
- **Android:** not implemented yet. Android launchers need an Android `AudioRecord` adapter and Android-packaged Vosk native libraries. The desktop Java Sound adapter is not used on Android. Microphone permission must be granted by the launcher/Android system.

## Build

Requires Java 21 and Gradle 8.14 or compatible. Run `gradle build`; the mod JAR is in `build/libs/`.

## Not implemented yet

Android microphone support, spoken text-to-speech responses, a feminine voice selection setting, custom commands, and continuous wake-word tuning still need work.

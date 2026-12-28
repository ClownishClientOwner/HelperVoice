# HelperVoice

Offline-first voice assistant project for Minecraft Java Edition 1.21.11 (Fabric), planned for desktop and Android-based Java launchers.

## Current implementation

- Fabric client mod entrypoint and `/helpervoice` command.
- Prototype assistant screen with a command input and short history.
- Local text commands: `help`, `time`, `coordinates`, and `health`.
- No cloud API or network service is used by these text features.

## Not implemented yet

Microphone capture, the `Hey HelperVoice` wake phrase, offline speech-to-text, spoken responses, and Android audio integration are not implemented. The current screen is a functional text-command prototype, not a finished voice assistant.

## Build

Requires Java 21 and Gradle 8.14 or compatible. Run `gradle build`; the mod JAR is in `build/libs/`.

## Planned voice architecture

Speech recognition will run locally using a downloadable model stored under the HelperVoice config directory. A model must be installed before offline recognition can work. Desktop and Android audio capture will use separate adapters because Java desktop audio APIs are not consistently available in Android launchers. Android microphone permission must be granted by the launcher/Android system.

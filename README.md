# HelperVoice

Offline-first assistant prototype for Minecraft Java Edition 1.21.11 (Fabric).

## Available in the current source

- Fabric client entrypoint and `/helpervoice` command.
- Assistant screen with text input, command history, and local command execution.
- Local commands: `help`, `time`, `coordinates`, `health`, and `close`.
- Desktop microphone capture through Java Sound.
- Experimental Android microphone capture through reflective Android `AudioRecord` calls.
- Wake phrase: `Hey HelperVoice`; say the phrase before a command, or say both together.
- Speech recognition is designed to run locally through Vosk without a cloud API.

## Offline speech model

1. Download a Vosk model while online.
2. Extract its contents directly into `config/helpervoice/model`.
3. Grant microphone permission to the Minecraft launcher/host application.
4. Open `/helpervoice` and press **Start voice**.

The model is not bundled in the mod JAR because it is large. Once installed, recognition is local. The initial model download is a separate manual step.

## Platform status

- **Desktop:** initial Java Sound microphone adapter is in the source.
- **Android:** an `AudioRecord` adapter is in the source and checks the launcher's microphone permission. It is experimental and is not yet verified on a real Android launcher. Android also needs the Vosk Android native libraries and compatible JNA native dispatch library to be packaged and loaded; the current ordinary Java dependency setup does not prove those native libraries are present in the final mod JAR.
- **Voice output:** not implemented yet. A feminine offline voice selection is still planned.

Text commands can be used independently of microphone support.

## Build

Requires Java 21 and Gradle 8.14 or compatible. Run `gradle build`; the mod JAR should be generated in `build/libs/`.

The repository includes a GitHub Actions build workflow. Treat the JAR as unverified until a successful workflow run and artifact are available.

## Not implemented or verified yet

Android native-library packaging/loading, spoken text-to-speech responses, feminine voice selection, user-defined custom commands, and real-device microphone testing.

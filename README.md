# HelperVoice

An offline-first voice assistant project for Minecraft Java Edition 1.21.11 (Fabric), intended to support desktop and Android-based Java launchers.

## Current status

This repository currently contains the initial Fabric client project, a placeholder UI, and a GitHub Actions build workflow. **Voice capture, wake-word detection, speech recognition, text-to-speech, and Android microphone integration are not implemented yet.** Do not treat this prototype as a working voice assistant.

## Build

- Java 21
- Run `./gradlew build` (or `gradlew.bat build` on Windows)
- The mod JAR is written to `build/libs/`.

In Minecraft, run `/helpervoice` to open the prototype screen.

## Compatibility plan

The voice layer will be designed behind platform-specific audio adapters. Desktop and Android microphone support must be tested independently; offline recognition will require a locally installed/downloaded speech model and must not require an API key or internet connection during use.

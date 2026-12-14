# SA-MP Android — GTA-2.10

> **Project status:** Active development. This repository contains an Android SA-MP client project; it is not a standalone replacement for the proprietary GTA: San Andreas game.

## Current project scope

- Android ARM32 and ARM64 build targets.
- Native integration based on the existing SA-MP Android codebase.
- Separate application ID: `com.samp.mobile.second`.
- Project-controlled update manifest support. The client must not silently download game data from another community's server.
- Additional features, content management, and compatibility work are still in development.

## Important content and ownership notice

This repository does not provide GTA: San Andreas game assets, game caches, or third-party community packages. Use only game files and modifications that you are legally entitled to use. Do not download or redistribute another server's cache as if it belonged to this project.

## Update service configuration

The update client reads its configuration URL from the build setting `SAMP_UPDATE_CONFIG_URL` (or Gradle property `sampUpdateConfigUrl`). The URL must use HTTPS and point to a project-controlled manifest.

See [docs/UPDATE_MANIFEST_SPEC.md](docs/UPDATE_MANIFEST_SPEC.md) for the manifest format. Until a valid project manifest is configured, the client intentionally refuses to fetch remote game data.

## Building

The GitHub Actions workflow builds the APK from the `GTA-2.10` branch. It expects the project build dependency `GAME_LIB_URL` to be configured as a GitHub Actions secret. The workflow uploads a debug APK artifact when the build succeeds.

For local Android Studio builds, open this repository and use the Gradle configuration included in the project.

## Project status

This project is under active development. A successful APK build confirms compilation only; it does not by itself confirm that the game launches, connects to servers, or that every device is compatible.

## Trademarks and licensing

Grand Theft Auto, Grand Theft Auto: San Andreas, and SA-MP are trademarks of their respective owners. This project is not affiliated with or endorsed by Rockstar Games, Take-Two Interactive, or the original SA-MP development team. Do not distribute proprietary game assets without permission.

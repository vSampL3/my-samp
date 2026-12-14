# Project Update Manifest (v1)

This document defines the update files expected by the Android launcher.

## 1. Launcher configuration

The URL is supplied at build time through the Gradle property `sampUpdateConfigUrl`
or the environment variable `SAMP_UPDATE_CONFIG_URL`. It must be an HTTPS URL.
There is deliberately no fallback to the former third-party SA-MP Mobile host.

Expected JSON shape:

```json
{
  "client_config": {
    "version_code": 105,
    "url_launcher": "https://YOUR-DOMAIN/releases/launcher.apk",
    "url_cache_files": "https://YOUR-DOMAIN/manifest/game-files.json"
  }
}
```

- `version_code` is compared with the installed Android app versionCode.
- `url_launcher` is the APK update URL.
- `url_cache_files` points to the game-file manifest.

Do not publish a launcher APK unless it is built and signed with the signing identity
that is allowed to update the installed app.

## 2. Game-file manifest

Expected JSON shape:

```json
{
  "files": [
    {
      "name": "example.img",
      "size": 123456,
      "path": "models/example.img",
      "url": "https://YOUR-DOMAIN/files/example.img"
    }
  ]
}
```

Each entry describes one file:

- `name`: display/download filename.
- `size`: expected file size in bytes.
- `path`: relative destination inside the app's game-data directory.
- `url`: direct HTTPS URL for this exact file.

## 3. Required safeguards

- Use HTTPS for the configuration, file manifest, APK, and every game file.
- Use paths relative to the game-data directory; never use absolute paths or `..`.
- Keep each file URL explicit. The launcher no longer constructs file URLs from a
  hard-coded third-party `/files/` path.
- Keep the launcher APK version separate from game-content versions in the next
  manifest revision; the current legacy client still uses `version_code` for the APK.
- Do not distribute copyrighted GTA San Andreas game data unless you have the rights
  or permission to distribute it.

## 4. Current implementation limits

This v1 format is a compatibility bridge for the existing launcher updater. It does
not yet provide cryptographic hashes, signed manifests, atomic installation,
rollback, per-mod dependency metadata, or independent game-content versioning.
Those are planned requirements before this updater should be treated as a production
mod/content platform.

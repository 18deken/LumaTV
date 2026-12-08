# ATV Luma

Independent Android streaming application for Android phones, tablets and Android TV.

## Principles
- One shared product core with adaptive device experiences.
- Touch-first phone UI, expanded tablet UI, D-pad/remote-first TV UI.
- Independent codebase and identity; no runtime dependency on Stremio Origin.
- Separate provider engines for Stremio-compatible addons and IPTV sources.

## Stack
Kotlin, Jetpack Compose, Material 3, AndroidX Media3, Room, DataStore, Gradle Version Catalog and GitHub Actions.

## Provider roadmap
- Addons: Stremio-compatible manifest, catalog, metadata and stream contracts.
- IPTV: M3U/M3U8 playlists, Xtream Codes-compatible services and XMLTV EPG.
- Shared Media3 playback layer for streams resolved by either engine.

## Current implementation
The app includes adaptive navigation, an initial Sources screen, local source metadata registration and an M3U EXTINF parser. The current screen does not yet download playlists or authenticate with Xtream. Xtream passwords are not persisted pending encrypted credential storage. See [PROJECT_STATUS.md](PROJECT_STATUS.md) for the milestone checklist and [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for boundaries.

## Build
Requires JDK 17 and Android SDK Platform 35. Open in Android Studio or run `gradle assembleDebug`.

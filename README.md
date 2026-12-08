# ATV Luma

Independent Android streaming application for Android phones, tablets and Android TV.

## Stack
Kotlin, Jetpack Compose, Material 3, AndroidX Media3, Room, DataStore, OkHttp, Coil, Gradle Version Catalog and GitHub Actions.

## Addon support
The app includes an independent Stremio-compatible HTTP(S) addon engine:
- Install and uninstall addons using their manifest URL.
- Validate addon manifests and read resources, types, ID prefixes and catalogs.
- Query catalog, metadata, streams and subtitles endpoints.
- Cinemeta is registered by default.
- Home aggregates movie, series and trending/popular catalogs from installed addons.
- Unified search queries installed addons that declare the `search` catalog extra, in parallel.
- Addons and their manifest URLs are managed locally.

IPFS/IPNS and legacy transports are outside the current implementation. The addon engine retrieves stream and subtitle descriptors; playback and subtitle rendering are separate player features.

## IPTV roadmap
M3U/M3U8 and Xtream source registration exists as an initial UI foundation. Remote playlist import, Xtream authentication, XMLTV EPG and IPTV playback remain under development.

## Build
Requires JDK 17 and Android SDK Platform 35. Open in Android Studio or run `gradle assembleDebug`.

See [PROJECT_STATUS.md](PROJECT_STATUS.md) and [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for implementation details and remaining work.

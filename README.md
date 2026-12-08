# ATV Luma

Independent Android streaming application for Android phones, tablets and Android TV.

## Stack
Kotlin, Jetpack Compose, Material 3, AndroidX Media3, Room, DataStore, OkHttp, Coil, Gradle Version Catalog and GitHub Actions.

## Addon support
The app includes an independent Stremio-compatible HTTP(S) addon engine:
- Install and uninstall addons using their manifest URL.
- Validate addon manifests and read resources, types, ID prefixes, catalogs and extra options.
- Query catalog, metadata, streams and subtitles endpoints.
- Home discovers every catalog exposed by installed addons and renders dynamic horizontal carousels.
- Featured hero and poster cards display available background/poster art, title, release year and rating.
- Full catalog browser supports skip pagination and manifest-declared genre filtering.
- Unified search debounces input, queries addon catalogs declaring search in parallel, and groups results by type and provider.
- Loading, retry, empty and network error states are included.
- Addons and their manifest URLs are managed locally.

IPFS/IPNS and legacy transports are outside the current implementation. The addon engine retrieves stream and subtitle descriptors; playback and subtitle rendering are separate player features.

## IPTV roadmap
M3U/M3U8 and Xtream source registration exists as an initial UI foundation. Remote playlist import, Xtream authentication, XMLTV EPG and IPTV playback remain under development.

## Build
Requires JDK 17 and Android SDK Platform 35. Open in Android Studio or run `gradle assembleDebug`.

See [PROJECT_STATUS.md](PROJECT_STATUS.md) and [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) for implementation details and remaining work.

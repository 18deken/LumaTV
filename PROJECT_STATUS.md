# Project status

## Milestone 0 — repository foundation
- [x] Independent Kotlin / Jetpack Compose Android application
- [x] Adaptive phone, tablet and Android TV navigation
- [x] Luma dark / gold design system
- [x] GitHub Actions debug APK workflow

## Milestone 1 — Stremio-compatible addon engine
- [x] Parse and normalize HTTPS manifest URLs
- [x] Fetch and validate addon manifests
- [x] Parse declared resources, supported types, ID prefixes and catalogs
- [x] Install and uninstall addons with local URL persistence
- [x] Default Cinemeta addon registration
- [x] HTTP clients for catalog, metadata, streams and subtitles resources
- [x] Catalog extras encoded as protocol path arguments
- [x] Home screen loads movie/top and series/top from Cinemeta
- [x] Addons management screen displays manifests, capabilities and catalogs
- [x] OkHttp network client with bounded connection/read/call timeouts
- [x] Android Internet permission declared

## Known scope boundaries
- Supports HTTP(S) addon protocol URLs over HTTPS only. IPFS/IPNS and legacy transports are not implemented.
- Cinemeta is the default metadata/catalog addon; it does not provide playback streams or subtitles.
- Addon streams and subtitles are retrieved as protocol data; playback, external subtitle rendering, and track selection belong to the player milestone.
- Search requests are supported through catalog extra arguments when an addon declares search support; a unified cross-addon search UI is a later feature.
- Addon URLs are stored locally. No account sync or cloud addon backup exists yet.

## Next milestones
- [ ] Unified catalog and search aggregation
- [ ] Detail UI, seasons and episode navigation
- [ ] Media3 playback integration
- [ ] External audio/subtitle track handling
- [ ] Continue Watching and playback progress persistence
- [ ] IPTV M3U/Xtream runtime and XMLTV EPG

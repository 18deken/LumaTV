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
- [x] Addons management screen displays manifests, capabilities and catalogs
- [x] OkHttp network client with bounded connection/read/call timeouts
- [x] Android Internet permission declared

## Milestone 2 — Home, catalogs and unified search
- [x] Home loads catalogs from all installed addons concurrently
- [x] Horizontal carousels for movies, series and trending/popular content
- [x] Catalog results deduplicated by content type and ID
- [x] Unified search screen connected to phone, tablet and Android TV navigation
- [x] Search queries every installed addon catalog declaring the `search` extra concurrently
- [x] Search results deduplicated and sorted by type/title
- [x] Search input debounce and loading/empty/error states

## Known scope boundaries
- Supports HTTP(S) addon protocol URLs over HTTPS only. IPFS/IPNS and legacy transports are not implemented.
- Cinemeta is the default metadata/catalog addon; it does not provide playback streams or subtitles.
- Addons without a catalog that declares the `search` extra are skipped by unified search, as required by the addon manifest contract.
- Addon streams and subtitles are retrieved as protocol data; playback, external subtitle rendering, and track selection belong to the player milestone.
- Addon URLs are stored locally. No account sync or cloud addon backup exists yet.

## Next milestones
- [ ] Detail UI, seasons and episode navigation
- [ ] Media3 playback integration
- [ ] External audio/subtitle track handling
- [ ] Continue Watching and playback progress persistence
- [ ] IPTV M3U/Xtream runtime and XMLTV EPG

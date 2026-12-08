# Project status

## Milestone 0 — repository foundation
- [x] Independent Kotlin / Jetpack Compose Android application
- [x] Adaptive phone, tablet and Android TV navigation
- [x] Luma dark / gold design system
- [x] GitHub Actions debug APK workflow

## Milestone 1 — Stremio-compatible addon engine
- [x] Parse and normalize HTTPS manifest URLs
- [x] Fetch and validate addon manifests
- [x] Parse resources, supported types, ID prefixes, catalogs and catalog extra options
- [x] Install and uninstall addons with local URL persistence
- [x] Default Cinemeta addon registration
- [x] HTTP clients for catalog, metadata, streams and subtitles resources
- [x] Catalog extra arguments encoded as protocol path arguments
- [x] Addons management screen displays manifests and declared capabilities
- [x] OkHttp network client with bounded connection/read/call timeouts
- [x] Android Internet permission declared

## Milestone 2 — Home, catalogs and unified search
- [x] Featured Home hero uses catalog metadata background/poster and title/year/rating
- [x] Dynamic horizontal carousel for every catalog declared by installed addons
- [x] Catalog posters, title, year and IMDb rating display
- [x] Full catalog view opened through each carousel's View All action
- [x] Catalog pagination through the protocol skip extra argument
- [x] Genre filtering from catalog manifest extra options, with metadata genre fallback
- [x] Infinite loading with duplicate-page protection
- [x] Unified debounced search across all installed addon catalogs declaring search
- [x] Search results grouped by media type and addon
- [x] Loading, skeleton, empty, network error and retry states
- [x] Home, Search and Addons navigation connected on phone, tablet and Android TV

## Milestone 3 — title detail and stream selection
- [x] Detail metadata lookup through `/meta/{type}/{id}.json` for compatible installed addons
- [x] Detail backdrop, poster, title, release year, runtime, genres, synopsis, IMDb rating and cast
- [x] Series season selection and episode list with thumbnail, number, title, release date and overview
- [x] Parallel stream requests to every installed addon declaring the stream resource
- [x] Incremental stream results as each provider responds, with per-addon error isolation
- [x] Stream quality, HDR/DV, language, audio and file-size badges
- [x] Filter stream list by addon and resolution
- [x] Playback handoff model carries selected URL and title/episode metadata to the player route
- [x] Detail navigation wired from Home, catalog browser and unified search on phone, tablet and Android TV

## Known scope boundaries
- Supports remote addon HTTP(S) endpoints over HTTPS only. IPFS/IPNS and legacy transports are not implemented.
- Addons without a catalog declaring the search extra cannot be searched through the unified search.
- Genre filters are shown only when a catalog declares a genre extra; options come from the manifest or genres returned in metadata.
- Addon streams and subtitles are retrieved as protocol data; playback and subtitle rendering belong to the player milestone.
- Addon URLs are stored locally. No account sync or cloud addon backup exists yet.

## Next milestones
- [ ] Detail UI, seasons and episode navigation
- [ ] Media3 playback integration
- [ ] External audio/subtitle track handling
- [ ] Continue Watching and playback progress persistence
- [ ] IPTV M3U/Xtream runtime and XMLTV EPG

# ATV Luma architecture

Presentation -> Domain -> Data -> Platform. UI features depend on provider contracts and do not perform network requests directly.

## Adaptive presentation
- Phone: bottom navigation and touch-first layouts.
- Tablet: navigation rail and expanded layouts.
- Android TV: persistent side navigation and remote-first layouts.

## LumaAddonEngine

Implemented in `data/addons/AddonEngine.kt`.

- `AddonUrlParser` normalizes manifest URLs and requires HTTPS.
- `AddonHttpClient` fetches and validates manifest JSON and exposes suspend methods for catalog, meta, stream and subtitles resources.
- Manifest parsing supports resource declarations, supported types, ID prefixes, catalogs, and catalog extra descriptors including options and required flags.
- Catalog extra arguments are encoded in the Stremio route path format.
- `AddonRegistry` stores installed manifest URLs locally and ensures Cinemeta is registered as the default addon.
- OkHttp runs network requests on Dispatchers.IO and applies bounded timeouts.

## Home catalog aggregation

Implemented in `data/addons/AddonCatalogRepository.kt` and `ui/CatalogHomeScreen.kt`.

- Discovers every catalog declared by each installed addon.
- Fetches catalog first pages concurrently and isolates provider failures.
- Renders a featured hero using available background/poster metadata, title, release year and rating.
- Renders horizontal carousels for each available addon catalog.
- Catalog cards display poster, title, year and IMDb rating.
- Each carousel opens a full catalog browser.

## Catalog browser and pagination

Implemented in `ui/CatalogBrowseScreen.kt`.

- Sends the Stremio `skip` extra argument for the initial page and subsequent pages.
- Loads more entries as the user approaches the end of the list.
- Reads `genre` extra options from the catalog manifest and applies the selected value to catalog requests.
- When the manifest declares genre without enumerated options, available genre labels are derived from returned metadata.
- Stops repeated pages that do not add new content and provides retry on network errors.

## Unified search

Implemented in `ui/UnifiedSearchScreen.kt`.

- Debounces input before issuing requests.
- Queries every installed addon catalog declaring the `search` extra concurrently.
- Groups returned items by media type and addon; duplicate IDs are removed within each provider/type group.
- Displays loading, empty, error and retry states.
- Addons that do not advertise search are not queried.

## Protocol scope

Implemented HTTP(S) resources:
- `/manifest.json`
- `/catalog/{type}/{id}.json` and catalog extra arguments, including `skip`, `search` and `genre`
- `/meta/{type}/{id}.json`
- `/stream/{type}/{id}.json`
- `/subtitles/{type}/{id}.json` with extra arguments

IPFS/IPNS and legacy Stremio transports are not implemented. HTTPS is required for remote addons to avoid enabling global Android cleartext traffic.

## LumaIPTVEngine

A separate planned provider engine for M3U/M3U8, Xtream-compatible services and XMLTV EPG. The current source-registration UI and M3U parser are an initial foundation; playlist downloading, Xtream authentication and EPG ingestion remain future work.

## Shared playback

Addon and IPTV engines return provider-neutral stream descriptors. A shared Luma Player backed by AndroidX Media3 will consume playable URLs. Torrent/info-hash resolution and non-HTTP stream handling require additional resolver integrations.

## Security and reliability
- Remote addon URLs require HTTPS.
- Network calls have connection, read and total-call timeouts.
- Manifest/resource JSON is validated before mapping into app models.
- Addon metadata and stream URLs are untrusted input.
- Provider network calls run off the main thread.

## Future work
Full detail and episode experience, Media3 playback, external audio/subtitle selection, Continue Watching, cloud sync and full IPTV runtime.

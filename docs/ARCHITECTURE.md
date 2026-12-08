# ATV Luma architecture

Presentation -> Domain -> Data -> Platform. UI features depend on provider contracts and do not perform network requests directly.

## Adaptive presentation
- Phone: bottom navigation and touch-first layouts.
- Tablet: navigation rail and expanded layouts.
- Android TV: side navigation and remote-first layouts.

## LumaAddonEngine

Implemented in `data/addons/AddonEngine.kt`.

- `AddonUrlParser` normalizes a manifest URL and requires HTTPS.
- `AddonHttpClient` fetches and validates manifest JSON and exposes suspend methods for catalog, meta, stream and subtitles resources.
- Manifest parsing supports resource declarations as strings or filtered resource objects, supported types, ID prefixes, catalogs and catalog extras.
- Catalog extra arguments are sent in the protocol's path-argument format.
- `AddonRegistry` stores installed manifest URLs locally and ensures Cinemeta is registered as the default addon.
- OkHttp runs network requests on Dispatchers.IO and applies bounded timeouts.

The Addons screen installs addons by URL, validates their manifest before saving, lists their declared capabilities and supports uninstalling non-default addons. The home screen fetches Cinemeta's movie/top and series/top catalogs and displays real catalog metadata and poster URLs.

## Protocol scope

Implemented HTTP(S) resources:
- `/manifest.json`
- `/catalog/{type}/{id}.json` and catalog extra arguments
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
Unified cross-addon search, full detail and episode experience, Media3 playback, external audio/subtitle selection, Continue Watching, cloud sync and full IPTV runtime.

# ATV Luma architecture baseline

Presentation (adaptive device shell and features) -> Domain (use cases, entities and repository contracts) -> Data (repositories, database and remote clients) -> Platform (Android lifecycle, Media3, network, storage and input).

| Form factor | Navigation | Input | Layout |
|---|---|---|---|
| Phone | Bottom navigation | Touch + system IME | Single-column, portrait-first |
| Tablet | Navigation rail / expanded panes | Touch, keyboard, pointer | Two-pane when space permits |
| Android TV | Side navigation | D-pad, select, back | Landscape, focus-visible |

TV is detected explicitly using Configuration.UI_MODE_TYPE_TELEVISION. Phone/tablet use available width.

## Feature boundaries
- auth, home, search, details, library, sources, player and settings.
- Core boundaries: model, domain, data, designsystem, network, database and player.

## Provider engines

### LumaAddonEngine
Independent addon runtime designed to consume the public Stremio-compatible addon protocol without embedding or copying Stremio Origin application code. Planned contracts cover addon manifests, declared resources, catalogs, metadata and streams. Addons remain external providers; the app must validate manifest URLs and handle timeouts, malformed responses and provider failures.

### LumaIPTVEngine
Independent IPTV source engine for:
- M3U/M3U8 playlists (remote URL and local file import planned).
- Xtream Codes-compatible services (server URL, username and password).
- XMLTV EPG, channel groups, live streams, VOD and series where exposed by the provider.

The first implementation milestone adds an M3U entry parser and a source-registration screen. The screen currently stores M3U URL and Xtream server/user configuration locally; it does not yet download playlists, authenticate with Xtream, parse XMLTV, or play IPTV channels. Xtream passwords are intentionally not persisted until encrypted credential storage is implemented.

## Shared playback
Addon streams and IPTV streams will resolve through separate provider engines and normalized playback requests. Both may use the shared Luma Player abstraction backed by AndroidX Media3. Provider-specific models and credentials must not leak into presentation components.

## Security and reliability
- Require HTTPS for newly registered remote sources in the initial UI.
- Never write Xtream passwords, tokens or full credential-bearing URLs to logs.
- Add encrypted credential storage before persisting Xtream secrets.
- Perform all provider network I/O off the main thread with bounded timeouts.
- Treat manifests, playlist metadata and stream URLs as untrusted input.

Start with one app module until contracts stabilize. Split into Gradle modules incrementally. Keep providers behind repository interfaces and playback behind an abstraction. Do not copy code/assets from reference projects without confirming license and provenance.

## Not implemented yet
Production addon discovery/runtime, remote M3U import, Xtream authentication/API client, XMLTV EPG, catalog normalization, account backend, sync backend and production player.

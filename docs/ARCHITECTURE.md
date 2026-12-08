# ATV Luma architecture baseline

Presentation (adaptive device shell and features) -> Domain (use cases, entities and repository contracts) -> Data (repositories, database and remote clients) -> Platform (Android lifecycle, Media3, network, storage and input).

| Form factor | Navigation | Input | Layout |
|---|---|---|---|
| Phone | Bottom navigation | Touch + system IME | Single-column, portrait-first |
| Tablet | Navigation rail / expanded panes | Touch, keyboard, pointer | Two-pane when space permits |
| Android TV | Side navigation | D-pad, select, back | Landscape, focus-visible |

TV is detected explicitly using Configuration.UI_MODE_TYPE_TELEVISION. Phone/tablet use available width.

Feature boundaries: auth, home, search, details, library, player and settings.
Core boundaries: model, domain, data, designsystem, network, database and player.

Start with one app module until contracts stabilize. Split into Gradle modules incrementally. Keep providers behind repository interfaces and playback behind an abstraction. Do not copy code/assets from the reference project without confirming license and provenance.

No catalog, addon runtime, account backend, sync backend or production player is implemented in this scaffold.

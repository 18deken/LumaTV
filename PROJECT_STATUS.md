# Project status

## Milestone 0 — repository foundation
- [x] Independent project identity: ATV Luma
- [x] Application ID: com.atvluma.app
- [x] Kotlin / Compose application shell
- [x] TV, phone and tablet form-factor detection baseline
- [x] Initial adaptive navigation patterns
- [x] Luma dark / gold design tokens
- [x] Media3, Room and DataStore dependencies declared
- [x] GitHub Actions debug APK workflow
- [x] Initial CI debug build previously verified
- [ ] Android Studio sync and physical-device smoke test

## Milestone 1 — provider source foundation
- [x] Add Sources destination to phone, tablet and Android TV navigation
- [x] Initial M3U/M3U8 EXTINF parser (name, tvg-id, logo and group)
- [x] Source registration UI for M3U URL and Xtream server/user
- [x] Persist source metadata locally and support deleting a source
- [x] Declare Android internet permission
- [x] Document separate LumaAddonEngine and LumaIPTVEngine boundaries
- [ ] Remote M3U download/import and parser integration
- [ ] Encrypted Xtream credential storage
- [ ] Xtream authentication and categories/channels/VOD/series API
- [ ] XMLTV EPG parsing and channel matching
- [ ] Connect sources to shared Media3 playback
- [ ] Addon manifest installation, catalog/metadata/stream requests

The current Sources screen registers and stores source metadata. It does not yet authenticate with providers, import playlist contents or start playback. Xtream passwords are not persisted.

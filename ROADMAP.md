# Roadmap

Status reflects the `v0.15.1-beta.1` source snapshot. Items are ordered by user value and dependency, not by promised dates.

## P0 — finish the “one app” foundation

- [x] **Unified Bika detail/reading entry from search (v0.8).** Bika search results open the shared `NativeDetailScreen` with a native chapter catalogue and reuse `UnifiedMangaReader`; source-account likes, favourites and comments stay in Bika's full native source tab. Local favourites and downloads are separate unified features.
- [x] **Unified layered back handling (v0.13):** system back pops native detail/reader, overlays and each source's own inner stack first, then returns to unified Home from Search/Mine or Bika's root instead of closing the Activity. Bika's login overlay is hosted inside the unified shell, while the full Bika app remains an explicit entry.
- [ ] **Native settings adapters for JM and Pixiv**: bridge source `localStorage`/settings through a typed JS bridge, categorise into Appearance, Reader, Account, Network, Downloads, Privacy, Advanced; source pages remain fallback for unsupported options.
- [x] **One-shot route latency tests (v0.11; Bika DNS embedded in local UI-parity build):** concurrent real search probes for every JM host and Pixiv HibiAPI node, per-line ms / timeout display and a fastest-successful hint; Bika's DNS card exposes its own API/image direct-IP latency test in the same source-card layout.
- [x] **Automatic health-based routing (v0.15.0):** JM/Pixiv/Bika share a health engine, automatically move away from failed routes, remember the last successful route across processes, and sync the current Pixiv node into the bundled WebView. The latency button remains an explicit advisory test; manual priority is still available.
- [ ] **Route-switch session validation and Pixiv image-proxy selection:** explicitly verify that switching routes never logs out an account; add automatic selection for Pixiv image proxies.
- [x] **Unified storage, source settings and routing UI (local dev):** the native storage page now combines Coil cache, Bika native downloads and unified downloads with confirmed per-item/per-group cleanup; source settings and routing use the same three-source card layout; Bika DNS is embedded in its routing card; source menus no longer jump into Bika's old storage/DNS screens. Full Bika app, login and comments remain as compatibility features for now.
- [x] **Reading progress persistence and restore/continue for JM and Pixiv manga (v0.7); unified history rows show current/total pages and resume at the saved page (v0.10).**

## P1 — unified library and media

- [x] **Unified local watch history (v0.10):** cross-source rows with source badge, cover, last-viewed time and saved reader progress; stored only on-device (max 100 works).
- [x] **Native cross-source home feed (v0.13):** mixed hero carousel plus Pixiv daily, JM random and logged-in Bika weekly shelves; original full-app entries stay at the bottom.
- [x] **Continue reading and Bika update feed (v0.15.0):** Home shows the six most recent works with saved page progress, and checks Bika favourites for new chapters using a persisted chapter-count/timestamp baseline.
- [x] **Unified three-source discovery and rankings (local dev):** a dedicated bottom `发现` destination with Bika 日/周/月榜 + channels, JM 周/月/总排行 + categories/hot tags, and Pixiv 日/周/月/男性向榜 + trending tags; all grids open the existing native detail/reader.
- [x] **Flat accent theme and immersive reader controls (v0.13):** neutral base with eight accent colours, flatter surfaces, controls/system bars hidden while reading.
- [x] **Local favourites (first version):** source-filterable local list in My → 收藏 with source badge/cover/time, watch-history progress/“继续阅读”, open detail and remove; collection lives in the same detail action row as download. Source-account favourites remain source-specific.
- [x] **Unified download queue + offline reader (first version):** JM/Pixiv works and Bika selected chapters download page files to app-private storage; My → 下载 supports source filtering, progress, cancel, retry, delete and offline reading. Queue honors the shared Wi‑Fi-only/max-concurrent settings and resumes interrupted tasks on next app launch; there is no CBZ export, WorkManager/foreground service or blob/data bridge for WebView sources yet.
- [x] **Download pause/resume, priority and current chapter (v0.15.0):** pausing keeps completed pages and resumes without redownloading them; a waiting task can be moved to the front without preempting an active transfer; Bika readers can enqueue the current chapter from reader settings.
- [x] **Bika image route resilience:** Bika page reads and unified downloads now share Bika's `@ImageClient`/DirectDns and the same `BikaImageHosts` fallback table/last-good host used by Coil; auto-fallback replaces a separate manual image-line switch.
- [x] **Bounded home pull-to-refresh:** per-source timeouts (JM/Pixiv 10 s, Bika 8 s), concurrent Bika weekly/random fetches with weekly preference, per-source merge that keeps failed shelves on refresh with an inline notice, and a `finally` reset so the spinner always stops.
- [ ] Pixiv illustration viewer: pinch zoom, save/share, multi-page original viewer polish.
- [ ] Pixiv novels (detail + native reader), or a clear source-page fallback.
- [x] **Segmented search loading (v0.11):** Bika / JMComic3 / Pixiv server pages append independently with auto-load near the grid end and a manual 「加载更多」 fallback; de-duplicated cards stay on screen on a later-page error.
- [x] **Canonical search prompts + per-source language mapping (v0.11.2):** unified Chinese chips map to Bika/JM Chinese titles and Pixiv Japanese tags; unknown words pass through; history aliases normalize; pagination keeps the applied variant.
- [x] **Source-scoped semantic filters, creator chips and empty-result recovery (local dev):** language chips (中文/汉化/chinese etc.) apply only to Bika/JM and match the translation-team field; detail-page authors and translation teams become structured `author`/`team` chips scoped to their source; semantic tag aliases (无码/无修正, 全彩, 长篇/短篇) keep localized dictionary queries; structured filters are verified locally even as the base chip; sources where no chip applies show a scoped-out state instead of querying; zero results list removable filters, filtered raw counts and retry; saved searches persist and upgrade these chips. Reader/loading source labels and the `chineseTeam` model mapping are unified as part of the same batch.
- [x] **Work-code search (v0.14.1):** bare digits query JM and Pixiv in parallel; 24-character hex targets Bika; `jm:` / `pixiv:` / `bika:` prefixes, `jm123` / `JM 123` spellings and common 18comic/JM, Pixiv and Picacomic artwork URLs are parsed. Code searches use the native album/illust/comic-detail endpoints, auto-focus the first source with a result and show a both-sources notice when JM and Pixiv both find the code.
- [x] **Scalable multilingual dictionary + type-ahead candidate chooser (v0.12.0+):** 867-entry curated base plus 2750-entry Danbooru-derived extension; input suggestions, ambiguity handling and `planById` candidate selection.
- [x] **Tag actions, exclusions and saved searches (first version):** detail tag sheet (add/exclude/new search), excluded chips, undo snackbar, local saved searches with source query plans.
- [ ] Dictionary online update channel + user-local alias editor/import; optional opt-in long-tail resolver (planned follow-ups).
- [ ] Search result type filters (illustration / manga / novel) and further source-specific filters.
- [x] **Reader settings and reading polish (v0.15.0):** grouped settings with a single gear entry, six backgrounds, dimming, page-number/keep-awake switches, webtoon spacing, tap zones with a three-column preview, volume-key paging, per-work modes, crop-white-borders, double-page spread, automatic webtoon/paged detection, three saved presets, zoom overlay, E-ink grayscale, automatic next chapter, skip-read chapters and jump-page thumbnails.
- [ ] Drag-to-edit custom tap regions and inline pinch-zoom inside the pager (the v0.15.0 zoom is a separate overlay; tap zones are previews of fixed regions).

## P1 — robustness

- [ ] Real-device test matrix (Android 11 32-bit low-memory MP4-size devices, modern arm64 phones).
- [ ] Instrumented/unit tests for SharedPreferences history/routing, JM page-descrambling, response parsing.
- [x] **In-app feedback & diagnostics (v0.14.1):** Settings → 应用与关于 → 反馈与支持 links to GitHub Bug/Feature Issue forms and copies privacy-safe diagnostics (build, device, system, ABI, locale, selected public JM/Pixiv route hosts; no account, cookie, history, download or content data).
- [ ] Crash reporting opt-in (privacy-preserving) and local debug log export.
- [x] **Persist a downloaded in-app update across process death (v0.14.2):** `UnifiedUpdatePending` stores the verified APK and pending flags; `MainActivity.onResume()` resumes the system installer after Android 8+ unknown-apps permission restart, and the update card restores the downloaded/“安装” state.
- [ ] TLS/cleartext review: current cleartext config exists for JM compatibility; narrow it when source API constraints allow.

## P2 — release and community

- [x] **Final name and brand identity:** 三原色 / Sanyuanse (v0.6), pure-tricolor launcher/splash icon, repository rename and metadata (v0.9–v0.10).
- [x] **Brand launch screen and UI copy cleanup (local dev):** new tricolor mark on home/launcher/system splash, neutral light/dark splash backgrounds, short Compose brand overlay, and removed repeated explanatory copy on Discover, source settings, routing, storage and reader settings.
- [x] **Release signing outside Git, R8 release build and clean public previews on GitHub Releases (v0.9–v0.15.0 beta).**
- [x] **In-app update download and system installer handoff (v0.14.1):** GitHub release asset download with progress/percentage/bytes, size and SHA-256 checks when the API supplies a digest, install-button switch and Android 8+ unknown-apps permission flow; publishing still stays manual and the system installer confirms every install.
- [x] **README screenshots from the v0.10 clean-preview emulator run (2026-12-27).**
- [ ] Short demo video/GIF for README.
- [ ] Reproducible build notes; maybe an optional local-asset preparation helper for more users.
- [ ] Issue labels, good-first-issues, contribution guide refinement.

## Explicitly out of scope for now

- Hosting or proxying copyrighted content or user accounts.
- Bundling third-party proprietary web bundles or APKs in this repository.
- Claiming affiliation with Bika, JMComic3, Pixiv or Pixiv Viewer.

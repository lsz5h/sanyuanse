# Architecture

Sanyuanse is a fork of Bika that adds a thin unified shell on top of the existing multi-module Compose app. Upstream Bika remains responsible for its own account, reader, downloads, DNS and settings modules.

## Module map

```
:app                         application entry, Unified* UI/viewmodels, Hilt setup, resources
:core:model                  small shared models (BIKA ComicSummary, …)
:core:network                BikaDataSource, Ktor/OkHttp network stack, API models
:core:data                   repositories, paging sources, preferences (Bika)
:core:ui, core:common, …     design/system helpers
:feature:comicdetail         Bika native detail
:feature:reader              Bika native reader
:feature:settings            Bika native settings (including DNS direct/split routing)
:sync:work                   Bika background sync
```

All Sanyuanse-specific source code is in `app/src/main/kotlin/com/shizq/bika/ui/` unless noted.

## App shell

`MainActivity` keeps Bika’s original state/theme/edge-to-edge setup and passes its existing `AppState` into `UnifiedRoot` instead of rendering `BikaApp` directly.

`UnifiedRoot` is a `Scaffold` with an app-level state machine:

- Bottom destinations (`UnifiedBottomBar`): **首页 / 发现 / 搜索 / 我的**. The dock is a compact flat Material surface; brand names are no longer top-level navigation.
- Content destinations:
  - `TAB_HOME` → `UnifiedHomeScreen` + `UnifiedHomeViewModel` (brand/search, mixed-source hero, Pixiv/JM/Bika shelves, full-app entries at the bottom);
  - `TAB_DISCOVER` → `UnifiedDiscoverScreen` + `UnifiedDiscoverViewModel` (three-source ranking/channel browser);
  - `TAB_SEARCH` → `UnifiedSearchScreen`;
  - `TAB_MINE` → `MineScreen` (profile card, settings entry, planned library tiles, about);
  - `BIKA_SOURCE_TAB` → `SourceTopBar` + the original `BikaApp`;
  - `JM_SOURCE_TAB` / `PIXIV_SOURCE_TAB` → `WebSourceScreen` (source top bar + persistent WebView).
- Native overlays: `nativeDetail` (one native detail/reader for Bika/JM/Pixiv) and `nativeOverlay` (`history` / `favorites` / `downloads` / `settings` / `routing` / `storage` / `update` / `about` / `bika_login`). They hide the bottom dock. System back is handled by Compose `BackHandler` with inner-stack priority.

### Native home feed and Bika without handoff (v0.13)

`UnifiedHomeViewModel` runs three independent source jobs. Pixiv contributes its daily rank, JM its `random_recommend` list, and Bika its weekly leaderboard **only when a local token exists** — Bika's recommendation endpoints answer HTTP 401 when anonymous, and v0.13 also ignores anonymous 401s at the session layer so they cannot erase a real token. A failed or absent source simply omits its shelf on a full load; no content is fabricated. The top hero draws up to eight deduplicated works across loaded sources. Home reloads when login state changes.

Pull-to-refresh is bounded per source: JM and Pixiv get 10 seconds, Bika 8 seconds. Bika starts its weekly leaderboard and random fallback concurrently, preferring the weekly shelf if it is ready within a short grace window and otherwise using the first usable random result. Results are merged per source so a successful source replaces only its own shelf, while a failed or empty source keeps its previous shelf during refresh and adds an inline notice. `loading`/`refreshing` are reset in `finally`, so timeout, transport error or cancellation cannot leave the spinner running. Ktor request-timeout `CancellationException`s are treated as source failures only while the parent coroutine is still active; real parent cancellation is rethrown.

`UnifiedRoot` hosts `BikaLoginOverlay` as overlay `bika_login` instead of changing `selectedTab` to `BIKA_SOURCE_TAB`. The overlay reuses Bika's `authenticationSection` Login/Register NavDisplay and state machine, but not `BikaApp`'s content graph. `openBikaLogin()` resets the authentication stack to LoginRoute; LoginScreen's success callback and a `LaunchedEffect(isLoggedIn)` both close the overlay, so the user returns to the requesting Home/Search page. Search retries only its Bika section when an error state becomes retryable after login. Home's Bika hint either opens this overlay (logged out) or refreshes the feed (logged in, failed). Bika's own local settings and DNS/blocks screens remain inside the full `BikaApp` source; the unified shell does not mount them as overlays. The explicit full-app row and source-switch menu remain the only routes into `BikaApp`.

### Persistent web sources

`UnifiedRoot` owns `remember { mutableMapOf<String, WebView>() }`. Each of JM and Pixiv is created once by `createSourceWebView(...)` and reused across tab switches:

- `AndroidView(factory = { detach from old parent; return existing WebView })`;
- `DisposableEffect(webView)` calls `onResume()` when attached and `onPause()` when the tab is left;
- only `UnifiedRoot`’s disposal destroys the WebViews;
- `MainActivity` declares `configChanges` for orientation/size so rotation does not recreate the Activity and wipe the instances.

### Unified discovery and rankings

`UnifiedDiscoverViewModel` / `UnifiedDiscoverScreen` is the app-level `TAB_DISCOVER` destination. It uses one source-tab row and one result grid for all three sources, with a `榜单 / 频道` switch:

- **Bika**: rankings use `BikaDataSource.getLeaderboard("H24" / "D7" / "D30")`; channels include `getCollections()` (推荐), `getRandomComics()` (随机本子), recent `searchComics(sort=NEWEST)` and every remaining built-in `DefaultChannels` topic via `searchComics(topic=…)`. `排行榜` and the retired `留言板` entry are excluded. Bika discovery is gated by local login state, so a logged-out user gets a login prompt instead of anonymous leaderboard requests.
- **JM**: rankings reuse the source's category filter with `o=mp_w` (周排行), `mv_m` (月排行) or `mv` (总排行); channels are `categories/filter` categories from `/categories` plus the `/hot_tags` tag list. A tag is resolved through the existing native `JmSearchClient.search()` path, so covers and route-health behaviour stay shared with the rest of the app.
- **Pixiv**: rankings use the `/rank` public HibiAPI endpoint with `day`, `week`, `month` and `day_male` (the modes this node family actually accepts); channels use `/tags` as the trending-tag list and resolve a selected tag through the native `PixivSearchClient.search()` path. Unsupported modes (R-18, female, original/rookie, manga-only, AI) are not offered rather than failing at click time.

Ranking and channel loads are tracked per source with request tokens, so a slow old request cannot overwrite a newer tab or chip selection. Each load has a 15-second ceiling and a retry action; Ktor's request-timeout cancellation is converted to a source error only while the coroutine is active, while real cancellation still propagates. Source channel lists start from a built-in fallback (Bika is static; JM has its six main categories; Pixiv has a short tag list) and are replaced by live `/categories` + `/hot_tags` or `/tags` data when available. Channel/ranking chips are keyed by source and view so switching away and back resets horizontal scroll to the start.

The grid reuses `UnifiedResultCard` and passes the selected `UnifiedSearchItem` to the existing native detail overlay, so discovery does not add a second detail/reader path. The route has no extra card or storage data; the only new public client methods are `JmSearchClient.categories()`, `JmSearchClient.hotTags()`, `JmSearchClient.discover(...)`, `PixivSearchClient.ranking(mode)` (default remains `day` for Home) and `PixivSearchClient.trendingTags()`.

Assets are intercepted by `LocalAssetWebViewClient.shouldInterceptRequest`. The origins mimic each upstream Capacitor app:

| Source | Local origin | Asset root |
|---|---|---|
| JM | `http://localhost/index.html` | `assets/web/jm` |
| Pixiv | `https://localhost/index.html` | `assets/web/pixiv` |

Unknown extensionless paths fall back to `index.html` for SPA routes. MIME types are mapped manually and responses are served from the APK asset stream. `network_security_config.xml` allows cleartext for localhost/JM compatibility.

Navigation inside a web source is handled first by `WebView.goBack()`; when there is no web history, back returns home. Explicitly opening a search URL/detail in the same WebView appends to its history — that is intentional for browser-like navigation. The top-bar back icon exits the source directly; the system back button steps through web history first.

## Native unified search (v0.3b+)

`UnifiedSearchViewModel` owns three independent `SourceSearchState`s: `bika`, `jm`, `pixiv`. A submitted query starts three coroutines concurrently and publishes each result as soon as it arrives. A stale-response guard compares `state.searchedQuery` with the query captured by each job. Cancelling a search cancels old jobs. Retrying can be per-source or all sources. Search history lives in `UnifiedRouting` SharedPreferences: up to 20 entries, deduplicated case-insensitively, newest first.

Since **v0.11**, results are no longer truncated to a fixed 10/20/30 card cap. Each `SourceSearchState` also carries `hasMore`, `nextPage`, `totalKnown`, `loadingMore` and `loadMoreError`. Page 1 is fetched on submit; `loadMore(source)` fetches only that source's next and appends it, de-duplicating by id. A new query or per-source retry cancels that source's pending load-more job. When a later segment fails, already loaded cards remain and the footer offers retry. `UnifiedSearchScreen` uses a `LazyVerticalGrid` + `derivedStateOf` on the last visible item to auto-load near the end (only when the current list is non-empty), plus a full-span footer with an explicit 「加载更多」 button. Each source pages independently; switching tabs does not refetch. Bika/JM report a real server `total`; Pixiv has no numeric total, so it is shown as loaded-count/“还有更多” instead.

### Query planning (v0.11.2)

`SearchKeywordPlanner` is a pure offline mapper: canonical Chinese label/common alias → per-source query variants. Since v0.12 its entries come from the JSON asset described below; the UI suggestion chips are `suggestedLabels` (原神 / 初音未来 / 蔚蓝档案 / Fate/stay night / 葬送的芙莉莲 / 同人) and no longer mix Japanese or drop uncertain generic terms into Pixiv. Examples: 初音未来 → Bika/JM primary `初音未来`, Pixiv primary `初音ミク`; 蔚蓝档案 → Pixiv `ブルーアーカイブ`; 葬送的芙莉莲 → Pixiv `葬送のフリーレン`. Anything not matched passes through trimmed/whitespace-collapsed unchanged. Lookup normalization is NFKC + case-fold + letters/digits only, so full-width/case/punctuation variants hit the same entry.

`UnifiedSearchViewModel` keeps a list of `SearchChip`s and builds a `SearchIntent` for each search. A chip has an `excluded` flag; included chips must all match, excluded chips must not match. A known dictionary title stays one chip (`Fate/stay night`); unknown space-separated text becomes multiple chips so it is not sent as one inconsistent string to the three sources. The main chip is the first included 作品/角色/作者/游戏 chip (otherwise the first included chip). Pixiv receives the included chip primaries joined by spaces for server-side AND; excluded chips are never appended to the server query, so Pixiv uses a client filter whenever it has an exclusion. JM/Bika receive only the main chip as the server query; extra non-tag include/exclude filters are applied to returned metadata (title/author/category/description, and Bika/Pixiv tags). JM search items do not contain a tag list, so each JM tag chip (include and exclude) is verified with a cached, bounded 16-page tag result ID set: include tags are intersected, exclude tags are subtracted. Filtered sources backfill up to 5 pages while no filtered item is found, then continue on manual load-more. Single-chip searches keep the old localized-variant fallback and `SourceSearchState.appliedQuery` pagination guard. `UnifiedRouting.recentSearches()` / `addSearchQuery()` still normalize single-chip history labels; multi-chip searches are session state unless explicitly saved. Named saved searches are stored as JSON by `UnifiedRouting.savedSearches()/saveSearch()/deleteSavedSearch()` (at most 30, including their exclude flags and source query plans) and are shown as chips on the empty search page. Titles/authors remain the source's original metadata; no machine translation.

### Search alias dictionary + type-ahead (v0.12.0)

The data lives in two bundled assets. `assets/search_aliases.json` (schemaVersion 1, 867 entries, ~646 KB) is the curated base: it is produced offline by `scripts/build_search_aliases.py` from popular AniList anime/manga titles & synonyms, bangumi-data v0.3.242 Chinese/English translations (CC-BY-4.0) and curated game/character/author/tag seeds. `assets/search_extra.json` (schemaVersion 1, 2750 entries, ~1.21 MB) is produced by `scripts/build_search_extra.py` from danbooru-zh-dict: the top Danbooru-usage 通用/角色/作品/画师 rows become tag/character/manga/author entries, with meta/format tags skipped and any entry whose display/title/synonym/query key collides with the base or an earlier extra entry dropped. Adult/meme aliases are retained as searchable aliases; when a character/work has only joke/adult Japanese aliases, its primary Pixiv query falls back to the English name instead. Only titles, synonyms, canonical labels and query variants are stored. Top-level `suggested` in the base holds the six chips. Each entry has `id`, `display`, `type`, `titles{zh,ja,en,romaji}`, `synonyms`, `queries{bika,jm,pixiv}`.

`SearchKeywordPlanner.init(context)` runs from `BikaApplication.onCreate` and indexes both assets in order (base then extra): `canonicalIndex` (normalized display → entry, first/base entry wins), `aliasIndex` (normalized title/synonym → entries), `byId`, plus ordered entries for suggestions. Lookup normalization is NFKC + case-fold + only letters/digits, so punctuation/space/case/full-width variants match the same key. `plan(raw)` auto-maps an exact canonical display or a unique alias with at least 3 chars; ambiguous/short alias matches are left raw. `candidates(raw)` ranks exact canonical display, canonical prefix, exact alias, alias prefix and then substring (whole-word prefix for Latin, substring for CJK); only when no strong match exists does it add a Damerau-Levenshtein spelling-near candidate (adjacent swaps/missing letters), flagged as `fuzzy` and never auto-submitted. Rows carry a `kind` (作品/角色/作者/标签/游戏) plus a Japanese/English subtitle. `isAmbiguous(raw)` identifies shared aliases; `planById(id)` lets the UI use an explicit candidate even when the raw text is short, ambiguous, or a typo.

`UnifiedSearchScreen` renders a compact candidate panel below the search field when typed text yields candidates (excluding an already selected exact display), and hides it when the query equals the searched canonical label unless ambiguous. Tapping a row calls `submitCandidate(id)`, which resolves the plan by id and goes through the same `beginSearch`/`fetchFirstPage`/`appliedQuery` path as a keyboard search, so pagination and retries remain on the chosen source-language variant. Search history still stores canonical labels. The dictionary is bundled in the APK; no network lookup or translation is performed at search time. Detail tags use `chipForTag()` so a tag stays `kind=tag` even when the same text is a work title (for example“日常”). The chip row auto-scrolls to the newest chip and the search page shows a snackbar with “撤销” after detail-tag actions.

### Multi-keyword chips + source keyword bridge

The search field shows removable chips (作品/角色/作者/标签/关键词, and a red “排除” chip for exclusions). Typing a new candidate and choosing it appends an include chip; pressing keyboard search adds the raw text as one or more include chips. Results require every include chip and reject any exclude chip. Tapping a detail tag opens a bottom sheet whose choices are “添加到当前搜索 / 排除这个标签 / 全新搜索”; the first two are disabled when there is no active search. Add/exclude/新搜索 jump to the search tab with that source selected, while system back returns to the detail page; an undo snackbar restores the previous chip set. Pressing Enter on the current chip set does not add a duplicate. A “保存” action next to the chip row opens a name dialog and stores the group; saved chips on the empty search page open the full intent. The earlier “用来源自己的搜索页打开” row was removed because the public clean build intentionally has no JM/Pixiv web bundle.

`UnifiedSearchBridge` still keeps the last keyword searched inside a source for the current session. JM and Pixiv are observed from their same-origin WebView URL changes; Bika is observed from the top of its native navigation back stack (`FeedRoute` with `AdvancedSearch`). Returning to unified search shows a “来源最近搜索” row when that keyword differs from the current query; tapping it fills the search field so the normal candidate/typo flow can resolve it before searching again. No background auto-search or automatic jumping of the other sources is performed.

Pixiv detail pages now default to the `large` / `master1200` image (with a per-page medium fallback) instead of requesting `img-original` for every page; the detail screen has an explicit “加载原图 / 使用标准画质” toggle. This keeps multi-page illustrations usable on slow networks while preserving optional full-resolution loading.

Normalized result model:

```kotlin
enum class UnifiedSource { BIKA, JM, PIXIV }

data class UnifiedSearchItem(
    val source: UnifiedSource,
    val id: String,
    val title: String,
    val author: String,
    val coverUrl: String? = null,
    val category: String? = null,
    val mediaKind: String? = null,
)
```

### Bika adapter

Uses the official `BikaDataSource.advancedSearch(content, categories = emptyList(), sort = MOST_LIKED, page = page)` from `core:network`; no separate HTTP client is needed and Bika’s own auth/DNS stack applies. The requested page comes from `SourceSearchState.nextPage`; `PageData.nextPageKey(page)` follows Bika’s `pages` field (and stops on an empty page), while blocked-tag filtering is applied to each fetched page. `total` remains the server total before that local filter.

### JM adapter (`JmSearchClient`)

Derived from the bundled JM web client’s API usage (version 2.0.26):

1. Discover the current API hosts: fetch the `newsvr-*.txt` host-list endpoints, decrypt the AES-ECB/PKCS5 envelope with the key derived from the web client’s own constant, parse `Server[]`. A short fallback list is used if discovery fails.
2. Requests carry `Tokenparam: <epoch-seconds>,2.0.26` and `Token: md5(seconds + app token)` plus a mobile User-Agent.
3. Responses contain base64 AES-256-ECB data (strictly speaking: key = hex string of `md5(seconds + response secret)`, encoded UTF-8). Both keys shipped by the web client are tried.
4. Endpoints used:
   - `GET search?search_query=…&o=mr&page=N` → search list (the live API returns up to 80 works per page);
   - `GET album?id=…` → title/authors/tags/description/total_photos;
   - `GET comic_read?id=…` → `scramble_id`, page count and image URLs.

Search fetches the requested page and sets `hasMore` from `page × 80 < total` (plus a non-empty page). No credentials are stored by this client. API constants are those of the third-party client and can change when the source app changes. `measureLatency(host)` performs one real signed search on that exact host and returns the end-to-end milliseconds (including TLS, decryption and JSON parse), or `null` on failure/timeout; it is used only by the routing centre's latency test.

### Pixiv adapter (`PixivSearchClient`)

Uses the same public HibiAPI node family as Pixiv Viewer 1.6 (default `https://api.cocomi.eu.org/api/pixiv`, plus independent fallbacks including `hibi-nx.fly.dev`, `hibi-hn` nodes, etc.). Search calls `GET /search?word=…&page=N&search_target=partial_match_for_tags&sort=date_desc`. Detail calls `GET /illust?id=…` and reads `meta_pages` or `meta_single_page`. Search `hasMore` is derived from the presence of a non-blank `next_url` and a non-empty raw `illusts` array; `totalKnown = false` because HibiAPI gives no grand total. R18/tag/artist filters still run on every fetched page, so a segment can show fewer cards than the API returned. `measureLatency(base)` runs one real search per node for the routing centre test and returns end-to-end milliseconds or `null`.

Image URLs are rewritten from `i.pximg.net` to the viewer's usual `i.pixiv.re` image proxy. The public nodes are third-party services that may rate-limit or disappear. Native clients are not affiliated with Pixiv.

## Native detail and readers

`NativeDetailViewModel` has two independent state machines:

- `NativeDetailState`: `Loading` → `Jm(JmAlbumDetail)` / `Pixiv(PixivDetail)` / `Bika(BikaUnifiedDetail, chapters)` / `Error`.
- `NativeReaderState`: `Closed` → `Loading` → `Manga(title, pages)` or `Illustration(title, urls)` / `Error`.

`NativeDetailScreen` renders a native Material 3 detail page. Collection and download sit together in a shared action row under the metadata (Bika downloads the selected chapter; JM/Pixiv download the current work), with the tag action sheet as a separate interaction. The top bar carries only navigation/source identity, and the bottom bar is reserved for the primary read action. `UnifiedRoot` now hoists `UnifiedSearchViewModel` explicitly rather than relying on an activity-scoped lookup, so details opened from search, history or favorites can act on the same search. Opening the reader changes state inside the same overlay; back first closes the reader, then closes the detail and restores whichever list/search page was underneath.

### Shared manga reader

`MangaNativeReader` is used by JM comics and Pixiv `type=manga` works. It is a dark, immersive vertical reader with a fixed bottom bar (progress indicator, previous/next buttons, `current / total`). Pages are loaded lazily in a `LazyColumn`; each page has loading/error/retry UI.

- JM pages go through `JmPageLoader.load(...)`: OkHttp download, BitmapFactory decode, then `descrambleIfNeeded(...)`.
- Pixiv/Bika pages use `JmPageLoader.loadPlain(url)` and need no slice rearrangement. Pages with a `localPath` (unified downloads) are loaded from app-private storage by `JmPageLoader.loadLocal`; JM bytes still pass through the same slice-rearrangement step.

### JM page descrambling

The port follows the bundled web client’s `utils/Function.js :: scramble_image` / `get_num` behavior:

- No rearrangement for `.gif` URLs or when `albumId < scrambleId`.
- Otherwise compute MD5 of `albumId + pageName` (page filename without extension, e.g. `00001`), take the last hex character’s ASCII code.
  - album ids `268850..421925`: `code %= 10`
  - album ids `>= 421926`: `code %= 8`
- Map `0..9` to slice counts `2,4,6,8,10,12,14,16,18,20`.
- Redraw slices bottom-to-top with remainder handled at the top slice (see code for exact rect mapping).

This was checked against a real page offline; it is not a generic image-scrambling framework.

### Pixiv gallery viewer

`type=illust` works stay on `NativeReaderState.Illustration`: `PixivNativeReader` is a dark, full-screen `HorizontalPager` over the selected image URLs (through the image proxy) with page indicator. The detail page defaults to the `large`/master1200 image and offers an explicit original-image toggle. Pinch-zoom and saving to the system gallery are not implemented yet.

### Bika image host fallback

Bika image hosts can be unreachable from a given network. `BikaImageHosts` in `core/network` is now the single image-domain table and shared last-known-good host. Bika's Coil `DomainFallbackInterceptor` uses that table/state for cover images, and `UnifiedImageFetch` uses the same table/state for Bika page reads and unified downloads. `UnifiedImageHttp` derives a native image client from Bika's `@ImageClient`, so these paths share Bika's `DirectDns` image-IP handling and connection pool instead of keeping a second DNS stack in the UI layer. Fallback rewrites only the host while preserving path/query, continues on transport errors and 404/5xx, treats 401/403 as permanent, and validates the decoded image bounds before accepting bytes. There is no new user-facing route switch; if every host is unreachable, the reader/download fails with the last error and can be retried after the network or image route recovers.

### Local favorites

`UnifiedFavorites` is an app-private SharedPreferences-backed list (`unified_local_favorites`, latest 500) encoded as JSON by `UnifiedFavorites.kt`. The detail action row toggles the current `(source, id)` entry; the My → 收藏 overlay lists entries with source badge, cover, title/author and added time. The list can be filtered by source, and each row looks up the local watch-history row for the same work to show a “继续阅读” progress line and pass the saved Bika chapter order back to the detail. Tapping an entry opens the normal native detail above the favorites overlay so back returns to the list. Local favorites are deliberately separate from Bika account favourites and other source-side bookmarks; deleting a favorite never calls a source API.

### Unified downloads and offline reading

`NativeDetailViewModel.enqueueDownload()` resolves a durable page list: JM uses `JmSearchClient.pages()` (album/scramble metadata is kept for later descrambling), Pixiv uses the detail's standard or original page URLs, and Bika walks the selected chapter's paginated `getChapterPages()` response. `UnifiedDownloads` stores metadata in `unified_local_downloads` and raw page files under app-private `files/unified_downloads/<sha256(taskKey)>/page_0001.img`. Task keys include the source/work and, for Bika, chapter order. A waiting queue starts tasks up to the current `download.maxConcurrentDownloads` value; each page is fetched with the source's referer/UA, validated with `BitmapFactory` bounds, written to a `.part` file and renamed only after completion. Page progress is persisted after each page.

My → 下载 shows progress and lets the user cancel, retry, delete or open a completed task; the list can be filtered by source. The offline reader reuses `UnifiedMangaReader` with `MangaPage.localPath`; it never needs the network for a completed task, and reading progress uses `offline:<taskKey>`. On app start, completed tasks with missing files are marked failed for retry, while interrupted `PENDING`/`DOWNLOADING` tasks become pending and resume automatically. The in-process scheduler reads `download.overWifiOnly` and `download.maxConcurrentDownloads` from the shared `UserPreferencesDataSource` through a Hilt entry point and re-drains its waiting queue when the settings change. When Wi-Fi-only is on and no unmetered network is active, a task fails with a clear message and can be retried after reconnecting. The queue is still an in-process coroutine scheduler (no WorkManager/foreground service), so Android killing the process pauses it until the next app launch; there is no CBZ export or WebView blob bridge yet.

### Unified storage centre

The unified shell no longer renders Bika's `StorageManagerScreen`. `UnifiedRoot` overlay `"storage"` composes the app-level `UnifiedStorageScreen` and its `UnifiedStorageViewModel`, because only the app module can see both Bika's native download repository and `UnifiedDownloads`.

The page combines three storage sources in one overview:

- Coil's shared disk cache via `ImageCacheManager.diskCacheSize()` / `clear()`;
- Bika native downloads from `DownloadTaskRepository`, sizing each task from its `localPath` or the `LocalComicStorage` episode directory;
- unified downloads from `UnifiedDownloads.tasks`, summing the existing `page_*.img` files for each task.

It shows per-group count/size plus grand total, badges each download by source, and exposes per-item deletion, per-group “clear all” and image-cache clearing. Every destructive action asks for confirmation first. Group and item deletions use `DeleteDownloadTaskUseCase` for Bika (so worker cancellation and file cleanup follow the normal path) and `UnifiedDownloads.delete()` for unified tasks. Clearing the image cache never removes downloads, and deleting downloads never removes local favourites, watch history or account data. The old `feature/settings` storage and DNS screens remain in the repository for the full Bika app's own navigation.

## Settings and routing

`UnifiedRouting` is an app-local `SharedPreferences` facade (`unified_native_settings`) holding only unified-shell choices:

- `selectedJmHost` / `selectedPixivBase` (nullable = auto fallback order);
- `recentSearches` (newline-separated local history).

`NativeSettingsCenter` is a categorized native hub covering appearance, content privacy, cache/downloads, network, three-source settings and app/about. Its source settings page renders Bika, JMComic3 and Pixiv Viewer in the same `SourceSettingsCard` treatment: each has an accent bar, badge, source-only subtitle and its own controls inside the card. Bika exposes its account/list/log switches there; JM and Pixiv link to their bundled web-specific settings without changing the other source. The routing page uses the same card component for all three sources, and the app-level `"storage"` overlay renders `UnifiedStorageScreen` (see above).

`NativeRoutingCenter`:

- JM: loads `availableHosts()` from the native client; selecting one persists it, reorders native requests to try it first, and pushes `localStorage.apiUrl = "https://<host>/"` + reload to an existing JM WebView.
- Pixiv: lists native client bases; selecting one persists it, reorders native requests, and writes `localStorage.HIBIAPI_BASE` + reload to an existing Pixiv WebView.
- Bika: the same source card embeds `DnsSettingsViewModel` directly (refresh candidates and test, apply lowest-latency API/image pair, restore default, or manually select an IP). The unified routing centre no longer opens `DnsSettingsScreen` as a separate `bika_dns` overlay; that screen remains for Bika's full app. `DnsSettingsViewModel` still performs the native resolver/host-probe calls and writes the shared `network.dns` preferences.
- JM/Pixiv latency tests: `测试全部线路延迟` starts concurrent `measureLatency` calls for every JM host or Pixiv node, fills each row with `ms` or `超时 / 不可用`, and shows a fastest-successful hint. Tests send one real search request per line with the client's ~14 s call timeout and never change the selected route. Bika's “应用最低延迟” is an explicit user action; automatic “pick fastest” is still not implemented for JM/Pixiv.
- All three cards show the current selection and a collapsed candidate list. Expanding a card reveals its route choices; collapsing never changes the persisted selection, so Bika's long DNS list can no longer push JM/Pixiv off the first screen.

## GitHub update checking (v0.11)

`UnifiedUpdate.kt` is a public-GitHub API client with no login token. `GitHubUpdateChecker.check()` reads `GET https://api.github.com/repos/lsz5h/sanyuanse/releases?per_page=50` anonymously, ignores drafts, parses tags with `parseSanyuanVersion`, chooses the highest semantic version, and records each asset's `browser_download_url`, size and optional `digest`. Since v0.13 the parser is pre-release aware: `v0.13.0-beta.1` is `0.13.0` stage beta number 1, ordered `alpha < beta < rc < stable`, with numeric identifiers (`beta.2 < beta.10 < final`); malformed or unknown suffixes are ignored. It compares that with `SANYUANSE_VERSION` (currently `v0.15.1-beta.1`; upstream `versionName` stays `1.11.28` for package/display continuity). When an update exists it selects the asset whose filename ends with `-<Build.SUPPORTED_ABIS first supported>.apk` (or a universal APK). Since v0.14.1 the update card is not browser-only: `UnifiedUpdateViewModel` accepts only `https://github.com/lsz5h/sanyuanse/releases/...` asset URLs, requires a user tap before downloading, streams the APK to the app's external files directory with a progress bar/percentage/bytes, verifies the API-reported size and SHA-256 digest when supplied, then changes the button to 安装 and launches the Android package installer via the existing FileProvider with `REQUEST_INSTALL_PACKAGES`/unknown-apps permission handling. No token is used and no download starts silently; the system installer always asks the user to confirm.

## Work-code search and diagnostics (v0.14.1)

`WorkCodeSearch.kt` runs before the keyword planner in `UnifiedSearchViewModel.submit()/submitQuery()`. Bare digits produce a code chip scoped to JM and Pixiv; 24-character hex (including all-digit 24-character values) targets Bika; `jm:` / `pixiv:` / `bika:`, `jm123` / `JM 123` and common 18comic/JM, Pixiv and Picacomic URLs are parsed. `SearchIntent.workCodeIdFor(source)` feeds `JmSearchClient.codeItem` (album endpoint + resolved cover host), `PixivSearchClient.codeItem` (illust detail) or Bika `getComicDetails`; the result is a normal `UnifiedSearchItem` (one result, no pagination). The first source that returns a result receives focus, and `UnifiedSearchScreen` shows a notice when both JM and Pixiv find the numeric code. `UnifiedDiagnostics` builds the small privacy-safe text copied from the feedback card in `NativeSettingsScreen`; it includes build/device/route facts only.

Since v0.14.2, `UnifiedUpdatePending` persists the verified APK's tag, path, total bytes, auto-install flag and awaiting-permission flag in SharedPreferences. Android kills the app when the per-app unknown-apps permission changes on first grant; `MainActivity.onResume()` calls `resumePendingInstallIfAllowed()` so the installer opens automatically once permission is granted, and `UnifiedUpdateViewModel` restores the downloaded/“安装” state from the same record. The auto flag is cleared when the installer starts so cancelling and returning does not loop.

## Compact UI (v0.11.1)

`UnifiedSearchScreen` deliberately has no page title/subtitle anymore: the top area is just the search field (12 dp side padding, 4 dp top). When no query is submitted, `SearchIntro` renders only compact recent-search chips and keyword suggestion chips; the large explanatory cards were removed. After a search, `SearchResults` goes straight to a compact 3-tab source row (no duplicate query/count header); counts live inside the tabs and the footer handles load-more state. The grid uses 12 dp side padding, 10 dp gaps, a 148 dp adaptive column minimum; `UnifiedResultCard` uses 6 dp padding and a 0.70 poster aspect ratio so cover art occupies more of each card. `UnifiedBottomBar` uses a 50 dp inner height, 3 dp vertical margin, 24 dp corners and 22 dp icons. The same pass removed slogan/explanatory paragraphs from the Home hero, Mine/History/Detail screens and Settings hub while keeping content warnings, step hints and legal/about text. Note: the `docs/assets/screenshots/{search,sources,settings}.png` files were captured from the v0.14.0-beta.1 development build for UI review; public behavior is the same native shell.

## Layered back handling (v0.13)

`UnifiedRoot` owns the app-level stack for overlays (`settings` → `routing`, storage/update/about, history/favorites/downloads, Bika login) and for unified Search/Mine, which return to Home instead of closing the Activity. `NativeDetailScreen` handles reader-vs-detail back and the WebView source handles browser history before returning Home.

For the full Bika source, the host checks the current Bika stack depth (`contentBackStack` when logged in, `authenticationBackStack` when logged out). A host `BackHandler` is enabled only at depth 1, so BikaApp's NavDisplay keeps priority for inner pages and the dashboard drawer; at Bika's root the host returns to unified Home. The former `bikaLaunchedFromSearch` flag and its outer unconditional handler were removed when unified login stopped switching to the full Bika tab.

## Assets and branding

The app icon is generated from the three source logos into a red/yellow/blue radial clock-like three-part composition with 120° sectors. Sources are credited in THIRD_PARTY_NOTICES. The working title and icons may change; the package id `com.shizq.bika.unified` is intentionally distinct from official Bika so both can coexist.

## Deliberately omitted from Git

- All web bundles under `app/src/main/assets/web/{jm,pixiv}` (see BUILDING).
- Upstream `app/appkey.jks` was removed from the public tree; debug builds use local/env signing as described in BUILDING.
- Any built APKs, Gradle caches/tools, account state, or local paths.

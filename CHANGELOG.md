# Changelog

> **Name change:** The project was originally called **合漫 / Heman**. It was renamed to **三原色 / Sanyuanse** at `v0.6.0-alpha`; older release tags and commit messages keep the historical name.

This is an early source repository. Versions before `v0.4.2-alpha` were developed locally and are recorded here for context; the public source snapshot starts at `v0.5.0-alpha`.

## v0.15.1-beta.1 — 2027-01-02 (multi-chapter reading, covers and resilient image loading)

> 很抱歉，之前的问题影响了你的使用：多话作品只能读到第一话，有些封面和图片也会在线路变化后消失。也谢谢你的反馈和耐心——这个版本把章节读取、封面和图片线路重试补成了一套更可靠的链路。

**Release status**

- Patch beta: `versionCode` 90 → **91**, `SANYUANSE_VERSION` `v0.15.0-beta.1` → **`v0.15.1-beta.1`** (upstream `versionName` stays 1.11.28). Published as the latest GitHub release; the public download is the **clean** release build without JMComic3 / Pixiv Viewer web bundles, signed with the same release key as v0.9–v0.15.0.

**JM / Pixiv / Bika chapter reading**

- JM series: parse `series` into the shared chapter list, show `N 话 · 共 M 页`, fetch pages by chapter id, keep per-chapter progress, and use the same continue-reading, download-current-chapter, auto-next and skip-read flows as Bika. Series downloads are keyed by the series id and carry the chapter metadata.
- Pixiv manga series: fetch the complete `illust_series` list in chronological order, show the series title / chapter count and let users select chapters with independent progress and next-chapter navigation. If the series lookup fails, the current chapter stays readable and a retry action is shown instead of silently treating the work as a single chapter.
- Bika: the chapter list is mapped to the shared chapter UI. If the chapter endpoint fails, the detail falls back to order-only chapters derived from the work's episode count instead of showing “暂无可读章节” for a work that has episodes.
- Opening a series detail no longer erases the last-read chapter; home “继续阅读” shows the chapter title and saved page. JM/Pixiv/Bika now use the same chapter list, selection and per-chapter progress model.

**Covers, image hosts and retries**

- JM covers are rebuilt from the API host that just returned the album response instead of trusting a host-specific URL cached in history; the fresh cover is written back to history and reused when opening chapters.
- JM page and download images use a shared mirror table (`JmImageHosts`) and retry across mirrors with the same path and query. Search / recommendation covers fall back to the working API host; home continue-reading, recommendations, history, favourites, the downloads list and search cards use a cover fallback host.
- Network detection no longer requires Android's `VALIDATED` capability for retry and messaging paths; partial-connectivity networks are treated as online, so reader page reload and host switching are attempted instead of being blocked as “offline”.
- Added tests for image host ordering/fallback and Bika chapter fallback.

**Verification**

- Full JVM suite: app **290/290** + `core:network` **61/61** = **351/351**, zero failures.
- Emulator: JM `1028670` (45 chapters / 514 pages) reads chapters 2/3 with the correct page counts, resumes at the saved chapter/page, and supports auto-next and skip-read; chapter 5 download completes 15 pages. Pixiv series `340649` (35 chapters / 200 pages) and single work `154105794` (36 pages), plus a Bika 11-chapter work, still list and read correctly. Detail/home covers verified; image mirror and cover fallback paths are unit-tested and probed against real mirrors.

## v0.15.0-beta.1 — 2027-01-02 (reader, routing, search/home/download polish)

**Release status**

- Minor beta: `versionCode` 89 → **90**, `SANYUANSE_VERSION` `v0.14.2-beta.1` → **`v0.15.0-beta.1`** (upstream `versionName` stays 1.11.28 for package/display continuity). Published as the latest GitHub release; the public download is the **clean** release build without JMComic3/Pixiv Viewer web bundles.
- This is the largest post-v0.14.2 feature batch: reader completion, health-based automatic routing for all three sources, home update flow, search filters/counts, download queue controls, local backup, first-run notice and unified offline messages.

**Reader**

- The phone-shaped mode button was removed; the gear is the only reader-settings entry. The sheet is grouped into 阅读方式 / 自动阅读 / 背景与亮度 / 显示 / 条漫排版 / 手势与翻页 / 章节 / 阅读预设 and includes restore-defaults.
- New display controls: six page backgrounds (black / dark gray / gray / white / sepia / green), 0–60% screen dimming, show-page-number and keep-screen-on switches, webtoon page gap 0–24 dp and side padding 0–32 dp.
- New navigation controls: default / inverted / menu-only tap zones with a three-column visual preview, hardware volume-key paging with optional inversion, and per-work reader-mode overrides that can be cleared to follow the global setting again.
- New reading features: conservative automatic white-border cropping, two-page spreads in horizontal LTR/RTL modes, opt-in automatic webtoon/paged detection from the first page's aspect ratio, three saved reader presets (apply / overwrite / delete), a full-screen zoom overlay (double-tap or “立即放大当前页”, pinch 1–5×, drag, fit screen/width/height), grayscale E-ink mode, automatic next-chapter continuation, skip-read chapters, and sampled jump-page thumbnails.
- Bika chapter reads now record total pages per chapter; “跳过已读章节” compares the chapter's own saved page with its own total instead of relying on the single per-work watch-history row.

**Home, search and downloads**

- Home adds “继续阅读” (six most recent works with saved page progress) and a Bika “收藏更新” feed. Favorite records persist the last seen chapter count/update timestamp; checking shows total chapters/date or a “新增 N 话” badge and can be refreshed manually.
- Search type-ahead/intro copy is shorter. A filter sheet (search field → 筛选) provides Chinese-only, result-source selection and Pixiv R-18/R-18G/AI filters. Per-source counters use one `loaded/total` format; Pixiv shows `loaded/?` while a next page exists, then `loaded/loaded` when finished.
- Unified downloads gain pause/resume with completed pages preserved, a current-chapter download action in Bika reader settings, and a “优先” button for waiting tasks. Priority moves a pending task to the queue head and UI top but does not preempt an active transfer; the default queue remains FIFO with the user's 1–5 concurrency limit.

**Automatic routing**

- JM, Pixiv and Bika share a route-health engine: successful routes are preferred, failures enter cooldown, and all-cooling states still keep candidates available in recovery order.
- Pixiv's six HibiAPI nodes automatically rank by health/last success/latency, use 60-second failure cooldowns (10 minutes for rate-limit responses), and record the last successful node. JM's health state is unified with the same engine.
- Bika automatically selects API/image direct-IP pairs for the same line, applies them atomically, clears idle connections when switching, retries a failed read once on the next line (writes are not retried), and orders image hosts by shared health.
- JM and Pixiv last-good routes persist across processes; Pixiv's bundled WebView automatically mirrors the current healthy node into `HIBIAPI_BASE`. The routing center keeps showing the current automatic line/last successful node and still supports manual priority.

**Local data, notices and offline copy**

- Local JSON backup/restore (系统文件选择器) covers local favorites, watch history, saved searches, reader preferences/progress/per-work mode, Pixiv content filters, theme accent and cache mode. Account sessions, route choices and downloaded image files are excluded; import shows a confirmation summary and replaces the included data.
- First launch now shows a seven-section 《使用须知》 (18+ notice, unofficial sources, account/platform risk, human–AI collaboration, data/backup/third-party services, usage/install limits, responsibility). The checkbox must be accepted before entering; back exits; acceptance is versioned and can be reviewed from 关于与开源声明. Added `DISCLAIMER.md`, `COPYRIGHT.md`, `PRIVACY.md` and README notice links.
- Home, search, detail, reader page loading, unified downloads and in-app update download now replace low-level connection errors with “当前网络不可用，请检查网络连接后重试。”. Home keeps its existing-content variant (“…已保留上次加载的内容。”), and search load-more uses the same keep variant. Bika login keeps its existing friendly offline message.

**Verification**

- Full JVM suites passed **335/335**: app **274/274** and `core:network` **61/61**, with zero failures/errors. New suites include `BikaChapterSkipTest` 3, `PixivRouteHealthTest` 2, `UnifiedConnectivityTest` 3, plus the existing `RouteHealthTest`/`BikaRoutePlannerTest` and reader/search/library tests.
- Emulator verification included: auto-detection switching a paged juan to RTL; preset save/reset/apply/delete; tap-zone preview matching RTL; zoom overlay open/fit/close; E-ink toggle; search Chinese-only counts (Bika 10→3, JM 48→12, Pixiv unchanged); unified `loaded/total` counters; local backup export/import; first-run gate and about-page review; automatic next chapter (194/194 → chapter 2); skip-read (chapter 2 at 204/204, chapter 1 at 194/194 → chapter 3); download chapter pause 33/105 → resume 37/105 and queue priority (chapter 4 paused at 100/125, prioritized chapter 6 started 1/122 while chapter 5 waited); Pixiv WebView `HIBIAPI_BASE`; persisted last-good after process restart; and real iptables blocking of `hibi-nx.fly.dev` causing a refresh to switch Pixiv to `api.cocomi.eu.org`.
- Offline airplane-mode verification: Home refresh showed the keep-content offline message, JM search showed the unified message instead of `Failed to connect…`, and detail showed `详情加载失败 / 当前网络不可用…`.
- Clean release build on the NAS (`systemd` scope 8G/9G/1G, Gradle heap 4096m) completed in **2m27s** after the larger v0.15 codebase exceeded the previous 7G memory cap (the first attempt was OOM-killed at 12m36s, no compile failure). It is signed with the existing Sanyuanse release key; asset sizes/SHA-256 are recorded below.

**Clean release artifacts** (release-key signed; certificate `c579329e…b561c8`)

| Asset | ABI | Size | SHA-256 |
|---|---|---:|---|
| `sanyuanse-v0.15.0-beta.1-clean-arm64-v8a.apk` | arm64-v8a | 6,956,525 bytes | `6f6c9b3533f03def73e65fdad1804e183ed8b2a0d912dddb08e75ec9593814b3` |
| `sanyuanse-v0.15.0-beta.1-clean-armeabi-v7a.apk` | armeabi-v7a | 6,956,529 bytes | `926f364c0d8b44499ac245daf6351822111e604a8a8f791c548349d8efc20a82` |
| `sanyuanse-v0.15.0-beta.1-clean-x86_64.apk` | x86_64 | 6,956,519 bytes | `1d388a4d0aa7d43a617712dbf4c2d61b9308c50de6e271f1005399e2b12b5f68` |

- All three APKs passed v2/v3 verification with `versionCode 90` / `versionName 1.11.28`; each contains only `assets/web/README.md` (0 JM/Pixiv web entries), and the DEX contains `v0.15.0-beta.1`.

## v0.14.2-beta.1 — 2027-01-02 (resume pending in-app update after permission restart)

**Release status**

- Patch beta: `versionCode` 88 → **89**, `SANYUANSE_VERSION` `v0.14.1-beta.1` → **`v0.14.2-beta.1`** (upstream `versionName` stays 1.11.28 for package/display continuity). Published as the latest GitHub release; the public download is the **clean** release build without JMComic3/Pixiv Viewer web bundles.
- Fixes the first-time unknown-apps permission gap in v0.14.1's in-app updater and tunes the clean release build memory defaults (a full R8 build drops from 3h34m55s to **2m53s**).

**In-app update permission restart**

- New `UnifiedUpdatePending` persists the verified APK's tag, file path, total bytes, auto-install flag and awaiting-permission flag in SharedPreferences with synchronous commit.
- `UnifiedUpdateViewModel` records the download before opening the system permission page and restores the downloaded/“安装” state on a fresh process.
- `MainActivity.onResume` calls `UnifiedUpdatePending.resumePendingInstallIfAllowed()`: on Android 8+ the per-app “安装未知应用” permission change kills and restarts the app, so returning to the app now automatically opens the system installer once permission is granted. The auto flag is cleared when the installer starts, so cancelling and returning does not loop. The ViewModel no longer launches the installer from its resume callback; it only syncs the UI state from the persisted record.

**Release build tuning**

- Defaults in `scripts/release.sh` changed to `GRADLE_HEAP=4096m`, `MemoryHigh=6G`, `MemoryMax=7G`, `MemorySwapMax=1G` (previously 2560m / 4G / 6G / 512M). The larger R8 heap and scope avoid severe GC/reclaim thrash; a full clean release build (`633 tasks: 25 executed, 608 up-to-date`) now completes in **2m53s** (build step 174s, total including signing 176s), versus 3h34m55s for v0.14.1. The SYYS_* overrides remain available and the local script backup was updated.
- Local artifacts are in `artifacts/v0.14.2-beta.1-unsigned` and `artifacts/v0.14.2-beta.1-clean-signed`.

**Verification**

- Targeted JVM tests: `SearchKeywordPlannerTest` 20, `UnifiedUpdateVersionTest` 6, `WorkCodeSearchTest` 8 — **34/34 passed**. Debug build compiled and installed.
- First-time permission persistence E2E: `REQUEST_INSTALL_PACKAGES` was reset to default; a data-preserving dev build whose in-app version was temporarily spoofed to v0.14.0 detected the published v0.14.1 release. Tapping “下载更新” opened `ManageAppExternalSourcesActivity`; toggling Allow killed and restarted the process; pressing back then automatically opened `PackageInstallerActivity` within **0.7s**. Cancelling and waiting did not re-open it, and existing app data was untouched. The release-signed v0.14.1 asset was the download target; installing it over the test-signed build was not attempted in this pass (signature mismatch remains expected).
- Clean release APK: v2/v3 valid, certificate SHA-256 `c579329e37941b3c3d4139dc024b5e00104772c52671635471ae20b4ccb561c8`, `versionCode 89`, `versionName 1.11.28`; DEX contains `v0.14.2-beta.1` and `unified_update_pending`; each APK contains only `assets/web/README.md` with **0** JM/Pixiv web entries.
- Authenticated Bika login/session recovery and physical-phone testing were not part of this pass; the clean APK was not installed over the data-bearing dev emulator.

**Clean release artifacts** (release-key signed; certificate `c579329e…b561c8`)

| Asset | ABI | Size | SHA-256 |
|---|---|---:|---|
| `sanyuanse-v0.14.2-beta.1-clean-arm64-v8a.apk` | arm64-v8a | 6,874,605 bytes | `c00733f601f9281d2c33c54e1121671736c26c34a6dda5d18d3bcb412b125b4d` |
| `sanyuanse-v0.14.2-beta.1-clean-armeabi-v7a.apk` | armeabi-v7a | 6,874,609 bytes | `38f7d7159eb7c32b11ddf5fce3fbb9ebd007d60928e7311678931cf91f217fcb` |
| `sanyuanse-v0.14.2-beta.1-clean-x86_64.apk` | x86_64 | 6,874,599 bytes | `7105e1bfcc1781c2140db3e8ab2aef4a74ca1e9bff6a01cf91a35064e8b5c137` |
## v0.14.1-beta.1 — 2027-01-02 (work-code search, in-app feedback/diagnostics and update installer)

**Release status**

- Small follow-up beta: `versionCode` 87 → **88**, `SANYUANSE_VERSION` `v0.14.0-beta.1` → **`v0.14.1-beta.1`** (upstream `versionName` stays 1.11.28 for package/display continuity). Published as the latest GitHub release; the public download is the **clean** release build without JMComic3/Pixiv Viewer web bundles.
- Adds three focused features: work-code search for JM/Pixiv/Bika, in-app feedback & support with copyable diagnostics, and in-app update download progress with system-installer handoff.

**Work-code search**

- New `WorkCodeSearch.kt` recognizes work codes before normal keyword planning: bare digits query JM and Pixiv with the same id; 24-character hex (including all-digit 24-char values) targets Bika; `jm:` / `pixiv:` / `bika:` prefixes, `jm123` / `JM 123` spellings and common 18comic/JM, Pixiv and Picacomic artwork URLs are accepted. Unknown URLs and ordinary words still use normal search.
- `JmSearchClient.codeItem` uses the native album endpoint and resolves a temporary cover from the configured image host; `PixivSearchClient.codeItem` uses the native illustration-detail endpoint; Bika uses its authenticated `getComicDetails`. Results become the same native result cards and open the normal native detail/reader.
- Bare numeric searches run JM and Pixiv concurrently. The view focuses the first source that returns a work; if both find the code, both tabs keep their counts and a notice says “这个数字代号在 JMComic3 和 Pixiv 都有结果，点上方来源切换查看。” Code-aware empty/error states hide the generic web-search fallback; search history and saved searches re-run the code chip.

**Feedback & diagnostics**

- `设置中心 → 应用与关于 → 反馈与支持` adds 问题反馈 / 功能建议 GitHub Issue-form entries (`bug_report.yml` / `feature_request.yml`) and 复制诊断信息.
- `UnifiedDiagnostics` copies only app version, `versionCode`/`versionName`, build type, package id, device manufacturer/model, Android release/API, supported ABIs, locale and the selected public JM/Pixiv route hosts. It intentionally excludes accounts, tokens, cookies, history, downloads and content titles; the UI warns not to post sensitive data.

**In-app update download & installer**

- `UnifiedUpdate.kt` now reads the GitHub asset `digest` field and exposes `isTrustedUpdateAssetUrl` (only `https://github.com/lsz5h/sanyuanse/releases/...`). The update card keeps the anonymous semantic-version check and release-notes digest.
- `UnifiedUpdateViewModel` downloads the selected ABI asset in-app to external app files: progress bar, percentage and downloaded/total bytes; it rejects non-2xx responses and untrusted URLs, checks the API-reported size and SHA-256 digest when GitHub supplies one, deletes partial files on failure, and starts only after the user taps “下载更新” (never silently).
- When the download is verified, the button becomes “安装” and the system package installer is launched through the existing FileProvider (`ACTION_VIEW` + `application/vnd.android.package-archive`). Android 8+ unknown-apps permission is checked; when missing the app opens the per-app system setting and resumes the installer on return. Installation still requires the user's confirmation in the system installer. The development build is test-key signed, so installing a release-signed asset over it is expected to hit an Android signature mismatch; public builds signed with the release key upgrade normally.

**Verification**

- Targeted NAS JVM tests: `SearchKeywordPlannerTest` 20, `UnifiedUpdateVersionTest` 6 (including the new trusted-asset-URL case), `WorkCodeSearchTest` 8 — **34 passed, 0 failed**.
- Development-build emulator smoke (existing data preserved, no uninstall): `pixiv:153980464` → chip “Pixiv 153980464”, Pixiv tab 1 result (“年越しそば”); `jm:1503569` → JM tab 1 result; bare `1503569` → JM 1 / Pixiv 1 with the both-sources notice; Settings → 应用与关于 → 反馈与支持 renders, tapping 复制诊断信息 shows “已复制诊断信息”.
- Clean release build on the NAS via `scripts/release-run.sh HEAD v0.14.1-beta.1`: **BUILD SUCCESSFUL** (633 tasks; R8/minify full build took 3h34m55s under the memory-capped release scope; the earlier 70s repro was almost entirely cached). Signed with the existing release key: v2/v3 valid, certificate SHA-256 `c579329e37941b3c3d4139dc024b5e00104772c52671635471ae20b4ccb561c8`, `versionCode 88`, `versionName 1.11.28`; DEX contains `v0.14.1-beta.1`; each APK contains only `assets/web/README.md` with **0** JM/Pixiv web entries.
- In-app update E2E against the published `v0.14.1-beta.1` release: the data-preserving `v0.14.0-beta.1` debug build detected the x86_64 update; tapping “下载更新” showed the progress bar and button at **0% → 16% (1.05 / 6.56 MB) → 75% (4.92 / 6.56 MB)**; on completion the button switched to **安装** and the system PackageInstaller confirmation opened automatically. Because the installed build is test-key signed and the asset is release-key signed, tapping INSTALL correctly failed with `signatures do not match previously installed version` and left the installed app/data untouched. Known edge: on Android 8+, the first grant of the unknown-apps permission kills/restarts the app; pending download state is currently held only in the ViewModel, so the user taps “下载更新” once more after returning (permission is then granted and the next completion auto-launches the installer). Persisting pending install state was implemented in v0.14.2. Authenticated Bika login/session recovery and physical-phone testing were not part of this pass; the clean APK was not installed over the data-bearing dev emulator.

**Clean release artifacts** (release-key signed; certificate `c579329e…b561c8`)

| Asset | ABI | Size | SHA-256 |
|---|---|---:|---|
| `sanyuanse-v0.14.1-beta.1-clean-arm64-v8a.apk` | arm64-v8a | 6,874,605 bytes | `abfde40788d1daf7030a438831d0260bcea76c98f8512c126380a28699764c95` |
| `sanyuanse-v0.14.1-beta.1-clean-armeabi-v7a.apk` | armeabi-v7a | 6,874,609 bytes | `f684de63d0976d8ed7baf4148f155137de216206996a72e65ad1940081debde5` |
| `sanyuanse-v0.14.1-beta.1-clean-x86_64.apk` | x86_64 | 6,874,599 bytes | `7f27f7394d527f415664dc03fb48d36391d49e25d2d98a6d4c8754c6265ab338` |

## v0.14.0-beta.1 — 2027-01-01 (unified discovery, source-scoped search, local library/storage and launch branding)

**Release status**

- Second `beta` tag and still a development build: `versionCode` 86 → **87**, `SANYUANSE_VERSION` `v0.13.0-beta.1` → **`v0.14.0-beta.1`** (upstream `versionName` stays 1.11.28 for package/display continuity). Published as the latest GitHub release (same convention as previous alpha/beta builds); the public download is the **clean** release build without JMComic3/Pixiv Viewer web bundles.
- This release collects everything merged since `v0.13.0-beta.1`: unified three-source discovery, tag/saved searches, local favourites/downloads/offline reading, a larger offline dictionary and type-ahead, unified storage/source/routing pages, Bika image/DirectDns fallback, and the user-feedback fixes for search semantics, reader labels, redundant copy and launch branding.

**Source-scoped search semantics**

- `SearchChip` now carries an optional structured `field` (`author`, `team`, `language`, `text`) and `sourceScope`; saved searches persist both. Language aliases (中文/中文版/中文文字/汉化/汉化组/chinese/translated/translation and related spellings) apply only to Bika/JM and match title, tags, author, description and Bika's `chineseTeam`; Pixiv pure-image works are not rejected by a language chip.
- Semantic presets now take priority over dictionary tag lookups: typing `chinese` yields the language chip “中文” instead of the unrelated tag “中文文字”, while 无码/无修正, 全彩, 长篇 and 短篇 match equivalent wording. Unscoped presets keep their localized dictionary queries (for example 全彩 → フルカラー on Pixiv); language chips use “中文” on Bika/JM.
- Detail-page authors and translation teams are clickable (`SearchTokenActionSheet`) and become structured `author`/`team` chips scoped to their source; add-to-current, exclude and new-search actions share the same handoff. Bika `chineseTeam` is mapped into search/home/discovery items.
- Structured filters are verified locally even when they are the only/main chip (fixes standalone 中文 returning 728 unverified Bika items and LC整合汉化组 returning 654). Sources to which no selected chip applies issue no request and show “当前筛选不适用于 …”; the search view model tracks `scopeExcluded` per source.
- Empty results show a generic title, the number of raw results removed by extra conditions, removable filter buttons, retry, and the JM/Pixiv web-search fallback where applicable. Legacy saved “中文” tags stored as the dictionary tag 中文文字 are upgraded on decode; other saved tag chips keep their plans.
- Existing multi-keyword chip search, include/exclude pills, undo snackbar, named saved searches, detail tag-sheet add/exclude/new-search and dictionary type-ahead/fuzzy candidate chooser remain. The offline dictionary now contains 3,617 entries (867 base + 2,750 Danbooru-derived extra).

**Unified discovery**

- New bottom `发现` destination (首页 / 发现 / 搜索 / 我的): three source tabs, 榜单/频道 views and a shared result grid that opens the native detail/reader. Bika has 日/周/月榜 plus 推荐, 最近更新, 随机 and built-in channels (login required, no anonymous requests); JM has 周/月/总排行 plus categories and hot tags; Pixiv has 日/周/月/男性向榜 plus trending tags. Source/view selection keeps independent state and channel chip scroll resets on change.

**Local library, downloads and storage**

- Local favourites (source-filterable, “继续阅读” from watch history) and unified download/offline reader first version; details put 收藏 and 下载 in one action row. JM/Pixiv download whole works and Bika downloads the selected chapter; queue honours shared Wi‑Fi-only/max-concurrency settings and resumes pending tasks on the next app launch (no CBZ export, WorkManager or foreground service yet).
- Unified storage page combines Coil image cache, Bika native downloads and unified downloads with per-item/per-source/clear-all confirmations; clearing image cache leaves favourites and offline files untouched. Bika native downloads and unified downloads now share the same Wi‑Fi-only/concurrency settings.
- Bika page reading and unified downloads share Bika's image client, DirectDns and fallback host table; `BikaImageHosts` keeps one last-known-good host state across Coil, page loading and downloads.
- Unified native source settings and routing cards for Bika/JM/Pixiv; Bika DNS candidates, latency, apply-lowest and restore-default are embedded in its card. JM/Pixiv candidates are collapsed by default and their latency tests remain advisory.
- Home pull-to-refresh uses per-source limits (Bika 8 s, JM/Pixiv 10 s), keeps failed shelves with a notice, prioritises Bika weekly over random, and always resets the spinner; tab switches no longer force a reload.

**Reader, detail and branding**

- The shared manga reader and loading state now use the same source label (`哔咔 BIKA`, `JMComic3`, `Pixiv Viewer`); Bika manga no longer flashes `JMComic3`. Reader-settings intro copy was removed.
- Pixiv illustration results open the native image-pager detail with title, artist, tags and description in one page; Pixiv manga keeps the shared reader. Bika chapter selection/resume, JM route health and reader progress remain.
- New cream-backed tricolor pinwheel mark replaces the 汉字“三” brand icon on Home and is used by the system/Compose launch screens, with neutral `splash_light`/`splash_dark` system backgrounds and a short Compose launch overlay (mark, 三原色 title, source line). The desktop launcher icon remains the earlier pure-tricolor clock-style mark. Repeated or overlong copy was removed from Discover, source settings, routing, storage/cache and reader settings.

**Verification**

- Targeted NAS JVM tests: `SearchKeywordPlannerTest` 20, `UnifiedHomeFeedTest` 7, `UnifiedLocalLibraryTest` 6, `UnifiedSearchSemanticsTest` 6, `UnifiedUpdateVersionTest` 5, `UnifiedDiscoverOptionsTest` 4, `JmRouteHealthTest` 3, `UnifiedStorageScreenTest` 3 — **54 passed, 0 failed**.
- Data-preserving development-build smoke on the Android 11 x86_64 emulator: standalone 中文 → Bika 18 / JM 66 / Pixiv scoped-out; standalone 汉化组 `LC整合汉化组` → Bika 20; `frieren zzzzzz` → “有 51 条原始结果，但被附加条件过滤” and removing the chip restored three-source results; Bika detail team chip → 全新搜索 works; Bika reader top bar shows “哔咔 BIKA · 条漫”; Discover shows no repeated hint rows; source/storage/routing copy cleanup confirmed; cold-start frames show system splash → brand overlay → Home. The existing emulator data (favourites/downloads/history) was not removed.
- Clean release build on the NAS (`:app:assembleRelease`, 10m07s) was signed with the existing release key: v2/v3 valid, certificate SHA-256 `c579329e…b561c8` (`CN=Sanyuanse`), public cert SHA-256 `c3c56cf7…487364`. `aapt2` reports `com.shizq.bika.unified`, `versionCode 87`, `versionName 1.11.28` for all three ABIs; DEX strings contain `v0.14.0-beta.1`; each APK contains only `assets/web/README.md` with **0** JM/Pixiv web entries.
- Authenticated Bika login/session recovery and physical-phone touch/performance were not exercised in this pass; the clean APK was not fresh-installed over the data-bearing dev emulator.

**Clean release artifacts** (release-key signed; certificate `c579329e…b561c8`)

| Asset | ABI | Size | SHA-256 |
|---|---|---:|---|
| `sanyuanse-v0.14.0-beta.1-clean-arm64-v8a.apk` | arm64-v8a | 6,858,221 bytes | `2e1e3b7fa7233e157bb184fde76b4d3de68da9b780bcf87c73072d2c2ad96a7b` |
| `sanyuanse-v0.14.0-beta.1-clean-armeabi-v7a.apk` | armeabi-v7a | 6,858,225 bytes | `90c356bde8e060a0735a646a60c7f473afae42895fa2ccb732a96f12e6a2de92` |
| `sanyuanse-v0.14.0-beta.1-clean-x86_64.apk` | x86_64 | 6,858,215 bytes | `52fd9b7ae22059fe45914a301056cf7d04f4d44b1c902a6b2a80c75da651fe43` |

## v0.13.0-beta.1 — 2026-12-31 (native home feed, flat theme, Bika inside the shell and navigation/session fixes)

**Release status**

- First `beta` tag and still a development build: `versionCode` 85 → **86**, `SANYUANSE_VERSION` `v0.12.0-alpha` → **`v0.13.0-beta.1`** (upstream `versionName` stays 1.11.28). The public download is still the **clean** release build without JMComic3/Pixiv Viewer web bundles; the full native Bika source remains available as the explicit full-app entry.
- `UnifiedUpdate.kt` now parses pre-release ordering instead of ignoring suffixes: `alpha < beta < rc < stable`, with numeric pre-release identifiers (`beta.1 < beta.2 < beta.10 < final`). New `UnifiedUpdateVersionTest` covers parsing, stage order, numeric ordering and malformed tags. This lets a later beta or stable release supersede this build in the in-app update checker.
- This beta is published as a normal Latest release (same convention as the previous alpha builds); the version string and release title still identify it as a development beta.

**Home and visual language**

- Added `UnifiedHomeViewModel` / `UnifiedHomeScreen`. Home is now a content page: brand + search at the top, a mixed-source 今日推荐 hero carousel, then one shelf per source — Pixiv daily ranking (20), JMComic3 `random_recommend` (20), and Bika weekly leaderboard when logged in. When logged out, Bika is not requested (its endpoints answer 401) and Home shows a login hint. The original full-app entries remain at the bottom under 来源与完整应用.
- New neutral-base flat theme and eight accent colors (`SanyuanseTheme`), including flatter bottom bar, home, mine, search tabs and result cards. The manga reader hides controls and system bars while reading; only a small time/battery capsule stays at the top right.
- Bika's local settings are reachable from the unified settings hub without logging in, including DNS/direct-routing, blocked tags, night mode, font size, screenshot protection, download limits and logs.

**Bika inside the unified shell**

- `BikaLoginOverlay` hosts Bika's existing login/registration navigation inside a unified overlay, using the same authentication state machine but without mounting the full `BikaApp` content graph. Home's “去登录” and unified search's “去哔咔登录” open it; a successful login closes the overlay and returns to the page that requested it. Search retries its Bika section once after login.
- Full native Bika remains deliberately available from 来源与完整应用 and the source switcher. Opening it is an explicit choice; ordinary login/settings flows no longer redirect there. In Bika local settings, logging out stays in unified settings. Home's Bika shelf failure now says “重试” instead of opening the full app. Removed the old `bikaLaunchedFromSearch` interception.
- Fixed session expiry: anonymous 401 responses no longer clear a token. Bika's 401 session termination is guarded, and when “记住密码” was used the saved encrypted credentials may restore the session once; explicit logout disables that recovery until the next manual login.

**JM routes, covers and stability**

- JM covers: search results have an empty `image` field. Covers are now built from JM `/setting` image hosts + `/media/albums/{id}_3x4.jpg?v={update_at}`, probed against a real cover, cached and reused by search and the home feed. Debug logs expose only host/count information, not works.
- `JmRouteHealth` remembers the last successful JM host and measured latency, moves failed hosts behind healthy ones during a 60-second cooldown, refreshes the host list every 30 minutes and supports per-chapter retry with fallback hosts.
- Back navigation: system back now returns to Home from unified Search/Mine and the root of the full Bika source instead of closing the Activity. Bika's own NavDisplay still consumes back while its inner stack or drawer is open. Overlays (settings → routing → Bika DNS), native detail/reader, and JM/Pixiv WebView history retain their own layered back behavior.

**Verification**

- JVM unit tests: `SearchKeywordPlannerTest` 10/10, `JmRouteHealthTest` 3/3, `UnifiedUpdateVersionTest` 4/4 — **17 passed, 0 failed** on the NAS JVM.
- Clean release-signed `x86_64` fresh install on the Android 11 emulator: versionCode 86; Home loaded 今日推荐, Pixiv 日榜 (20) and JMComic3 随机推荐 (20); Bika showed “登录后加载周榜与随机推荐 / 去登录”; that action opened the unified Bika login overlay (BIKA / 请登录您的账号 / 立即注册 / 返回), and Back returned to Home. The full Bika entry still opened Bika's own auth screen; Back at its root returned to unified Home. The clean package contains only `assets/web/README.md` (no JM/Pixiv web bundles).
- Login was not submitted with real Bika credentials in this clean run, so successful authenticated login/session recovery still requires a real-device pass. The internal full build was also tested separately with its private web bundles; it is not attached to the public release.

**Clean release artifacts** (release-key signed; certificate `c579329e…b561c8`)

| Asset | ABI | Size | SHA-256 |
|---|---|---:|---|
| `sanyuanse-v0.13.0-beta.1-clean-arm64-v8a.apk` | arm64-v8a | 6,493,551 bytes | `bc479754bd53b0092cd46d0c7a4c948f6af567ea9b67d32ccaf75c6511e30485` |
| `sanyuanse-v0.13.0-beta.1-clean-armeabi-v7a.apk` | armeabi-v7a | 6,489,459 bytes | `ac865c3b2f713c15e26c6ec5f2c7f4110f3e3c01e16a0b517506af884ca48506` |
| `sanyuanse-v0.13.0-beta.1-clean-x86_64.apk` | x86_64 | 6,489,449 bytes | `b635f0a33c580fd8e817e1bf3a468869cb0c342a051d59fa67539be365cd4b02` |

## v0.12.0-alpha — 2026-12-27 (multilingual IP alias dictionary + type-ahead candidate chooser)

**Scalable dictionary instead of hardcoded aliases**

- Added `app/src/main/assets/search_aliases.json` (645,414 bytes, schemaVersion 1): **802 entries** — 550 anime, 241 manga, 9 game, 1 character, 1 tag — each with `id`, `display`, `type`, `titles{zh,ja,en,romaji}`, `synonyms`, and per-source `queries{bika,jm,pixiv}` (first = primary, later = fallbacks). Top-level `suggested` stays 原神 / 初音未来 / 蔚蓝档案 / Fate/stay night / 葬送的芙莉莲 / 同人.
- Added `scripts/build_search_aliases.py` (offline generator, uses only Python stdlib). Inputs: public AniList GraphQL popularity top 600 anime + top 600 manga with titles/synonyms; bangumi-data `dist/data.json` v0.3.242 (CC-BY-4.0) for zh-Hans/zh-Hant/en translations; 11 curated manual seeds for games/characters/tags (原神、初音未来、蔚蓝档案、Fate/stay night、崩坏：星穹铁道、崩坏3、明日方舟、绝区零、鸣潮、东方Project、同人). Manga gets Chinese from the matching bangumi-data anime entry or AniList Chinese synonyms; anime+manga/manual records are unioned by primary titles to avoid duplicate entries. Only titles/synonyms/aliases are stored — no synopsis, images, user data or machine translation. Source metadata and attribution are embedded in the JSON. Raw upstream datasets are not committed.
- `SearchKeywordPlanner` no longer contains hardcoded alias tables. It loads the asset via `init(context)` from `BikaApplication.onCreate`, builds `canonicalIndex`/`aliasIndex`, and exposes `suggestedLabels`, `plan(raw)`, `planById(id)`, `candidates(raw, limit)`, `isAmbiguous(raw)`.
- Lookup normalization is NFKC + case-fold + punctuation/space-insensitive (`Fate/stay night` ≡ `fate stay night` ≡ `FateStayNight`; full-width input normalizes too). `plan(raw)` auto-maps only an exact canonical label or a unique alias of at least 3 chars; short/generic and ambiguous aliases are not guessed. `planById` lets a tapped candidate resolve even short/ambiguous aliases. Unknown free text passes through unchanged.
- Type-ahead candidates: CJK queries match anywhere in titles/aliases; Latin queries match whole-word prefixes, then 4+ char substrings (fix: `fma` matches only the two FMA works, no longer "of magic"/"of massacre"/"of march"; `鬼灭` → 鬼灭之刃; `frieren` → 葬送的芙莉莲 + second season).
- `UnifiedSearchScreen` adds a compact `SearchCandidatePanel` below the search field when the typed query has candidates and isn't just the already-searched canonical label (or the raw text is ambiguous). Rows show canonical label + alternate Japanese/English subtitle; tapping calls `UnifiedSearchViewModel.submitCandidate(id)` → `beginSearch(planById(id))`, snaps the field/history to the canonical display and reuses the existing per-source primary/fallback pagination logic. Candidate panel is not added to results or permanent chrome.
- Existing v0.11.2 behaviors preserved: primary query per source, empty-first-page fallback, `appliedQuery` frozen for load-more/retries, canonical history normalization. `SearchKeywordPlanner` doc/version revised to v0.12.0; `SANYUANSE_VERSION` v0.11.2-alpha → **v0.12.0-alpha**, `versionCode` 84 → **85**, upstream `versionName` 1.11.28 unchanged.

**Verification**

- `SearchKeywordPlannerTest` expanded from 6 to **10 tests**, all passing on NAS JVM: asset loading, many-IP coverage (鬼灭/初音/frieren/进击), Miku per-source queries, NFKC/case/space normalization, unknown pass-through, Blue Archive mapping, Frieren mapping, self-resolving suggestions, ambiguous `fma` not auto-guessed but candidate id resolves, short generic alias candidate-only.
- Full debug build (NAS internal test key, not published) installed on Android 11 x86_64 emulator: typing `frieren` showed candidates 葬送的芙莉莲 (subtitle 葬送のフリーレン) and 葬送的芙莉莲 第二季; selecting the base searched as 葬送的芙莉莲 → JMComic3 356 / Pixiv 15. Typing `fma` showed only 钢之炼金术师 FULLMETAL ALCHEMIST and 钢之炼金术师 (with Japanese subtitles). Tapping the 初音未来 suggestion returned JMComic3 116 / Pixiv 27. Full artifact hashes: arm64 `0e61b02dad04bd2e9190674fdfaa8456f183c078ed6e748cc5c48d2543015a0d`, armv7 `542cefd9f75b55d69a8d7e5a0d3827eb94dcdeb7005f5b1eca866370f07adfbf`, x86_64 `ec435e7ce95bc323ff1fd04e5b4568e4a6a3594f53585122c8719583c6cd8517`.
- Clean public release build on NAS `:app:assembleRelease` 2m32s, signed with the existing release key (v2/v3 valid, cert `c579…61c8`): arm64-v8a 6,477,167 B `a33663bc42e47deba65d9c8ba04b95320e56ba38cf158d9f7fe522a841fbb589`; armeabi-v7a 6,473,075 B `31e9865f51690395584de07c35b83f34554c15daa70bdfcb634811c0aa671ca0`; x86_64 6,473,065 B `6cd165cf878849c34a1b9359d58edd2326c7014c813314eb860343df08fa9ec8`. APK contains `assets/search_aliases.json` (645,414 bytes) and DEX v0.12.0-alpha. Clean release-signed x86_64 fresh install: versionCode 85; typeahead `frieren` shows 葬送的芙莉莲 / 葬送的芙莉莲 第二季; tapping the base searched as 葬送的芙莉莲 with JMComic3 356 / Pixiv 15 (Bika error card on logged-out data).
- Docs updated: README feature list/attribution/verification; ROADMAP marks dictionary + typeahead done; SHOWCASE/SOURCES/ARCHITECTURE updated; `docs/assets/screenshots/search.png` refreshed to clean-v0.12 typeahead screenshot (105,722 bytes). No machine translation added; titles remain source originals.

## v0.11.2-alpha — 2026-12-27 (canonical search prompts + per-source language mapping)

**One canonical prompt, per-source query language**

- New `SearchKeywordPlanner.kt`: an offline, conservative alias table maps one canonical Chinese label / common alias to per-source query variants. No network translation, no model call.
- Suggested chips now use one consistent set: 原神 / 初音未来 / 蔚蓝档案 / Fate/stay night / 葬送的芙莉莲 / 同人. Removed the mixed 初音ミク label and the unreliable 韩漫 → Pixiv mapping; free-text 韩漫 still searches all sources unchanged.
- Examples: `初音未来` (or alias 初音ミク / Hatsune Miku) → Bika/JMComic3 primary `初音未来`, Pixiv primary `初音ミク` (fallback 初音未来, Hatsune Miku); `蔚蓝档案` → Bika/JM `蔚蓝档案`, Pixiv `ブルーアーカイブ` (fallbacks ブルアカ, Blue Archive, 蔚蓝档案); `葬送的芙莉莲` → Bika/JM `葬送的芙莉莲`, Pixiv `葬送のフリーレン` (fallbacks Frieren, 葬送的芙莉莲); Fate/stay night/fsn, 原神/Genshin Impact and 同人/doujin are also aliased. Input normalization uses NFKC + trim/collapse spaces + lowercase.
- `UnifiedSearchViewModel`: each search builds a `SearchQueryPlan` and sets `state.searchedQuery` to the canonical label (the search box snaps to it on submit). The first variant is primary. If a source's first page has zero visible items (or errors), the next variant is tried. Whichever variant succeeded is stored in `SourceSearchState.appliedQuery`; `loadMore`, retry-source and pagination reuse that exact variant, so results never switch language mid-list. Unknown queries pass through unchanged.
- `UnifiedRouting.recentSearches()` and `addSearchQuery()` canonicalize stored labels, so old `初音ミク` history chips show as `初音未来` and deduplicate against the canonical entry. New searches store the canonical label.
- Titles/authors remain the original metadata returned by each source; no machine translation was added (as agreed in the plan).

**Tests and builds**

- New `app/src/test/kotlin/com/shizq/bika/ui/SearchKeywordPlannerTest.kt`: 6 tests covering canonical suggestion labels, per-source primaries, case/width/space normalization, unknown query pass-through, Blue Archive mapping and self-resolving suggestions. NAS `:app:testDebugUnitTest --tests com.shizq.bika.ui.SearchKeywordPlannerTest`: 6 tests, 0 failures/errors.
- Full debug build (NAS internal test key, not published) installed on Android 11 x86_64 emulator: search intro shows 原神 / 初音未来 / 蔚蓝档案 / Fate/stay night / 葬送的芙莉莲 / 同人; tapping 初音未来 → JMComic3 116 / Pixiv 30; old recent chip 初音ミク appeared normalized as 初音未来. Full hashes: arm64 `b2fc6c6a3391e2efb1a1092ae61a33534ca280eb205a369e780722bd21aac03e`, armv7 `52020569d6640b4f9c2669ff47a99005fe89c8854e48bba96f3085b403709f00`, x86_64 `d1a76bd311533537bde06578353627f45471f78553b5a959f145c3a0c39284f9`.
- Clean public release build on NAS `:app:assembleRelease` 2m31s, signed with existing release key (v2/v3 valid, cert `c579…61c8`): arm64-v8a 6,309,159 B `3afecca77b20e34d8e4f4a8a2cbf19ac399e9aa73428325bddae7c032ae31431`; armeabi-v7a 6,305,067 B `57cb3e61a2b2152018e1711055aa7cea1cfa24d438a44273e3c1d4deea575607`; x86_64 6,305,057 B `7468111a8f4de853d84d61ff224b8a4177e975e9c95b3ab23be0997fb7af0699`. Clean signed x86_64 installed fresh: versionCode 84, UI v0.11.2-alpha; search intro shows only canonical chips; tapping 初音未来 returned JMComic3 116 / Pixiv 27 (clean logged-out data, Bika error card as expected).
- `SANYUANSE_VERSION` → `v0.11.2-alpha`, `versionCode` 83 → 84; upstream versionName 1.11.28 unchanged. Version constants in docs/README/ROADMAP/SHOWCASE/SOURCES/ARCHITECTURE updated to v0.11.2.

## v0.11.1-alpha — 2026-12-27 (UI cleanup: compact search, home and bottom bar; less copy)

- **Search screen rebuilt for space**: removed the large “搜索” title, subtitle, pink “同一个关键词，三份答案” card and “怎么用” instruction card. The page top is now only the search field (12 dp side padding, 4 dp top). Empty/intro state keeps only functional chips: recent searches as a compact horizontal chip row with a small 清空 action, plus the suggested-keyword chips (no headings/paragraphs).
- **Results**: removed the duplicate query title + “找到 N 个作品，已载入 M 个” status row and the global 全部重试 button. After the search field the page goes straight to three compact source tabs (vertical padding 9→5 dp, icon 21→18 dp, 14 dp corners) and the poster grid. A source failure still shows its own error card with 重试 / 去哔咔登录 / 改用网页搜索; load-more footer, auto-load and per-source counts remain (counts are in the tabs; footer shows loaded/total and retry).
- **Larger artworks**: grid side padding 16→12 dp, gaps 12/14→10 dp, card padding 8→6 dp, poster aspect ratio 0.74→0.70, title min height 40→38 dp, tighter card corners/spacers. The 720×1600 emulator view now shows nearly two full poster cards plus the top of the next row before the shorter bottom dock.
- **Bottom dock compressed**: outer vertical margin 10→3 dp, row height 68→50 dp, corners 30→24 dp, icon 27→22 dp, smaller label gap/padding and lower shadow. Dock content remains 首页 / 搜索 / 我的.
- **Home / Mine / History / Detail copy trimmed**: home hero keeps only logo/name + source line (removed slogan and sub-slogan), search bar drops the redundant “统一搜索 →”; source cards say only 已登录/未登录 or 独立账号; Mine drops the long history explanation and footer feature-entry paragraph; History drops the tip card and empty-state paragraph, header is “仅保存在本机 · N 条”, clear dialog text shortened; native detail drops the “三个来源详情统一由 Kotlin 原生界面展示…” paragraph. Source selection and legal/about content stay.
- **Settings copy trimmed**: removed the hub intro, the now-informational “搜索与显示” card, long storage/about/bottom disclaimers and generic preference explanations; kept R-18/R-18G/AI warnings, blocked-tag steps, storage entry, update card, and one-line route latency explanation. Update card default hint shortened; up-to-date line now just “GitHub 最新：<tag>”.
- `SANYUANSE_VERSION` → `v0.11.1-alpha`, `versionCode` 82 → 83 (upstream `versionName` 1.11.28 unchanged). `UnifiedSearchViewModel`, pagination, update checker networking, storage logic and latency probes are unchanged from v0.11.0.
- **Verification**: NAS `:app:compileDebugKotlin` succeeded; full internal debug build installed on the emulator (v0.11.1, full hashes: arm64 `2ac5fce277e642561c0088e7a9fcfab29d47d1a956ce9d84e007ec57875e0f56`, armv7 `f6417a18b657b98c6d5b1b76081ef82be016b683cd8ffefd86b461cf4470275c`, x86_64 `253ce2d2a5ff505a86fd277ba411488074a5be97ba3577457ef59571a0704e0a`). Emulator UI hierarchy verified: Home → 三原色 / BIKA · JMComic3 · Pixiv Viewer / 内容来源 / 3 source cards / bottom dock at y1457; Search intro → only search field, 最近搜索 + 清空, one-chip row of history and suggested chips; after tapping 原神 → search field at top, three compact tabs at y186-250, first poster row starts around y302 (previously much lower). Search still returned Bika 2717 / JMComic3 4267 / Pixiv 17 on the logged-in full build; clean build logged out returned JM 4267 / Pixiv 17 and its own error card for Bika.
- **Clean release build**: NAS `:app:assembleRelease` 2m30s; signed with existing release key (v2/v3 valid): arm64-v8a 6,292,775 B `3be41c8aaaa073588ca954fcfeebf91362add3344e5fe6c26c8ed5a171f8ade0`; armeabi-v7a 6,288,683 B `f810a3d93416a3a136a3f935644a798b4fc36e597c8f7559a014d6dc2df83e63`; x86_64 6,288,673 B `26d6a6d0cc84bffb169580dcb373ffac525ffec080c8d5b7b76afa8337b7cd8f`. Clean signed x86_64 installed fresh on Android 11 emulator: versionCode 83; compact Home and Search intro verified (`search field + 原神/初音ミク/蔚蓝档案/Fate/葬送的芙莉莲` chips only); tapping 原神 showed compact tabs with JM 4267 / Pixiv 17 and the Bika error card on logged-out data.
- `docs/assets/screenshots/{home,search,mine}.png` refreshed from v0.11.1 UI captures (old `history.png` removed); README/ROADMAP/SHOWCASE/SOURCES/ARCHITECTURE updated to v0.11.1.

## v0.11.0-alpha — 2026-12-27 (segmented search, GitHub update check, Bika storage manager, route latency tests)

**Search: load more in segments（分段加载）**

- Removed the fixed per-source 10/20/30 result cap. `SourceSearchState` now carries `hasMore`, `nextPage`, `totalKnown`, `loadingMore` and `loadMoreError`; `UnifiedSearchViewModel.loadMore(source)` appends only that source's next page and de-duplicates cards by id.
- Bika follows `PageData.pages` / `nextPageKey`; JMComic3 requests `search?…&o=mr&page=N` (live API returns up to 80 works per page, e.g. 4,267 total for 原神); Pixiv requests HibiAPI `/search?…&page=N` (30 raw results per page) and keeps paging while `next_url` is present, applying the existing R18/AI/tag/artist filters to every page.
- `UnifiedSearchScreen` uses a `LazyVerticalGrid` with `rememberLazyGridState` + `derivedStateOf`: scrolling within the last few items auto-loads the next segment. A full-span footer shows loading spinner, manual 「加载更多」, per-segment error with 「重试加载更多」, or “已加载全部”. A failed later page never removes already loaded cards; switching tabs/sources keeps each source's loaded pages. Bika/JM show “找到 N 个作品，已载入 M 个”; Pixiv shows “已载入 M 个作品 · 还有更多” because its public API has no numeric total.
- Settings Centre now explains segmented loading instead of offering the old 最多 10/20/30 control; `UnifiedRouting.searchResultLimit` / storage key were removed.

**Update: GitHub Releases（应用内更新检查）**

- New `UnifiedUpdate.kt`: `SANYUANSE_VERSION = "v0.11.0-alpha"`; anonymous `GET /repos/lsz5h/sanyuanse/releases?per_page=50`; ignores drafts, parses `vMAJOR.MINOR.PATCH` tags (alpha suffix ignored for ordering), chooses the highest semantic version.
- New Settings Centre → 更新 → `UnifiedUpdateCard`: `检查更新` compares the tag with the in-app version. Up to date shows the latest GitHub tag; newer version shows release title, notes excerpt, current→latest version, device ABI, and buttons **打开发布页** / **下载 <ABI> APK** which open GitHub in the browser via `LocalUriHandler`. Errors show inline with retry + open GitHub Releases. No token, no silent download, no install permission. Verified both branches: v0.11 build → “已是最新版本（v0.11.0-alpha） / 最高 Release v0.10.0-alpha”; temporary v0.9-labelled build → “发现新版本 v0.10.0-alpha” with x86_64 download button.

**Settings: Bika storage manager + route latency tests**

- Settings Centre → 存储与缓存 → 清理缓存与离线内容 now opens Bika's native `StorageManagerScreen` (overlay `"storage"` in `UnifiedRoot`): Coil image cache size + 清空缓存, offline manga total/list + per-comic delete. Fixed a stale-number issue by calling `viewModel.loadStorageInfo()` from a `LaunchedEffect(Unit)` on every entry. Verified: after loading Pixiv covers the screen showed 1.72 MB; tapping 清空缓存 changed it to 0.00 B and the device cache directory kept only its journal.
- `NativeRoutingCenter`: new `测试全部线路延迟` for JMComic3 and Pixiv sections. Each candidate gets one real signed search request concurrently (`JmSearchClient.measureLatency(host)` / `PixivSearchClient.measureLatency(base)`, shared ~14 s call timeout, measured end-to-end incl. TLS/decrypt/parse); each row shows `N ms` or `超时 / 不可用`, and a “最快 host · N ms” hint appears. The user can still manually select a route; results never auto-switch. Bika's native DNS page entry remains and now mentions its own 获取并测速 / lowest-latency IP flow. Verified on clean build: JM 4 lines returned 737 / 947 / 1421 / 752 ms (fastest www.cdnbtd.net in that run); on full debug build earlier: JM 1199/794/945/778 ms, Pixiv 1532/985/1431/1422 ms with two nodes 超时/不可用.

**Build, release and verification**

- `versionCode` 81 → 82; `versionName` remains 1.11.28 inherited from upstream; in-app version label and About screens now read from `SANYUANSE_VERSION` (v0.11.0-alpha).
- Clean public release build on NAS (`:app:assembleRelease`, 2m22s, no third-party web assets) → signed locally with the existing Sanyuanse release key (v2/v3 valid, cert SHA-256 `c579…61c8`): arm64-v8a 6,309,159 B `890a62a2aa59d36e1b28f8a93d5d75362d16bfc842888797a84577f3981e267d`; armeabi-v7a 6,305,067 B `3eeb4763c0d34d15c73bd1cb0c126f7454de3ada141ee4d4088a80bad20fdf7e`; x86_64 6,305,057 B `4b8ad1f655833a9f0baf9e58590cc863bcbb2a95a1f53385d1d5acbceb563983`.
- Clean signed x86_64 APK installed fresh on Android 11 emulator and re-verified: versionCode 82 / UI v0.11.0-alpha; segmented search `原神` → JMComic3 4,267 total, 80 loaded initially, auto-continued to 400 after scrolling; Pixiv 17 filtered items initially → 122 after scroll; storage cache 1.72 MB → 0.00 B; JM latency test results and fastest hint; update check up to date. Bika search was unavailable on the logged-out emulator (“登录已过期”), so Bika authenticated pagination remains compile/CI-verified only; no physical-phone pass.
- Internal full developer build (with private JM/Pixiv web bundles, NAS internal test key, not published) also rebuilt for emulator smoke tests; public GitHub assets are only the clean signed APKs + SHA256SUMS + certificate.

**Repository & README polish**

- Rebuilt the README opening as a regular project landing page: release/downloads/CI/license/platform/stars badges, a direct ABI-labelled APK download table, a clear alpha-preview warning, three real v0.10 screenshots, quick links and a bilingual FAQ (which APK, missing web bundles, official?, local data, signing/upgrade, feedback).
- Added `docs/assets/screenshots/{home,search,history}.png` from the v0.10.0-alpha clean-preview Android 11 x86_64 emulator run (720×1600), referenced from the README.
- Refreshed stale README status text (version heading v0.8 → v0.10, local unified watch history, verified scope, release signing/R8 status), replaced the `git clone <this-repo>` placeholder with the real clone URL, and brought `ROADMAP.md` checkboxes up to date with v0.6–v0.10.
- Updated the GitHub About description to a bilingual Chinese/English summary with searchable keywords; marked v0.10.0-alpha as the current GitHub Release (the version name remains alpha) so `releases/latest`, latest-download URLs and release badges resolve. Repository topics retained.

## v0.10.0-alpha — 2026-12-27 (original in-app icons restored + unified local watch history)

**Branding correction**

- Keep the **original pure-tricolor artwork only for the Sanyuanse launcher/splash identity**: adaptive and legacy launcher icons, round icons, splash vector, docs icon and Social preview remain logo-free red/yellow/blue thirds.
- Restore the original upstream source icons inside the app (`ic_bika.webp`, `ic_source_jm.png`, `ic_source_pixiv.png`) on source cards, native detail pages, selectors and history rows. The v0.9 temporary heart/bookmark/eye badge replacement was an over-broad interpretation and is reverted. Source logos are used only for identification; unofficial/no endorsement.

**New: unified local watch history（观看历史）**

- New `我的 → 历史` entry with live count. Opens a native cross-source history screen; no account required and data is stored only in app-private local preferences.
- Every successful opening of a native Bika/JMComic3/Pixiv detail automatically records the work, source, title, author, cover, media kind and last-viewed time. Reopening the same work moves one row to the top instead of duplicating it.
- JM/Pixiv manga reader and Bika chapter reader update the history row with current/total pages as the user turns pages. Bika rows also remember the last chapter order/title. Tapping a Bika history row preselects that chapter; JM/Pixiv detail buttons show “继续阅读 · 上次到第 N 页” and resume through the existing saved progress.
- History rows show source icon/name, relative last-viewed time, cover (falls back to the source icon), title, author and a progress badge. Individual rows can be removed; `清空` asks for confirmation and clears only the local history list (account logins, source favourites and saved reader positions are unaffected).
- History is capped at 100 rows, serialized as JSON in the `unified_native_settings` preferences. The screen refreshes after returning from a detail and after remove/clear.
- `versionCode` 80 → 81, in-app version label v0.10.0-alpha. `versionName 1.11.28` remains inherited from upstream.

**Verification for this release**

- Public-source `:app:assembleRelease` on the NAS succeeded in 2m51s; three outputs signed with the same Sanyuanse release key as v0.9 (v2/v3 signatures valid). Signed assets: arm64-v8a 6,292,775 B (`11a89e…f40ca`), armeabi-v7a 6,288,683 B (`381455…4f407b`), x86_64 6,292,769 B (`20c044…79a0`).
- Fresh-install v0.10 release APK on the NAS Android 11 x86_64 emulator: launcher remains pure tricolor while original Bika/JM/Pixiv icons render inside the app; search returned live results; opening a Pixiv illustration created history row #1; selecting it reopened the native detail and Back returned to history; the row survived a force-stop/relaunch.
- Opened a JM album (original JM icon and detail rendered), entered the native reader at page 1/28, scrolled to page 2/28, then returned to `我的 → 历史`: two rows, newest JM first with badge `看到 2 / 28 页`, Pixiv second with cover and relative time. Reopening JM showed action `继续阅读 · 上次到第 2 页` and the reader resumed at `2 / 28`. The first reload after resume hit transient `Connection reset` on some JM images, but the saved page position itself was correct.
- JM/Pixiv web bundles remain excluded from the public clean preview. Bika authenticated chapter resume and physical-phone testing remain unverified (logged-out emulator); removal/clear controls are implemented but were not part of the quick smoke pass.

## v0.9.0-alpha — 2026-12-27 (original pure-tricolor branding + first clean public developer-preview APK)

- Replaced every launcher/splash source-logo composition with an original **pure tricolor** design: rounded square, red/yellow/blue 120° clock sectors and cream separators only. Regenerated adaptive background/foreground, legacy mdpi–xxxhdpi icons, round icons, splash vector, docs icon and Social preview artwork.
- Replaced the three in-app upstream source logos with original abstract badges drawn for this project (heart on pink / bookmark on orange / eye on blue). Brand names remain for interoperability; upstream logo artwork is no longer bundled by the public source build.
- `versionCode` 79 → 80; in-app version label v0.9.0-alpha. Added `x86_64` ABI split in the same public source so the clean build can also run in the headless NAS emulator.
- Introduced a separate Sanyuanse release signing key (not the local development key); its private key/passphrase backup remains outside Git. The public preview is built from the clean public source, contains **no JMComic3/Pixiv Viewer web bundles**, and is published as a developer preview only. Installing it alongside earlier locally signed developer builds requires uninstalling those builds because their signatures differ.
- Release build produced on the NAS with `:app:assembleRelease` (R8 + resource shrinking; 3m25s warm server build), then signed with `apksigner` v2/v3. Three ABI assets are attached to the v0.9.0-alpha GitHub Release: arm64-v8a 6,251,759 B (`07e5ae…2a2`), armeabi-v7a 6,247,667 B (`6f2ac4…a5a`), x86_64 6,251,753 B (`4b5da9…d32`). Release certificate SHA-256 `C579329E37941B3C3D4139DC024B5E00104772C52671635471AE20B4CCB561C8`.
- The release-signed x86_64 APK was installed on the clean NAS emulator (old debug-signed package uninstalled first) and smoke-tested: pure-tricolor launcher icon visible in the app drawer, in-app heart/bookmark/eye badges rendered, home/search/native settings opened, search returned live JM/Pixiv results; no third-party web bundle entries were present in the APK.

## v0.8.0-alpha — 2026-12-27 (truly unified shell: tabs, Bika detail, native content preferences; compiled + NAS emulator smoke test passed, physical-device verification pending)

- **Search results redesigned for a manga-app feel:** each source now appears behind one of three equal horizontal category tabs (哔咔 / JMComic3 / Pixiv), with independent loading, error and total-count state. Results for the selected source use an adaptive poster grid instead of vertically stacking three long sections. The source selector stays visible while scrolling; slow sources no longer bury Pixiv below Bika/JM.
- **Bika unified detail/reader flow:** Bika search results no longer navigate into Bika's native graph. They open the shared Kotlin `NativeDetailScreen` with the same hero cover/author/meta/tags/synopsis/bottom-action template as JM/Pixiv, plus a native chapter catalogue. Selecting a chapter loads its pages through Bika's authenticated `BikaDataSource` and reuses `UnifiedMangaReader` (mode/progress/eye-care/cache). Exiting a reader returns to the same unified detail; exiting detail returns to the unified search tab, never to Bika's native Dashboard/home.
- **Native content preferences instead of appearance links:** removed the three "source settings" shortcuts (Bika full settings, JM source settings, Pixiv Viewer settings) from the settings centre. Added native Bika blocked-tag management (shared with Bika's existing blocked-tag store and applied to unified Bika search), plus native Pixiv visibility filters (R-18 / R-18G with confirmation, AI-generated works), tag blacklist and artist-ID blacklist. Pixiv filters apply to native search and are mirrored to the embedded viewer's `PXV_CNT_SHOW`, `PXV_B_TAGS`, `PXV_B_UIDS` when open. Routing and result limits remain native.
- **Reader plumbing for Bika:** `MangaPage` gained an optional image Referer (Bika CDN pages omit the Pixiv proxy Referer); plain page loading remains compatible with Pixiv manga. Bika chapter progress keys are `bika:<comicId>:<order>`.
- UI text/version bumped to v0.8.0-alpha. New tabs/grid and native preference screens passed the headless NAS emulator smoke test below; Bika's authenticated unified detail/reader path is compile/CI verified but awaits a real-device account session test.
- **Emulator validation:** added an `x86_64` ABI split for the debug APK so the same source builds for an x86_64 KVM emulator. A headless Android 11 (API 30) AVD on the NAS launched the app from the NAS-built x86_64 APK; ADB screenshots confirmed the home shell, the new search intro, live search for 原神 with three separate tabs (JMComic3 4267 results, Pixiv 6 results, Bika showing the expected "login expired" state on a fresh emulator), poster-grid switching to JM/Pixiv (Pixiv covers rendered), and the native Bika/Pixiv content-preference screens. No physical-device pass yet; Bika's authenticated detail/reader round-trip was not exercised because the fresh emulator has no Bika login.

## v0.7.0-alpha — 2026-12-27 (native reader parity + navigation; compiled, pending real-device verification)

- Replaced the bare JM/Pixiv-manga vertical list with a new **UnifiedMangaReader** that follows Bika's reading-surface patterns: immersive fullscreen with system bars synchronized to the controls, keep-screen-on, centre-tap menu toggle, direction-aware left/right tap zones, hidden-controls page badge and dark edge-to-edge pages.
- Added four persisted reading layouts: 条漫（无缝竖向连续）, 单页从左到右, 单页从右到左, 单页从上到下. Horizontal layouts support swipe paging and reverse layout; all modes resume from the last page of each JM album / Pixiv manga work.
- Added Bika-style reader controls: scrubber slider, previous/next page, jump-to-page dialog with numeric validation, and a settings bottom sheet with layout picker, eye-care dim slider (0–60%), auto-scroll toggle and 1–10 speed. Auto-scroll is webtoon-only, shows a pause/speed HUD and pauses automatically at the end.
- Added a memory-bounded decoded-page LRU cache with in-flight request deduplication and adjacent-page prefetch (previous/current/next/two-ahead in webtoon); per-page error/retry remains. Removed the superseded old reader code from NativeDetailScreen.
- **Navigation fix:** `UnifiedRoot` now intercepts system/predictive Back for native overlays. Routing centre → back returns to Settings instead of exiting; About returns to Settings if opened there or to Mine otherwise; Settings closes its overlay.
- Android package/applicationId `com.shizq.bika.unified` remains unchanged. The new gestures and settings are compile-verified only; no real-device pass has been recorded yet.

## v0.6.0-alpha — 2026-12-27 (rebrand)

- Renamed the app and project from 合漫 / Heman to **三原色 / Sanyuanse**; updated in-app labels, About/Legal links, README/docs, repository name and GitHub metadata; added a custom Social preview banner asset to `docs/assets/social-preview.png` (GitHub web upload had not succeeded at the time of this entry). Android applicationId/package unchanged for update continuity.
- No functional behavior changes relative to v0.5.0-alpha.

## v0.5.0-alpha — 2026-12-27 (public source snapshot; latest UI pending device verification)

- Added the in-app **关于与开源声明** screen, reachable from 我的 → 关于 card and 设置中心 → 关于与开源声明: personal hobby / non-commercial / unofficial statement; what Heman is built on (BIKA, Pixiv Viewer, JMComic3 local bundle, Heman additions); DeepSeek Harness human–AI collaboration and roles; third-party licensing; adult-content and trademark cautions; clickable links to BIKA, Pixiv Viewer, HibiAPI, DeepSeek and the Heman repository.
- Added suggested search keywords to the empty search screen (原神 / 初音ミク / 蔚蓝档案 / Fate / 葬送的芙莉莲 / 韩漫 / 同人) that immediately run the unified search.
- Corrected the Pixiv Viewer attribution throughout the repository to **MIT** (Copyright (c) 2023 Yumine Sakura) and included its upstream license text; corrected HibiAPI attribution (Apache-2.0). No AGPL code is included.
- Added docs/SOURCES.md, SHOWCASE.md, README hobby/AI-collaboration statement and GitHub repository topics/keywords.

## v0.4.2-alpha — 2026-12-27 (pending device verification)

- **Launcher icon**: replaced the first triangle-split design with a clock-like radial split: three equal 120° sectors from the centre, red/yellow/blue, each showing a clipped source icon (Bika / JM / Pixiv); adaptive + legacy density assets.
- No Kotlin/functional changes relative to v0.4.1.

## v0.4.1 — 2026-12-27 (pending device verification)

- Shared `MangaNativeReader` for JM comics and Pixiv manga; dark immersive surface, lazy pages, bottom progress bar and previous/next controls.
- Pixiv illustrations (`type=illust`) keep a separate gallery-style paging viewer.
- Bika results opened from unified search: host back handling intended to return to native search rather than Bika's own previous page.
- Search history: local, deduplicated, up to 20 entries, tap to re-search, clear-all action.
- First red/yellow/blue three-way split launcher icon (superseded by v0.4.2).

## v0.4 — 2026-12-27 (basic native flow tested on device)

- Native detail screens for JM and Pixiv search results; no browser handoff on opening.
- Pixiv native image viewer; JM native vertical manga reader including ported page-slice descrambler.
- Native settings hub: result-count limit (10/20/30), Bika full native settings entry, Pixiv `/setting`, JM source entry.
- Routing centre: JM host selection and Pixiv HibiAPI base selection, persisted and applied to native clients and live WebViews; Bika DNS settings entry.

## v0.3b — 2026-12-26 (device-tested: search works)

- True native concurrent search across Bika, JM and Pixiv; independent loading/error sections and retries.
- JM native client with host discovery, request signing and AES response decoding.
- Pixiv native client through public HibiAPI nodes.
- Search results rendered as one native card style.

## v0.3a

- Bottom navigation changed from source brands to app-level destinations: Home / Search / Mine.
- Native search page; JM/Pixiv were temporarily handed off to in-source search (superseded by v0.3b).

## v0.2 — 2026-12-26 (device-tested: tab state and layout)

- Persistent JM/Pixiv WebViews across tabs with pause/resume.
- Floating bottom dock only on app-level destinations; compact source top bar for source screens.
- Redesigned Mine dashboard with brand icons.

## v0.1 — 2026-12-26 (device-tested: four entries display and three sources open)

- Initial unified shell around official Bika v1.11.28 source.
- JM source from locally patched no-update/no-ads web bundle; Pixiv Viewer 1.6 web distribution.
- Four bottom tabs: Bika / JM / Pixiv / Mine; local asset interception and separate applicationId.

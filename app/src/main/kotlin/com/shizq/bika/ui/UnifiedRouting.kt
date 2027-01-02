package com.shizq.bika.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import java.util.UUID

enum class UnifiedCacheMode(val label: String) {
    AUTO("自动缓存"),
    WIFI_ONLY("仅 Wi‑Fi"),
    OFF("不缓存"),
}

enum class UnifiedReaderBackground(val label: String, val argb: Long) {
    BLACK("黑色", 0xFF08090B),
    DARK_GRAY("深灰", 0xFF1E1F22),
    GRAY("灰色", 0xFF5A5B5F),
    WHITE("白色", 0xFFFFFFFF),
    SEPIA("米色", 0xFFEFE3C8),
    GREEN("护眼绿", 0xFFC7E5CB),
}

enum class UnifiedReaderTapZone(val label: String, val hint: String) {
    DEFAULT("默认", "左侧上一页 · 右侧下一页"),
    INVERTED("反转", "左侧下一页 · 右侧上一页"),
    MENU_ONLY("仅呼出控制栏", "点任意位置显示/隐藏控制栏，两侧不翻页"),
}

/**
 * Small app-local preference store for the unified shell.
 * It owns only unified-shell choices and mirrors routing choices into the
 * corresponding source's native client / WebView localStorage when changed.
 */
object UnifiedRouting {
    private const val PREFS = "unified_native_settings"
    private const val KEY_JM_HOST = "jm_preferred_host"
    private const val KEY_PIXIV_BASE = "pixiv_preferred_base"
    private const val KEY_JM_LAST_GOOD = "jm_last_good_host"
    private const val KEY_PIXIV_LAST_GOOD = "pixiv_last_good_base"
    private const val KEY_SEARCH_HISTORY = "search_history"
    private const val KEY_SAVED_SEARCHES = "saved_searches"
    private const val KEY_READER_MODE = "reader_mode"
    private const val KEY_READER_DIM = "reader_dim"
    private const val KEY_READER_AUTO_SPEED = "reader_auto_speed"
    private const val KEY_READER_BACKGROUND = "reader_background"
    private const val KEY_READER_TAP_ZONE = "reader_tap_zone"
    private const val KEY_READER_VOLUME_KEYS = "reader_volume_keys"
    private const val KEY_READER_INVERT_VOLUME = "reader_invert_volume_keys"
    private const val KEY_READER_SHOW_PAGE_NUMBER = "reader_show_page_number"
    private const val KEY_READER_KEEP_SCREEN_ON = "reader_keep_screen_on"
    private const val KEY_READER_WEBTOON_GAP = "reader_webtoon_gap"
    private const val KEY_READER_WEBTOON_SIDE = "reader_webtoon_side_padding"
    private const val KEY_READER_MODE_OVERRIDE_PREFIX = "reader_mode_override_"
    private const val KEY_READER_CROP_BORDERS = "reader_crop_borders"
    private const val KEY_READER_DOUBLE_PAGE = "reader_double_page"
    private const val KEY_READER_AUTO_MODE = "reader_auto_mode"
    private const val KEY_READER_DOUBLE_TAP_ZOOM = "reader_double_tap_zoom"
    private const val KEY_READER_EINK = "reader_eink"
    private const val KEY_READER_AUTO_NEXT_CHAPTER = "reader_auto_next_chapter"
    private const val KEY_READER_SKIP_READ = "reader_skip_read"
    private const val KEY_READER_PRESETS = "reader_presets"
    private const val KEY_READER_PROGRESS_PREFIX = "reader_progress_"
    private const val KEY_READER_TOTAL_PREFIX = "reader_total_"
    private const val KEY_PIXIV_SHOW_R18 = "pixiv_show_r18"
    private const val KEY_PIXIV_SHOW_R18G = "pixiv_show_r18g"
    private const val KEY_PIXIV_SHOW_AI = "pixiv_show_ai"
    private const val KEY_PIXIV_BLOCK_TAGS = "pixiv_block_tags"
    private const val KEY_PIXIV_BLOCK_UIDS = "pixiv_block_uids"
    private const val KEY_WATCH_HISTORY = "unified_watch_history"
    private const val KEY_THEME_ACCENT = "theme_accent"
    private const val KEY_BIKA_AUTO_LOGIN = "bika_auto_login_allowed"
    private const val KEY_CACHE_MODE = "cache_mode"
    private val DefaultAccentArgb = 0xFF356DFF.toInt()

    @Volatile
    var selectedJmHost: String? = null
        private set
    @Volatile
    var selectedPixivBase: String? = null
        private set
    /** Last healthy JM host from this or an earlier process (not a manual choice). */
    @Volatile
    var jmLastGoodHost: String? = null
        private set
    /** Last healthy Pixiv API base from this or an earlier process. */
    @Volatile
    var pixivLastGoodBase: String? = null
        private set
    /** Unified native manga reader preferences (shared by JM and Pixiv manga). */
    @Volatile
    var readerMode: String = "webtoon"
        private set
    /** 0f..0.6f black eye-care veil over the reader pages. */
    @Volatile
    var readerDim: Float = 0f
        private set
    /** 1..10, used only by the continuous vertical webtoon auto-scroll. */
    @Volatile
    var readerAutoSpeed: Int = 5
        private set
    /** Reader page background; independent from the app theme. */
    @Volatile
    var readerBackground: UnifiedReaderBackground = UnifiedReaderBackground.BLACK
        private set
    /** Tap-zone mapping for paged/webtoon readers. */
    @Volatile
    var readerTapZone: UnifiedReaderTapZone = UnifiedReaderTapZone.DEFAULT
        private set
    @Volatile
    var readerVolumeKeys: Boolean = false
        private set
    @Volatile
    var readerInvertVolumeKeys: Boolean = false
        private set
    @Volatile
    var readerShowPageNumber: Boolean = true
        private set
    @Volatile
    var readerKeepScreenOn: Boolean = true
        private set
    /** Extra vertical gap between pages in continuous webtoon mode, in dp. */
    @Volatile
    var readerWebtoonGap: Int = 0
        private set
    /** Left/right padding in continuous webtoon mode, in dp. */
    @Volatile
    var readerWebtoonSidePadding: Int = 0
        private set
    /** Trim uniform white margins around each page. */
    @Volatile
    var readerCropBorders: Boolean = false
        private set
    /** Two-page spread in horizontal paged modes. */
    @Volatile
    var readerDoublePage: Boolean = false
        private set
    /** Detect webtoon vs paged layout from the first page's aspect ratio. */
    @Volatile
    var readerAutoMode: Boolean = false
        private set
    /** Double-tap opens a zoomable paged view. */
    @Volatile
    var readerDoubleTapZoom: Boolean = true
        private set
    /** Render pages in grayscale for E-ink displays. */
    @Volatile
    var readerEink: Boolean = false
        private set
    /** At the last page, continue into the next Bika chapter automatically. */
    @Volatile
    var readerAutoNextChapter: Boolean = false
        private set
    /** Skip chapters whose saved progress reached the last page. */
    @Volatile
    var readerSkipRead: Boolean = false
        private set
    /** Pixiv content preferences mirrored to the bundled viewer's localStorage keys. */
    @Volatile var pixivShowR18: Boolean = false
        private set
    @Volatile var pixivShowR18g: Boolean = false
        private set
    @Volatile var pixivShowAi: Boolean = true
        private set
    @Volatile var pixivBlockedTags: Set<String> = emptySet()
        private set
    @Volatile var pixivBlockedUids: Set<String> = emptySet()
        private set
    /** App-level accent color; read by MainActivity's theme and updated in settings. */
    var accentArgb by mutableIntStateOf(DefaultAccentArgb)
        private set
    /** True only after a successful manual/current Bika session, not after explicit logout. */
    @Volatile
    var bikaAutoLoginAllowed: Boolean = false
        private set
    /** Global media cache policy; see UnifiedCachePolicy for enforcement. */
    var cacheMode by mutableStateOf(UnifiedCacheMode.AUTO)
        private set

    private var prefs: SharedPreferences? = null

    private val backupExactKeys = setOf(
        KEY_SEARCH_HISTORY,
        KEY_SAVED_SEARCHES,
        KEY_READER_MODE,
        KEY_READER_DIM,
        KEY_READER_AUTO_SPEED,
        KEY_READER_BACKGROUND,
        KEY_READER_TAP_ZONE,
        KEY_READER_VOLUME_KEYS,
        KEY_READER_INVERT_VOLUME,
        KEY_READER_SHOW_PAGE_NUMBER,
        KEY_READER_KEEP_SCREEN_ON,
        KEY_READER_WEBTOON_GAP,
        KEY_READER_WEBTOON_SIDE,
        KEY_READER_CROP_BORDERS,
        KEY_READER_DOUBLE_PAGE,
        KEY_READER_AUTO_MODE,
        KEY_READER_DOUBLE_TAP_ZOOM,
        KEY_READER_EINK,
        KEY_READER_AUTO_NEXT_CHAPTER,
        KEY_READER_SKIP_READ,
        KEY_READER_PRESETS,
        KEY_PIXIV_SHOW_R18,
        KEY_PIXIV_SHOW_R18G,
        KEY_PIXIV_SHOW_AI,
        KEY_PIXIV_BLOCK_TAGS,
        KEY_PIXIV_BLOCK_UIDS,
        KEY_WATCH_HISTORY,
        KEY_THEME_ACCENT,
        KEY_CACHE_MODE,
    )

    fun init(context: Context) {
        if (prefs != null) return
        synchronized(this) {
            if (prefs != null) return
            val p = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            prefs = p
            loadPreferences(p)
        }
    }

    private fun loadPreferences(p: SharedPreferences) {
        selectedJmHost = p.getString(KEY_JM_HOST, null)
        selectedPixivBase = p.getString(KEY_PIXIV_BASE, null)
        jmLastGoodHost = p.getString(KEY_JM_LAST_GOOD, null)
        pixivLastGoodBase = p.getString(KEY_PIXIV_LAST_GOOD, null)
        readerMode = p.getString(KEY_READER_MODE, "webtoon") ?: "webtoon"
        readerDim = p.getFloat(KEY_READER_DIM, 0f).coerceIn(0f, 0.6f)
        readerAutoSpeed = p.getInt(KEY_READER_AUTO_SPEED, 5).coerceIn(1, 10)
        readerBackground = runCatching {
            UnifiedReaderBackground.valueOf(
                p.getString(KEY_READER_BACKGROUND, UnifiedReaderBackground.BLACK.name) ?: UnifiedReaderBackground.BLACK.name,
            )
        }.getOrDefault(UnifiedReaderBackground.BLACK)
        readerTapZone = runCatching {
            UnifiedReaderTapZone.valueOf(
                p.getString(KEY_READER_TAP_ZONE, UnifiedReaderTapZone.DEFAULT.name) ?: UnifiedReaderTapZone.DEFAULT.name,
            )
        }.getOrDefault(UnifiedReaderTapZone.DEFAULT)
        readerVolumeKeys = p.getBoolean(KEY_READER_VOLUME_KEYS, false)
        readerInvertVolumeKeys = p.getBoolean(KEY_READER_INVERT_VOLUME, false)
        readerShowPageNumber = p.getBoolean(KEY_READER_SHOW_PAGE_NUMBER, true)
        readerKeepScreenOn = p.getBoolean(KEY_READER_KEEP_SCREEN_ON, true)
            readerWebtoonGap = p.getInt(KEY_READER_WEBTOON_GAP, 0).coerceIn(0, 24)
            readerWebtoonSidePadding = p.getInt(KEY_READER_WEBTOON_SIDE, 0).coerceIn(0, 32)
            readerCropBorders = p.getBoolean(KEY_READER_CROP_BORDERS, false)
            readerDoublePage = p.getBoolean(KEY_READER_DOUBLE_PAGE, false)
            readerAutoMode = p.getBoolean(KEY_READER_AUTO_MODE, false)
            readerDoubleTapZoom = p.getBoolean(KEY_READER_DOUBLE_TAP_ZOOM, true)
            readerEink = p.getBoolean(KEY_READER_EINK, false)
            readerAutoNextChapter = p.getBoolean(KEY_READER_AUTO_NEXT_CHAPTER, false)
            readerSkipRead = p.getBoolean(KEY_READER_SKIP_READ, false)
        pixivShowR18 = p.getBoolean(KEY_PIXIV_SHOW_R18, false)
        pixivShowR18g = p.getBoolean(KEY_PIXIV_SHOW_R18G, false)
        pixivShowAi = p.getBoolean(KEY_PIXIV_SHOW_AI, true)
        pixivBlockedTags = parsePrefSet(p.getString(KEY_PIXIV_BLOCK_TAGS, "").orEmpty())
        pixivBlockedUids = parsePrefSet(p.getString(KEY_PIXIV_BLOCK_UIDS, "").orEmpty())
        accentArgb = p.getInt(KEY_THEME_ACCENT, DefaultAccentArgb)
        bikaAutoLoginAllowed = p.getBoolean(KEY_BIKA_AUTO_LOGIN, false)
        cacheMode = runCatching {
            UnifiedCacheMode.valueOf(p.getString(KEY_CACHE_MODE, UnifiedCacheMode.AUTO.name) ?: UnifiedCacheMode.AUTO.name)
        }.getOrDefault(UnifiedCacheMode.AUTO)
    }

    private fun isBackupKey(key: String): Boolean =
            key in backupExactKeys ||
            key.startsWith(KEY_READER_PROGRESS_PREFIX) ||
            key.startsWith(KEY_READER_TOTAL_PREFIX) ||
            key.startsWith(KEY_READER_MODE_OVERRIDE_PREFIX)

    /** Whitelisted local settings/history snapshot for the backup file. */
    internal fun backupEntries(): Map<String, Any> {
        val p = prefs ?: return emptyMap()
        return p.all.mapNotNull { (key, value) ->
            if (value != null && isBackupKey(key)) key to value else null
        }.toMap()
    }

    /**
     * Replaces only whitelisted entries. Login/session data, route selections and
     * downloaded files are intentionally untouched.
     */
    internal fun restoreBackupEntries(entries: Map<String, Any>) {
        val p = prefs ?: return
        val editor = p.edit()
        p.all.keys.filter(::isBackupKey).forEach { editor.remove(it) }
        entries.forEach { (key, raw) ->
            if (!isBackupKey(key)) return@forEach
            when (raw) {
                is String -> editor.putString(key, raw)
                is Int -> editor.putInt(key, raw)
                is Long -> editor.putLong(key, raw)
                is Float -> editor.putFloat(key, raw)
                is Boolean -> editor.putBoolean(key, raw)
                is Set<*> -> editor.putStringSet(key, raw.filterIsInstance<String>().toSet())
            }
        }
        editor.commit()
        loadPreferences(p)
    }
    fun setThemeAccent(argb: Int) {
        accentArgb = argb
        prefs?.edit()?.putInt(KEY_THEME_ACCENT, argb)?.apply()
    }

    fun setBikaAutoLoginAllowed(enabled: Boolean) {
        bikaAutoLoginAllowed = enabled
        prefs?.edit()?.putBoolean(KEY_BIKA_AUTO_LOGIN, enabled)?.apply()
    }

    fun updateCacheMode(mode: UnifiedCacheMode) {
        cacheMode = mode
        prefs?.edit()?.putString(KEY_CACHE_MODE, mode.name)?.apply()
    }

    fun setSelectedJmHost(host: String?) {
        selectedJmHost = host
        prefs?.edit()?.apply {
            if (host == null) remove(KEY_JM_HOST) else putString(KEY_JM_HOST, host)
        }?.apply()
    }

    fun setSelectedPixivBase(base: String?) {
        selectedPixivBase = base
        prefs?.edit()?.apply {
            if (base == null) remove(KEY_PIXIV_BASE) else putString(KEY_PIXIV_BASE, base)
        }?.apply()
    }

    fun setJmLastGoodHost(host: String) {
        if (host.isBlank()) return
        jmLastGoodHost = host
        prefs?.edit()?.putString(KEY_JM_LAST_GOOD, host)?.apply()
    }

    fun setPixivLastGoodBase(base: String) {
        if (base.isBlank()) return
        pixivLastGoodBase = base
        prefs?.edit()?.putString(KEY_PIXIV_LAST_GOOD, base)?.apply()
    }

    fun recentSearches(): List<String> {
        return prefs?.getString(KEY_SEARCH_HISTORY, null)
            ?.split('\n')
            ?.map { SearchKeywordPlanner.plan(it).canonicalQuery }
            ?.filter { it.isNotEmpty() }
            ?.distinct()
            ?: emptyList()
    }

    fun addSearchQuery(raw: String): List<String> {
        // Old history may contain a Japanese/English alias from earlier builds;
        // normalize it to the same canonical label so the chip row stays in one language.
        val query = SearchKeywordPlanner.plan(raw.replace('\n', ' ')).canonicalQuery.take(80)
        if (query.isEmpty()) return recentSearches()
        val next = (listOf(query) + recentSearches().filterNot { it.equals(query, ignoreCase = true) }).take(20)
        prefs?.edit()?.putString(KEY_SEARCH_HISTORY, next.joinToString("\n"))?.apply()
        return next
    }

    fun clearSearchHistory() {
        prefs?.edit()?.remove(KEY_SEARCH_HISTORY)?.apply()
    }

    @Synchronized
    fun savedSearches(): List<SavedSearch> =
        decodeSavedSearches(prefs?.getString(KEY_SAVED_SEARCHES, null))

    /**
     * Save the current include/exclude chips under a name. Saving the same name
     * again updates that entry instead of creating a duplicate.
     */
    @Synchronized
    fun saveSearch(name: String, chips: List<SearchChip>): List<SavedSearch> {
        if (chips.none { !it.excluded }) return savedSearches()
        val current = savedSearches()
        val cleanName = name.trim().take(80)
            .ifBlank { SearchIntent(chips).display.take(80) }
        val existing = current.firstOrNull { it.name == cleanName }
        val saved = SavedSearch(
            id = existing?.id ?: UUID.randomUUID().toString(),
            name = cleanName,
            chips = chips,
            createdAt = existing?.createdAt ?: System.currentTimeMillis(),
        )
        val next = (listOf(saved) + current.filterNot { it.id == saved.id }).take(30)
        prefs?.edit()?.putString(KEY_SAVED_SEARCHES, encodeSavedSearches(next))?.apply()
        return next
    }

    @Synchronized
    fun deleteSavedSearch(id: String): List<SavedSearch> {
        val next = savedSearches().filterNot { it.id == id }
        prefs?.edit()?.putString(KEY_SAVED_SEARCHES, encodeSavedSearches(next))?.apply()
        return next
    }

    fun setReaderMode(mode: String) {
        readerMode = mode
        prefs?.edit()?.putString(KEY_READER_MODE, mode)?.apply()
    }

    /** Mode for one work, falling back to the global reader mode. */
    fun readerModeFor(progressKey: String): String =
        prefs?.getString(KEY_READER_MODE_OVERRIDE_PREFIX + progressKey, null) ?: readerMode

    fun hasReaderModeOverride(progressKey: String): Boolean =
        prefs?.contains(KEY_READER_MODE_OVERRIDE_PREFIX + progressKey) == true

    fun setReaderModeOverride(progressKey: String, mode: String) {
        prefs?.edit()?.putString(KEY_READER_MODE_OVERRIDE_PREFIX + progressKey, mode)?.apply()
    }

    fun clearReaderModeOverride(progressKey: String) {
        prefs?.edit()?.remove(KEY_READER_MODE_OVERRIDE_PREFIX + progressKey)?.apply()
    }

    fun setReaderDim(value: Float) {
        val safe = value.coerceIn(0f, 0.6f)
        readerDim = safe
        prefs?.edit()?.putFloat(KEY_READER_DIM, safe)?.apply()
    }

    fun setReaderAutoSpeed(value: Int) {
        val safe = value.coerceIn(1, 10)
        readerAutoSpeed = safe
        prefs?.edit()?.putInt(KEY_READER_AUTO_SPEED, safe)?.apply()
    }

    fun setUnifiedReaderBackground(value: UnifiedReaderBackground) {
        readerBackground = value
        prefs?.edit()?.putString(KEY_READER_BACKGROUND, value.name)?.apply()
    }

    fun setUnifiedReaderTapZone(value: UnifiedReaderTapZone) {
        readerTapZone = value
        prefs?.edit()?.putString(KEY_READER_TAP_ZONE, value.name)?.apply()
    }

    fun setReaderVolumeKeys(enabled: Boolean) {
        readerVolumeKeys = enabled
        prefs?.edit()?.putBoolean(KEY_READER_VOLUME_KEYS, enabled)?.apply()
    }

    fun setReaderInvertVolumeKeys(enabled: Boolean) {
        readerInvertVolumeKeys = enabled
        prefs?.edit()?.putBoolean(KEY_READER_INVERT_VOLUME, enabled)?.apply()
    }

    fun setReaderShowPageNumber(enabled: Boolean) {
        readerShowPageNumber = enabled
        prefs?.edit()?.putBoolean(KEY_READER_SHOW_PAGE_NUMBER, enabled)?.apply()
    }

    fun setReaderKeepScreenOn(enabled: Boolean) {
        readerKeepScreenOn = enabled
        prefs?.edit()?.putBoolean(KEY_READER_KEEP_SCREEN_ON, enabled)?.apply()
    }

    fun setReaderWebtoonGap(value: Int) {
        val safe = value.coerceIn(0, 24)
        readerWebtoonGap = safe
        prefs?.edit()?.putInt(KEY_READER_WEBTOON_GAP, safe)?.apply()
    }

    fun setReaderWebtoonSidePadding(value: Int) {
        val safe = value.coerceIn(0, 32)
        readerWebtoonSidePadding = safe
        prefs?.edit()?.putInt(KEY_READER_WEBTOON_SIDE, safe)?.apply()
    }

    fun setReaderCropBorders(enabled: Boolean) {
        readerCropBorders = enabled
        prefs?.edit()?.putBoolean(KEY_READER_CROP_BORDERS, enabled)?.apply()
    }

    fun setReaderDoublePage(enabled: Boolean) {
        readerDoublePage = enabled
        prefs?.edit()?.putBoolean(KEY_READER_DOUBLE_PAGE, enabled)?.apply()
    }

    fun setReaderAutoMode(enabled: Boolean) {
        readerAutoMode = enabled
        prefs?.edit()?.putBoolean(KEY_READER_AUTO_MODE, enabled)?.apply()
    }

    fun setReaderDoubleTapZoom(enabled: Boolean) {
        readerDoubleTapZoom = enabled
        prefs?.edit()?.putBoolean(KEY_READER_DOUBLE_TAP_ZOOM, enabled)?.apply()
    }

    fun setReaderEink(enabled: Boolean) {
        readerEink = enabled
        prefs?.edit()?.putBoolean(KEY_READER_EINK, enabled)?.apply()
    }

    fun setReaderAutoNextChapter(enabled: Boolean) {
        readerAutoNextChapter = enabled
        prefs?.edit()?.putBoolean(KEY_READER_AUTO_NEXT_CHAPTER, enabled)?.apply()
    }

    fun setReaderSkipRead(enabled: Boolean) {
        readerSkipRead = enabled
        prefs?.edit()?.putBoolean(KEY_READER_SKIP_READ, enabled)?.apply()
    }

    /** Three optional reader-preset slots; empty slots are returned as null. */
    @Synchronized
    internal fun readerPresets(): List<ReaderPreset?> {
        val array = try {
            JSONArray(prefs?.getString(KEY_READER_PRESETS, "[]") ?: "[]")
        } catch (_: Exception) {
            JSONArray()
        }
        return (0 until 3).map { index ->
            if (index < array.length()) {
                val obj = array.optJSONObject(index)
                if (obj != null) runCatching { ReaderPreset.fromJson(obj) }.getOrNull() else null
            } else {
                null
            }
        }
    }

    @Synchronized
    internal fun saveReaderPreset(slot: Int, preset: ReaderPreset) {
        if (slot !in 0..2) return
        val current = readerPresets()
        val next = List(3) { index -> if (index == slot) preset else current.getOrNull(index) }
        val array = JSONArray()
        next.forEach { item -> array.put(item?.toJson() ?: org.json.JSONObject.NULL) }
        prefs?.edit()?.putString(KEY_READER_PRESETS, array.toString())?.apply()
    }

    @Synchronized
    internal fun deleteReaderPreset(slot: Int) {
        if (slot !in 0..2) return
        val current = readerPresets()
        val array = JSONArray()
        current.forEachIndexed { index, item ->
            array.put(if (index == slot) org.json.JSONObject.NULL else item?.toJson() ?: org.json.JSONObject.NULL)
        }
        prefs?.edit()?.putString(KEY_READER_PRESETS, array.toString())?.apply()
    }

    /** Last read page (1-based) for a source-specific work. */
    fun readerProgress(key: String): Int {
        return prefs?.getInt(KEY_READER_PROGRESS_PREFIX + key, 1) ?: 1
    }

    fun setReaderProgress(key: String, page: Int) {
        prefs?.edit()?.putInt(KEY_READER_PROGRESS_PREFIX + key, page.coerceAtLeast(1))?.apply()
    }

    /** Known page count for a chapter/work, used with progress for skip-read. */
    fun readerTotalPages(key: String): Int =
        prefs?.getInt(KEY_READER_TOTAL_PREFIX + key, 0) ?: 0

    fun setReaderTotalPages(key: String, pages: Int) {
        if (pages <= 0) return
        prefs?.edit()?.putInt(KEY_READER_TOTAL_PREFIX + key, pages)?.apply()
    }

    // ---------------------------------------------------------------------
    // Local unified watch history (works across Bika / JM / Pixiv).
    // ---------------------------------------------------------------------
    @Synchronized
    fun watchHistory(): List<UnifiedHistoryEntry> =
        decodeUnifiedHistory(prefs?.getString(KEY_WATCH_HISTORY, null))

    @Synchronized
    private fun saveWatchHistory(entries: List<UnifiedHistoryEntry>) {
        prefs?.edit()?.putString(KEY_WATCH_HISTORY, encodeUnifiedHistory(entries.take(100)))?.apply()
    }

    /**
     * Called when a native detail opens. An existing row for the same work is
     * moved to the top and keeps its saved chapter/page unless a genuinely new
     * chapter/progress key is supplied.
     */
    @Synchronized
    fun recordWatchOpen(
        item: UnifiedSearchItem,
        title: String = item.title,
        author: String = item.author,
        coverUrl: String? = item.coverUrl,
        category: String? = item.category,
        mediaKind: String? = item.mediaKind,
        progressKey: String? = null,
        chapterOrder: Int? = null,
        chapterTitle: String? = null,
        chapterProgress: Boolean = false,
    ) {
        val current = watchHistory()
        val existing = current.firstOrNull { it.source == item.source && it.id == item.id }
        val effectiveProgressKey = progressKey ?: existing?.progressKey
        val keepExistingProgress = existing != null &&
            (progressKey == null || existing.progressKey == progressKey)
        val chapterProgressKey = chapterProgress || progressKey?.startsWith("bika:") == true
        val savedPage = effectiveProgressKey?.let { readerProgress(it) }?.takeIf { it > 1 }
        val entry = UnifiedHistoryEntry(
            source = item.source,
            id = item.id,
            title = title.ifBlank { existing?.title ?: item.title },
            author = author.ifBlank { existing?.author ?: item.author },
            coverUrl = coverUrl ?: existing?.coverUrl ?: item.coverUrl,
            category = category ?: existing?.category ?: item.category,
            mediaKind = mediaKind ?: existing?.mediaKind ?: item.mediaKind,
            lastViewedAt = System.currentTimeMillis(),
            progressKey = effectiveProgressKey,
            chapterOrder = if (chapterProgressKey) chapterOrder ?: existing?.chapterOrder else existing?.chapterOrder,
            chapterTitle = if (chapterProgressKey) chapterTitle ?: existing?.chapterTitle else existing?.chapterTitle,
            currentPage = if (keepExistingProgress) existing?.currentPage ?: savedPage else savedPage,
            totalPages = if (keepExistingProgress) existing?.totalPages else null,
        )
        saveWatchHistory(listOf(entry) + current.filterNot { it.source == item.source && it.id == item.id })
    }

    /** Updates page progress in the matching history row (no-op if none exists). */
    @Synchronized
    fun updateWatchHistoryProgress(progressKey: String, currentPage: Int, totalPages: Int) {
        val current = watchHistory()
        val index = current.indexOfFirst { it.progressKey == progressKey }
        if (index < 0) return
        val updated = current[index].copy(
            currentPage = currentPage.coerceAtLeast(1),
            totalPages = totalPages.coerceAtLeast(1),
            lastViewedAt = System.currentTimeMillis(),
        )
        saveWatchHistory(listOf(updated) + current.filterIndexed { i, _ -> i != index })
    }

    @Synchronized
    fun removeWatchHistory(source: UnifiedSource, id: String) {
        saveWatchHistory(watchHistory().filterNot { it.source == source && it.id == id })
    }

    @Synchronized
    fun clearWatchHistory() {
        prefs?.edit()?.remove(KEY_WATCH_HISTORY)?.apply()
    }

    fun setPixivFilters(showR18: Boolean, showR18g: Boolean, showAi: Boolean) {
        pixivShowR18 = showR18
        pixivShowR18g = showR18g
        pixivShowAi = showAi
        prefs?.edit()
            ?.putBoolean(KEY_PIXIV_SHOW_R18, showR18)
            ?.putBoolean(KEY_PIXIV_SHOW_R18G, showR18g)
            ?.putBoolean(KEY_PIXIV_SHOW_AI, showAi)
            ?.apply()
    }

    fun setPixivBlockedTags(tags: Set<String>) {
        val clean = tags.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
        pixivBlockedTags = clean
        prefs?.edit()?.putString(KEY_PIXIV_BLOCK_TAGS, clean.sorted().joinToString(","))?.apply()
    }

    fun setPixivBlockedUids(uids: Set<String>) {
        val clean = uids.map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        pixivBlockedUids = clean
        prefs?.edit()?.putString(KEY_PIXIV_BLOCK_UIDS, clean.sorted().joinToString(","))?.apply()
    }

    private fun parsePrefSet(raw: String): Set<String> =
        raw.split(',', '\n', '，').map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
}

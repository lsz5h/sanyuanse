package com.shizq.bika.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shizq.bika.core.data.model.Chapter
import com.shizq.bika.core.data.repository.ChapterRepository
import com.shizq.bika.core.network.BikaDataSource
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import jakarta.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

sealed interface NativeDetailState {
    data object Loading : NativeDetailState
    data class Jm(val detail: JmAlbumDetail) : NativeDetailState
    data class Pixiv(
        val detail: PixivDetail,
        val chapters: List<PixivChapter> = emptyList(),
        val chaptersFailed: Boolean = false,
    ) : NativeDetailState
    data class Bika(
        val detail: BikaUnifiedDetail,
        val chapters: List<BikaUnifiedChapter>,
    ) : NativeDetailState
    data class Error(val message: String) : NativeDetailState
}

sealed interface NativeReaderState {
    data object Closed : NativeReaderState
    data object Loading : NativeReaderState
    /** Shared reader model for every comic/manga source (JM, Pixiv manga). */
    data class Manga(
        val title: String,
        val pages: List<MangaPage>,
        /** Stable key for saved reading progress, e.g. jm:123456 or pixiv:987654. */
        val progressKey: String,
        /** Non-null only for JM; lets reader reload the chapter via another API host. */
        val jmAlbumId: String? = null,
        /** Non-null for Bika chapters; lets the reader refetch pages after a line switch. */
        val bikaComicId: String? = null,
        val bikaChapterOrder: Int? = null,
        /** Series metadata for JM/Pixiv multi-chapter works. */
        val seriesId: String? = null,
        val chapterId: String? = null,
        val chapterOrder: Int? = null,
        val chapterTitle: String? = null,
    ) : NativeReaderState
    /** Pixiv single illustrations / multi-page illustrations keep the gallery-style viewer. */
    data class Illustration(val title: String, val urls: List<String>) : NativeReaderState
    data class Error(val message: String) : NativeReaderState
}

data class MangaPage(
    val page: Int,
    val url: String,
    val jmAlbumId: String? = null,
    val jmScrambleId: String? = null,
    /** Empty string omits the Referer header (Bika CDN); Pixiv keeps its default. */
    val imageReferer: String = "https://www.pixiv.net/",
    /** Absolute path to a UnifiedDownloads page file; used for offline reading. */
    val localPath: String? = null,
)

data class BikaUnifiedDetail(
    val id: String,
    val title: String,
    val author: String,
    val description: String,
    val coverUrl: String?,
    val tags: List<String>,
    val categories: List<String>,
    val chapterCount: Int,
    val pagesCount: Int,
    val finished: Boolean,
    val chineseTeam: String,
)

data class BikaUnifiedChapter(
    val id: String,
    val order: Int,
    val title: String,
    val updatedAt: String,
)

/**
 * Picks the next chapter after [currentOrder]. With [skipRead], a chapter is
 * skipped only when its own total page count is known and its saved page
 * progress reached that total. Progress is looked up by chapter key rather
 * than through the single per-work watch-history row.
 */
internal fun nextBikaChapterForReader(
    chapters: List<BikaUnifiedChapter>,
    currentOrder: Int,
    comicId: String,
    skipRead: Boolean,
    progressOf: (String) -> Int,
    totalPagesOf: (String) -> Int,
): BikaUnifiedChapter? {
    val sorted = chapters.sortedBy { it.order }
    val currentIndex = sorted.indexOfFirst { it.order == currentOrder }
    if (currentIndex < 0) return null
    var index = currentIndex + 1
    while (index < sorted.size) {
        val chapter = sorted[index]
        if (!skipRead) return chapter
        val key = "bika:$comicId:${chapter.order}"
        val total = totalPagesOf(key)
        if (total <= 0 || progressOf(key) < total) return chapter
        index += 1
    }
    return null
}

/**
 * Generic next-chapter lookup for JM and Pixiv series. [progressKeyFor] lets
 * each source use its own per-chapter key while sharing the same skip-read
 * semantics as Bika.
 */
internal fun nextNativeChapterForReader(
    chapters: List<NativeChapter>,
    currentOrder: Int,
    skipRead: Boolean,
    progressKeyFor: (NativeChapter) -> String,
    progressOf: (String) -> Int,
    totalPagesOf: (String) -> Int,
): NativeChapter? {
    val sorted = chapters.sortedBy { it.order }
    val currentIndex = sorted.indexOfFirst { it.order == currentOrder }
    if (currentIndex < 0) return null
    var index = currentIndex + 1
    while (index < sorted.size) {
        val chapter = sorted[index]
        if (!skipRead) return chapter
        val key = progressKeyFor(chapter)
        val total = totalPagesOf(key)
        if (total <= 0 || progressOf(key) < total) return chapter
        index += 1
    }
    return null
}

private const val FALLBACK_BIKA_CHAPTER_LIMIT = 2000

/**
 * Bika's detail response carries the episode count even when the chapter
 * endpoint fails. Falling back to synthetic order-only chapters keeps the
 * detail readable instead of showing "暂无可读章节" for a work that clearly
 * has episodes; the next detail open retries the real chapter titles.
 */
internal fun bikaChaptersOrFallback(
    chapters: List<BikaUnifiedChapter>?,
    episodeCount: Int,
): List<BikaUnifiedChapter> {
    if (!chapters.isNullOrEmpty()) return chapters
    if (episodeCount <= 0) return emptyList()
    val count = episodeCount.coerceAtMost(FALLBACK_BIKA_CHAPTER_LIMIT)
    return (1..count).map { order ->
        BikaUnifiedChapter(
            id = "fallback-$order",
            order = order,
            title = "第 $order 话",
            updatedAt = "",
        )
    }
}

@HiltViewModel
class NativeDetailViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val bika: BikaDataSource,
    private val chapterRepository: ChapterRepository,
) : ViewModel() {
    var state by mutableStateOf<NativeDetailState>(NativeDetailState.Loading)
        private set
    var reader by mutableStateOf<NativeReaderState>(NativeReaderState.Closed)
        private set

    private val jmClient = JmSearchClient()
    private val pixivClient = PixivSearchClient()
    private var loadJob: Job? = null
    private var readerJob: Job? = null
    private var currentItem: UnifiedSearchItem? = null

    fun load(item: UnifiedSearchItem) {
        currentItem = item
        loadJob?.cancel()
        readerJob?.cancel()
        reader = NativeReaderState.Closed
        state = NativeDetailState.Loading
        loadJob = viewModelScope.launch {
            val loaded = try {
                when (item.source) {
                    UnifiedSource.JM -> {
                        val detail = jmClient.album(item.id)
                        // Have the image mirror table ready before the reader
                        // starts fetching pages; this must not delay the detail.
                        viewModelScope.launch { jmClient.warmImageHosts() }
                        NativeDetailState.Jm(detail)
                    }
                    UnifiedSource.PIXIV -> loadPixiv(item)
                    UnifiedSource.BIKA -> loadBika(item.id)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                NativeDetailState.Error(
                    networkErrorMessage(
                        online = UnifiedConnectivity.isOnline(context),
                        raw = e.message,
                        fallback = "详情加载失败",
                    ),
                )
            }
            state = loaded
            if (loaded !is NativeDetailState.Error) recordHistoryOpened(item, loaded)
        }
    }

    /** Keeps the local watch-history row fresh whenever a native detail is viewed. */
    private fun recordHistoryOpened(item: UnifiedSearchItem, loaded: NativeDetailState) {
        when (loaded) {
            is NativeDetailState.Jm -> {
                val isSeries = loaded.detail.chapters.size > 1
                UnifiedRouting.recordWatchOpen(
                    item = item,
                    title = loaded.detail.title,
                    author = loaded.detail.authors.joinToString(" / ").ifBlank { item.author },
                    coverUrl = loaded.detail.coverUrl ?: item.coverUrl,
                    // A series row keeps the last read chapter when the detail is reopened.
                    progressKey = if (isSeries) null else "jm:${item.id}",
                )
            }
            is NativeDetailState.Pixiv -> {
                val isSeries = loaded.chapters.size > 1
                UnifiedRouting.recordWatchOpen(
                    item = item,
                    title = loaded.detail.seriesTitle ?: loaded.detail.title,
                    author = loaded.detail.author.ifBlank { item.author },
                    coverUrl = loaded.detail.coverUrl ?: item.coverUrl,
                    mediaKind = loaded.detail.mediaKind ?: item.mediaKind,
                    progressKey = if (isSeries) null else "pixiv:${item.id}",
                )
            }
            is NativeDetailState.Bika -> UnifiedRouting.recordWatchOpen(
                item = item,
                title = loaded.detail.title,
                author = loaded.detail.author,
                coverUrl = loaded.detail.coverUrl ?: item.coverUrl,
                // Opening the detail must not erase the last chapter/page saved for resume.
                progressKey = null,
            )
            else -> Unit
        }
    }

    fun openReader(item: UnifiedSearchItem) {
        when (val current = state) {
            is NativeDetailState.Jm -> {
                if (current.detail.chapters.size > 1) {
                    val chapter = current.detail.chapters.firstOrNull {
                        it.order == item.resumeChapterOrder
                    } ?: current.detail.chapters.first()
                    openJmChapter(item, chapter)
                    return
                }
                readerJob?.cancel()
                reader = NativeReaderState.Loading
                readerJob = viewModelScope.launch {
                    reader = try {
                        val data = jmClient.pages(item.id)
                        NativeReaderState.Manga(
                            title = data.title,
                            pages = data.pages.map { page ->
                                MangaPage(
                                    page = page.page,
                                    url = page.url,
                                    jmAlbumId = data.id,
                                    jmScrambleId = data.scrambleId,
                                )
                            },
                            progressKey = "jm:${item.id}",
                            jmAlbumId = item.id,
                        )
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        NativeReaderState.Error(
                            networkErrorMessage(
                                online = UnifiedConnectivity.isOnline(context),
                                raw = e.message,
                                fallback = "取页失败",
                            ),
                        )
                    }
                }
            }
            is NativeDetailState.Pixiv -> {
                if (current.chapters.size > 1) {
                    val chapter = current.chapters.firstOrNull {
                        it.chapter.order == item.resumeChapterOrder
                    } ?: current.chapters.firstOrNull {
                        it.chapter.id == current.detail.id
                    } ?: current.chapters.first()
                    openPixivChapter(item, chapter.chapter.order)
                    return
                }
                reader = if (current.detail.pageUrls.isEmpty()) {
                    NativeReaderState.Error("这个作品暂时没有可取回的图片")
                } else {
                    if (current.detail.mediaKind == "漫画") {
                        NativeReaderState.Manga(
                            title = current.detail.title,
                            pages = current.detail.pageUrls.mapIndexed { index, url ->
                                MangaPage(page = index + 1, url = url)
                            },
                            progressKey = "pixiv:${item.id}",
                        )
                    } else {
                        NativeReaderState.Illustration(current.detail.title, current.detail.pageUrls)
                    }
                }
            }
            else -> Unit
        }
    }

    /** Opens one selected chapter of a JM series using that chapter's own id. */
    fun openJmChapter(item: UnifiedSearchItem, chapter: NativeChapter) {
        val detail = (state as? NativeDetailState.Jm)?.detail ?: return
        val isSeries = detail.chapters.size > 1
        val seriesId = detail.seriesId ?: item.id
        val progressKey = if (isSeries) "jm:$seriesId:${chapter.id}" else "jm:${item.id}"
        readerJob?.cancel()
        reader = NativeReaderState.Loading
        UnifiedRouting.recordWatchOpen(
            item = item,
            title = detail.title,
            author = detail.authors.joinToString(" / ").ifBlank { item.author },
            coverUrl = detail.coverUrl ?: item.coverUrl,
            progressKey = progressKey,
            chapterOrder = if (isSeries) chapter.order else null,
            chapterTitle = if (isSeries) chapter.title else null,
            chapterProgress = isSeries,
        )
        readerJob = viewModelScope.launch {
            reader = try {
                val data = jmClient.pages(chapter.id)
                NativeReaderState.Manga(
                    title = if (isSeries) listOf(detail.title, chapter.title).joinToString(" · ") else data.title,
                    pages = data.pages.map { page ->
                        MangaPage(
                            page = page.page,
                            url = page.url,
                            jmAlbumId = data.id,
                            jmScrambleId = data.scrambleId,
                        )
                    },
                    progressKey = progressKey,
                    jmAlbumId = data.id,
                    seriesId = if (isSeries) seriesId else null,
                    chapterId = if (isSeries) chapter.id else null,
                    chapterOrder = if (isSeries) chapter.order else null,
                    chapterTitle = if (isSeries) chapter.title else null,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                NativeReaderState.Error(
                    networkErrorMessage(
                        online = UnifiedConnectivity.isOnline(context),
                        raw = e.message,
                        fallback = "取页失败",
                    ),
                )
            }
        }
    }

    /** Opens one selected chapter of a Pixiv manga series from the cached series detail. */
    fun openPixivChapter(item: UnifiedSearchItem, chapterOrder: Int) {
        val current = state as? NativeDetailState.Pixiv ?: return
        val selected = current.chapters.firstOrNull { it.chapter.order == chapterOrder } ?: return
        val detail = selected.detail
        val isSeries = current.chapters.size > 1
        val seriesId = detail.seriesId ?: current.detail.seriesId ?: item.id
        val progressKey = if (isSeries) "pixiv:$seriesId:${selected.chapter.id}" else "pixiv:${item.id}"
        val seriesTitle = detail.seriesTitle ?: current.detail.seriesTitle
        val displayTitle = if (isSeries) {
            listOfNotNull(seriesTitle, selected.chapter.title).joinToString(" · ")
        } else {
            detail.title
        }
        readerJob?.cancel()
        UnifiedRouting.recordWatchOpen(
            item = item,
            title = seriesTitle ?: detail.title,
            author = detail.author.ifBlank { item.author },
            coverUrl = detail.coverUrl ?: item.coverUrl,
            mediaKind = detail.mediaKind ?: item.mediaKind,
            progressKey = progressKey,
            chapterOrder = if (isSeries) selected.chapter.order else null,
            chapterTitle = if (isSeries) selected.chapter.title else null,
            chapterProgress = isSeries,
        )
        reader = when {
            detail.mediaKind == "漫画" && detail.pageUrls.isNotEmpty() -> NativeReaderState.Manga(
                title = displayTitle,
                pages = detail.pageUrls.mapIndexed { index, url ->
                    MangaPage(page = index + 1, url = url)
                },
                progressKey = progressKey,
                seriesId = if (isSeries) seriesId else null,
                chapterId = if (isSeries) selected.chapter.id else null,
                chapterOrder = if (isSeries) selected.chapter.order else null,
                chapterTitle = if (isSeries) selected.chapter.title else null,
            )
            detail.pageUrls.isNotEmpty() -> NativeReaderState.Illustration(displayTitle, detail.pageUrls)
            else -> NativeReaderState.Error("这个作品暂时没有可取回的图片")
        }
    }

    /** Updates the native detail metadata when another Pixiv series chapter is selected. */
    fun selectPixivChapter(chapterOrder: Int) {
        val current = state as? NativeDetailState.Pixiv ?: return
        val selected = current.chapters.firstOrNull { it.chapter.order == chapterOrder } ?: return
        state = current.copy(detail = selected.detail)
    }

    /** Retries a failed Pixiv series lookup without discarding the loaded detail. */
    fun retryPixivChapters(item: UnifiedSearchItem) {
        val current = state as? NativeDetailState.Pixiv ?: return
        val seriesId = current.detail.seriesId ?: return
        viewModelScope.launch {
            val chapters = runCatching { pixivClient.illustSeries(seriesId) }.getOrNull() ?: return@launch
            val latest = state as? NativeDetailState.Pixiv ?: return@launch
            if (latest.detail.seriesId != seriesId) return@launch
            val selected = chapters.firstOrNull { it.chapter.order == item.resumeChapterOrder }
                ?: chapters.firstOrNull { it.chapter.id == latest.detail.id }
                ?: chapters.firstOrNull()
            state = latest.copy(
                detail = selected?.detail ?: latest.detail,
                chapters = chapters,
                chaptersFailed = false,
            )
        }
    }

    /** Continues a JM series from the reader; skip-read uses per-chapter saved progress. */
    fun openNextJmChapter(skipRead: Boolean): Boolean {
        val current = reader as? NativeReaderState.Manga ?: return false
        val seriesId = current.seriesId ?: return false
        val detailState = state as? NativeDetailState.Jm ?: return false
        val chapters = detailState.detail.chapters
        val currentOrder = current.chapterOrder
            ?: chapters.firstOrNull { it.id == current.chapterId }?.order
            ?: return false
        val next = nextNativeChapterForReader(
            chapters = chapters,
            currentOrder = currentOrder,
            skipRead = skipRead,
            progressKeyFor = { "jm:$seriesId:${it.id}" },
            progressOf = UnifiedRouting::readerProgress,
            totalPagesOf = UnifiedRouting::readerTotalPages,
        ) ?: return false
        val item = currentItem
            ?: UnifiedSearchItem(
                source = UnifiedSource.JM,
                id = seriesId,
                title = detailState.detail.title,
                author = detailState.detail.authors.joinToString(" / "),
            )
        openJmChapter(item, next)
        return true
    }

    /** Continues a Pixiv manga series from the reader; skip-read uses per-chapter saved progress. */
    fun openNextPixivChapter(skipRead: Boolean): Boolean {
        val current = reader as? NativeReaderState.Manga ?: return false
        val seriesId = current.seriesId ?: return false
        val pixiv = state as? NativeDetailState.Pixiv ?: return false
        val chapters = pixiv.chapters.map { it.chapter }
        val currentOrder = current.chapterOrder
            ?: chapters.firstOrNull { it.id == current.chapterId }?.order
            ?: return false
        val next = nextNativeChapterForReader(
            chapters = chapters,
            currentOrder = currentOrder,
            skipRead = skipRead,
            progressKeyFor = { "pixiv:$seriesId:${it.id}" },
            progressOf = UnifiedRouting::readerProgress,
            totalPagesOf = UnifiedRouting::readerTotalPages,
        ) ?: return false
        val item = currentItem
            ?: UnifiedSearchItem(
                source = UnifiedSource.PIXIV,
                id = next.id,
                title = pixiv.detail.title,
                author = pixiv.detail.author,
            )
        openPixivChapter(item, next.order)
        return true
    }

    /**
     * Refetches the current JM chapter from a different API host while the
     * reader keeps its current page. Image CDN URLs can differ per host, so
     * this is the native equivalent of the user manually switching routes.
     */
    suspend fun reloadJmPages(albumId: String): Boolean {
        val current = reader as? NativeReaderState.Manga ?: return false
        if (current.jmAlbumId != albumId) return false
        return try {
            val data = jmClient.pages(albumId, avoidHost = jmClient.lastPageHost(albumId))
            val refreshed = data.pages.map { page ->
                MangaPage(
                    page = page.page,
                    url = page.url,
                    jmAlbumId = data.id,
                    jmScrambleId = data.scrambleId,
                )
            }
            if (refreshed.isEmpty()) return false
            val latest = reader as? NativeReaderState.Manga
            if (latest != null && latest.jmAlbumId == albumId) {
                reader = latest.copy(
                    title = data.title.ifBlank { latest.title },
                    pages = refreshed,
                )
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Refetches the current Bika chapter after an image/line failure. The
     * unified reader keeps its current page, just like the JM host reload.
     */
    suspend fun reloadBikaPages(comicId: String, chapterOrder: Int): Boolean {
        val current = reader as? NativeReaderState.Manga ?: return false
        if (current.bikaComicId != comicId || current.bikaChapterOrder != chapterOrder) return false
        return try {
            val allPages = mutableListOf<MangaPage>()
            var apiPage = 1
            var totalApiPages = 1
            while (apiPage <= totalApiPages && apiPage <= 200) {
                val response = bika.getChapterPages(comicId, chapterOrder, apiPage)
                val pageData = response.imagePages
                totalApiPages = pageData.pages.coerceAtLeast(1)
                val mapped = pageData.docs
                    .map { it.media.originalImageUrl }
                    .filter { it.startsWith("http") }
                    .mapIndexed { index, url ->
                        MangaPage(
                            page = allPages.size + index + 1,
                            url = url,
                            imageReferer = "",
                        )
                    }
                allPages += mapped
                if (pageData.docs.isEmpty() || mapped.isEmpty()) break
                apiPage += 1
            }
            if (allPages.isEmpty()) return false
            val latest = reader as? NativeReaderState.Manga
            if (latest != null && latest.bikaComicId == comicId && latest.bikaChapterOrder == chapterOrder) {
                reader = latest.copy(pages = allPages)
            }
            true
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Bika chapter pages go through the same unified reader as JM/Pixiv.
     * The detail is fetched through Bika's authenticated native data source;
     * only the presentation layer is unified here.
     */
    fun openBikaChapter(comicId: String, comicTitle: String, chapter: BikaUnifiedChapter) {
        readerJob?.cancel()
        reader = NativeReaderState.Loading
        UnifiedRouting.recordWatchOpen(
            item = UnifiedSearchItem(
                source = UnifiedSource.BIKA,
                id = comicId,
                title = comicTitle,
                author = "",
            ),
            title = comicTitle,
            progressKey = "bika:$comicId:${chapter.order}",
            chapterOrder = chapter.order,
            chapterTitle = chapter.title,
        )
        readerJob = viewModelScope.launch {
            reader = try {
                val allPages = mutableListOf<MangaPage>()
                var apiPage = 1
                var totalApiPages = 1
                while (apiPage <= totalApiPages && apiPage <= 200) {
                    val response = bika.getChapterPages(comicId, chapter.order, apiPage)
                    val pageData = response.imagePages
                    totalApiPages = pageData.pages.coerceAtLeast(1)
                    val mapped = pageData.docs
                        .map { it.media.originalImageUrl }
                        .filter { it.startsWith("http") }
                        .mapIndexed { index, url ->
                            MangaPage(
                                page = allPages.size + index + 1,
                                url = url,
                                imageReferer = "",
                            )
                        }
                    allPages += mapped
                    if (pageData.docs.isEmpty() || mapped.isEmpty()) break
                    apiPage += 1
                }
                if (allPages.isEmpty()) throw IllegalStateException("这一话没有取到可显示的页面")
                NativeReaderState.Manga(
                    title = listOf(comicTitle, chapter.title).filter { it.isNotBlank() }.joinToString(" · "),
                    pages = allPages,
                    progressKey = "bika:$comicId:${chapter.order}",
                    bikaComicId = comicId,
                    bikaChapterOrder = chapter.order,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                NativeReaderState.Error(
                    networkErrorMessage(
                        online = UnifiedConnectivity.isOnline(context),
                        raw = e.message,
                        fallback = "取页失败",
                    ),
                )
            }
        }
    }

    /**
     * Opens the next Bika chapter in reading order. When [skipRead] is true,
     * chapters whose last saved page reached the chapter total are skipped.
     */
    fun openNextBikaChapter(skipRead: Boolean): Boolean {
        val current = reader as? NativeReaderState.Manga ?: return false
        val comicId = current.bikaComicId ?: return false
        val order = current.bikaChapterOrder ?: return false
        val detail = state as? NativeDetailState.Bika ?: return false
        val next = nextBikaChapterForReader(
            chapters = detail.chapters,
            currentOrder = order,
            comicId = comicId,
            skipRead = skipRead,
            progressOf = UnifiedRouting::readerProgress,
            totalPagesOf = UnifiedRouting::readerTotalPages,
        ) ?: return false
        openBikaChapter(comicId, detail.detail.title, next)
        return true
    }

    /**
     * Resolve the current work/chapter into a durable page request. The actual
     * image transfer is handled by UnifiedDownloads so it can be observed from
     * "我的 → 下载" and reused for offline reading.
     */
    suspend fun enqueueDownload(
        item: UnifiedSearchItem,
        selectedChapterOrder: Int? = null,
        useOriginal: Boolean = false,
    ): String {
        return try {
            val request = when (val current = state) {
                is NativeDetailState.Jm -> {
                    val isSeries = current.detail.chapters.size > 1
                    val chapter = if (isSeries) {
                        current.detail.chapters.firstOrNull { it.order == selectedChapterOrder }
                            ?: return "请先选择要下载的章节"
                    } else {
                        null
                    }
                    val data = jmClient.pages(chapter?.id ?: item.id)
                    val pages = data.pages.map { page ->
                        UnifiedDownloadPage(
                            page = page.page,
                            sourceUrl = page.url,
                            jmAlbumId = data.id,
                            jmScrambleId = data.scrambleId,
                            referer = "https://www.cdnbtd.net/",
                        )
                    }
                    if (pages.isEmpty()) return "这个作品暂时没有可下载的页面"
                    UnifiedDownloadRequest(
                        source = UnifiedSource.JM,
                        // Series entries are keyed by the series root so the same
                        // chapter downloaded from a different entry id dedupes.
                        workId = if (isSeries) current.detail.seriesId ?: item.id else item.id,
                        title = current.detail.title,
                        author = current.detail.authors.joinToString(" / ").ifBlank { item.author },
                        coverUrl = item.coverUrl,
                        mediaKind = "漫画",
                        chapterOrder = chapter?.order,
                        chapterTitle = chapter?.title,
                        pages = pages,
                    )
                }
                is NativeDetailState.Pixiv -> {
                    val isSeries = current.chapters.size > 1
                    val selected = if (isSeries) {
                        current.chapters.firstOrNull { it.chapter.order == selectedChapterOrder }
                            ?: current.chapters.firstOrNull { it.chapter.id == current.detail.id }
                            ?: return "请先选择要下载的章节"
                    } else {
                        null
                    }
                    val detail = selected?.detail ?: current.detail
                    val urls = if (useOriginal && detail.pageOriginalUrls.isNotEmpty()) {
                        detail.pageOriginalUrls
                    } else {
                        detail.pageUrls
                    }
                    if (urls.isEmpty()) return "这个作品暂时没有可下载的图片"
                    UnifiedDownloadRequest(
                        source = UnifiedSource.PIXIV,
                        workId = if (isSeries) detail.seriesId ?: item.id else item.id,
                        title = detail.seriesTitle ?: detail.title,
                        author = detail.author.ifBlank { item.author },
                        coverUrl = detail.coverUrl ?: item.coverUrl,
                        mediaKind = detail.mediaKind,
                        chapterOrder = selected?.chapter?.order,
                        chapterTitle = selected?.chapter?.title,
                        pages = urls.mapIndexed { index, url ->
                            UnifiedDownloadPage(
                                page = index + 1,
                                sourceUrl = url,
                                referer = "https://www.pixiv.net/",
                            )
                        },
                    )
                }
                is NativeDetailState.Bika -> {
                    val chapter = current.chapters.firstOrNull { it.order == selectedChapterOrder }
                        ?: current.chapters.firstOrNull { it.order == 1 }
                        ?: current.chapters.firstOrNull()
                        ?: return "这部作品暂时没有可下载的章节"
                    val pages = mutableListOf<UnifiedDownloadPage>()
                    var apiPage = 1
                    var totalApiPages = 1
                    while (apiPage <= totalApiPages && apiPage <= 200) {
                        val response = bika.getChapterPages(item.id, chapter.order, apiPage)
                        val pageData = response.imagePages
                        totalApiPages = pageData.pages.coerceAtLeast(1)
                        val mapped = pageData.docs
                            .map { it.media.originalImageUrl }
                            .filter { it.startsWith("http") }
                            .mapIndexed { index, url ->
                                UnifiedDownloadPage(
                                    page = pages.size + index + 1,
                                    sourceUrl = url,
                                    referer = "",
                                )
                            }
                        pages += mapped
                        if (pageData.docs.isEmpty() || mapped.isEmpty()) break
                        apiPage += 1
                    }
                    if (pages.isEmpty()) return "这一话没有可下载的页面"
                    UnifiedDownloadRequest(
                        source = UnifiedSource.BIKA,
                        workId = item.id,
                        title = current.detail.title,
                        author = current.detail.author,
                        coverUrl = current.detail.coverUrl ?: item.coverUrl,
                        mediaKind = null,
                        chapterOrder = chapter.order,
                        chapterTitle = chapter.title,
                        pages = pages,
                    )
                }
                else -> return "详情尚未加载完成"
            }
            if (UnifiedDownloads.enqueue(request)) "已加入下载队列"
            else "已经在下载列表中"
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            networkErrorMessage(
                online = UnifiedConnectivity.isOnline(context),
                raw = e.message,
                fallback = "下载准备失败",
            )
        }
    }

    fun closeReader() {
        readerJob?.cancel()
        reader = NativeReaderState.Closed
    }

    private suspend fun loadPixiv(item: UnifiedSearchItem): NativeDetailState.Pixiv {
        val detail = pixivClient.illustDetail(item.id)
        val seriesId = detail.seriesId
        val chaptersResult = if (detail.mediaKind == "漫画" && seriesId != null) {
            runCatching { pixivClient.illustSeries(seriesId) }
        } else {
            Result.success(emptyList<PixivChapter>())
        }
        val chapters = chaptersResult.getOrNull().orEmpty()
        val selected = chapters.firstOrNull { it.chapter.order == item.resumeChapterOrder }
            ?: chapters.firstOrNull { it.chapter.id == detail.id }
            ?: chapters.firstOrNull()
        return NativeDetailState.Pixiv(
            detail = selected?.detail ?: detail,
            chapters = chapters,
            chaptersFailed = chaptersResult.isFailure,
        )
    }

    private suspend fun loadBika(id: String): NativeDetailState = coroutineScope {
        val detailDeferred = async { bika.getComicDetails(id) }
        val chaptersDeferred = async {
            runCatching { chapterRepository.getAllChapters(id) }
        }
        val raw = detailDeferred.await().comic
        val fetchedChapters = chaptersDeferred.await().getOrNull()
        val chapters = bikaChaptersOrFallback(
            chapters = fetchedChapters?.map(Chapter::toUnifiedBikaChapter),
            episodeCount = raw.epsCount,
        )
        val cover = raw.thumb.originalImageUrl.takeIf { it.isNotBlank() && !it.endsWith("static/") }
        NativeDetailState.Bika(
            detail = BikaUnifiedDetail(
                id = raw.id.ifBlank { id },
                title = raw.title.ifBlank { "未命名作品" },
                author = raw.author.ifBlank { "未知作者" },
                description = raw.description
                    .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
                    .replace(Regex("<[^>]+>"), "")
                    .replace("&nbsp;", " ")
                    .replace("&amp;", "&")
                    .trim(),
                coverUrl = cover,
                tags = raw.tags,
                categories = raw.categories,
                chapterCount = if (chapters.isNotEmpty()) chapters.size else raw.epsCount,
                pagesCount = raw.pagesCount,
                finished = raw.finished,
                chineseTeam = raw.chineseTeam,
            ),
            chapters = chapters,
        )
    }
}

private fun Chapter.toUnifiedBikaChapter(): BikaUnifiedChapter =
    BikaUnifiedChapter(id = id, order = order, title = title, updatedAt = updatedAt)

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.shizq.bika.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.shizq.bika.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val DetailBikaAccent = ComposeColor(0xFFE9548A)
private val DetailJmAccent = ComposeColor(0xFFFF8A3D)
private val DetailPixivAccent = ComposeColor(0xFF0E9BF0)
private val ReaderBackground = Color(0xFF0E0E10)

private data class PendingCreator(
    val name: String,
    val kind: String,
)

private fun detailSourceLabel(source: UnifiedSource): String = when (source) {
    UnifiedSource.BIKA -> "哔咔 BIKA"
    UnifiedSource.JM -> "JMComic3"
    UnifiedSource.PIXIV -> "Pixiv Viewer"
}

private fun splitDetailCreators(raw: String): List<String> =
    SearchKeywordPlanner.splitCreators(raw)

private fun splitDetailAuthors(raw: String): List<String> =
    splitDetailCreators(raw).ifEmpty { listOf("未知作者") }

@Composable
fun NativeDetailScreen(
    item: UnifiedSearchItem,
    onBack: () -> Unit,
    hasCurrentSearch: Boolean,
    onTagAction: (String, DetailTagAction) -> Unit,
    onCreatorAction: (String, String, DetailTagAction) -> Unit,
    viewModel: NativeDetailViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingTag by remember { mutableStateOf<String?>(null) }
    var pendingCreator by remember { mutableStateOf<PendingCreator?>(null) }
    var downloadBusy by remember { mutableStateOf(false) }
    val isFavorite = UnifiedFavorites.isFavorite(item.source, item.id)
    fun toggleFavorite() {
        val nowFavorite = UnifiedFavorites.toggle(item)
        Toast.makeText(
            context,
            if (nowFavorite) "已收藏到本机" else "已取消收藏",
            Toast.LENGTH_SHORT,
        ).show()
    }
    fun startDownload(chapterOrder: Int?, useOriginal: Boolean = false) {
        if (downloadBusy) return
        downloadBusy = true
        scope.launch {
            val message = viewModel.enqueueDownload(item, chapterOrder, useOriginal)
            downloadBusy = false
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }
    var selectedBikaChapterOrder by rememberSaveable(item.source.name, item.id, item.resumeChapterOrder) {
        mutableIntStateOf(item.resumeChapterOrder ?: 0)
    }
    var selectedJmChapterOrder by rememberSaveable(item.source.name, item.id, item.resumeChapterOrder) {
        mutableIntStateOf(item.resumeChapterOrder ?: 0)
    }
    var selectedPixivChapterOrder by rememberSaveable(item.source.name, item.id, item.resumeChapterOrder) {
        mutableIntStateOf(item.resumeChapterOrder ?: 0)
    }
    LaunchedEffect(item.source, item.id) {
        viewModel.load(item)
    }
    BackHandler {
        if (viewModel.reader == NativeReaderState.Closed) onBack() else viewModel.closeReader()
    }
    when (val reader = viewModel.reader) {
        NativeReaderState.Closed -> {
            when (val detail = viewModel.state) {
                NativeDetailState.Loading -> DetailMessage(
                    title = "正在加载作品详情…",
                    loading = true,
                    onBack = onBack,
                )
                is NativeDetailState.Error -> DetailMessage(
                    title = "详情加载失败",
                    message = detail.message,
                    onBack = onBack,
                    onRetry = { viewModel.load(item) },
                )
                is NativeDetailState.Jm -> {
                    val d = detail.detail
                    val isSeries = d.chapters.size > 1
                    val selectedChapter = if (isSeries) {
                        d.chapters.firstOrNull { it.order == selectedJmChapterOrder }
                            ?: d.chapters.firstOrNull { it.order == item.resumeChapterOrder }
                            ?: d.chapters.firstOrNull { it.order == 1 }
                            ?: d.chapters.firstOrNull()
                    } else {
                        null
                    }
                    val resumePage = if (selectedChapter != null) {
                        UnifiedRouting.readerProgress(
                            "jm:${d.seriesId ?: item.id}:${selectedChapter.id}",
                        )
                    } else {
                        UnifiedRouting.readerProgress("jm:${item.id}")
                    }
                    DetailContent(
                        sourceLabel = "JMComic3",
                        title = d.title,
                        authors = d.authors.map { it.trim() }.filter { it.isNotEmpty() }
                            .ifEmpty { listOf("未知作者") },
                        meta = if (isSeries) {
                            "${d.chapters.size} 话 · 共 ${d.totalPhotos} 页"
                        } else {
                            "共 ${d.totalPhotos} 页"
                        },
                        tags = d.tags,
                        description = d.description,
                        coverUrl = d.coverUrl ?: item.coverUrl,
                        coverFallbackUrl = item.coverUrl,
                        iconRes = R.drawable.ic_source_jm,
                        accent = DetailJmAccent,
                        actionLabel = when {
                            selectedChapter != null && resumePage > 1 ->
                                "继续阅读 · ${selectedChapter.title} · 上次到第 $resumePage 页"
                            selectedChapter != null -> "开始阅读 · ${selectedChapter.title}"
                            resumePage > 1 -> "继续阅读 · 上次到第 $resumePage 页"
                            else -> "原生漫画阅读 · 开始取页"
                        },
                        onAction = {
                            if (selectedChapter != null) {
                                viewModel.openJmChapter(item, selectedChapter)
                            } else {
                                viewModel.openReader(item)
                            }
                        },
                        onBack = onBack,
                        onSearchTag = { pendingTag = it },
                        onSearchCreator = { name, kind ->
                            pendingCreator = PendingCreator(name, kind)
                        },
                        chapters = if (isSeries) d.chapters else emptyList(),
                        selectedChapterOrder = selectedChapter?.order,
                        onSelectChapter = { selectedJmChapterOrder = it.order },
                        isFavorite = isFavorite,
                        onToggleFavorite = { toggleFavorite() },
                        onDownload = { startDownload(if (isSeries) selectedChapter?.order else null) },
                        downloadLabel = if (isSeries) "下载本话" else "下载本作",
                        downloadBusy = downloadBusy,
                        downloadEnabled = !isSeries || selectedChapter != null,
                    )
                }
                is NativeDetailState.Pixiv -> {
                    val d = detail.detail
                    if (d.mediaKind != "漫画") {
                        PixivIllustrationDetail(
                            detail = d,
                            fallbackCoverUrl = item.coverUrl,
                            onBack = onBack,
                            onSearchTag = { pendingTag = it },
                            onSearchCreator = { name, kind ->
                                pendingCreator = PendingCreator(name, kind)
                            },
                            isFavorite = isFavorite,
                            onToggleFavorite = { toggleFavorite() },
                            onDownload = { useOriginal -> startDownload(null, useOriginal) },
                            downloadBusy = downloadBusy,
                        )
                    } else {
                        val isSeries = detail.chapters.size > 1
                        val selectedChapter = if (isSeries) {
                            detail.chapters.firstOrNull { it.chapter.order == selectedPixivChapterOrder }?.chapter
                                ?: detail.chapters.firstOrNull { it.chapter.order == item.resumeChapterOrder }?.chapter
                                ?: detail.chapters.firstOrNull { it.chapter.id == d.id }?.chapter
                                ?: detail.chapters.firstOrNull()?.chapter
                        } else {
                            null
                        }
                        val resumePage = if (selectedChapter != null) {
                            UnifiedRouting.readerProgress(
                                "pixiv:${d.seriesId ?: item.id}:${selectedChapter.id}",
                            )
                        } else {
                            UnifiedRouting.readerProgress("pixiv:${item.id}")
                        }
                        val totalSeriesPages = if (isSeries) {
                            detail.chapters.sumOf { it.chapter.pageCount ?: 0 }
                        } else {
                            0
                        }
                        DetailContent(
                            sourceLabel = "Pixiv Viewer",
                            title = if (isSeries) d.seriesTitle ?: d.title else d.title,
                            authors = splitDetailAuthors(d.author),
                            meta = if (isSeries) {
                                listOfNotNull(
                                    d.mediaKind,
                                    "${detail.chapters.size} 话",
                                    if (totalSeriesPages > 0) "共 $totalSeriesPages 页" else null,
                                ).joinToString(" · ")
                            } else {
                                listOfNotNull(d.mediaKind, "共 ${d.pageCount} 页").joinToString(" · ")
                            },
                            tags = d.tags,
                            description = d.description,
                            coverUrl = d.coverUrl,
                            coverFallbackUrl = item.coverUrl,
                            iconRes = R.drawable.ic_source_pixiv,
                            accent = DetailPixivAccent,
                            actionLabel = when {
                                selectedChapter != null && resumePage > 1 ->
                                    "继续阅读 · ${selectedChapter.title} · 上次到第 $resumePage 页"
                                selectedChapter != null -> "开始阅读 · ${selectedChapter.title}"
                                resumePage > 1 -> "继续阅读 · 上次到第 $resumePage 页"
                                else -> "原生漫画阅读 · 共 ${d.pageUrls.size} 页"
                            },
                            onAction = {
                                if (selectedChapter != null) {
                                    viewModel.openPixivChapter(item, selectedChapter.order)
                                } else {
                                    viewModel.openReader(item)
                                }
                            },
                            onBack = onBack,
                            onSearchTag = { pendingTag = it },
                            onSearchCreator = { name, kind ->
                                pendingCreator = PendingCreator(name, kind)
                            },
                            chapters = if (isSeries) detail.chapters.map { it.chapter } else emptyList(),
                            selectedChapterOrder = selectedChapter?.order,
                            onSelectChapter = { chapter ->
                                selectedPixivChapterOrder = chapter.order
                                viewModel.selectPixivChapter(chapter.order)
                            },
                            chaptersError = detail.chaptersFailed,
                            onRetryChapters = { viewModel.retryPixivChapters(item) },
                            isFavorite = isFavorite,
                            onToggleFavorite = { toggleFavorite() },
                            onDownload = { startDownload(if (isSeries) selectedChapter?.order else null) },
                            downloadLabel = if (isSeries) "下载本话" else "下载本作",
                            downloadBusy = downloadBusy,
                            downloadEnabled = !isSeries || selectedChapter != null,
                        )
                    }
                }
                is NativeDetailState.Bika -> {
                    val d = detail.detail
                    val selectedChapter = detail.chapters
                        .firstOrNull { it.order == selectedBikaChapterOrder }
                        ?: detail.chapters.firstOrNull { it.order == 1 }
                        ?: detail.chapters.firstOrNull()
                    val resumePage = selectedChapter?.let {
                        UnifiedRouting.readerProgress("bika:${item.id}:${it.order}")
                    } ?: 1
                    DetailContent(
                        sourceLabel = "哔咔 BIKA",
                        title = d.title,
                        authors = splitDetailAuthors(d.author),
                        chineseTeam = splitDetailCreators(d.chineseTeam),
                        meta = listOf(
                            if (d.finished) "已完结" else "连载中",
                            "共 ${d.chapterCount} 话",
                            if (d.pagesCount > 0) "${d.pagesCount} 页" else null,
                        ).filterNotNull().joinToString(" · "),
                        tags = (d.tags + d.categories).distinct(),
                        description = d.description,
                        coverUrl = d.coverUrl,
                        coverFallbackUrl = item.coverUrl,
                        iconRes = R.drawable.ic_bika,
                        accent = DetailBikaAccent,
                        actionLabel = when {
                            selectedChapter == null -> "暂无可读章节"
                            resumePage > 1 -> "继续阅读 · ${selectedChapter.title}"
                            else -> "开始阅读 · ${selectedChapter.title}"
                        },
                        actionEnabled = selectedChapter != null,
                        chapters = detail.chapters.map { it.toNativeChapter() },
                        selectedChapterOrder = selectedChapter?.order,
                        onSelectChapter = { selectedBikaChapterOrder = it.order },
                        onAction = {
                            if (selectedChapter != null) {
                                viewModel.openBikaChapter(item.id, d.title, selectedChapter)
                            }
                        },
                        onBack = onBack,
                        onSearchTag = { pendingTag = it },
                        onSearchCreator = { name, kind ->
                            pendingCreator = PendingCreator(name, kind)
                        },
                        isFavorite = isFavorite,
                        onToggleFavorite = { toggleFavorite() },
                        onDownload = {
                            if (selectedChapter != null) startDownload(selectedChapter.order)
                        },
                        downloadLabel = "下载本话",
                        downloadBusy = downloadBusy,
                        downloadEnabled = selectedChapter != null,
                    )
                }
            }
        }
        NativeReaderState.Loading -> ReaderStatus(
            title = "正在取回漫画页面…",
            subtitle = detailSourceLabel(item.source),
            onBack = viewModel::closeReader,
        )
        is NativeReaderState.Error -> ReaderStatus(
            title = "无法打开原生阅读",
            subtitle = reader.message,
            onBack = viewModel::closeReader,
            showSpinner = false,
        )
        is NativeReaderState.Manga -> {
            val jmAlbumId = reader.jmAlbumId
            val bikaComicId = reader.bikaComicId
            val bikaChapterOrder = reader.bikaChapterOrder
            UnifiedMangaReader(
                title = reader.title,
                pages = reader.pages,
                progressKey = reader.progressKey,
                sourceLabelOverride = detailSourceLabel(item.source),
                onBack = viewModel::closeReader,
                onReloadPages = when {
                    jmAlbumId != null -> {
                        { viewModel.reloadJmPages(jmAlbumId) }
                    }
                    bikaComicId != null && bikaChapterOrder != null -> {
                        { viewModel.reloadBikaPages(bikaComicId, bikaChapterOrder) }
                    }
                    else -> null
                },
                onDownloadChapter = when {
                    bikaComicId != null && bikaChapterOrder != null -> {
                        { startDownload(bikaChapterOrder) }
                    }
                    reader.seriesId != null && reader.chapterOrder != null -> {
                        { startDownload(reader.chapterOrder) }
                    }
                    else -> null
                },
                onNextChapter = when {
                    bikaComicId != null && bikaChapterOrder != null -> {
                        { skipRead -> viewModel.openNextBikaChapter(skipRead) }
                    }
                    reader.seriesId != null && item.source == UnifiedSource.JM -> {
                        { skipRead -> viewModel.openNextJmChapter(skipRead) }
                    }
                    reader.seriesId != null && item.source == UnifiedSource.PIXIV -> {
                        { skipRead -> viewModel.openNextPixivChapter(skipRead) }
                    }
                    else -> null
                },
            )
        }
        is NativeReaderState.Illustration -> PixivNativeReader(
            title = reader.title,
            urls = reader.urls,
            onBack = viewModel::closeReader,
        )
    }
    pendingTag?.let { tag ->
        SearchTokenActionSheet(
            noun = "标签",
            display = "#$tag",
            hasCurrentSearch = hasCurrentSearch,
            onDismiss = { pendingTag = null },
            onAction = { action ->
                pendingTag = null
                onTagAction(tag, action)
            },
        )
    }
    pendingCreator?.let { creator ->
        SearchTokenActionSheet(
            noun = if (creator.kind == SEARCH_KIND_TEAM) "汉化组" else "作者",
            display = creator.name,
            hasCurrentSearch = hasCurrentSearch,
            onDismiss = { pendingCreator = null },
            onAction = { action ->
                pendingCreator = null
                onCreatorAction(creator.name, creator.kind, action)
            },
        )
    }
}

/**
 * Pixiv illustrations open straight into a single page that keeps the image
 * pager and all artwork text together. Only Pixiv manga keeps the separate
 * detail → reader step.
 */
@Composable
private fun PixivIllustrationDetail(
    detail: PixivDetail,
    fallbackCoverUrl: String?,
    onBack: () -> Unit,
    onSearchTag: (String) -> Unit,
    onSearchCreator: (String, String) -> Unit,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onDownload: (Boolean) -> Unit,
    downloadBusy: Boolean,
) {
    val pages = detail.pageUrls.ifEmpty { listOfNotNull(detail.coverUrl ?: fallbackCoverUrl) }
    val pagerState = rememberPagerState(pageCount = { pages.size.coerceAtLeast(1) })
    var useOriginal by rememberSaveable(detail.id) { mutableStateOf(false) }
    val imageHeight = (LocalConfiguration.current.screenHeightDp * 0.56f)
        .coerceAtLeast(340f)
        .dp

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        DetailTopBar(
            sourceLabel = "Pixiv Viewer",
            iconRes = R.drawable.ic_source_pixiv,
            accent = DetailPixivAccent,
            onBack = onBack,
        )
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(bottom = 28.dp),
        ) {
            item("pixiv-illustration-images") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(imageHeight)
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center,
                ) {
                    if (pages.isEmpty()) {
                        Text(
                            "这个作品暂时没有可取回的图片",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    } else {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier.fillMaxSize(),
                        ) { page ->
                            val pageUrl = pages.getOrNull(page)
                            val primaryUrl = if (useOriginal) {
                                detail.pageOriginalUrls.getOrNull(page) ?: pageUrl
                            } else {
                                pageUrl
                            }
                            val fallbackUrl = if (useOriginal) {
                                pageUrl
                            } else {
                                detail.pageFallbackUrls.getOrNull(page)
                                    ?: pixivThumbnailUrl(detail.pageOriginalUrls.getOrNull(page))
                                    ?: detail.coverUrl
                                    ?: fallbackCoverUrl
                            }
                            ThumbnailFallbackImage(
                                primaryUrl = primaryUrl,
                                fallbackUrl = fallbackUrl,
                                contentDescription = "第 ${page + 1} 页",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit,
                            )
                        }
                    }
                    if (pages.size > 1) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0x99000000),
                        ) {
                            Text(
                                "${pagerState.currentPage + 1} / ${pages.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
            item("pixiv-illustration-info") {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = DetailPixivAccent.copy(alpha = 0.15f),
                    ) {
                        Text(
                            "Pixiv Viewer",
                            style = MaterialTheme.typography.labelSmall,
                            color = DetailPixivAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        detail.title.ifBlank { "无题" },
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(8.dp))
                    CreatorLine(
                        label = "画师",
                        names = splitDetailAuthors(detail.author),
                        kind = SEARCH_KIND_AUTHOR,
                        onSearchCreator = onSearchCreator,
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            listOfNotNull(
                                detail.mediaKind,
                                "共 ${detail.pageCount.coerceAtLeast(pages.size)} 页",
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.labelMedium,
                            color = DetailPixivAccent,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = { useOriginal = !useOriginal },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        ) {
                            Text(if (useOriginal) "使用标准画质" else "加载原图")
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    DetailActionsRow(
                        isFavorite = isFavorite,
                        onToggleFavorite = onToggleFavorite,
                        downloadLabel = "下载本作",
                        onDownload = { onDownload(useOriginal) },
                        downloadBusy = downloadBusy,
                        downloadEnabled = pages.isNotEmpty(),
                    )
                    if (detail.tags.isNotEmpty()) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            detail.tags.take(14).forEach { tag ->
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSearchTag(tag) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                ) {
                                    Text(
                                        "#$tag",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Text(
                        "简介",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        detail.description.ifBlank { "暂无简介" },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun CreatorLine(
    label: String,
    names: List<String>,
    kind: String,
    onSearchCreator: (String, String) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "$label：",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        names.forEachIndexed { index, name ->
            if (index > 0) {
                Text(
                    " / ",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { onSearchCreator(name, kind) }
                    .padding(horizontal = 3.dp, vertical = 2.dp),
            )
        }
    }
}

private fun v23ActionLabel(count: Int): String =
    if (count > 0) "原生阅读 · 共 $count 页" else "暂无可读页面"

@Composable
private fun SearchTokenActionSheet(
    noun: String,
    display: String,
    hasCurrentSearch: Boolean,
    onDismiss: () -> Unit,
    onAction: (DetailTagAction) -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Text(
                noun,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                display,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!hasCurrentSearch) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "当前没有进行中的搜索",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(10.dp))
            TagActionRow(
                title = "添加到当前搜索",
                enabled = hasCurrentSearch,
                onClick = { onAction(DetailTagAction.ADD_TO_CURRENT) },
            )
            TagActionRow(
                title = "排除这个$noun",
                enabled = hasCurrentSearch,
                onClick = { onAction(DetailTagAction.EXCLUDE) },
            )
            TagActionRow(
                title = "全新搜索",
                enabled = true,
                onClick = { onAction(DetailTagAction.NEW_SEARCH) },
            )
            Spacer(Modifier.height(6.dp))
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Text("取消")
            }
        }
    }
}

@Composable
private fun TagActionRow(
    title: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val rowModifier = if (enabled) {
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
    } else {
        Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    }
    Surface(
        modifier = rowModifier,
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                },
            )
        }
    }
}

@Composable
private fun DetailActionsRow(
    isFavorite: Boolean,
    onToggleFavorite: (() -> Unit)?,
    downloadLabel: String,
    onDownload: (() -> Unit)?,
    downloadBusy: Boolean,
    downloadEnabled: Boolean,
) {
    if (onToggleFavorite == null && onDownload == null) return
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onToggleFavorite != null) {
            OutlinedButton(
                onClick = onToggleFavorite,
                modifier = Modifier.weight(1f).height(44.dp),
                shape = RoundedCornerShape(6.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = if (isFavorite) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                ),
            ) {
                Icon(
                    imageVector = if (isFavorite) {
                        Icons.Rounded.Favorite
                    } else {
                        Icons.Rounded.FavoriteBorder
                    },
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    if (isFavorite) "已收藏" else "收藏",
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        if (onDownload != null) {
            OutlinedButton(
                onClick = onDownload,
                enabled = downloadEnabled && !downloadBusy,
                modifier = Modifier.weight(1f).height(44.dp),
                shape = RoundedCornerShape(6.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_down),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    if (downloadBusy) "准备中…" else downloadLabel,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun DetailTopBar(
    sourceLabel: String,
    iconRes: Int,
    accent: ComposeColor,
    onBack: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.background) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(52.dp)
                .padding(start = 4.dp, end = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(44.dp)) {
                Icon(
                    painter = painterResource(R.drawable.ic_back),
                    contentDescription = "返回",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp),
                )
            }
            Image(
                painter = painterResource(iconRes),
                contentDescription = sourceLabel,
                modifier = Modifier.size(24.dp).clip(RoundedCornerShape(7.dp)),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "$sourceLabel · 原生详情",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun DetailContent(
    sourceLabel: String,
    title: String,
    authors: List<String>,
    meta: String,
    tags: List<String>,
    description: String,
    coverUrl: String?,
    coverFallbackUrl: String? = null,
    iconRes: Int,
    accent: ComposeColor,
    actionLabel: String,
    onAction: () -> Unit,
    onBack: () -> Unit,
    onSearchTag: (String) -> Unit = {},
    onSearchCreator: (String, String) -> Unit = { _, _ -> },
    chineseTeam: List<String> = emptyList(),
    actionEnabled: Boolean = true,
    chapters: List<NativeChapter> = emptyList(),
    selectedChapterOrder: Int? = null,
    onSelectChapter: (NativeChapter) -> Unit = {},
    chaptersError: Boolean = false,
    onRetryChapters: (() -> Unit)? = null,
    isFavorite: Boolean = false,
    onToggleFavorite: (() -> Unit)? = null,
    onDownload: (() -> Unit)? = null,
    downloadLabel: String = "下载",
    downloadBusy: Boolean = false,
    downloadEnabled: Boolean = true,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            DetailTopBar(
                sourceLabel = sourceLabel,
                iconRes = iconRes,
                accent = accent,
                onBack = onBack,
            )
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 3.dp) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                ) {
                    Button(
                        onClick = onAction,
                        enabled = actionEnabled,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                    ) {
                        Text(actionLabel, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(270.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(accent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(92.dp).clip(RoundedCornerShape(6.dp)).background(accent.copy(alpha = 0.01f)),
                )
                ThumbnailFallbackImage(
                    primaryUrl = coverUrl,
                    fallbackUrl = coverFallbackUrl,
                    contentDescription = title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    fallbackContentScale = ContentScale.Crop,
                )
            }
            Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                Surface(shape = RoundedCornerShape(8.dp), color = accent.copy(alpha = 0.15f)) {
                    Text(
                        sourceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(8.dp))
                CreatorLine(
                    label = "作者",
                    names = authors,
                    kind = SEARCH_KIND_AUTHOR,
                    onSearchCreator = onSearchCreator,
                )
                if (chineseTeam.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    CreatorLine(
                        label = "汉化组",
                        names = chineseTeam,
                        kind = SEARCH_KIND_TEAM,
                        onSearchCreator = onSearchCreator,
                    )
                }
                if (meta.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        meta,
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(12.dp))
                DetailActionsRow(
                    isFavorite = isFavorite,
                    onToggleFavorite = onToggleFavorite,
                    downloadLabel = downloadLabel,
                    onDownload = onDownload,
                    downloadBusy = downloadBusy,
                    downloadEnabled = downloadEnabled,
                )
                if (tags.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        tags.take(14).forEach { tag ->
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSearchTag(tag) },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            ) {
                                Text(
                                    "#$tag",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
                if (chaptersError && chapters.isEmpty()) {
                    Spacer(Modifier.height(20.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(enabled = onRetryChapters != null) {
                                onRetryChapters?.invoke()
                            },
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                    ) {
                        Text(
                            "系列目录加载失败，点击重试",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        )
                    }
                }
                if (chapters.isNotEmpty()) {
                    Spacer(Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            "章节目录",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            "共 ${chapters.size} 话 · 选择后从底部按钮进入",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    chapters.sortedBy { it.order }.chunked(2).forEach { rowChapters ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowChapters.forEach { chapter ->
                                val isSelected = chapter.order == selectedChapterOrder
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onSelectChapter(chapter) },
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isSelected) accent.copy(alpha = 0.16f)
                                    else MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = if (isSelected) BorderStroke(1.5.dp, accent) else null,
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp)) {
                                        Text(
                                            chapter.title.ifBlank { "第 ${chapter.order} 话" },
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) accent else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        val subtitle = chapter.pageCount?.let { "$it 页" }
                                            ?: ("第 ${chapter.order} 话".takeIf {
                                                chapter.title != "第 ${chapter.order} 话"
                                            })
                                        if (subtitle != null) {
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                            if (rowChapters.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                Text(
                    "简介",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    description.ifBlank { "暂无简介" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun DetailMessage(
    title: String,
    message: String? = null,
    loading: Boolean = false,
    onBack: () -> Unit,
    onRetry: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(52.dp).padding(start = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(painterResource(R.drawable.ic_back), "返回", tint = MaterialTheme.colorScheme.onSurface)
            }
            Text("作品详情", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        }
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (loading) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(14.dp))
            }
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (!message.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (onRetry != null) {
                Spacer(Modifier.height(10.dp))
                Button(onClick = onRetry) { Text("重试") }
            }
        }
    }
}

@Composable
private fun ReaderTopBar(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
) {
    Surface(color = ReaderBackground, contentColor = Color.White) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(56.dp)
                .padding(start = 4.dp, end = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(46.dp)) {
                Icon(
                    painter = painterResource(R.drawable.ic_back),
                    contentDescription = "返回详情",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFA8A8B0),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ReaderStatus(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    showSpinner: Boolean = true,
) {
    Column(modifier = Modifier.fillMaxSize().background(ReaderBackground)) {
        ReaderTopBar(title = title, subtitle = subtitle, onBack = onBack)
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (showSpinner) {
                    CircularProgressIndicator(color = Color.White)
                    Spacer(Modifier.height(14.dp))
                }
                Text(title, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(subtitle, color = Color(0xFFA8A8B0), style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(14.dp))
                TextButton(onClick = onBack) { Text("返回详情", color = Color(0xFFFFB74D)) }
            }
        }
    }
}

@Composable
private fun PixivNativeReader(
    title: String,
    urls: List<String>,
    onBack: () -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { urls.size })
    Column(modifier = Modifier.fillMaxSize().background(ReaderBackground)) {
        ReaderTopBar(
            title = title,
            subtitle = "Pixiv · 原画廊模式 · ${pagerState.currentPage + 1} / ${urls.size}",
            onBack = onBack,
        )
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth().weight(1f),
        ) { page ->
            AsyncImage(
                model = urls[page],
                contentDescription = "第 ${page + 1} 页",
                modifier = Modifier.fillMaxSize().padding(4.dp),
                contentScale = ContentScale.Fit,
            )
        }
    }
}

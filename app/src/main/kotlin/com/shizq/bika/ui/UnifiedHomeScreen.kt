package com.shizq.bika.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.shizq.bika.R

private val HomeBikaAccent = Color(0xFFE9548A)
private val HomeJmAccent = Color(0xFFFF8A3D)
private val HomePixivAccent = Color(0xFF0E9BF0)

private fun homeAccent(source: UnifiedSource): Color = when (source) {
    UnifiedSource.BIKA -> HomeBikaAccent
    UnifiedSource.JM -> HomeJmAccent
    UnifiedSource.PIXIV -> HomePixivAccent
}

private fun homeSourceLabel(source: UnifiedSource): String = when (source) {
    UnifiedSource.BIKA -> "哔咔 BIKA"
    UnifiedSource.JM -> "JMComic3"
    UnifiedSource.PIXIV -> "Pixiv"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun UnifiedHomeScreen(
    isBikaLoggedIn: Boolean,
    onOpenSource: (Int) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenResult: (UnifiedSearchItem) -> Unit,
    onOpenBikaLogin: () -> Unit,
    viewModel: UnifiedHomeViewModel = hiltViewModel(),
) {
    val state = viewModel.state
    val continueEntries = UnifiedRouting.watchHistory().take(6)
    val bikaFavoriteKeys = UnifiedFavorites.favorites
        .filter { it.source == UnifiedSource.BIKA }
        .take(12)
        .joinToString("|") { "${it.id}:${it.addedAt}" }
    LaunchedEffect(isBikaLoggedIn) { viewModel.ensureLoaded(isBikaLoggedIn) }
    LaunchedEffect(bikaFavoriteKeys) { viewModel.loadFavoriteUpdates() }

    PullToRefreshBox(
        isRefreshing = state.refreshing,
        onRefresh = {
            viewModel.refresh()
            viewModel.loadFavoriteUpdates()
        },
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item("home-header") {
                HomeHeader(onOpenSearch = onOpenSearch)
            }

            if (continueEntries.isNotEmpty()) {
                item("home-continue-reading") {
                    Column(modifier = Modifier.padding(top = 8.dp)) {
                        HomeSectionHeader("继续阅读", "${continueEntries.size} 部最近看过")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(continueEntries, key = { "continue-${it.workKey}" }) { entry ->
                                HomeContinueCard(
                                    entry = entry,
                                    onClick = { onOpenResult(entry.toSearchItem()) },
                                )
                            }
                        }
                    }
                }
            }

            if (bikaFavoriteKeys.isNotEmpty()) {
                item("home-favorite-updates") {
                    Column(modifier = Modifier.padding(top = 8.dp)) {
                        HomeSectionHeader(
                            title = "收藏更新",
                            hint = when {
                                state.favoriteUpdatesLoading -> "检查中…"
                                state.favoriteUpdatesError != null -> "检查失败"
                                else -> {
                                    val updated = state.favoriteUpdates.count { it.newChapters > 0 }
                                    if (updated > 0) "$updated 部有更新" else "Bika 追更"
                                }
                            },
                            action = {
                                TextButton(onClick = { viewModel.loadFavoriteUpdates() }) {
                                    Text(
                                        if (state.favoriteUpdatesLoading) "检查中…" else "检查更新",
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                            },
                        )
                        if (state.favoriteUpdates.isEmpty() && state.favoriteUpdatesLoading) {
                            Text(
                                "正在检查收藏的新章节…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                            )
                        } else if (state.favoriteUpdates.isNotEmpty()) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 20.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(
                                    state.favoriteUpdates,
                                    key = { "favorite-update-${it.favorite.workKey}" },
                                ) { update ->
                                    HomeUpdateCard(
                                        update = update,
                                        onClick = { onOpenResult(update.favorite.toSearchItem()) },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            state.notice?.let { notice ->
                item("home-refresh-notice") {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = notice,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        )
                    }
                }
            }

            if (state.hero.isNotEmpty()) {
                item("home-hero") {
                    Column(modifier = Modifier.padding(top = 8.dp)) {
                        HomeSectionHeader("今日推荐", "${state.hero.size} 部 · 混合推荐")
                        HomeHeroCarousel(
                            items = state.hero,
                            onOpenResult = onOpenResult,
                        )
                    }
                }
            }

            if (state.hero.isEmpty() && state.sections.isEmpty()) {
                item("home-feed-state") {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        if (state.loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "正在加载推荐内容…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else if (state.error != null) {
                            Text(
                                state.error ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            TextButton(onClick = { viewModel.load(force = true) }) {
                                Text("重试", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            state.sections.forEach { section ->
                item("home-section-${section.source.name}") {
                    Column(modifier = Modifier.padding(top = 16.dp)) {
                        HomeSectionHeader(section.title, "${section.items.size} 部")
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(
                                items = section.items.take(12),
                                key = { "${section.source.name}-${it.id}" },
                            ) { item ->
                                HomePosterCard(item = item, onClick = { onOpenResult(item) })
                            }
                        }
                    }
                }
            }

            if (state.loaded && state.sections.none { it.source == UnifiedSource.BIKA }) {
                item("home-bika-hint") {
                    HomeBikaHint(
                        isLoggedIn = isBikaLoggedIn,
                        onClick = {
                            if (isBikaLoggedIn) {
                                viewModel.load(force = true)
                            } else {
                                onOpenBikaLogin()
                            }
                        },
                    )
                }
            }

            item("home-sources") {
                Column(modifier = Modifier.padding(top = 22.dp)) {
                    HomeSectionHeader("来源与完整应用", "原版入口")
                    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                        HomeSourceRow(
                            title = "哔咔 BIKA",
                            hint = if (isBikaLoggedIn) "完整原生功能 · 已登录" else "完整原生功能 · 登录与下载",
                            iconRes = R.drawable.ic_bika,
                            accent = HomeBikaAccent,
                            onClick = { onOpenSource(BIKA_SOURCE_TAB) },
                        )
                        Spacer(Modifier.height(10.dp))
                        HomeSourceRow(
                            title = "JMComic3",
                            hint = "原版网页完整功能",
                            iconRes = R.drawable.ic_source_jm,
                            accent = HomeJmAccent,
                            onClick = { onOpenSource(JM_SOURCE_TAB) },
                        )
                        Spacer(Modifier.height(10.dp))
                        HomeSourceRow(
                            title = "Pixiv Viewer",
                            hint = "原版网页完整功能",
                            iconRes = R.drawable.ic_source_pixiv,
                            accent = HomePixivAccent,
                            onClick = { onOpenSource(PIXIV_SOURCE_TAB) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeBikaHint(isLoggedIn: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 18.dp)
            .clip(RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                "哔咔推荐",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                if (isLoggedIn) {
                    "暂时没加载出来，点这里重试"
                } else {
                    "登录后加载周榜与随机推荐"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            if (isLoggedIn) "重试" else "去登录",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = HomeBikaAccent,
        )
    }
}

@Composable
private fun HomeHeader(onOpenSearch: () -> Unit) {
    Column(modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier.size(38.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    "三原色",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    "BIKA · JMComic3 · Pixiv Viewer",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .clickable(onClick = onOpenSearch)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                "搜索漫画、插画、作者…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun HomeSectionHeader(
    title: String,
    hint: String,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            hint,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (action != null) {
            Spacer(Modifier.width(4.dp))
            action()
        }
    }
}

@Composable
private fun HomeHeroCarousel(
    items: List<UnifiedSearchItem>,
    onOpenResult: (UnifiedSearchItem) -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { items.size })
    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxWidth().height(320.dp),
        contentPadding = PaddingValues(horizontal = 20.dp),
        pageSpacing = 12.dp,
        key = { index -> "${items[index].source.name}-${items[index].id}" },
    ) { index ->
        val item = items[index]
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(6.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .clickable { onOpenResult(item) },
        ) {
            item.coverUrl?.takeIf { it.isNotBlank() }?.let { cover ->
                ThumbnailFallbackImage(
                    primaryUrl = cover,
                    fallbackUrl = JmImageHosts.coverFallbackUrl(cover),
                    contentDescription = item.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    fallbackContentScale = ContentScale.Crop,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0xCC000000)),
                        ),
                    ),
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp),
            ) {
                Text(
                    homeSourceLabel(item.source),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.8f),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    item.author,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.indices.forEach { index ->
            Box(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .size(if (index == pagerState.currentPage) 6.dp else 4.dp)
                    .clip(CircleShape)
                    .background(
                        if (index == pagerState.currentPage) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f)
                        },
                    ),
            )
        }
    }
}

@Composable
private fun HomePosterCard(item: UnifiedSearchItem, onClick: () -> Unit) {
    val accent = homeAccent(item.source)
    Column(
        modifier = Modifier
            .width(118.dp)
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.70f)
                .clip(RoundedCornerShape(4.dp))
                .background(accent.copy(alpha = 0.12f)),
        ) {
            item.coverUrl?.takeIf { it.isNotBlank() }?.let { cover ->
                ThumbnailFallbackImage(
                    primaryUrl = cover,
                    fallbackUrl = JmImageHosts.coverFallbackUrl(cover),
                    contentDescription = item.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    fallbackContentScale = ContentScale.Crop,
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            item.title,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(1.dp))
        Text(
            item.author,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun HomeSourceRow(
    title: String,
    hint: String,
    iconRes: Int,
    accent: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = title,
            modifier = Modifier.size(34.dp).clip(RoundedCornerShape(4.dp)),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            "打开",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = accent,
        )
    }
}

@Composable
private fun HomeContinueCard(
    entry: UnifiedHistoryEntry,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .width(136.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(bottom = 4.dp),
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.72f)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            ) {
                val cover = entry.coverUrl
                if (!cover.isNullOrBlank()) {
                    ThumbnailFallbackImage(
                        primaryUrl = cover,
                        fallbackUrl = JmImageHosts.coverFallbackUrl(cover),
                        contentDescription = entry.title,
                        contentScale = ContentScale.Crop,
                        fallbackContentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)) {
                Text(
                    entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    entry.progressText().ifBlank { entry.author.ifBlank { homeSourceLabel(entry.source) } },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun HomeUpdateCard(
    update: UnifiedFavoriteUpdate,
    onClick: () -> Unit,
) {
    val entry = update.favorite
    val date = update.updatedAt
        ?.take(10)
        ?.takeIf { it.isNotBlank() }
        ?: "时间未知"
    Surface(
        modifier = Modifier
            .width(136.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(bottom = 4.dp),
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.72f)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            ) {
                val cover = entry.coverUrl
                if (!cover.isNullOrBlank()) {
                    ThumbnailFallbackImage(
                        primaryUrl = cover,
                        fallbackUrl = JmImageHosts.coverFallbackUrl(cover),
                        contentDescription = entry.title,
                        contentScale = ContentScale.Crop,
                        fallbackContentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                if (update.newChapters > 0) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp),
                        shape = RoundedCornerShape(4.dp),
                        color = HomeBikaAccent,
                    ) {
                        Text(
                            "新增 ${update.newChapters} 话",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)) {
                Text(
                    entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    when {
                        update.error != null -> "检查失败"
                        update.newChapters > 0 -> "新增 ${update.newChapters} 话 · 共 ${update.chapters} 话"
                        update.chapters > 0 -> "共 ${update.chapters} 话 · 更新于 $date"
                        else -> "更新于 $date"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

package com.shizq.bika.ui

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shizq.bika.R

@Composable
internal fun UnifiedLocalTopBar(
    title: String,
    subtitle: String,
    iconRes: Int,
    onBack: () -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.background) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(58.dp)
                .padding(start = 4.dp, end = 16.dp),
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
                contentDescription = null,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private data class LocalSourceLook(val label: String, val color: Color)

private fun localSourceLook(source: UnifiedSource): LocalSourceLook = when (source) {
    UnifiedSource.BIKA -> LocalSourceLook("哔咔 BIKA", Color(0xFFE9548A))
    UnifiedSource.JM -> LocalSourceLook("JMComic3", Color(0xFFFF8A3D))
    UnifiedSource.PIXIV -> LocalSourceLook("Pixiv Viewer", Color(0xFF0E9BF0))
}

@Composable
internal fun SourceBadge(source: UnifiedSource) {
    val look = localSourceLook(source)
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = look.color.copy(alpha = 0.14f),
    ) {
        Text(
            look.label,
            style = MaterialTheme.typography.labelSmall,
            color = look.color,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}

internal fun sourceFilterLabel(source: UnifiedSource): String = when (source) {
    UnifiedSource.BIKA -> "哔咔"
    UnifiedSource.JM -> "JMComic3"
    UnifiedSource.PIXIV -> "Pixiv"
}

@Composable
internal fun LocalSourceFilterRow(
    selected: UnifiedSource?,
    onSelect: (UnifiedSource?) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LocalSourceFilterChip(
            label = "全部",
            selected = selected == null,
            onClick = { onSelect(null) },
        )
        UnifiedSource.entries.forEach { source ->
            LocalSourceFilterChip(
                label = sourceFilterLabel(source),
                selected = selected == source,
                onClick = { onSelect(source) },
            )
        }
    }
}

@Composable
private fun LocalSourceFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            maxLines = 1,
        )
    }
}

@Composable
internal fun LocalCover(
    url: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        ThumbnailFallbackImage(
            primaryUrl = url,
            fallbackUrl = JmImageHosts.coverFallbackUrl(url),
            contentDescription = contentDescription,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )
    }
}

@Composable
internal fun UnifiedFavoritesScreen(
    onBack: () -> Unit,
    onOpen: (UnifiedSearchItem) -> Unit,
) {
    val favorites = UnifiedFavorites.favorites
    var filterSource by remember { mutableStateOf<UnifiedSource?>(null) }
    val selectedFilter = filterSource
    val visible = if (selectedFilter == null) favorites else favorites.filter { it.source == selectedFilter }
    val histories = UnifiedRouting.watchHistory().associateBy { it.workKey }
    val subtitle = when {
        favorites.isEmpty() -> "还没有收藏"
        selectedFilter == null -> "共 ${favorites.size} 条 · 仅保存在本机"
        else -> "${sourceFilterLabel(selectedFilter)} · ${visible.size} 条"
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        UnifiedLocalTopBar(
            title = "本地收藏",
            subtitle = subtitle,
            iconRes = R.drawable.ic_bookmarks,
            onBack = onBack,
        )
        if (favorites.isEmpty()) {
            EmptyLocalState(
                title = "还没有本地收藏",
                message = "在作品详情页点击“收藏”，就能把作品收进这里。",
            )
        } else {
            LocalSourceFilterRow(selected = filterSource, onSelect = { filterSource = it })
            if (visible.isEmpty()) {
                EmptyLocalState(
                    title = "这个来源还没有收藏",
                    message = "切换来源筛选，或在作品详情页收藏这个来源的作品。",
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(visible, key = { it.workKey }) { favorite ->
                        val history = histories[favorite.workKey]
                        FavoriteRow(
                            favorite = favorite,
                            history = history,
                            onOpen = {
                                onOpen(
                                    favorite.toSearchItem().copy(
                                        resumeChapterOrder = history?.chapterOrder,
                                    ),
                                )
                            },
                            onDelete = { UnifiedFavorites.remove(favorite.source, favorite.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteRow(
    favorite: UnifiedFavoriteEntry,
    history: UnifiedHistoryEntry?,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(7.dp))
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(7.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LocalCover(
                url = favorite.coverUrl,
                contentDescription = favorite.title,
                modifier = Modifier.size(width = 62.dp, height = 84.dp),
            )
            Spacer(Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    favorite.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "作者：${favorite.author.ifBlank { "未知作者" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(7.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SourceBadge(favorite.source)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        favoriteTimeLabel(favorite.addedAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                val progress = history?.progressText().orEmpty()
                if (progress.isNotBlank()) {
                    Spacer(Modifier.height(5.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "继续阅读",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            progress,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(
                    painter = painterResource(R.drawable.ic_delete),
                    contentDescription = "取消收藏 ${favorite.title}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

private fun favoriteTimeLabel(addedAt: Long): String {
    if (addedAt <= 0L) return "已收藏"
    val days = ((System.currentTimeMillis() - addedAt) / 86_400_000L).coerceAtLeast(0L)
    return when {
        days == 0L -> "今天收藏"
        days == 1L -> "昨天收藏"
        else -> "$days 天前收藏"
    }
}

@Composable
internal fun EmptyLocalState(title: String, message: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

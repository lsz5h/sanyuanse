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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.shizq.bika.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class HistorySourceLook(
    val label: String,
    val iconRes: Int,
    val accent: Color,
)

private fun historySourceLook(source: UnifiedSource): HistorySourceLook = when (source) {
    UnifiedSource.BIKA -> HistorySourceLook("哔咔 BIKA", R.drawable.ic_bika, Color(0xFFE9548A))
    UnifiedSource.JM -> HistorySourceLook("JMComic3", R.drawable.ic_source_jm, Color(0xFFFF8A3D))
    UnifiedSource.PIXIV -> HistorySourceLook("Pixiv Viewer", R.drawable.ic_source_pixiv, Color(0xFF0E9BF0))
}

private fun formatHistoryTime(millis: Long): String {
    if (millis <= 0L) return "较早"
    val diff = System.currentTimeMillis() - millis
    return when {
        diff in 0 until 60_000L -> "刚刚"
        diff in 0 until 3_600_000L -> "${diff / 60_000L} 分钟前"
        diff in 0 until 86_400_000L -> "${diff / 3_600_000L} 小时前"
        else -> SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(millis))
    }
}

/**
 * Local, cross-source watch history. Rows are ordered by latest view/read
 * activity and can be reopened into the same native detail/reader stack.
 */
@Composable
fun UnifiedHistoryScreen(
    onBack: () -> Unit,
    onOpen: (UnifiedSearchItem) -> Unit,
) {
    var entries by remember { mutableStateOf(UnifiedRouting.watchHistory()) }
    var showClearDialog by remember { mutableStateOf(false) }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        painter = painterResource(R.drawable.ic_back),
                        contentDescription = "返回",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "观看历史",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                    )
                    Text(
                        text = "仅保存在本机 · ${entries.size} 条",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (entries.isNotEmpty()) {
                    TextButton(onClick = { showClearDialog = true }) {
                        Text("清空", color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            if (entries.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier.size(92.dp).clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_history),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(42.dp),
                        )
                    }
                    Spacer(Modifier.height(18.dp))
                    Text(
                        text = "还没有观看记录",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(entries, key = { it.workKey }) { entry ->
                        HistoryRow(
                            entry = entry,
                            onOpen = { onOpen(entry.toSearchItem()) },
                            onRemove = {
                                UnifiedRouting.removeWatchHistory(entry.source, entry.id)
                                entries = UnifiedRouting.watchHistory()
                            },
                        )
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("清空观看历史？") },
            text = {
                Text("只清空本机 ${entries.size} 条观看记录，不影响账号、收藏和阅读进度。")
            },
            confirmButton = {
                TextButton(onClick = {
                    UnifiedRouting.clearWatchHistory()
                    entries = UnifiedRouting.watchHistory()
                    showClearDialog = false
                }) { Text("清空", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("取消") }
            },
        )
    }
}

@Composable
private fun HistoryRow(
    entry: UnifiedHistoryEntry,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
) {
    val look = historySourceLook(entry.source)
    val progressText = entry.progressText()
    Surface(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).clickable(onClick = onOpen),
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(width = 76.dp, height = 104.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(look.accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(look.iconRes),
                    contentDescription = look.label,
                    modifier = Modifier.size(44.dp),
                )
                if (!entry.coverUrl.isNullOrBlank()) {
                    ThumbnailFallbackImage(
                        primaryUrl = entry.coverUrl,
                        fallbackUrl = JmImageHosts.coverFallbackUrl(entry.coverUrl),
                        contentDescription = entry.title,
                        contentScale = ContentScale.Crop,
                        fallbackContentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(look.iconRes),
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = look.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = look.accent,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "· ${formatHistoryTime(entry.lastViewedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (entry.author.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = entry.author,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(5.dp))
                if (progressText.isNotBlank()) {
                    Surface(shape = RoundedCornerShape(8.dp), color = look.accent.copy(alpha = 0.14f)) {
                        Text(
                            text = progressText,
                            style = MaterialTheme.typography.labelSmall,
                            color = look.accent,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                } else {
                    Text(
                        text = if (entry.source == UnifiedSource.BIKA) "已查看详情 · 点开选章节" else "已查看详情 · 点开继续阅读",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = onRemove, modifier = Modifier.size(38.dp)) {
                Icon(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = "移除 ${entry.title}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

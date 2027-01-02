@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.shizq.bika.ui

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.shizq.bika.R

private val SearchBikaAccent = ComposeColor(0xFFE9548A)
private val SearchJmAccent = ComposeColor(0xFFFF8A3D)
private val SearchPixivAccent = ComposeColor(0xFF0E9BF0)

private data class SearchSourceStyle(
    val label: String,
    val iconRes: Int,
    val accent: ComposeColor,
)

private fun styleOf(source: UnifiedSource): SearchSourceStyle = when (source) {
    UnifiedSource.BIKA -> SearchSourceStyle("哔咔", R.drawable.ic_bika, SearchBikaAccent)
    UnifiedSource.JM -> SearchSourceStyle("JMComic3", R.drawable.ic_source_jm, SearchJmAccent)
    UnifiedSource.PIXIV -> SearchSourceStyle("Pixiv", R.drawable.ic_source_pixiv, SearchPixivAccent)
}

private fun stateOf(state: UnifiedSearchUiState, source: UnifiedSource): SourceSearchState = when (source) {
    UnifiedSource.BIKA -> state.bika
    UnifiedSource.JM -> state.jm
    UnifiedSource.PIXIV -> state.pixiv
}

/**
 * Denominator for "loaded/total" counters. Bika/JM expose a real total;
 * Pixiv does not, so an unfinished Pixiv search uses "?" and a finished one
 * can safely show the loaded count as the total.
 */
private fun SourceSearchState.displayTotal(): String = when {
    totalKnown && total > 0 -> maxOf(total, items.size).toString()
    !hasMore -> items.size.toString()
    else -> "?"
}

/**
 * v0.3b: native unified search. All three sources are queried by Kotlin
 * clients and rendered with one result-card component. No handoff jump is
 * needed to see search results; clicking a card opens its source detail.
 */
@Composable
fun UnifiedSearchScreen(
    isBikaLoggedIn: Boolean,
    onOpenResult: (UnifiedSearchItem) -> Unit,
    onOpenBika: () -> Unit,
    onOpenWebSearch: (UnifiedSource, String) -> Unit,
    viewModel: UnifiedSearchViewModel = hiltViewModel(),
) {
    val state = viewModel.state
    val query = state.query.trim()
    val selectedSource = viewModel.selectedSource
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val pendingUndo = viewModel.pendingUndo
    var showSaveDialog by remember { mutableStateOf(false) }
    var saveName by remember { mutableStateOf("") }
    var showFilters by remember { mutableStateOf(false) }
    LaunchedEffect(pendingUndo?.id) {
        val undo = pendingUndo ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = undo.message,
            actionLabel = "撤销",
            duration = SnackbarDuration.Short,
        )
        if (result == SnackbarResult.ActionPerformed) viewModel.undoPendingAction()
        viewModel.consumeUndo(undo.id)
    }
    // If Bika failed only because the user was logged out, the login overlay
    // closes back onto this same error state. Retry that one source once a
    // login is available, without touching the other source sections.
    LaunchedEffect(isBikaLoggedIn, selectedSource, state.searchedQuery) {
        if (isBikaLoggedIn &&
            selectedSource == UnifiedSource.BIKA &&
            state.searchedQuery != null &&
            state.bika.error != null &&
            !state.bika.loading
        ) {
            viewModel.retrySource(UnifiedSource.BIKA)
        }
    }
    val candidateQuery = state.query.trim()
    val candidates = remember(candidateQuery, state.searchedQuery, state.chips) {
        if (candidateQuery.isEmpty() || WorkCodeSearch.parse(candidateQuery) != null) {
            emptyList()
        } else {
            SearchKeywordPlanner.candidates(candidateQuery, limit = 6)
                .filterNot { it.display.equals(candidateQuery, ignoreCase = true) }
                .filterNot { candidate ->
                    state.chips.any { it.display.equals(candidate.display, ignoreCase = true) }
                }
        }
    }
    val showCandidates = candidateQuery.isNotEmpty() && candidates.isNotEmpty() &&
        (state.searchedQuery != candidateQuery || SearchKeywordPlanner.isAmbiguous(candidateQuery))
    val syncedQuery = UnifiedSearchBridge.lastQuery
    val syncedSource = UnifiedSearchBridge.lastSourceLabel
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 4.dp)) {
                if (state.chips.isNotEmpty()) {
                    SearchChipRow(
                        chips = state.chips,
                        onRemove = viewModel::removeChip,
                        onSave = {
                            saveName = (state.searchedQuery ?: SearchIntent(state.chips).display)
                                .take(80)
                            showSaveDialog = true
                        },
                        onClear = viewModel::clear,
                    )
                    Spacer(Modifier.height(4.dp))
                }
                OutlinedTextField(
                    value = state.query,
                    onValueChange = viewModel::onQueryChange,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = {
                        Text(if (state.chips.isEmpty()) "搜索作品、作者、标签…" else "继续添加关键词…")
                    },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (state.query.isNotEmpty()) {
                                IconButton(onClick = viewModel::clearInput) {
                                    Icon(Icons.Filled.Close, contentDescription = "清空")
                                }
                            }
                            if (state.searchedQuery != null) {
                                TextButton(onClick = { showFilters = true }) {
                                    Text("筛选")
                                }
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(6.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        focusedBorderColor = ComposeColor.Transparent,
                        unfocusedBorderColor = ComposeColor.Transparent,
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { viewModel.submit() }),
                )
                Spacer(Modifier.height(2.dp))
                if (showCandidates) {
                    SearchCandidatePanel(
                        candidates = candidates,
                        onPickCandidate = viewModel::submitCandidate,
                    )
                    Spacer(Modifier.height(4.dp))
                }
            }

            if (syncedQuery.isNotBlank() && syncedQuery != state.query &&
                syncedQuery != state.searchedQuery
            ) {
                SearchSyncBanner(
                    sourceLabel = syncedSource,
                    query = syncedQuery,
                    onUse = { viewModel.onQueryChange(syncedQuery) },
                )
            }

            if (state.searchedQuery == null) {
                SearchIntro(
                    savedSearches = state.savedSearches,
                    recentSearches = state.recentSearches,
                    onPickSaved = viewModel::openSavedSearch,
                    onDeleteSaved = viewModel::deleteSavedSearch,
                    onPickHistory = viewModel::submitQuery,
                    onClearHistory = viewModel::clearHistory,
                )
            } else {
                SearchResults(
                    state = state,
                    query = query,
                    selectedSource = selectedSource,
                    onSelectSource = viewModel::selectSource,
                    gridState = viewModel.gridStateFor(selectedSource),
                    isBikaLoggedIn = isBikaLoggedIn,
                    onOpenResult = onOpenResult,
                    onOpenBika = onOpenBika,
                    onOpenWebSearch = onOpenWebSearch,
                    onRetrySource = viewModel::retrySource,
                    onLoadMore = viewModel::loadMore,
                    onRemoveChip = viewModel::removeChip,
                )
            }
        }
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp),
        )
    }
    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("保存当前搜索") },
            text = {
                OutlinedTextField(
                    value = saveName,
                    onValueChange = { saveName = it.take(80) },
                    label = { Text("名称") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(
                    enabled = saveName.isNotBlank(),
                    onClick = {
                        if (viewModel.saveCurrentSearch(saveName)) {
                            Toast.makeText(context, "已保存搜索", Toast.LENGTH_SHORT).show()
                        }
                        showSaveDialog = false
                    },
                ) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("取消") }
            },
        )
    }
    if (showFilters) {
        ModalBottomSheet(onDismissRequest = { showFilters = false }) {
            SearchFilterSheet(
                selectedSource = selectedSource,
                chineseOnly = state.chips.any {
                    it.kind == SEARCH_KIND_LANGUAGE && !it.excluded
                },
                onChineseOnlyChange = viewModel::setChineseOnly,
                onSelectSource = viewModel::selectSource,
                onPixivFiltersChanged = { viewModel.retrySource(UnifiedSource.PIXIV) },
                onDismiss = { showFilters = false },
            )
        }
    }
}

@Composable
private fun SearchFilterSheet(
    selectedSource: UnifiedSource,
    chineseOnly: Boolean,
    onChineseOnlyChange: (Boolean) -> Unit,
    onSelectSource: (UnifiedSource) -> Unit,
    onPixivFiltersChanged: () -> Unit,
    onDismiss: () -> Unit,
) {
    var showR18 by remember { mutableStateOf(UnifiedRouting.pixivShowR18) }
    var showR18g by remember { mutableStateOf(UnifiedRouting.pixivShowR18g) }
    var showAi by remember { mutableStateOf(UnifiedRouting.pixivShowAi) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
    ) {
        Text("筛选", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("仅中文", style = MaterialTheme.typography.labelLarge)
                Text(
                    "只保留中文标题、汉化或中文标签的结果；对 Bika / JM 生效。",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = chineseOnly, onCheckedChange = onChineseOnlyChange)
        }
        Spacer(Modifier.height(14.dp))
        Text("查看来源", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            UnifiedSource.entries.forEach { source ->
                TextButton(onClick = { onSelectSource(source) }) {
                    Text(
                        styleOf(source).label,
                        color = if (source == selectedSource) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text("Pixiv 内容过滤", style = MaterialTheme.typography.labelLarge)
        Text(
            "修改后会重新请求 Pixiv 结果；不会影响 Bika / JM。",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ReaderToggleRow(
            title = "显示 R-18",
            subtitle = "在 Pixiv 结果中包含 R-18 内容。",
            checked = showR18,
            onCheckedChange = {
                showR18 = it
                UnifiedRouting.setPixivFilters(showR18, showR18g, showAi)
                onPixivFiltersChanged()
            },
        )
        ReaderToggleRow(
            title = "显示 R-18G",
            subtitle = "在 Pixiv 结果中包含 R-18G 内容。",
            checked = showR18g,
            onCheckedChange = {
                showR18g = it
                UnifiedRouting.setPixivFilters(showR18, showR18g, showAi)
                onPixivFiltersChanged()
            },
        )
        ReaderToggleRow(
            title = "显示 AI 作品",
            subtitle = "在 Pixiv 结果中包含 AI 生成内容。",
            checked = showAi,
            onCheckedChange = {
                showAi = it
                UnifiedRouting.setPixivFilters(showR18, showR18g, showAi)
                onPixivFiltersChanged()
            },
        )
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onDismiss) { Text("完成") }
    }
}

@Composable
private fun SearchChipRow(
    chips: List<SearchChip>,
    onRemove: (String) -> Unit,
    onSave: () -> Unit,
    onClear: () -> Unit,
) {
    val chipScroll = rememberScrollState()
    LaunchedEffect(chips.size, chipScroll.maxValue) {
        if (chips.size > 1) chipScroll.animateScrollTo(chipScroll.maxValue)
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(chipScroll),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            chips.forEach { chip ->
                val chipColor = if (chip.excluded) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                }
                val chipLabel = if (chip.excluded) {
                    "排除"
                } else {
                    chip.kind?.let { SearchKeywordPlanner.kindLabel(it) } ?: "关键词"
                }
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onRemove(chip.key) },
                    shape = RoundedCornerShape(16.dp),
                    color = chipColor.copy(alpha = 0.12f),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 10.dp, end = 7.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = chipLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = chipColor,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = chip.display,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "移除关键词 ${chip.display}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.width(4.dp))
        TextButton(
            onClick = onSave,
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
        ) {
            Text("保存", style = MaterialTheme.typography.labelMedium)
        }
        TextButton(
            onClick = onClear,
            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
        ) {
            Text("清空", style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun SearchCandidatePanel(
    candidates: List<SearchCandidate>,
    onPickCandidate: (String) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(0.dp),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.padding(vertical = 2.dp)) {
            candidates.forEach { candidate ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onPickCandidate(candidate.id) }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = candidate.display,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val meta = buildList {
                            add(SearchKeywordPlanner.kindLabel(candidate.kind))
                            if (candidate.fuzzy) add("拼写近似")
                            candidate.subtitle?.takeIf { it.isNotBlank() }?.let(::add)
                        }.joinToString(" · ")
                        if (meta.isNotBlank()) {
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchSyncBanner(
    sourceLabel: String?,
    query: String,
    onUse: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onUse),
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "来源最近搜索 · ${sourceLabel ?: "来源"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    query,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                "带入查询",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun SearchIntro(
    savedSearches: List<SavedSearch>,
    recentSearches: List<String>,
    onPickSaved: (String) -> Unit,
    onDeleteSaved: (String) -> Unit,
    onPickHistory: (String) -> Unit,
    onClearHistory: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Spacer(Modifier.height(4.dp))
        if (savedSearches.isNotEmpty()) {
            Text(
                "已保存搜索",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                savedSearches.take(12).forEach { saved ->
                    SavedSearchChip(
                        saved = saved,
                        onOpen = { onPickSaved(saved.id) },
                        onDelete = { onDeleteSaved(saved.id) },
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
        }
        if (recentSearches.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "最近搜索",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onClearHistory) {
                    Text("清空", style = MaterialTheme.typography.labelMedium)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                recentSearches.take(12).forEach { recent ->
                    SearchSuggestionChip(recent, onClick = { onPickHistory(recent) })
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SearchKeywordPlanner.suggestedLabels.forEach { keyword ->
                SearchSuggestionChip(keyword, onClick = { onPickHistory(keyword) })
            }
        }
    }
}

@Composable
private fun SavedSearchChip(
    saved: SavedSearch,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = saved.name,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .clickable(onClick = onOpen)
                    .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            )
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "删除已保存搜索 ${saved.name}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clickable(onClick = onDelete)
                    .padding(start = 4.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
                    .size(16.dp),
            )
        }
    }
}

@Composable
private fun SearchSuggestionChip(text: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            maxLines = 1,
        )
    }
}

@Composable
private fun SearchResults(
    state: UnifiedSearchUiState,
    query: String,
    selectedSource: UnifiedSource,
    onSelectSource: (UnifiedSource) -> Unit,
    gridState: LazyGridState,
    isBikaLoggedIn: Boolean,
    onOpenResult: (UnifiedSearchItem) -> Unit,
    onOpenBika: () -> Unit,
    onOpenWebSearch: (UnifiedSource, String) -> Unit,
    onRetrySource: (UnifiedSource) -> Unit,
    onLoadMore: (UnifiedSource) -> Unit,
    onRemoveChip: (String) -> Unit,
) {
    val sourceState = stateOf(state, selectedSource)
    val style = styleOf(selectedSource)
    val isCodeSearch = state.chips.any { it.kind == SEARCH_KIND_CODE }
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            UnifiedSource.entries.forEach { source ->
                SourceResultTab(
                    source = source,
                    state = stateOf(state, source),
                    selected = source == selectedSource,
                    onClick = { onSelectSource(source) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        when {
            sourceState.loading -> Box(
                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                SourceLoadingRow(style)
            }
            sourceState.error != null -> Box(
                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                SourceErrorCard(
                    style = style,
                    message = sourceState.error,
                    canOpenBika = selectedSource == UnifiedSource.BIKA && !isBikaLoggedIn,
                    canUseWebSearch = !isCodeSearch &&
                        (selectedSource == UnifiedSource.JM || selectedSource == UnifiedSource.PIXIV),
                    onRetry = { onRetrySource(selectedSource) },
                    onOpenBika = onOpenBika,
                    onOpenWebSearch = {
                        onOpenWebSearch(
                            selectedSource,
                            state.sourceQueries[selectedSource] ?: state.searchedQuery ?: query,
                        )
                    },
                )
            }
            sourceState.items.isEmpty() && !sourceState.hasMore -> Box(
                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 4.dp),
            ) {
                SourceEmptyRow(
                    style = style,
                    state = sourceState,
                    source = selectedSource,
                    chips = state.chips,
                    onRemoveChip = onRemoveChip,
                    onRetry = { onRetrySource(selectedSource) },
                    onOpenWebSearch = if (!isCodeSearch && (selectedSource == UnifiedSource.JM ||
                        selectedSource == UnifiedSource.PIXIV)
                    ) {
                        {
                            onOpenWebSearch(
                                selectedSource,
                                state.sourceQueries[selectedSource] ?: state.searchedQuery ?: query,
                            )
                        }
                    } else {
                        null
                    },
                )
            }
            else -> {
                val shouldLoadMore by remember(gridState) {
                    derivedStateOf {
                        val info = gridState.layoutInfo
                        val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: -1
                        info.totalItemsCount > 0 && lastVisible >= info.totalItemsCount - 5
                    }
                }
                LaunchedEffect(
                    shouldLoadMore,
                    selectedSource,
                    state.searchedQuery,
                    sourceState.loadingMore,
                    sourceState.hasMore,
                    sourceState.loadMoreError == null,
                    sourceState.items.size,
                ) {
                    if (shouldLoadMore && sourceState.items.isNotEmpty() && sourceState.hasMore &&
                        !sourceState.loadingMore && sourceState.loadMoreError == null
                    ) {
                        onLoadMore(selectedSource)
                    }
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 148.dp),
                    state = gridState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(items = sourceState.items, key = { "${selectedSource.name}-${it.id}" }) { item ->
                        UnifiedResultCard(item = item, onClick = { onOpenResult(item) })
                    }
                    item(
                        span = { GridItemSpan(maxLineSpan) },
                        key = "load-more-footer-${selectedSource.name}",
                    ) {
                        SearchLoadMoreFooter(
                            state = sourceState,
                            style = style,
                            onLoadMore = { onLoadMore(selectedSource) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchLoadMoreFooter(
    state: SourceSearchState,
    style: SearchSourceStyle,
    onLoadMore: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        when {
            state.loadingMore -> Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = style.accent)
                Spacer(Modifier.width(8.dp))
                Text(
                    "正在加载下一段…",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            state.loadMoreError != null -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "下一段加载失败：${state.loadMoreError}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                )
                TextButton(onClick = onLoadMore) { Text("重试加载更多") }
            }
            state.hasMore -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "已载入 ${state.items.size} / ${state.displayTotal()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = onLoadMore) {
                    Text("加载更多", color = style.accent, fontWeight = FontWeight.SemiBold)
                }
            }
            else -> Text(
                "已加载全部 ${state.items.size} 条结果",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SourceResultTab(
    source: UnifiedSource,
    state: SourceSearchState,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = styleOf(source)
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val countText = when {
        state.loading -> "搜索中…"
        state.error != null -> "出错"
        state.scopeExcluded -> "不适用"
        else -> "${state.items.size}/${state.displayTotal()}"
    }
    Column(
        modifier = modifier
            .semantics { this.selected = selected }
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Image(
                painter = painterResource(style.iconRes),
                contentDescription = style.label,
                modifier = Modifier.size(16.dp).clip(RoundedCornerShape(3.dp)),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                style.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(1.dp))
        Text(
            text = countText,
            style = MaterialTheme.typography.labelSmall,
            color = if (state.error != null) {
                MaterialTheme.colorScheme.error
            } else {
                contentColor.copy(alpha = if (selected) 0.85f else 0.7f)
            },
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(26.dp)
                .height(2.dp)
                .background(if (selected) MaterialTheme.colorScheme.primary else ComposeColor.Transparent),
        )
    }
}

@Composable
private fun SourceLoadingRow(style: SearchSourceStyle) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.background,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = style.accent)
            Spacer(Modifier.width(10.dp))
            Text(
                "正在搜索 ${style.label}…",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SourceEmptyRow(
    style: SearchSourceStyle,
    state: SourceSearchState,
    source: UnifiedSource,
    chips: List<SearchChip>,
    onRemoveChip: (String) -> Unit,
    onRetry: () -> Unit,
    onOpenWebSearch: (() -> Unit)?,
) {
    val intent = remember(chips) { SearchIntent(chips) }
    val removable = remember(chips, source) {
        intent.filtersFor(source) + intent.excludedFiltersFor(source)
    }
    val isCodeSearch = chips.any { it.kind == SEARCH_KIND_CODE }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)) {
            Text(
                when {
                    state.scopeExcluded -> "当前筛选不适用于 ${style.label}"
                    state.filteredOutCount > 0 -> "有 ${state.filteredOutCount} 条结果被筛选条件过滤"
                    isCodeSearch -> "${style.label} 没有找到这个代号"
                    else -> "${style.label} 没有找到结果"
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (!state.scopeExcluded && removable.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    removable.forEach { chip ->
                        TextButton(onClick = { onRemoveChip(chip.key) }) {
                            Text(
                                if (chip.excluded) "移除排除 ${chip.display}"
                                else "移除 ${chip.display}",
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            if (!state.scopeExcluded) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onRetry) { Text("重试") }
                    if (onOpenWebSearch != null) {
                        TextButton(onClick = onOpenWebSearch) { Text("改用网页搜索") }
                    }
                }
            }
        }
    }
}

@Composable
private fun SourceErrorCard(
    style: SearchSourceStyle,
    message: String,
    canOpenBika: Boolean,
    canUseWebSearch: Boolean,
    onRetry: () -> Unit,
    onOpenBika: () -> Unit,
    onOpenWebSearch: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 4.dp)) {
            Text(
                "${style.label} 搜索失败",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.error,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onRetry) { Text("重试") }
                if (canOpenBika) {
                    TextButton(onClick = onOpenBika) { Text("去哔咔登录") }
                }
                if (canUseWebSearch) {
                    TextButton(onClick = onOpenWebSearch) { Text("改用网页搜索") }
                }
            }
        }
    }
}

@Composable
internal fun UnifiedResultCard(item: UnifiedSearchItem, onClick: () -> Unit) {
    val style = styleOf(item.source)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.70f)
                .clip(RoundedCornerShape(4.dp))
                .background(style.accent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(style.iconRes),
                contentDescription = null,
                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(4.dp)),
            )
            if (!item.coverUrl.isNullOrBlank()) {
                ThumbnailFallbackImage(
                    primaryUrl = item.coverUrl,
                    fallbackUrl = JmImageHosts.coverFallbackUrl(item.coverUrl),
                    contentDescription = item.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    fallbackContentScale = ContentScale.Crop,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = item.title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.heightIn(min = 38.dp),
        )
        Spacer(Modifier.height(2.dp))
        Text(
            item.author,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        val secondary = item.category ?: item.mediaKind
        if (!secondary.isNullOrBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                secondary,
                style = MaterialTheme.typography.labelSmall,
                color = style.accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

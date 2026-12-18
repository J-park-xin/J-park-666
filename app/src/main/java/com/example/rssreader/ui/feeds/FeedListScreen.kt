package com.example.rssreader.ui.feeds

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.rssreader.data.local.FeedWithUnread
import com.example.rssreader.data.local.LocalPublishing
import com.example.rssreader.data.preset.PresetFeeds
import com.example.rssreader.data.repository.RssRepository
import com.example.rssreader.ui.components.ReadingAchievementCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedListScreen(
    repository: RssRepository,
    onFeedClick: (Long) -> Unit,
    onAllArticlesClick: () -> Unit,
    onFavoritesClick: () -> Unit,
    onCreateArticle: () -> Unit,
    onSearchClick: () -> Unit,
    onArticleClick: (Long) -> Unit,
    onDiscoverClick: () -> Unit,
) {
    val viewModel: FeedListViewModel = viewModel(factory = FeedListViewModel.factory(repository))
    val feeds by viewModel.feeds.collectAsStateWithLifecycle()
    val articleCount by viewModel.articleCount.collectAsStateWithLifecycle()
    val favoriteCount by viewModel.favoriteCount.collectAsStateWithLifecycle()
    val addState by viewModel.addState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val readingProgress by viewModel.readingProgress.collectAsStateWithLifecycle()

    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    // 一次性消息：展示后立即消费，避免旋转屏幕后重复弹出
    LaunchedEffect(message) {
        val text = message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(text)
        viewModel.consumeMessage()
    }

    // 添加成功后自动关闭弹窗
    LaunchedEffect(addState.success) {
        if (addState.success) {
            showAddDialog = false
            viewModel.resetAddState()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("RSS 阅读器") },
                actions = {
                    IconButton(onClick = onSearchClick) {
                        Icon(Icons.Filled.Search, contentDescription = "搜索文章")
                    }
                    IconButton(onClick = onCreateArticle) {
                        Icon(Icons.Filled.Create, contentDescription = "写文章")
                    }
                    IconButton(onClick = onDiscoverClick) {
                        Icon(Icons.Filled.Star, contentDescription = "发现更多读物")
                    }
                    IconButton(onClick = onFavoritesClick) {
                        Icon(Icons.Filled.Favorite, contentDescription = "我的收藏")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Filled.Add, contentDescription = "添加订阅")
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            OverviewCard(
                feedCount = feeds.size,
                articleCount = articleCount,
                favoriteCount = favoriteCount,
                unreadCount = feeds.sumOf { it.unreadCount },
                isRefreshing = isRefreshing,
                onRandom = { viewModel.randomArticle(onArticleClick) },
                onRefresh = { viewModel.refreshAll() },
            )

            // 阅读打卡与成就徽章进度
            ReadingAchievementCard(
                progress = readingProgress,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp),
            )

            AllArticlesCard(
                totalUnread = feeds.sumOf { it.unreadCount },
                onClick = onAllArticlesClick,
            )

            if (feeds.isEmpty()) {
                EmptyFeeds(
                    modifier = Modifier.weight(1f),
                    onBrowsePresets = onDiscoverClick,
                    onCompose = onCreateArticle,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(feeds, key = { it.feed.id }) { item ->
                        FeedRow(
                            item = item,
                            onClick = { onFeedClick(item.feed.id) },
                            onRefresh = { viewModel.refreshFeed(item.feed) },
                            onDelete = { viewModel.deleteFeed(item.feed) },
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddFeedDialog(
            state = addState,
            onSubmit = { url -> viewModel.addFeed(url) },
            onDismiss = {
                showAddDialog = false
                viewModel.resetAddState()
            },
        )
    }
}

@Composable
private fun OverviewCard(
    feedCount: Int,
    articleCount: Int,
    favoriteCount: Int,
    unreadCount: Int,
    isRefreshing: Boolean,
    onRandom: () -> Unit,
    onRefresh: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
        ) {
            StatItem(feedCount, "订阅", Modifier.weight(1f))
            StatItem(articleCount, "文章", Modifier.weight(1f))
            StatItem(unreadCount, "未读", Modifier.weight(1f))
            StatItem(favoriteCount, "收藏", Modifier.weight(1f))
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
        Row(modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = onRandom, modifier = Modifier.weight(1f)) {
                Text("随机读一篇")
            }
            TextButton(
                onClick = onRefresh,
                enabled = !isRefreshing,
                modifier = Modifier.weight(1f),
            ) {
                Text(if (isRefreshing) "刷新中…" else "刷新全部")
            }
        }
    }
}

@Composable
private fun StatItem(value: Int, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AllArticlesCard(totalUnread: Int, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "全部文章",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "汇总所有订阅源的最新内容",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            if (totalUnread > 0) {
                UnreadBadge(totalUnread)
            }
        }
    }
}

@Composable
private fun FeedRow(
    item: FeedWithUnread,
    onClick: () -> Unit,
    onRefresh: () -> Unit,
    onDelete: () -> Unit,
) {
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val isLocal = LocalPublishing.isLocal(item.feed.url)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.feed.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (isLocal) "本地创作 · 可导出 RSS" else item.feed.url,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (item.unreadCount > 0) {
                UnreadBadge(item.unreadCount)
            }
            if (!isLocal) {
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Filled.Refresh, contentDescription = "刷新该订阅源")
                }
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(Icons.Filled.Delete, contentDescription = "删除订阅源")
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("删除订阅源？") },
            text = { Text("删除「${item.feed.title}」后，其下所有文章与收藏也会一并删除。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    }
                ) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("取消") }
            },
        )
    }
}

@Composable
private fun UnreadBadge(count: Int) {
    Box(
        modifier = Modifier
            .background(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(50),
            )
            .padding(horizontal = 10.dp, vertical = 3.dp),
    ) {
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onPrimary,
        )
    }
}

@Composable
private fun EmptyFeeds(
    modifier: Modifier = Modifier,
    onBrowsePresets: () -> Unit,
    onCompose: () -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "还没有订阅源",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "可以直接浏览内置的精选读物，\n也可以点右下角 + 手动添加 RSS 地址",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(16.dp))
        TextButton(onClick = onBrowsePresets) {
            Text("浏览精选读物（${PresetFeeds.all.size} 个）")
        }
        TextButton(onClick = onCompose) {
            Text("或者，自己写一篇")
        }
    }
}

@Composable
private fun AddFeedDialog(
    state: AddFeedUiState,
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var url by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = {
            if (!state.isSubmitting) onDismiss()
        },
        title = { Text("添加 RSS 订阅") },
        text = {
            Column {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("RSS 地址") },
                    placeholder = { Text("https://example.com/feed") },
                    singleLine = true,
                    enabled = !state.isSubmitting,
                    isError = state.error != null,
                )
                state.error?.let { error ->
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "当前支持 RSS 2.0 / Atom，添加成功后会自动拉取最新文章。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSubmit(url.trim()) },
                enabled = url.isNotBlank() && !state.isSubmitting,
            ) {
                Text(if (state.isSubmitting) "添加中…" else "添加")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !state.isSubmitting) {
                Text("取消")
            }
        },
    )
}

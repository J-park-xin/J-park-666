package com.example.rssreader.ui.articles

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.rssreader.data.repository.RssRepository
import com.example.rssreader.ui.components.ArticleRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArticleListScreen(
    repository: RssRepository,
    feedId: Long?,
    onBack: () -> Unit,
    onArticleClick: (Long) -> Unit,
    onCompose: () -> Unit,
) {
    val viewModel: ArticleListViewModel = viewModel(
        key = "article-list-${feedId ?: "all"}",
        factory = ArticleListViewModel.factory(repository, feedId),
    )
    val articles by viewModel.articles.collectAsStateWithLifecycle()
    val title by viewModel.title.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val isLocal by viewModel.isLocal.collectAsStateWithLifecycle()
    val unreadOnly by viewModel.unreadOnly.collectAsStateWithLifecycle()
    val unreadCount by viewModel.unreadCount.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    // SAF：导出"我的创作"为 RSS 文件，无需存储权限
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/rss+xml")
    ) { uri ->
        uri?.let { viewModel.exportTo(context.contentResolver, it) }
    }

    // SAF：从本地选择 txt / md 导入为作品，支持多选
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.importTexts(context.contentResolver, uris)
    }

    LaunchedEffect(message) {
        val text = message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(text)
        viewModel.consumeMessage()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = title,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
                        )
                    }
                },
                actions = {
                    if (isLocal) {
                        TextButton(
                            onClick = {
                                importLauncher.launch(
                                    arrayOf(
                                        "text/plain",
                                        "text/markdown",
                                        "application/octet-stream",
                                    )
                                )
                            }
                        ) { Text("导入") }
                        IconButton(onClick = { exportLauncher.launch("my-writings.xml") }) {
                            Icon(Icons.Filled.Share, contentDescription = "导出 RSS")
                        }
                    } else {
                        IconButton(onClick = { viewModel.refresh() }, enabled = !isRefreshing) {
                            Icon(Icons.Filled.Refresh, contentDescription = "刷新")
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (isLocal) {
                FloatingActionButton(onClick = onCompose) {
                    Icon(Icons.Filled.Add, contentDescription = "写文章")
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // 未读筛选与一键已读
            if (!isLocal) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    FilterChip(
                        selected = unreadOnly,
                        onClick = viewModel::toggleUnreadOnly,
                        label = {
                            Text(
                                text = if (unreadCount > 0) "仅看未读 · $unreadCount" else "仅看未读",
                            )
                        },
                    )
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        onClick = viewModel::markAllRead,
                        enabled = unreadCount > 0,
                    ) {
                        Text("全部已读")
                    }
                }
            }

            if (articles.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = when {
                            unreadOnly -> "没有未读文章了，关掉筛选看看历史文章"
                            isLocal -> "还没有作品\n点右下角 + 自己写，或右上角「导入」本地 txt"
                            else -> "暂无文章，点击右上角刷新"
                        },
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp),
                ) {
                    items(articles, key = { it.id }) { article ->
                        ArticleRow(
                            article = article,
                            onClick = {
                                // 进入详情前标记已读
                                viewModel.markRead(article)
                                onArticleClick(article.id)
                            },
                            onToggleFavorite = { viewModel.toggleFavorite(article) },
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            thickness = 0.5.dp,
                        )
                    }
                }
            }
        }
    }
}

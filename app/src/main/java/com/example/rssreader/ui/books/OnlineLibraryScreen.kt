package com.example.rssreader.ui.books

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.rssreader.data.local.BookEntity
import com.example.rssreader.data.repository.BookRepository
import com.example.rssreader.data.repository.ComicSource
import com.example.rssreader.data.repository.OnlineComic
import com.example.rssreader.data.repository.OnlineContentRepository
import com.example.rssreader.data.repository.OnlineNovel

/** 在线书库：可下载的小说全文与可直接阅读的在线漫画目录。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnlineLibraryScreen(
    onlineRepository: OnlineContentRepository,
    bookRepository: BookRepository,
    onBack: () -> Unit,
    onOpenNovel: (Long) -> Unit,
    onOpenComic: (Long) -> Unit,
) {
    val viewModel: OnlineLibraryViewModel = viewModel(
        factory = OnlineLibraryViewModel.factory(onlineRepository, bookRepository)
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val books by viewModel.books.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.consumeMessage()
    }
    LaunchedEffect(state.openBook) {
        val target = state.openBook ?: return@LaunchedEffect
        if (target.isNovel) onOpenNovel(target.id) else onOpenComic(target.id)
        viewModel.consumeOpenBook()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("在线书库") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("小说 · 四大名著") },
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("漫画 · XKCD") },
                )
            }
            if (selectedTab == 0) {
                NovelCatalog(
                    novels = onlineRepository.novels,
                    books = books,
                    downloading = state.downloading,
                    onNovelClick = viewModel::onNovelClick,
                )
            } else {
                ComicCatalogContent(
                    state = state,
                    onSourceChange = viewModel::selectSource,
                    onComicClick = viewModel::openComic,
                    onRetry = { viewModel.loadComics() },
                    onPrevious = viewModel::previousPage,
                    onNext = viewModel::nextPage,
                )
            }
        }
    }
}

@Composable
private fun NovelCatalog(
    novels: List<OnlineNovel>,
    books: List<BookEntity>,
    downloading: Set<String>,
    onNovelClick: (OnlineNovel) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column(modifier = Modifier.padding(bottom = 4.dp)) {
                Text(
                    text = "完整全文，不只是书源名称",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "下载后自动分章并保存到书架，无需网络也能阅读。文本来自 GitHub 开源仓库。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(novels, key = { it.id }) { novel ->
            val downloaded = books.any { it.isNovel && it.title == novel.title }
            val isDownloading = novel.id in downloading
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 48.dp, height = 66.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = novel.title.take(1),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = novel.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "${novel.author} · 古典文学",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = novel.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onNovelClick(novel) },
                        enabled = !isDownloading,
                        contentPadding = PaddingValues(horizontal = 14.dp),
                    ) {
                        if (isDownloading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text(if (downloaded) "阅读" else "下载")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComicCatalogContent(
    state: OnlineLibraryUiState,
    onSourceChange: (ComicSource) -> Unit,
    onComicClick: (OnlineComic) -> Unit,
    onRetry: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ComicSource.entries.forEach { source ->
                FilterChip(
                    selected = state.source == source,
                    onClick = { onSourceChange(source) },
                    enabled = !state.isLoading,
                    label = { Text(source.label) },
                )
            }
        }
        Text(
            text = if (state.source == ComicSource.XKCD_CN) {
                "汉化漫画 · 点开加载中文图片 · CC BY-NC 2.5"
            } else {
                "英文原版 · 官方 xkcd.com · CC BY-NC 2.5"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        if (state.isLoading && state.comics.isNotEmpty()) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        }

        when {
            state.isLoading && state.comics.isEmpty() -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }

            state.error != null -> Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = state.error,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(onClick = onRetry) { Text("重新加载") }
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                items(state.comics, key = { "${it.source}:${it.id}" }) { comic ->
                    val isOpening = state.openingComic == "${comic.source}:${comic.id}"
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = state.openingComic == null) { onComicClick(comic) },
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "#${comic.id}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.width(62.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = comic.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "在线图片 · 阅读后加入书架",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (isOpening) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Text("阅读", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = onPrevious,
                            enabled = state.page > 1 && !state.isLoading,
                        ) { Text("上一页") }
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "${state.page} / ${state.totalPages}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.weight(1f))
                        TextButton(
                            onClick = onNext,
                            enabled = state.page < state.totalPages && !state.isLoading,
                        ) { Text("下一页") }
                    }
                }
            }
        }
    }
}

package com.example.rssreader.ui.books

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.rssreader.data.repository.BookRepository
import com.example.rssreader.data.repository.RssRepository
import com.example.rssreader.ui.components.ReadingSettingsSheet
import com.example.rssreader.util.ReadingPrefs
import kotlinx.coroutines.launch

/** 设置分区：阅读外观、数据概览、关于 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    rssRepository: RssRepository,
    bookRepository: BookRepository,
    onOpenBooks: () -> Unit,
) {
    val context = LocalContext.current
    val prefs = remember { ReadingPrefs(context) }
    var fontSize by remember { mutableStateOf(prefs.fontSize) }
    var lineSpacing by remember { mutableStateOf(prefs.lineSpacing) }
    var theme by remember { mutableStateOf(prefs.theme) }

    val feeds by rssRepository.observeFeeds().collectAsStateWithLifecycle(initialValue = emptyList())
    val articleCount by rssRepository.observeArticleCount().collectAsStateWithLifecycle(initialValue = 0)
    val favoriteCount by rssRepository.observeFavoriteCount().collectAsStateWithLifecycle(initialValue = 0)
    val books by bookRepository.observeBooks().collectAsStateWithLifecycle(initialValue = emptyList())

    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var isRefreshing by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("设置") }) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                SectionTitle("阅读外观")
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ReadingSettingsSheet(
                        fontSize = fontSize,
                        onFontSizeChange = {
                            fontSize = it
                            prefs.fontSize = it
                        },
                        lineSpacing = lineSpacing,
                        onLineSpacingChange = {
                            lineSpacing = it
                            prefs.lineSpacing = it
                        },
                        theme = theme,
                        onThemeChange = {
                            theme = it
                            prefs.theme = it
                        },
                        showTitle = false,
                    )
                }
            }

            item {
                SectionTitle("数据概览")
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            StatCell(feeds.size, "订阅", Modifier.weight(1f))
                            StatCell(articleCount, "文章", Modifier.weight(1f))
                            StatCell(favoriteCount, "收藏", Modifier.weight(1f))
                            StatCell(books.size, "书", Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = {
                                    if (isRefreshing) return@OutlinedButton
                                    scope.launch {
                                        isRefreshing = true
                                        rssRepository.refreshAll()
                                            .onSuccess { count ->
                                                snackbarHostState.showSnackbar("刷新完成，新增 $count 篇文章")
                                            }
                                            .onFailure { error ->
                                                snackbarHostState.showSnackbar("刷新失败：${error.message}")
                                            }
                                        isRefreshing = false
                                    }
                                },
                                enabled = !isRefreshing,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(if (isRefreshing) "刷新中…" else "刷新全部订阅")
                            }
                            OutlinedButton(
                                onClick = onOpenBooks,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("打开书架")
                            }
                        }
                    }
                }
            }

            item {
                SectionTitle("关于")
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("RSS 阅读器 1.1", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "支持 RSS 2.0 订阅、离线全文抓取、收藏、朗读，以及本地小说与漫画书架。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
    )
}

@Composable
private fun StatCell(value: Int, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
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

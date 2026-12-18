package com.example.rssreader.ui.discover

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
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
import com.example.rssreader.data.preset.PresetFeed
import com.example.rssreader.data.preset.PresetFeeds
import com.example.rssreader.data.repository.RssRepository

/**
 * 「发现」页：把所有内置读物集中在一个界面里。
 *
 * 用户不需要再去别处找 RSS 地址、也不用手动输入，
 * 支持按分类筛选、按关键词过滤、单个订阅与一键订阅。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoverScreen(repository: RssRepository) {
    val viewModel: DiscoverViewModel = viewModel(factory = DiscoverViewModel.factory(repository))
    val subscribedUrls by viewModel.subscribedUrls.collectAsStateWithLifecycle()
    val subscribingUrls by viewModel.subscribingUrls.collectAsStateWithLifecycle()
    val batch by viewModel.batch.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()

    var selectedCategory by rememberSaveable { mutableStateOf(ALL_CATEGORY) }
    var keyword by rememberSaveable { mutableStateOf("") }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(message) {
        val text = message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(text)
        viewModel.consumeMessage()
    }

    val categories = remember { listOf(ALL_CATEGORY) + PresetFeeds.grouped.keys }
    val visiblePresets = remember(selectedCategory, keyword) {
        PresetFeeds.all.filter { preset ->
            (selectedCategory == ALL_CATEGORY || preset.category == selectedCategory) &&
                (keyword.isBlank() ||
                    preset.title.contains(keyword, ignoreCase = true) ||
                    preset.description.contains(keyword, ignoreCase = true))
        }
    }
    val pendingCount = visiblePresets.count { it.url !in subscribedUrls }
    val batchRunning = batch.second > 0 && batch.first < batch.second

    Scaffold(
        topBar = { TopAppBar(title = { Text("发现") }) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "header") {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "内置 ${PresetFeeds.all.size} 个中文读物",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "点一下就能订阅，不用再去找 RSS 地址",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Spacer(Modifier.height(10.dp))
                        TextButton(
                            onClick = { viewModel.subscribeAll(visiblePresets) },
                            enabled = !batchRunning && pendingCount > 0,
                        ) {
                            Text(
                                if (batchRunning) {
                                    "订阅中 ${batch.first}/${batch.second}"
                                } else {
                                    "一键订阅当前 ${pendingCount} 个"
                                },
                            )
                        }
                        if (batchRunning) {
                            LinearProgressIndicator(
                                progress = { batch.first.toFloat() / batch.second.coerceAtLeast(1) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            item(key = "search") {
                OutlinedTextField(
                    value = keyword,
                    onValueChange = { keyword = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("搜索读物名称") },
                    singleLine = true,
                )
            }

            item(key = "categories") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    categories.forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(category) },
                        )
                    }
                }
            }

            if (visiblePresets.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = "没有匹配的读物，换个关键词试试",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                }
            }

            items(visiblePresets, key = { it.url }) { preset ->
                PresetCard(
                    preset = preset,
                    subscribed = preset.url in subscribedUrls,
                    subscribing = preset.url in subscribingUrls,
                    onSubscribe = { viewModel.subscribe(preset) },
                )
            }
        }
    }
}

@Composable
private fun PresetCard(
    preset: PresetFeed,
    subscribed: Boolean,
    subscribing: Boolean,
    onSubscribe: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (preset.isDefault) "${preset.title} · 默认" else preset.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = preset.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = preset.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            TextButton(onClick = onSubscribe, enabled = !subscribed && !subscribing) {
                Text(
                    when {
                        subscribed -> "已订阅"
                        subscribing -> "订阅中…"
                        else -> "订阅"
                    },
                )
            }
        }
    }
}

private const val ALL_CATEGORY = "全部"
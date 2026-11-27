package com.example.rssreader.ui.books

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.rssreader.data.local.BookEntity
import com.example.rssreader.data.repository.BookRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import java.io.File

/** 漫画阅读器：整页图片纵向连续阅读，记忆页码 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComicReaderScreen(
    repository: BookRepository,
    bookId: Long,
    onBack: () -> Unit,
) {
    var book by remember { mutableStateOf<BookEntity?>(null) }
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(bookId) {
        book = repository.getBook(bookId)
        loaded = true
    }

    val images = remember(book) {
        book?.imagePaths?.lines()?.filter { it.isNotBlank() } ?: emptyList()
    }
    val listState = rememberLazyListState()
    var restored by remember { mutableStateOf(false) }

    // 首次进入恢复到上次阅读页
    LaunchedEffect(images) {
        if (!restored && images.isNotEmpty()) {
            restored = true
            val start = (book?.progressIndex ?: 0).coerceIn(0, images.lastIndex)
            if (start > 0) listState.scrollToItem(start)
        }
    }

    // 页码变化后防抖落库
    LaunchedEffect(bookId, images) {
        if (images.isEmpty()) return@LaunchedEffect
        snapshotOf(listState).collectLatest { index ->
            delay(500)
            repository.updateProgress(bookId, index)
        }
    }

    val pageLabel by remember(images) {
        derivedStateOf {
            if (images.isEmpty()) "" else "${listState.firstVisibleItemIndex + 1} / ${images.size}"
        }
    }

    Scaffold(
        containerColor = Color.Black,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Black,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White,
                ),
                title = {
                    Text(
                        text = book?.title.orEmpty(),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    Text(
                        text = pageLabel,
                        color = Color.White.copy(alpha = 0.75f),
                        modifier = Modifier.padding(end = 16.dp),
                    )
                },
            )
        },
    ) { innerPadding ->
        when {
            !loaded -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator(color = Color.White) }

            images.isEmpty() -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) { Text("没有可显示的图片", color = Color.White.copy(alpha = 0.7f)) }

            else -> LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                itemsIndexed(images) { _, path ->
                    AsyncImage(
                        model = if (path.startsWith("http")) path else File(path),
                        contentDescription = null,
                        contentScale = ContentScale.FillWidth,
                        // 图片加载前也占位，避免首项高度为 0 导致页码错位
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 320.dp),
                    )
                }
            }
        }
    }
}

/** 把首页可见下标转成 Flow，供防抖保存使用 */
private fun snapshotOf(state: androidx.compose.foundation.lazy.LazyListState) =
    androidx.compose.runtime.snapshotFlow { state.firstVisibleItemIndex }.distinctUntilChanged()

package com.example.rssreader.ui.articles

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.rssreader.data.repository.RssRepository
import com.example.rssreader.util.ArticleBlock
import com.example.rssreader.util.ArticleContent
import com.example.rssreader.util.ReadingPrefs
import com.example.rssreader.util.TtsSpeaker
import com.example.rssreader.util.formatPublishDate
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArticleDetailScreen(
    repository: RssRepository,
    articleId: Long,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
) {
    val viewModel: ArticleDetailViewModel = viewModel(
        key = "article-detail-$articleId",
        factory = ArticleDetailViewModel.factory(repository, articleId),
    )
    val article by viewModel.article.collectAsStateWithLifecycle()
    val isLocal by viewModel.isLocal.collectAsStateWithLifecycle()
    val isLoadingFullText by viewModel.isLoadingFullText.collectAsStateWithLifecycle()
    val fullTextMessage by viewModel.fullTextMessage.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showDeleteConfirm by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    // 阅读偏好：字号 / 行距 / 背景
    val prefs = remember { ReadingPrefs(context) }
    var fontSize by remember { mutableStateOf(prefs.fontSize) }
    var lineSpacing by remember { mutableStateOf(prefs.lineSpacing) }
    var theme by remember { mutableStateOf(prefs.theme) }
    val backgroundColor = Color(theme.background)
    val textColor = Color(theme.textColor)

    // 阅读进度：进入时续读，滚动时记忆位置
    val scrollState = rememberScrollState()
    val readFraction = if (scrollState.maxValue == 0) {
        0f
    } else {
        scrollState.value.toFloat() / scrollState.maxValue
    }

    // 朗读
    val speaker = remember { TtsSpeaker(context) }
    var isSpeaking by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        speaker.onStateChanged = { isSpeaking = it }
        onDispose { speaker.release() }
    }

    LaunchedEffect(articleId) {
        val saved = prefs.scrollPosition(articleId)
        if (saved > 0) {
            // 等正文渲染出足够高度再恢复，否则会被 maxValue = 0 截断
            snapshotFlow { scrollState.maxValue }.first { it >= saved }
            scrollState.scrollTo(saved)
        }
    }

    LaunchedEffect(articleId) {
        snapshotFlow { scrollState.value }.collectLatest { value ->
            delay(350)
            prefs.saveScrollPosition(articleId, value)
        }
    }

    LaunchedEffect(fullTextMessage) {
        fullTextMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("删除这篇文章？") },
            text = { Text("删除后无法恢复。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteArticle(onDeleted = onBack)
                    }
                ) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("取消") }
            },
        )
    }

    Scaffold(
        containerColor = backgroundColor,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = backgroundColor,
                        titleContentColor = textColor,
                        navigationIconContentColor = textColor,
                        actionIconContentColor = textColor,
                    ),
                    title = {
                        Text(
                            text = "文章详情",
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
                        // 朗读 / 停止
                        IconButton(
                            onClick = {
                                if (isSpeaking) {
                                    speaker.stop()
                                } else {
                                    val text = article?.let {
                                        ArticleContent.plainText(
                                            ArticleContent.parse(it.content, it.summary, it.link),
                                        )
                                    }
                                    if (text.isNullOrBlank()) {
                                        Toast.makeText(context, "没有可朗读的正文", Toast.LENGTH_SHORT).show()
                                    } else if (!speaker.speak(text)) {
                                        Toast.makeText(context, "语音引擎未就绪，请稍后再试", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Filled.Clear else Icons.Filled.PlayArrow,
                                contentDescription = if (isSpeaking) "停止朗读" else "朗读全文",
                            )
                        }
                        // 分享
                        article?.let { current ->
                            IconButton(onClick = { shareArticle(context, current.title, current.link) }) {
                                Icon(Icons.Filled.Share, contentDescription = "分享")
                            }
                        }
                        if (isLocal) {
                            IconButton(onClick = { onEdit(articleId) }) {
                                Icon(Icons.Filled.Edit, contentDescription = "编辑")
                            }
                            IconButton(onClick = { showDeleteConfirm = true }) {
                                Icon(Icons.Filled.Delete, contentDescription = "删除")
                            }
                        }
                        IconButton(onClick = { viewModel.toggleFavorite() }) {
                            Icon(
                                imageVector = if (article?.isFavorite == true) {
                                    Icons.Filled.Favorite
                                } else {
                                    Icons.Filled.FavoriteBorder
                                },
                                contentDescription = if (article?.isFavorite == true) "取消收藏" else "收藏",
                                tint = if (article?.isFavorite == true) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    textColor.copy(alpha = 0.7f)
                                },
                            )
                        }
                    },
                )
                // 阅读进度条
                if (readFraction > 0f) {
                    LinearProgressIndicator(
                        progress = { readFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp),
                        trackColor = Color.Transparent,
                    )
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val current = article
        if (current == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
            ) {
                Text(
                    text = current.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = textColor,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = formatPublishDate(current.pubDate),
                    style = MaterialTheme.typography.bodySmall,
                    color = textColor.copy(alpha = 0.55f),
                )
                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = textColor.copy(alpha = 0.12f))
                Spacer(Modifier.height(16.dp))

                // 正文按「文字 / 图片」顺序渲染，配图保留在原文中的位置
                val blocks = remember(current.content, current.summary, current.link) {
                    ArticleContent.parse(current.content, current.summary, current.link)
                }
                val hasInlineImage = blocks.any { it is ArticleBlock.Image }

                // 正文里没有配图时，用列表封面补一张，避免整页纯文字
                if (!hasInlineImage) {
                    current.coverUrl?.takeIf { it.isNotBlank() }?.let { cover ->
                        AsyncImage(
                            model = cover,
                            contentDescription = null,
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 80.dp, max = 420.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                        Spacer(Modifier.height(16.dp))
                    }
                }

                if (isLoadingFullText) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "正在抓取原文，去掉广告…",
                        style = MaterialTheme.typography.bodySmall,
                        color = textColor.copy(alpha = 0.6f),
                    )
                    Spacer(Modifier.height(12.dp))
                }

                blocks.forEach { block ->
                    when (block) {
                        is ArticleBlock.Text -> {
                            Text(
                                text = block.text,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = fontSize.sp,
                                    lineHeight = (fontSize * lineSpacing).sp,
                                ),
                                color = textColor,
                            )
                            Spacer(Modifier.height(12.dp))
                        }

                        is ArticleBlock.Image -> {
                            // 用 Fit 而不是裁剪，保证长图、截图能完整显示
                            AsyncImage(
                                model = block.url,
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 80.dp, max = 480.dp)
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
                Spacer(Modifier.height(28.dp))
                if (isLocal) {
                    OutlinedButton(
                        onClick = { onEdit(current.id) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("编辑这篇文章")
                    }
                } else {
                    // RSS 只给了摘要时，优先站内加载全文
                    if (current.link.startsWith("http") && current.content.length < 400) {
                        Button(
                            onClick = viewModel::loadFullText,
                            enabled = !isLoadingFullText,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(if (isLoadingFullText) "正在加载…" else "加载全文（站内阅读）")
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                    TextButton(
                        onClick = { openInBrowser(context, current.link) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("在浏览器中打开原文")
                    }
                }
            }
        }
    }
}

private fun shareArticle(context: Context, title: String, link: String) {
    val body = buildString {
        append(title)
        if (link.startsWith("http")) {
            append("\n")
            append(link)
        }
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, body)
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "分享文章"))
    }.onFailure {
        Toast.makeText(context, "没有可用的分享应用", Toast.LENGTH_SHORT).show()
    }
}

private fun openInBrowser(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    runCatching { context.startActivity(intent) }
        .onFailure {
            Toast.makeText(context, "无法打开链接：$url", Toast.LENGTH_SHORT).show()
        }
}

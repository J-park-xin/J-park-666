package com.example.rssreader.ui.articles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import java.nio.charset.Charset
import com.example.rssreader.data.local.ArticleEntity
import com.example.rssreader.data.local.LocalPublishing
import com.example.rssreader.data.repository.RssRepository
import com.example.rssreader.util.RssExporter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * @param feedId null 表示“全部文章”
 */
class ArticleListViewModel(
    private val repository: RssRepository,
    private val feedId: Long?,
) : ViewModel() {

    /** 仅看未读筛选 */
    private val _unreadOnly = MutableStateFlow(false)
    val unreadOnly: StateFlow<Boolean> = _unreadOnly.asStateFlow()

    val articles: StateFlow<List<ArticleEntity>> = combine(
        repository.observeArticles(feedId),
        _unreadOnly,
    ) { list, only -> if (only) list.filter { !it.isRead } else list }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val unreadCount: StateFlow<Int> = repository.observeUnreadCount(feedId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _title = MutableStateFlow(if (feedId == null) "全部文章" else "文章列表")
    val title: StateFlow<String> = _title.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    /** 当前页是否为"我的创作"，用于显示创作/导出入口 */
    private val _isLocal = MutableStateFlow(false)
    val isLocal: StateFlow<Boolean> = _isLocal.asStateFlow()

    init {
        // 取订阅源标题用于顶栏展示
        if (feedId != null) {
            viewModelScope.launch {
                repository.getFeed(feedId)?.let {
                    _title.value = it.title
                    _isLocal.value = LocalPublishing.isLocal(it.url)
                }
            }
        }
    }

    /** 导出"我的创作"为 RSS 2.0 文件（SAF 返回的 Uri） */
    fun exportTo(resolver: ContentResolver, uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val articles = repository.localArticles()
                RssExporter.write(resolver, uri, RssExporter.buildXml(LocalPublishing.FEED_TITLE, articles))
                articles.size
            }
                .onSuccess { count -> _message.value = "已导出 $count 篇文章（RSS 2.0）" }
                .onFailure { error -> _message.value = "导出失败：${error.message ?: "无法写入文件"}" }
        }
    }

    fun refresh() {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            val feed = feedId?.let { repository.getFeed(it) }
            val result = if (feed != null) {
                repository.refreshFeed(feed)
            } else {
                repository.refreshAll()
            }
            result
                .onSuccess { count -> _message.value = "刷新完成，新增 $count 篇文章" }
                .onFailure { error -> _message.value = "刷新失败：${error.message}" }
            _isRefreshing.value = false
        }
    }

    fun toggleFavorite(article: ArticleEntity) {
        viewModelScope.launch {
            repository.setFavorite(article.id, !article.isFavorite)
        }
    }

    fun markRead(article: ArticleEntity) {
        if (!article.isRead) {
            viewModelScope.launch { repository.markRead(article.id) }
        }
    }

    fun consumeMessage() {
        _message.value = null
    }

    fun toggleUnreadOnly() {
        _unreadOnly.value = !_unreadOnly.value
    }

    /** 一键把当前范围的文章全部标记为已读 */
    fun markAllRead() {
        viewModelScope.launch {
            repository.markAllRead(feedId)
            _message.value = "已全部标记为已读"
        }
    }

    /** 从本地文本文件导入为作品，支持一次选多个 */
    fun importTexts(resolver: ContentResolver, uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            var success = 0
            val failures = mutableListOf<String>()

            uris.forEach { uri ->
                runCatching {
                    val name = queryDisplayName(resolver, uri)
                    val content = readText(resolver, uri)
                    repository.importText(name, content).getOrThrow()
                }.onSuccess { success++ }
                    .onFailure { failures += (it.message ?: "无法读取文件") }
            }

            _message.value = when {
                success == 0 -> "导入失败：${failures.firstOrNull() ?: "无法读取文件"}"
                failures.isNotEmpty() -> "已导入 $success 篇，${failures.size} 个失败"
                else -> "已导入 $success 篇，可在「我的创作」查看"
            }
        }
    }

    private fun queryDisplayName(resolver: ContentResolver, uri: Uri): String {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                cursor.getString(0)?.let { return it }
            }
        }
        return uri.lastPathSegment ?: "未命名文本.txt"
    }

    private fun readText(resolver: ContentResolver, uri: Uri): String {
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("无法打开文件")
        // 中文 txt 常见 GBK 编码：UTF-8 解出替换符时改用 GBK
        val utf8 = String(bytes, Charsets.UTF_8)
        return if ('\uFFFD' in utf8) String(bytes, Charset.forName("GBK")) else utf8
    }

    companion object {
        fun factory(repository: RssRepository, feedId: Long?): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { ArticleListViewModel(repository, feedId) }
            }
    }
}

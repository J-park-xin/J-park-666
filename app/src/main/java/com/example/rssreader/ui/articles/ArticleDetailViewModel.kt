package com.example.rssreader.ui.articles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.rssreader.data.local.ArticleEntity
import com.example.rssreader.data.repository.RssRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ArticleDetailViewModel(
    private val repository: RssRepository,
    private val articleId: Long,
) : ViewModel() {

    val article: StateFlow<ArticleEntity?> = repository.observeArticle(articleId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** 是否为本地创作文章，决定显示"编辑/删除"还是"阅读原文" */
    private val _isLocal = MutableStateFlow(false)
    val isLocal: StateFlow<Boolean> = _isLocal.asStateFlow()

    /** 正在抓取原文全文 */
    private val _isLoadingFullText = MutableStateFlow(false)
    val isLoadingFullText: StateFlow<Boolean> = _isLoadingFullText.asStateFlow()

    private val _fullTextMessage = MutableStateFlow<String?>(null)
    val fullTextMessage: StateFlow<String?> = _fullTextMessage.asStateFlow()

    init {
        // 打开详情即标记已读
        viewModelScope.launch {
            repository.markRead(articleId)
            val current = repository.observeArticle(articleId).first() ?: return@launch
            val local = repository.isLocalArticle(current.feedId)
            _isLocal.value = local
            // RSS 只给了摘要时，自动抓取原文全文，避免每次都跳浏览器
            if (!local && current.link.startsWith("http") && current.content.length < 400) {
                loadFullText()
            }
        }
    }

    fun toggleFavorite() {
        val current = article.value ?: return
        viewModelScope.launch {
            repository.setFavorite(current.id, !current.isFavorite)
        }
    }

    fun deleteArticle(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteArticle(articleId)
            onDeleted()
        }
    }

    /** 手动加载全文（自动加载失败时可重试） */
    fun loadFullText() {
        if (_isLoadingFullText.value) return
        viewModelScope.launch {
            _isLoadingFullText.value = true
            repository.loadFullText(articleId)
                .onSuccess { length -> _fullTextMessage.value = "已加载全文（$length 字）" }
                .onFailure { error ->
                    _fullTextMessage.value = "全文加载失败：${error.message ?: "请检查网络"}"
                }
            _isLoadingFullText.value = false
        }
    }

    fun clearMessage() {
        _fullTextMessage.value = null
    }

    companion object {
        fun factory(repository: RssRepository, articleId: Long): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { ArticleDetailViewModel(repository, articleId) }
            }
    }
}

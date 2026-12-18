package com.example.rssreader.ui.feeds

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.rssreader.data.local.FeedEntity
import com.example.rssreader.data.local.FeedWithUnread
import com.example.rssreader.data.repository.RssRepository
import com.example.rssreader.util.ReadingProgress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** 添加订阅弹窗的 UI 状态 */
data class AddFeedUiState(
    val isSubmitting: Boolean = false,
    val error: String? = null,
    val success: Boolean = false,
)

class FeedListViewModel(private val repository: RssRepository) : ViewModel() {

    val feeds: StateFlow<List<FeedWithUnread>> = repository.observeFeeds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 首页概览：文章总数与收藏总数 */
    val articleCount: StateFlow<Int> = repository.observeArticleCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val favoriteCount: StateFlow<Int> = repository.observeFavoriteCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /**
     * 阅读成就进度：连续天数来自 SharedPreferences 打卡记录，
     * 已读文章数来自 Room（isRead = 1 的计数），两者合流后实时刷新首页卡片。
     */
    val readingProgress: StateFlow<ReadingProgress> =
        combine(repository.readingCheckIn, repository.observeReadCount()) { checkIn, readArticles ->
            ReadingProgress(
                streakDays = checkIn.streakDays,
                bestStreakDays = checkIn.bestStreakDays,
                totalCheckInDays = checkIn.totalCheckInDays,
                readArticles = readArticles,
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReadingProgress())

    private val _addState = MutableStateFlow(AddFeedUiState())
    val addState: StateFlow<AddFeedUiState> = _addState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    /** 调用 Repository 的挂起函数，协程结束后回到主线程更新 UI */
    fun addFeed(url: String) {
        if (_addState.value.isSubmitting) return
        viewModelScope.launch {
            _addState.value = AddFeedUiState(isSubmitting = true)
            repository.addFeed(url)
                .onSuccess {
                    _addState.value = AddFeedUiState(success = true)
                    _message.value = "订阅添加成功"
                }
                .onFailure { error ->
                    _addState.value = AddFeedUiState(
                        error = error.message ?: "添加失败，请检查地址",
                    )
                }
        }
    }

    fun resetAddState() {
        _addState.value = AddFeedUiState()
    }

    fun refreshAll() {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            repository.refreshAll()
                .onSuccess { count -> _message.value = "刷新完成，新增 $count 篇文章" }
                .onFailure { error -> _message.value = "刷新失败：${error.message}" }
            _isRefreshing.value = false
        }
    }

    fun refreshFeed(feed: FeedEntity) {
        viewModelScope.launch {
            repository.refreshFeed(feed)
                .onSuccess { count -> _message.value = "已更新，新增 $count 篇文章" }
                .onFailure { error -> _message.value = "刷新失败：${error.message}" }
        }
    }

    fun deleteFeed(feed: FeedEntity) {
        viewModelScope.launch {
            repository.deleteFeed(feed.id)
            _message.value = "已删除「${feed.title}」"
        }
    }

    fun consumeMessage() {
        _message.value = null
    }

    /** 随机挑一篇文章，直接跳到详情 */
    fun randomArticle(onReady: (Long) -> Unit) {
        viewModelScope.launch {
            val article = repository.randomArticle()
            if (article == null) {
                _message.value = "还没有文章，先刷新订阅吧"
            } else {
                onReady(article.id)
            }
        }
    }

    companion object {
        fun factory(repository: RssRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { FeedListViewModel(repository) }
        }
    }
}

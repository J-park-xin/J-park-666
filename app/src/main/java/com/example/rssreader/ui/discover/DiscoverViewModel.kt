package com.example.rssreader.ui.discover

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.rssreader.data.preset.PresetFeed
import com.example.rssreader.data.repository.RssRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 「发现」页的 ViewModel。
 *
 * 三个状态分开暴露，页面按需组合：
 * - subscribedUrls：已经订阅的地址，用于把按钮切换成「已订阅」
 * - subscribingUrls：正在订阅中的地址，单个订阅与批量订阅共用
 * - batch：一键订阅的进度（已完成 / 总数），0/0 表示没有在执行
 */
class DiscoverViewModel(private val repository: RssRepository) : ViewModel() {

    /** 已订阅地址来自 Room 的 feeds 表，订阅成功后自动变化 */
    val subscribedUrls: StateFlow<Set<String>> = repository.observeFeeds()
        .map { feeds -> feeds.map { it.feed.url }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val _subscribingUrls = MutableStateFlow<Set<String>>(emptySet())
    val subscribingUrls: StateFlow<Set<String>> = _subscribingUrls.asStateFlow()

    /** 批量订阅进度 */
    private val _batch = MutableStateFlow(0 to 0)
    val batch: StateFlow<Pair<Int, Int>> = _batch.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    /** 单个订阅 */
    fun subscribe(preset: PresetFeed) {
        if (preset.url in _subscribingUrls.value) return
        viewModelScope.launch {
            _subscribingUrls.value = _subscribingUrls.value + preset.url
            repository.addFeed(preset.url)
                .onSuccess { _message.value = "已订阅「${preset.title}」" }
                .onFailure { error ->
                    _message.value = "订阅「${preset.title}」失败：${error.message ?: "请检查网络"}"
                }
            _subscribingUrls.value = _subscribingUrls.value - preset.url
        }
    }

    /**
     * 一键订阅当前未订阅的内置源。
     * 逐个串行执行，避免同时发起十几个网络请求把移动网络压满；
     * 单个源失败不影响其余源，最后汇总失败数量。
     */
    fun subscribeAll(pending: List<PresetFeed>) {
        if (_batch.value.first < _batch.value.second) return // 已有批量任务在跑
        val targets = pending.filter { it.url !in subscribedUrls.value }
        if (targets.isEmpty()) {
            _message.value = "已经订阅了全部内置读物"
            return
        }

        viewModelScope.launch {
            _batch.value = 0 to targets.size
            var failed = 0
            targets.forEach { preset ->
                _subscribingUrls.value = _subscribingUrls.value + preset.url
                repository.addFeed(preset.url).onFailure { failed++ }
                _subscribingUrls.value = _subscribingUrls.value - preset.url
                _batch.value = _batch.value.first + 1 to _batch.value.second
            }
            _message.value = if (failed == 0) {
                "已订阅全部 ${targets.size} 个读物"
            } else {
                "成功 ${targets.size - failed} 个，失败 $failed 个（可稍后重试）"
            }
            _batch.value = 0 to 0
        }
    }

    fun consumeMessage() {
        _message.value = null
    }

    companion object {
        fun factory(repository: RssRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { DiscoverViewModel(repository) }
        }
    }
}
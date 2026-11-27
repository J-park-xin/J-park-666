package com.example.rssreader.companion.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.rssreader.companion.data.CompanionRepository
import com.example.rssreader.companion.data.SubscriptionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class CompanionViewModel(
    application: Application,
    private val repository: CompanionRepository,
) : AndroidViewModel(application) {

    val subscriptions: StateFlow<List<SubscriptionEntity>> = repository.subscriptions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedIds: StateFlow<Set<Long>> = _selectedIds.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun toggleSelection(id: Long) {
        val current = _selectedIds.value
        _selectedIds.value = if (id in current) current - id else current + id
    }

    fun selectAll(ids: List<Long>) {
        _selectedIds.value = ids.toSet()
    }

    fun clearSelection() {
        _selectedIds.value = emptySet()
    }

    fun add(title: String, xmlUrl: String, htmlUrl: String, category: String) {
        val trimmedUrl = xmlUrl.trim()
        if (trimmedUrl.isBlank()) {
            _message.value = "订阅地址不能为空"
            return
        }
        viewModelScope.launch {
            val normalized = if (trimmedUrl.contains("://")) {
                trimmedUrl
            } else {
                "https://$trimmedUrl"
            }
            val entity = SubscriptionEntity(
                title = title.trim().ifBlank { normalized },
                xmlUrl = normalized,
                htmlUrl = htmlUrl.trim().takeIf { it.isNotBlank() },
                category = category.trim().takeIf { it.isNotBlank() },
            )
            repository.add(entity)
                .onSuccess { _message.value = "已添加订阅源" }
                .onFailure { _message.value = it.message ?: "添加失败" }
        }
    }

    fun deleteSelected() {
        val ids = _selectedIds.value
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.deleteByIds(ids)
            _selectedIds.value = emptySet()
            _message.value = "已删除 ${ids.size} 个订阅源"
        }
    }

    /** SAF 选择的 OPML 文件 -> 读取文本 -> 批量导入 */
    fun importFromUri(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val resolver = getApplication<Application>().contentResolver
                    val content = resolver.openInputStream(uri)?.use { stream ->
                        stream.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("无法读取所选文件")
                    repository.importOpml(content).getOrThrow()
                }
            }
            _message.value = result.fold(
                onSuccess = { "成功导入 $it 个订阅源" },
                onFailure = { "导入失败：${it.message}" },
            )
            _isBusy.value = false
        }
    }

    /** 生成 OPML 文本并写入 SAF 选择的文件 */
    fun exportTo(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val content = repository.buildOpml()
                    val resolver = getApplication<Application>().contentResolver
                    resolver.openOutputStream(uri)?.use { stream ->
                        stream.write(content.toByteArray(Charsets.UTF_8))
                    } ?: error("无法写入所选文件")
                    subscriptions.value.size
                }
            }
            _message.value = result.fold(
                onSuccess = { "已导出 $it 个订阅源" },
                onFailure = { "导出失败：${it.message}" },
            )
            _isBusy.value = false
        }
    }

    fun consumeMessage() {
        _message.value = null
    }

    companion object {
        fun factory(
            application: Application,
            repository: CompanionRepository,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { CompanionViewModel(application, repository) }
        }
    }
}

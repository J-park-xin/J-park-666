package com.example.rssreader.ui.compose

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.rssreader.data.repository.RssRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** 创作页 UI 状态 */
data class ComposerUiState(
    val title: String = "",
    val content: String = "",
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val error: String? = null,
    /** 保存成功后的文章 id，界面据此返回 */
    val savedArticleId: Long? = null,
)

/**
 * @param editingId 为 null 表示新建，否则为编辑已有文章
 */
class ComposerViewModel(
    private val repository: RssRepository,
    private val editingId: Long?,
) : ViewModel() {

    private val _state = MutableStateFlow(ComposerUiState(isLoading = editingId != null))
    val state: StateFlow<ComposerUiState> = _state.asStateFlow()

    val isEditing: Boolean = editingId != null

    init {
        if (editingId != null) {
            viewModelScope.launch {
                val article = repository.observeArticle(editingId).first()
                _state.value = if (article == null) {
                    ComposerUiState(error = "文章不存在，可能已被删除")
                } else {
                    ComposerUiState(title = article.title, content = article.content)
                }
            }
        }
    }

    fun onTitleChange(value: String) {
        _state.value = _state.value.copy(title = value, error = null)
    }

    fun onContentChange(value: String) {
        _state.value = _state.value.copy(content = value, error = null)
    }

    fun save() {
        val current = _state.value
        if (current.isSaving) return
        viewModelScope.launch {
            _state.value = current.copy(isSaving = true, error = null)
            repository.publishArticle(current.title, current.content, editingId)
                .onSuccess { id ->
                    _state.value = _state.value.copy(isSaving = false, savedArticleId = id)
                }
                .onFailure { error ->
                    _state.value = _state.value.copy(
                        isSaving = false,
                        error = error.message ?: "保存失败，请重试",
                    )
                }
        }
    }

    companion object {
        fun factory(repository: RssRepository, editingId: Long?): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { ComposerViewModel(repository, editingId) }
            }
    }
}

package com.example.rssreader.ui.books

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.rssreader.data.local.BookEntity
import com.example.rssreader.data.repository.BookRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class BookshelfViewModel(private val repository: BookRepository) : ViewModel() {

    val books: StateFlow<List<BookEntity>> = repository.observeBooks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _isImporting = MutableStateFlow(false)
    val isImporting: StateFlow<Boolean> = _isImporting.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun importNovels(resolver: ContentResolver, uris: List<Uri>) {
        if (uris.isEmpty() || _isImporting.value) return
        viewModelScope.launch {
            _isImporting.value = true
            repository.importNovels(resolver, uris)
                .onSuccess { count -> _message.value = "已导入 $count 本小说" }
                .onFailure { error -> _message.value = "导入失败：${error.message ?: "无法读取文件"}" }
            _isImporting.value = false
        }
    }

    fun importComic(resolver: ContentResolver, uris: List<Uri>) {
        if (uris.isEmpty() || _isImporting.value) return
        viewModelScope.launch {
            _isImporting.value = true
            repository.importComic(resolver, uris)
                .onSuccess { _message.value = "已导入 ${uris.size} 页漫画" }
                .onFailure { error -> _message.value = "导入失败：${error.message ?: "无法读取图片"}" }
            _isImporting.value = false
        }
    }

    fun addSampleNovel() {
        viewModelScope.launch {
            repository.addSampleNovel()
            _message.value = "已加入示例小说，点开就能读"
        }
    }

    fun deleteBook(book: BookEntity) {
        viewModelScope.launch {
            repository.deleteBook(book.id)
            _message.value = "已删除「${book.title}」"
        }
    }

    fun consumeMessage() {
        _message.value = null
    }

    companion object {
        fun factory(repository: BookRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { BookshelfViewModel(repository) }
        }
    }
}

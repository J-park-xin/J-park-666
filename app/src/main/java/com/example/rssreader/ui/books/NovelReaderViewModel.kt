package com.example.rssreader.ui.books

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.rssreader.data.repository.BookRepository
import com.example.rssreader.util.Chapter
import com.example.rssreader.util.ChapterParser
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NovelUiState(
    val title: String = "",
    val chapters: List<Chapter> = emptyList(),
    val index: Int = 0,
    val loaded: Boolean = false,
)

/** 小说阅读器：加载全文、按章拆分、记忆章节进度 */
class NovelReaderViewModel(
    private val repository: BookRepository,
    private val bookId: Long,
) : ViewModel() {

    private val _state = MutableStateFlow(NovelUiState())
    val state: StateFlow<NovelUiState> = _state.asStateFlow()

    private var saveJob: Job? = null

    init {
        viewModelScope.launch {
            val book = repository.getBook(bookId) ?: return@launch
            val chapters = ChapterParser.split(book.content)
            val start = book.progressIndex.coerceIn(0, (chapters.size - 1).coerceAtLeast(0))
            _state.value = NovelUiState(
                title = book.title,
                chapters = chapters,
                index = start,
                loaded = true,
            )
        }
    }

    fun goTo(index: Int) {
        val current = _state.value
        if (current.chapters.isEmpty()) return
        val target = index.coerceIn(0, current.chapters.lastIndex)
        if (target == current.index) return
        _state.update { it.copy(index = target) }
        saveJob?.cancel()
        saveJob = viewModelScope.launch { repository.updateProgress(bookId, target) }
    }

    fun next() = goTo(_state.value.index + 1)

    fun previous() = goTo(_state.value.index - 1)

    companion object {
        fun factory(repository: BookRepository, bookId: Long): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { NovelReaderViewModel(repository, bookId) }
            }
    }
}

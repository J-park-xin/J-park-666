package com.example.rssreader.ui.books

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.rssreader.data.local.BookEntity
import com.example.rssreader.data.repository.BookRepository
import com.example.rssreader.data.repository.ComicSource
import com.example.rssreader.data.repository.OnlineComic
import com.example.rssreader.data.repository.OnlineContentRepository
import com.example.rssreader.data.repository.OnlineNovel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 阅读页跳转目标，漫画和本地小说共用现有阅读器。 */
data class OpenBook(val id: Long, val isNovel: Boolean)

data class OnlineLibraryUiState(
    val source: ComicSource = ComicSource.XKCD_CN,
    val comics: List<OnlineComic> = emptyList(),
    val page: Int = 1,
    val totalPages: Int = 1,
    val isLoading: Boolean = false,
    val error: String? = null,
    val downloading: Set<String> = emptySet(),
    val openingComic: String? = null,
    val message: String? = null,
    val openBook: OpenBook? = null,
)

class OnlineLibraryViewModel(
    private val onlineRepository: OnlineContentRepository,
    private val bookRepository: BookRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(OnlineLibraryUiState())
    val state: StateFlow<OnlineLibraryUiState> = _state.asStateFlow()

    val books: StateFlow<List<BookEntity>> = bookRepository.observeBooks()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        loadComics(1)
    }

    fun selectSource(source: ComicSource) {
        if (_state.value.source == source || _state.value.isLoading) return
        _state.update {
            it.copy(source = source, comics = emptyList(), page = 1, totalPages = 1, error = null)
        }
        loadComics(1)
    }

    fun loadComics(page: Int = _state.value.page) {
        if (_state.value.isLoading) return
        val source = _state.value.source
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            runCatching { onlineRepository.loadComics(source, page) }
                .onSuccess { catalog ->
                    _state.update {
                        it.copy(
                            comics = catalog.items,
                            page = catalog.page,
                            totalPages = catalog.totalPages,
                            isLoading = false,
                        )
                    }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(isLoading = false, error = error.message ?: "目录加载失败")
                    }
                }
        }
    }

    fun previousPage() = loadComics(_state.value.page - 1)

    fun nextPage() = loadComics(_state.value.page + 1)

    fun onNovelClick(novel: OnlineNovel) {
        books.value.firstOrNull { it.isNovel && it.title == novel.title }?.let { book ->
            _state.update { it.copy(openBook = OpenBook(book.id, isNovel = true)) }
            return
        }
        if (novel.id in _state.value.downloading) return
        _state.update { it.copy(downloading = it.downloading + novel.id) }

        viewModelScope.launch {
            runCatching {
                val text = onlineRepository.downloadNovel(novel)
                bookRepository.addOnlineNovel(novel.title, text)
            }.onSuccess {
                _state.update { state ->
                    state.copy(
                        downloading = state.downloading - novel.id,
                        message = "《${novel.title}》已下载到书架，可离线阅读",
                    )
                }
            }.onFailure { error ->
                _state.update { state ->
                    state.copy(
                        downloading = state.downloading - novel.id,
                        message = "下载失败：${error.message ?: "请检查网络"}",
                    )
                }
            }
        }
    }

    fun openComic(comic: OnlineComic) {
        if (_state.value.openingComic != null) return
        val title = comic.bookTitle()
        books.value.firstOrNull { !it.isNovel && it.title == title }?.let { book ->
            _state.update { it.copy(openBook = OpenBook(book.id, isNovel = false)) }
            return
        }

        val key = "${comic.source}:${comic.id}"
        _state.update { it.copy(openingComic = key) }
        viewModelScope.launch {
            runCatching {
                val imageUrl = onlineRepository.loadComicImage(comic)
                bookRepository.addOnlineComic(title, imageUrl)
            }.onSuccess { bookId ->
                _state.update {
                    it.copy(openingComic = null, openBook = OpenBook(bookId, isNovel = false))
                }
            }.onFailure { error ->
                _state.update {
                    it.copy(openingComic = null, message = "打开失败：${error.message ?: "请检查网络"}")
                }
            }
        }
    }

    fun consumeMessage() = _state.update { it.copy(message = null) }

    fun consumeOpenBook() = _state.update { it.copy(openBook = null) }

    companion object {
        fun factory(
            onlineRepository: OnlineContentRepository,
            bookRepository: BookRepository,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { OnlineLibraryViewModel(onlineRepository, bookRepository) }
        }
    }
}

private fun OnlineComic.bookTitle(): String {
    val source = if (source == ComicSource.XKCD_CN) "XKCD 中文" else "XKCD 原版"
    return "$source #$id · $title"
}

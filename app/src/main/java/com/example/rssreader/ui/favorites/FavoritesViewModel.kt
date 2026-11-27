package com.example.rssreader.ui.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.rssreader.data.local.ArticleEntity
import com.example.rssreader.data.repository.RssRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class FavoritesViewModel(private val repository: RssRepository) : ViewModel() {

    val favorites: StateFlow<List<ArticleEntity>> = repository.observeFavorites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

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

    companion object {
        fun factory(repository: RssRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { FavoritesViewModel(repository) }
        }
    }
}

package com.example.rssreader.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.rssreader.data.repository.BookRepository
import com.example.rssreader.data.repository.OnlineContentRepository
import com.example.rssreader.data.repository.RssRepository
import com.example.rssreader.ui.articles.ArticleDetailScreen
import com.example.rssreader.ui.articles.ArticleListScreen
import com.example.rssreader.ui.books.BookshelfScreen
import com.example.rssreader.ui.books.ComicReaderScreen
import com.example.rssreader.ui.books.NovelReaderScreen
import com.example.rssreader.ui.books.OnlineLibraryScreen
import com.example.rssreader.ui.books.SettingsScreen
import com.example.rssreader.ui.compose.ComposerScreen
import com.example.rssreader.ui.discover.DiscoverScreen
import com.example.rssreader.ui.favorites.FavoritesScreen
import com.example.rssreader.ui.feeds.FeedListScreen
import com.example.rssreader.ui.search.SearchScreen

private object Routes {
    const val FEEDS = "feeds"
    const val DISCOVER = "discover"
    const val BOOKS = "books"
    const val SETTINGS = "settings"
    const val ARTICLE_LIST = "articles/{feedId}"
    const val ARTICLE_DETAIL = "article/{articleId}"
    const val FAVORITES = "favorites"
    const val COMPOSER = "write/{articleId}"
    const val SEARCH = "search"
    const val NOVEL = "novel/{bookId}"
    const val COMIC = "comic/{bookId}"
    const val ONLINE_LIBRARY = "online-library"

    /** -1 表示全部文章 */
    const val ALL_FEEDS = -1L

    /** 创作页：-1 表示新建 */
    const val NEW_ARTICLE = -1L

    fun articleList(feedId: Long) = "articles/$feedId"
    fun articleDetail(articleId: Long) = "article/$articleId"
    fun composer(articleId: Long) = "write/$articleId"
    fun novel(bookId: Long) = "novel/$bookId"
    fun comic(bookId: Long) = "comic/$bookId"
}

/** 底部导航分区 */
private data class TopLevelDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private val topLevelDestinations = listOf(
    TopLevelDestination(Routes.FEEDS, "阅读", Icons.Filled.Home),
    TopLevelDestination(Routes.DISCOVER, "发现", Icons.Filled.Star),
    TopLevelDestination(Routes.BOOKS, "书架", Icons.AutoMirrored.Filled.List),
    TopLevelDestination(Routes.SETTINGS, "设置", Icons.Filled.Settings),
)

/**
 * 单 Activity + Navigation Compose 的页面结构：
 *
 * 底部四栏：阅读 / 发现 / 书架 / 设置
 * 阅读 ──► 文章列表 ──► 详情、收藏、搜索、创作
 * 发现 ──► 内置读物集中订阅，无需手动输入 RSS 地址
 */
@Composable
fun RssReaderNavHost(
    repository: RssRepository,
    bookRepository: BookRepository,
    onlineRepository: OnlineContentRepository,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            if (currentRoute in topLevelDestinations.map { it.route }) {
                NavigationBar {
                    topLevelDestinations.forEach { destination ->
                        NavigationBarItem(
                            selected = currentRoute == destination.route,
                            onClick = {
                                if (currentRoute != destination.route) {
                                    navController.navigate(destination.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = { Icon(destination.icon, contentDescription = destination.label) },
                            label = { Text(destination.label) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.FEEDS,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Routes.FEEDS) {
                FeedListScreen(
                    repository = repository,
                    onFeedClick = { feedId ->
                        navController.navigate(Routes.articleList(feedId))
                    },
                    onAllArticlesClick = {
                        navController.navigate(Routes.articleList(Routes.ALL_FEEDS))
                    },
                    onFavoritesClick = {
                        navController.navigate(Routes.FAVORITES)
                    },
                    onCreateArticle = {
                        navController.navigate(Routes.composer(Routes.NEW_ARTICLE))
                    },
                    onSearchClick = {
                        navController.navigate(Routes.SEARCH)
                    },
                    onArticleClick = { articleId ->
                        navController.navigate(Routes.articleDetail(articleId))
                    },
                    onDiscoverClick = {
                        navController.navigate(Routes.DISCOVER) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }

            composable(Routes.DISCOVER) {
                DiscoverScreen(repository = repository)
            }

            composable(Routes.BOOKS) {
                BookshelfScreen(
                    repository = bookRepository,
                    onOpenNovel = { bookId -> navController.navigate(Routes.novel(bookId)) },
                    onOpenComic = { bookId -> navController.navigate(Routes.comic(bookId)) },
                    onOpenOnlineLibrary = { navController.navigate(Routes.ONLINE_LIBRARY) },
                )
            }

            composable(Routes.ONLINE_LIBRARY) {
                OnlineLibraryScreen(
                    onlineRepository = onlineRepository,
                    bookRepository = bookRepository,
                    onBack = { navController.popBackStack() },
                    onOpenNovel = { bookId -> navController.navigate(Routes.novel(bookId)) },
                    onOpenComic = { bookId -> navController.navigate(Routes.comic(bookId)) },
                )
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    rssRepository = repository,
                    bookRepository = bookRepository,
                    onOpenBooks = {
                        navController.navigate(Routes.BOOKS) {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }

            composable(
                route = Routes.ARTICLE_LIST,
                arguments = listOf(navArgument("feedId") { type = NavType.LongType }),
            ) { entry ->
                val rawFeedId = entry.arguments?.getLong("feedId") ?: Routes.ALL_FEEDS
                ArticleListScreen(
                    repository = repository,
                    feedId = rawFeedId.takeIf { it > 0 },
                    onBack = { navController.popBackStack() },
                    onArticleClick = { articleId ->
                        navController.navigate(Routes.articleDetail(articleId))
                    },
                    onCompose = {
                        navController.navigate(Routes.composer(Routes.NEW_ARTICLE))
                    },
                )
            }

            composable(
                route = Routes.ARTICLE_DETAIL,
                arguments = listOf(navArgument("articleId") { type = NavType.LongType }),
            ) { entry ->
                val articleId = entry.arguments?.getLong("articleId") ?: return@composable
                ArticleDetailScreen(
                    repository = repository,
                    articleId = articleId,
                    onBack = { navController.popBackStack() },
                    onEdit = { id -> navController.navigate(Routes.composer(id)) },
                )
            }

            composable(
                route = Routes.COMPOSER,
                arguments = listOf(navArgument("articleId") { type = NavType.LongType }),
            ) { entry ->
                val articleId = entry.arguments?.getLong("articleId") ?: Routes.NEW_ARTICLE
                ComposerScreen(
                    repository = repository,
                    articleId = articleId,
                    onBack = { navController.popBackStack() },
                    onPublished = { navController.popBackStack() },
                )
            }

            composable(Routes.FAVORITES) {
                FavoritesScreen(
                    repository = repository,
                    onBack = { navController.popBackStack() },
                    onArticleClick = { articleId ->
                        navController.navigate(Routes.articleDetail(articleId))
                    },
                )
            }

            composable(Routes.SEARCH) {
                SearchScreen(
                    repository = repository,
                    onBack = { navController.popBackStack() },
                    onArticleClick = { articleId ->
                        navController.navigate(Routes.articleDetail(articleId))
                    },
                )
            }

            composable(
                route = Routes.NOVEL,
                arguments = listOf(navArgument("bookId") { type = NavType.LongType }),
            ) { entry ->
                val bookId = entry.arguments?.getLong("bookId") ?: return@composable
                NovelReaderScreen(
                    repository = bookRepository,
                    bookId = bookId,
                    onBack = { navController.popBackStack() },
                )
            }

            composable(
                route = Routes.COMIC,
                arguments = listOf(navArgument("bookId") { type = NavType.LongType }),
            ) { entry ->
                val bookId = entry.arguments?.getLong("bookId") ?: return@composable
                ComicReaderScreen(
                    repository = bookRepository,
                    bookId = bookId,
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}

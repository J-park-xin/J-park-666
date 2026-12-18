package com.example.rssreader.di

import android.content.Context
import com.example.rssreader.data.local.AppDatabase
import com.example.rssreader.data.remote.RssApiFactory
import com.example.rssreader.data.repository.BookRepository
import com.example.rssreader.data.repository.OnlineContentRepository
import com.example.rssreader.data.repository.RssRepository
import com.example.rssreader.util.AppPrefs
import com.example.rssreader.util.ReadingStatsStore

/**
 * 极简手动依赖容器：
 * - 单例 Room 数据库
 * - 单例 Retrofit 服务
 * - 每次创建 Repository 成本很低，这里也做懒加载单例
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    private val database: AppDatabase by lazy { AppDatabase.getDatabase(appContext) }

    /** 阅读打卡与成就数据：SharedPreferences 持久化，UI 侧订阅其 StateFlow */
    val readingStats: ReadingStatsStore by lazy { ReadingStatsStore(appContext) }

    /** 应用级一次性标记（默认订阅源是否已播种） */
    private val appPrefs: AppPrefs by lazy { AppPrefs(appContext) }

    val rssRepository: RssRepository by lazy {
        RssRepository(
            feedDao = database.feedDao(),
            articleDao = database.articleDao(),
            rssApi = RssApiFactory.create(),
            readingStats = readingStats,
            appPrefs = appPrefs,
        )
    }

    val onlineContentRepository: OnlineContentRepository by lazy { OnlineContentRepository() }

    /** 书架：小说与漫画 */
    val bookRepository: BookRepository by lazy {
        BookRepository(
            bookDao = database.bookDao(),
            filesDir = appContext.filesDir,
        )
    }
}

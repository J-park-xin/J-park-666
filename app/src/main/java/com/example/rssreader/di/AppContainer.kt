package com.example.rssreader.di

import android.content.Context
import com.example.rssreader.data.local.AppDatabase
import com.example.rssreader.data.remote.RssApiFactory
import com.example.rssreader.data.repository.BookRepository
import com.example.rssreader.data.repository.OnlineContentRepository
import com.example.rssreader.data.repository.RssRepository

/**
 * 极简手动依赖容器：
 * - 单例 Room 数据库
 * - 单例 Retrofit 服务
 * - 每次创建 Repository 成本很低，这里也做懒加载单例
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    private val database: AppDatabase by lazy { AppDatabase.getDatabase(appContext) }

    val rssRepository: RssRepository by lazy {
        RssRepository(
            feedDao = database.feedDao(),
            articleDao = database.articleDao(),
            rssApi = RssApiFactory.create(),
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

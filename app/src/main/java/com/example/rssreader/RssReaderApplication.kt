package com.example.rssreader

import android.app.Application
import com.example.rssreader.di.AppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * 应用入口：创建全局的手动依赖容器（不使用 Hilt，避免额外注解处理器）。
 */
class RssReaderApplication : Application() {

    lateinit var container: AppContainer
        private set

    /** 应用级协程作用域，用于启动时的一次性任务（如播种默认订阅源） */
    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)

        // 首次启动自动订阅内置默认源并拉取文章，失败不影响应用启动
        appScope.launch {
            container.rssRepository.ensureDefaultFeeds()
        }
    }
}

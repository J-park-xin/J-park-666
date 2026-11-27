package com.example.rssreader

import android.app.Application
import com.example.rssreader.di.AppContainer

/**
 * 应用入口：创建全局的手动依赖容器（不使用 Hilt，避免额外注解处理器）。
 */
class RssReaderApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

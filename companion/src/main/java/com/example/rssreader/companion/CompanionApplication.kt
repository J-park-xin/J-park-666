package com.example.rssreader.companion

import android.app.Application
import com.example.rssreader.companion.data.CompanionDatabase
import com.example.rssreader.companion.data.CompanionRepository

/**
 * 伴生模块是独立 APK：拥有自己的 Room 数据库，不依赖主阅读器进程。
 */
class CompanionApplication : Application() {

    val repository: CompanionRepository by lazy {
        CompanionRepository(CompanionDatabase.getDatabase(this).subscriptionDao())
    }
}

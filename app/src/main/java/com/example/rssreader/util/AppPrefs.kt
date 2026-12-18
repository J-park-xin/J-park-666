package com.example.rssreader.util

import android.content.Context

/**
 * 应用级的一次性标记。
 *
 * 单独用一个 SharedPreferences 文件，避免和 reading_prefs（阅读外观 / 进度）、
 * reading_stats（打卡）混在一起，后续清理其中一类数据时不会互相影响。
 */
class AppPrefs(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("app_prefs", Context.MODE_PRIVATE)

    /** 内置默认订阅源是否已经播种过；保证只在首次启动时插入一次 */
    var defaultFeedsSeeded: Boolean
        get() = prefs.getBoolean(KEY_DEFAULT_FEEDS_SEEDED, false)
        set(value) {
            prefs.edit().putBoolean(KEY_DEFAULT_FEEDS_SEEDED, value).apply()
        }

    private companion object {
        const val KEY_DEFAULT_FEEDS_SEEDED = "default_feeds_seeded"
    }
}

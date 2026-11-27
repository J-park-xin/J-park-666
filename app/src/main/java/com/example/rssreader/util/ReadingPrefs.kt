package com.example.rssreader.util

import android.content.Context

/** 阅读背景主题：纸白 / 米黄 / 夜幕 */
enum class ReadingTheme(val label: String, val background: Long, val textColor: Long) {
    PAPER("纸白", 0xFFFFFDF9, 0xFF1B1B1B),
    SEPIA("米黄", 0xFFF7EEDC, 0xFF3E3527),
    NIGHT("夜幕", 0xFF121212, 0xFFD6D6D6),
}

/** 可选的界面字号（sp） */
val READING_FONT_SIZES = listOf(15, 17, 19, 21)

/** 可选的行距倍率 */
val READING_LINE_SPACINGS = listOf(1.3f, 1.6f, 1.9f)

/**
 * 阅读偏好与阅读进度，用 SharedPreferences 持久化。
 * 进度按文章 id 记录滚动位置，下次打开自动续读。
 */
class ReadingPrefs(context: Context) {

    private val prefs =
        context.applicationContext.getSharedPreferences("reading_prefs", Context.MODE_PRIVATE)

    var fontSize: Int
        get() = prefs.getInt(KEY_FONT_SIZE, 17)
        set(value) {
            prefs.edit().putInt(KEY_FONT_SIZE, value).apply()
        }

    var lineSpacing: Float
        get() = prefs.getFloat(KEY_LINE_SPACING, 1.6f)
        set(value) {
            prefs.edit().putFloat(KEY_LINE_SPACING, value).apply()
        }

    var theme: ReadingTheme
        get() = runCatching {
            ReadingTheme.valueOf(prefs.getString(KEY_THEME, ReadingTheme.PAPER.name).orEmpty())
        }.getOrDefault(ReadingTheme.PAPER)
        set(value) {
            prefs.edit().putString(KEY_THEME, value.name).apply()
        }

    fun scrollPosition(articleId: Long): Int = prefs.getInt("scroll_$articleId", 0)

    fun saveScrollPosition(articleId: Long, value: Int) {
        prefs.edit().putInt("scroll_$articleId", value).apply()
    }

    private companion object {
        const val KEY_FONT_SIZE = "font_size"
        const val KEY_LINE_SPACING = "line_spacing"
        const val KEY_THEME = "theme"
    }
}

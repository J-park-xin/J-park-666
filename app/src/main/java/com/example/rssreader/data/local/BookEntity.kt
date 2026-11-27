package com.example.rssreader.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * 书架条目：小说（整本 txt 全文）或漫画（本地图片序列）。
 */
@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    /** 见 TYPE_* 常量 */
    val type: String,
    /** 小说全文，漫画为空 */
    val content: String = "",
    /** 漫画图片绝对路径，换行分隔 */
    val imagePaths: String = "",
    val addedAt: Long = System.currentTimeMillis(),
    /** 小说为章节下标，漫画为页码 */
    val progressIndex: Int = 0,
) {
    val isNovel: Boolean get() = type == TYPE_NOVEL

    companion object {
        const val TYPE_NOVEL = "novel"
        const val TYPE_COMIC = "comic"
    }
}

package com.example.rssreader.companion.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 伴生模块维护的订阅源。
 * xmlUrl 唯一，重复导入同一条目会被忽略。
 */
@Entity(
    tableName = "subscriptions",
    indices = [Index(value = ["xmlUrl"], unique = true)],
)
data class SubscriptionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val xmlUrl: String,
    val htmlUrl: String? = null,
    /** OPML 中的分组名，可为空 */
    val category: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
)

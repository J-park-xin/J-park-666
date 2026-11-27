package com.example.rssreader.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 订阅源表。
 * url 建立唯一索引，防止同一个 RSS 地址被重复添加。
 */
@Entity(
    tableName = "feeds",
    indices = [Index(value = ["url"], unique = true)],
)
data class FeedEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val siteUrl: String? = null,
    val description: String? = null,
    /** 最近一次刷新成功的时间戳，0 表示尚未刷新 */
    val lastUpdated: Long = 0L,
)

/**
 * 订阅源 + 未读文章数，供订阅列表直接展示。
 */
data class FeedWithUnread(
    @Embedded val feed: FeedEntity,
    val unreadCount: Int,
)

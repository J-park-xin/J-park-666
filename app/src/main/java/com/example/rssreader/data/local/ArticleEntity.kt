package com.example.rssreader.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 文章表。
 * - 外键关联订阅源，删除订阅源时级联删除文章
 * - (feedId, guid) 唯一索引，保证同一订阅源内文章不重复
 */
@Entity(
    tableName = "articles",
    foreignKeys = [
        ForeignKey(
            entity = FeedEntity::class,
            parentColumns = ["id"],
            childColumns = ["feedId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index("feedId"),
        Index(value = ["feedId", "guid"], unique = true),
    ],
)
data class ArticleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val feedId: Long,
    /** RSS item 的 guid，没有 guid 时回退为 link，用于去重 */
    val guid: String,
    val title: String,
    val link: String,
    /** 列表页展示的纯文本摘要 */
    val summary: String,
    /** 详情页展示的原始 HTML 描述 */
    val content: String,
    val pubDate: Long,
    val isRead: Boolean = false,
    val isFavorite: Boolean = false,
    /** 封面图：正文里的第一张图，列表页做缩略图 */
    val coverUrl: String? = null,
    /** 正文中全部图片地址，换行分隔，详情页展示 */
    val imageUrls: String = "",
)

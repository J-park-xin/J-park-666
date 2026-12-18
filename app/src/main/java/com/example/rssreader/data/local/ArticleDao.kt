package com.example.rssreader.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ArticleDao {

    /** 全部文章，按发布时间倒序 */
    @Query("SELECT * FROM articles ORDER BY pubDate DESC, id DESC")
    fun observeAll(): Flow<List<ArticleEntity>>

    /** 指定订阅源的文章 */
    @Query("SELECT * FROM articles WHERE feedId = :feedId ORDER BY pubDate DESC, id DESC")
    fun observeByFeed(feedId: Long): Flow<List<ArticleEntity>>

    /** 收藏文章 */
    @Query("SELECT * FROM articles WHERE isFavorite = 1 ORDER BY pubDate DESC, id DESC")
    fun observeFavorites(): Flow<List<ArticleEntity>>

    /** 文章详情，数据变化时自动推送 */
    @Query("SELECT * FROM articles WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<ArticleEntity?>

    /** 刷新前取出已有 guid，用于计算新增文章数量 */
    @Query("SELECT guid FROM articles WHERE feedId = :feedId")
    suspend fun getGuids(feedId: Long): List<String>

    /** IGNORE：命中 (feedId, guid) 唯一索引时直接跳过，不抛异常 */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(articles: List<ArticleEntity>): List<Long>

    /** 单篇插入（本地创作），返回新行 id */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOne(article: ArticleEntity): Long

    /** 修改本地创作文章的标题与正文 */
    @Query(
        """
        UPDATE articles
        SET title = :title, summary = :summary, content = :content, pubDate = :pubDate
        WHERE id = :id
        """
    )
    suspend fun updateContent(id: Long, title: String, summary: String, content: String, pubDate: Long)

    @Query("SELECT * FROM articles WHERE feedId = :feedId ORDER BY pubDate DESC, id DESC")
    suspend fun getByFeed(feedId: Long): List<ArticleEntity>

    @Query("SELECT * FROM articles WHERE id = :id")
    suspend fun getById(id: Long): ArticleEntity?

    /** 只更新正文与图片，用于把抓取到的全文缓存回数据库 */
    @Query("UPDATE articles SET content = :content, coverUrl = :coverUrl, imageUrls = :imageUrls WHERE id = :id")
    suspend fun updateContentAndImages(id: Long, content: String, coverUrl: String?, imageUrls: String)

    @Query("DELETE FROM articles WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE articles SET isFavorite = :favorite WHERE id = :id")
    suspend fun updateFavorite(id: Long, favorite: Boolean)

    @Query("UPDATE articles SET isRead = 1 WHERE id = :id")
    suspend fun markRead(id: Long)

    /** 一键全部已读 */
    @Query("UPDATE articles SET isRead = 1")
    suspend fun markAllRead()

    /** 单个订阅源一键已读 */
    @Query("UPDATE articles SET isRead = 1 WHERE feedId = :feedId")
    suspend fun markAllReadByFeed(feedId: Long)

    /** 全文搜索：标题 / 摘要 / 正文，附带订阅源标题 */
    @Query(
        """
        SELECT a.*, f.title AS feedTitle FROM articles a
        INNER JOIN feeds f ON f.id = a.feedId
        WHERE a.title LIKE '%' || :keyword || '%'
           OR a.summary LIKE '%' || :keyword || '%'
           OR a.content LIKE '%' || :keyword || '%'
        ORDER BY a.pubDate DESC, a.id DESC
        LIMIT 100
        """
    )
    fun search(keyword: String): Flow<List<ArticleSearchResult>>

    @Query("SELECT COUNT(*) FROM articles")
    fun observeArticleCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM articles WHERE isFavorite = 1")
    fun observeFavoriteCount(): Flow<Int>

    /**
     * 已读文章总数，供阅读成就徽章统计。
     * 排除"我的创作"源（自写文章入库即 isRead = 1，不应算作阅读量）。
     */
    @Query(
        """
        SELECT COUNT(*) FROM articles
        WHERE isRead = 1
          AND feedId NOT IN (SELECT id FROM feeds WHERE url = :excludedFeedUrl)
        """
    )
    fun observeReadCount(excludedFeedUrl: String): Flow<Int>

    /** 随机一篇文章，用于「随机读一篇」 */
    @Query("SELECT * FROM articles ORDER BY RANDOM() LIMIT 1")
    suspend fun getRandomArticle(): ArticleEntity?

    /** 指定订阅源的未读数 */
    @Query("SELECT COUNT(*) FROM articles WHERE feedId = :feedId AND isRead = 0")
    fun observeUnreadCountByFeed(feedId: Long): Flow<Int>

    /** 全部未读数 */
    @Query("SELECT COUNT(*) FROM articles WHERE isRead = 0")
    fun observeUnreadCount(): Flow<Int>
}

/** 搜索结果：文章 + 来源订阅源标题 */
data class ArticleSearchResult(
    @Embedded val article: ArticleEntity,
    val feedTitle: String,
)

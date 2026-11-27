package com.example.rssreader.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FeedDao {

    /**
     * 订阅列表 + 未读数。
     * 子查询统计每个订阅源下 isRead = 0 的文章数量。
     */
    @Query(
        """
        SELECT f.*,
               (SELECT COUNT(*) FROM articles a
                WHERE a.feedId = f.id AND a.isRead = 0) AS unreadCount
        FROM feeds f
        ORDER BY f.id ASC
        """
    )
    fun observeFeeds(): Flow<List<FeedWithUnread>>

    @Query("SELECT * FROM feeds ORDER BY id ASC")
    suspend fun getAll(): List<FeedEntity>

    @Query("SELECT * FROM feeds WHERE url = :url LIMIT 1")
    suspend fun findByUrl(url: String): FeedEntity?

    @Query("SELECT * FROM feeds WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): FeedEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(feed: FeedEntity): Long

    @Update
    suspend fun update(feed: FeedEntity)

    @Query("DELETE FROM feeds WHERE id = :id")
    suspend fun deleteById(id: Long)
}

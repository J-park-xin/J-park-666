package com.example.rssreader.companion.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SubscriptionDao {

    @Query(
        """
        SELECT * FROM subscriptions
        ORDER BY CASE WHEN category IS NULL OR category = '' THEN 1 ELSE 0 END,
                 category ASC, title ASC
        """
    )
    fun observeAll(): Flow<List<SubscriptionEntity>>

    @Query("SELECT * FROM subscriptions ORDER BY category ASC, title ASC")
    suspend fun getAll(): List<SubscriptionEntity>

    /** IGNORE：xmlUrl 冲突时返回 -1，实现批量去重导入 */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<SubscriptionEntity>): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(item: SubscriptionEntity): Long

    @Query("DELETE FROM subscriptions WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)
}

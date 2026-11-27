package com.example.rssreader.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {

    @Query("SELECT * FROM books ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<BookEntity>>

    @Query("SELECT * FROM books WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<BookEntity?>

    @Query("SELECT * FROM books WHERE id = :id")
    suspend fun getById(id: Long): BookEntity?

    @Query("SELECT COUNT(*) FROM books")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM books WHERE title = :title AND type = :type LIMIT 1")
    suspend fun findByTitleAndType(title: String, type: String): BookEntity?

    @Insert
    suspend fun insert(book: BookEntity): Long

    @Query("UPDATE books SET progressIndex = :index WHERE id = :id")
    suspend fun updateProgress(id: Long, index: Int)

    @Query("DELETE FROM books WHERE id = :id")
    suspend fun deleteById(id: Long)
}

package com.example.rssreader.companion.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SubscriptionEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class CompanionDatabase : RoomDatabase() {

    abstract fun subscriptionDao(): SubscriptionDao

    companion object {
        private const val DATABASE_NAME = "opml_companion.db"

        @Volatile
        private var instance: CompanionDatabase? = null

        fun getDatabase(context: Context): CompanionDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CompanionDatabase::class.java,
                    DATABASE_NAME,
                ).build().also { instance = it }
            }
    }
}

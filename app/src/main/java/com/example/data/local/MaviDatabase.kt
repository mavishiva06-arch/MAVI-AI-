package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [UserEntity::class, ConversationEntity::class, ChatMessageEntity::class],
    version = 1,
    exportSchema = false
)
abstract class MaviDatabase : RoomDatabase() {
    abstract fun maviDao(): MaviDao

    companion object {
        @Volatile
        private var INSTANCE: MaviDatabase? = null

        fun getInstance(context: Context): MaviDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MaviDatabase::class.java,
                    "mavi_ai_database"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

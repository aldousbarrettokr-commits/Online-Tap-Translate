package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [TranslationHistoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class TapTranslateDatabase : RoomDatabase() {
    abstract fun translationHistoryDao(): TranslationHistoryDao

    companion object {
        @Volatile
        private var instance: TapTranslateDatabase? = null

        fun getInstance(context: Context): TapTranslateDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TapTranslateDatabase::class.java,
                    "tap_translate_db"
                ).build().also { instance = it }
            }
        }
    }
}

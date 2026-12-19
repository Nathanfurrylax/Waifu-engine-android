package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CharacterEntity::class,
        InteractionEventEntity::class,
        RecommendationEntity::class,
        UserPreferencesEntity::class,
        AppSessionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class WaifuDatabase : RoomDatabase() {
    abstract fun waifuDao(): WaifuDao

    companion object {
        @Volatile
        private var instance: WaifuDatabase? = null

        fun getInstance(context: Context): WaifuDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    WaifuDatabase::class.java,
                    "waifu_engine.db"
                ).build().also { instance = it }
            }
        }
    }
}

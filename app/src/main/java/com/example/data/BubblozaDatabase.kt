package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PlayerProfileEntity::class,
        LevelRecordEntity::class,
        InventoryItemEntity::class,
        MissionProgressEntity::class,
        AchievementProgressEntity::class,
        RewardHistoryEntity::class,
        LocalLeaderboardEntity::class,
        GameSettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BubblozaDatabase : RoomDatabase() {
    abstract fun dao(): BubblozaDao

    companion object {
        @Volatile
        private var INSTANCE: BubblozaDatabase? = null

        fun getInstance(context: Context): BubblozaDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BubblozaDatabase::class.java,
                    "bubbloza_game.db"
                ).build().also { INSTANCE = it }
            }
    }
}

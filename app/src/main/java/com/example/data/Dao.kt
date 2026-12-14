package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface BubblozaDao {
    @Query("SELECT * FROM player_profile WHERE id = 1")
    fun observeProfile(): Flow<PlayerProfileEntity?>

    @Query("SELECT * FROM player_profile WHERE id = 1")
    suspend fun getProfileOnce(): PlayerProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: PlayerProfileEntity)

    @Query("SELECT * FROM level_records ORDER BY levelNumber ASC")
    fun observeAllLevelRecords(): Flow<List<LevelRecordEntity>>

    @Query("SELECT * FROM level_records WHERE levelNumber = :level")
    suspend fun getLevelRecord(level: Int): LevelRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLevelRecord(record: LevelRecordEntity)

    @Query("SELECT * FROM inventory_items")
    fun observeInventory(): Flow<List<InventoryItemEntity>>

    @Query("SELECT * FROM inventory_items WHERE itemKey = :key")
    suspend fun getInventoryItem(key: String): InventoryItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInventoryItem(item: InventoryItemEntity)

    @Query("SELECT * FROM mission_progress")
    fun observeMissions(): Flow<List<MissionProgressEntity>>

    @Query("SELECT * FROM mission_progress WHERE missionId = :id")
    suspend fun getMission(id: String): MissionProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMission(mission: MissionProgressEntity)

    @Query("SELECT * FROM achievement_progress")
    fun observeAchievements(): Flow<List<AchievementProgressEntity>>

    @Query("SELECT * FROM achievement_progress WHERE achievementId = :id")
    suspend fun getAchievement(id: String): AchievementProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAchievement(achievement: AchievementProgressEntity)

    @Query("SELECT * FROM reward_history ORDER BY timestampMs DESC LIMIT 40")
    fun observeRewardHistory(): Flow<List<RewardHistoryEntity>>

    @Insert
    suspend fun insertRewardHistory(entry: RewardHistoryEntity)

    @Query("SELECT * FROM local_leaderboard ORDER BY value DESC LIMIT 50")
    fun observeLeaderboard(): Flow<List<LocalLeaderboardEntity>>

    @Insert
    suspend fun insertLeaderboardEntry(entry: LocalLeaderboardEntity)

    @Query("SELECT * FROM game_settings WHERE id = 1")
    fun observeSettings(): Flow<GameSettingsEntity?>

    @Query("SELECT * FROM game_settings WHERE id = 1")
    suspend fun getSettingsOnce(): GameSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: GameSettingsEntity)
}

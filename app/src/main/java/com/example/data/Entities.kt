package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val username: String = "BubbleHero",
    val avatarIndex: Int = 0,
    val playerLevel: Int = 1,
    val xp: Int = 0,
    val rankPoints: Int = 0,
    val coins: Int = 600,
    val gems: Int = 25,
    val woodenKeys: Int = 1,
    val goldenKeys: Int = 0,
    val diamondKeys: Int = 0,
    val equippedCannonId: String = "classic",
    val equippedBubbleSkinId: String = "classic",
    val highestUnlockedLevel: Int = 1,
    val dailyStreak: Int = 0,
    val lastDailyClaimMs: Long = 0L,
    val lastLuckySpinMs: Long = 0L,
    val totalLevelsCompleted: Int = 0,
    val totalBubblesPopped: Int = 0,
    val totalStars: Int = 0,
    val totalBossesDefeated: Int = 0,
    val totalPowerUpsUsed: Int = 0,
    val highestCombo: Int = 0,
    val totalCoinsEarned: Int = 600,
    val chestsOpened: Int = 0,
    val perfectLevelsCount: Int = 0,
    val bestSingleScore: Int = 0,
    val fastestClearSec: Int = 0
)

@Entity(tableName = "level_records")
data class LevelRecordEntity(
    @PrimaryKey val levelNumber: Int,
    val stars: Int = 0,
    val highScore: Int = 0,
    val completed: Boolean = false,
    val bestTimeSec: Int = 0
)

@Entity(tableName = "inventory_items")
data class InventoryItemEntity(
    @PrimaryKey val itemKey: String, // e.g., "BOOSTER:AIM_GUIDE", "UPGRADE:BOMB_SHOT", "CANNON:fire", "SKIN:neon"
    val category: String,
    val quantityOrLevel: Int,
    val unlocked: Boolean
)

@Entity(tableName = "mission_progress")
data class MissionProgressEntity(
    @PrimaryKey val missionId: String,
    val isWeekly: Boolean,
    val progress: Int,
    val claimed: Boolean,
    val cycleKey: String
)

@Entity(tableName = "achievement_progress")
data class AchievementProgressEntity(
    @PrimaryKey val achievementId: String,
    val progress: Int,
    val claimed: Boolean
)

@Entity(tableName = "reward_history")
data class RewardHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val source: String,
    val summary: String,
    val timestampMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "local_leaderboard")
data class LocalLeaderboardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val tournamentType: String,
    val playerName: String,
    val avatarIndex: Int,
    val value: Int,
    val timestampMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "game_settings")
data class GameSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val musicEnabled: Boolean = true,
    val soundEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val aimSensitivity: Float = 1.0f,
    val graphicsQuality: String = "High",
    val language: String = "English"
)

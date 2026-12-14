package com.example.data

import com.example.model.BoosterType
import com.example.model.ChestType
import com.example.model.GameCatalog
import com.example.model.LuckySpinSlice
import com.example.model.TournamentType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Calendar
import kotlin.random.Random

data class ChestOpenResult(
    val chestType: ChestType,
    val coins: Int,
    val gems: Int,
    val booster: BoosterType?,
    val skinId: String?
)

class GameRepository(private val dao: BubblozaDao) {
    private val txMutex = Mutex()

    val profileFlow: Flow<PlayerProfileEntity> = dao.observeProfile().map { it ?: PlayerProfileEntity() }
    val levelRecordsFlow: Flow<Map<Int, LevelRecordEntity>> =
        dao.observeAllLevelRecords().map { list -> list.associateBy { it.levelNumber } }
    val inventoryFlow: Flow<Map<String, InventoryItemEntity>> =
        dao.observeInventory().map { list -> list.associateBy { it.itemKey } }
    val missionsFlow: Flow<Map<String, MissionProgressEntity>> =
        dao.observeMissions().map { list -> list.associateBy { it.missionId } }
    val achievementsFlow: Flow<Map<String, AchievementProgressEntity>> =
        dao.observeAchievements().map { list -> list.associateBy { it.achievementId } }
    val rewardHistoryFlow: Flow<List<RewardHistoryEntity>> = dao.observeRewardHistory()
    val leaderboardFlow: Flow<List<LocalLeaderboardEntity>> = dao.observeLeaderboard()
    val settingsFlow: Flow<GameSettingsEntity> = dao.observeSettings().map { it ?: GameSettingsEntity() }

    suspend fun ensureInitialized() {
        txMutex.withLock {
            if (dao.getProfileOnce() == null) {
                dao.upsertProfile(PlayerProfileEntity())
                dao.upsertSettings(GameSettingsEntity())
                dao.upsertInventoryItem(InventoryItemEntity("CANNON:classic", "CANNON", 1, true))
                dao.upsertInventoryItem(InventoryItemEntity("SKIN:classic", "SKIN", 1, true))
                BoosterType.entries.forEach { booster ->
                    val starterQty = when (booster) {
                        BoosterType.AIM_GUIDE -> 2
                        BoosterType.BOMB_SHOT -> 1
                        BoosterType.RAINBOW_SHOT -> 1
                        BoosterType.COLOUR_SWITCH -> 2
                        else -> 0
                    }
                    dao.upsertInventoryItem(InventoryItemEntity("BOOSTER:${booster.name}", "BOOSTER", starterQty, true))
                    dao.upsertInventoryItem(InventoryItemEntity("UPGRADE:${booster.name}", "UPGRADE", 1, true))
                }
                dao.insertRewardHistory(RewardHistoryEntity(source = "Welcome Bonus", summary = "+600 Coins, +25 Gems, +1 Wooden Key"))
            }
            syncMissionCyclesLocked()
        }
    }

    private fun currentDailyCycleKey(): String {
        val cal = Calendar.getInstance()
        return "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
    }

    private fun currentWeeklyCycleKey(): String {
        val cal = Calendar.getInstance()
        return "${cal.get(Calendar.YEAR)}-W${cal.get(Calendar.WEEK_OF_YEAR)}"
    }

    private suspend fun syncMissionCyclesLocked() {
        val dKey = currentDailyCycleKey()
        val wKey = currentWeeklyCycleKey()
        (GameCatalog.dailyMissions + GameCatalog.weeklyMissions).forEach { def ->
            val key = if (def.isWeekly) wKey else dKey
            val existing = dao.getMission(def.id)
            if (existing == null || existing.cycleKey != key) {
                dao.upsertMission(
                    MissionProgressEntity(
                        missionId = def.id,
                        isWeekly = def.isWeekly,
                        progress = 0,
                        claimed = false,
                        cycleKey = key
                    )
                )
            }
        }
        GameCatalog.achievements.forEach { ach ->
            if (dao.getAchievement(ach.id) == null) {
                dao.upsertAchievement(AchievementProgressEntity(ach.id, 0, false))
            }
        }
    }

    suspend fun updateSettings(transform: (GameSettingsEntity) -> GameSettingsEntity) {
        txMutex.withLock {
            val current = dao.getSettingsOnce() ?: GameSettingsEntity()
            dao.upsertSettings(transform(current))
        }
    }

    suspend fun updateProfileMeta(username: String, avatarIndex: Int) {
        txMutex.withLock {
            val p = dao.getProfileOnce() ?: PlayerProfileEntity()
            val cleanName = username.trim().take(18).ifBlank { "BubbleHero" }
            dao.upsertProfile(p.copy(username = cleanName, avatarIndex = avatarIndex.coerceIn(0, 7)))
        }
    }

    suspend fun consumeBooster(booster: BoosterType): Boolean = txMutex.withLock {
        val key = "BOOSTER:${booster.name}"
        val item = dao.getInventoryItem(key) ?: return@withLock false
        if (item.quantityOrLevel <= 0) return@withLock false
        dao.upsertInventoryItem(item.copy(quantityOrLevel = item.quantityOrLevel - 1))
        val p = dao.getProfileOnce() ?: PlayerProfileEntity()
        val used = p.totalPowerUpsUsed + 1
        dao.upsertProfile(p.copy(totalPowerUpsUsed = used))
        incrementMissionLocked("d_powerups", 1)
        updateAchievementMaxLocked("a_power_expert", used)
        true
    }

    suspend fun buyBooster(booster: BoosterType): Boolean = txMutex.withLock {
        val p = dao.getProfileOnce() ?: return@withLock false
        if (p.coins < booster.coinPrice) return@withLock false
        dao.upsertProfile(p.copy(coins = p.coins - booster.coinPrice))
        val key = "BOOSTER:${booster.name}"
        val existing = dao.getInventoryItem(key) ?: InventoryItemEntity(key, "BOOSTER", 0, true)
        dao.upsertInventoryItem(existing.copy(quantityOrLevel = existing.quantityOrLevel + 1))
        dao.insertRewardHistory(RewardHistoryEntity(source = "Shop", summary = "Bought ${booster.title} (-${booster.coinPrice} Coins)"))
        true
    }

    suspend fun upgradeBooster(booster: BoosterType): Boolean = txMutex.withLock {
        val key = "UPGRADE:${booster.name}"
        val existing = dao.getInventoryItem(key) ?: InventoryItemEntity(key, "UPGRADE", 1, true)
        if (existing.quantityOrLevel >= 5) return@withLock false
        val cost = booster.upgradeBaseCost * existing.quantityOrLevel
        val p = dao.getProfileOnce() ?: return@withLock false
        if (p.coins < cost) return@withLock false
        dao.upsertProfile(p.copy(coins = p.coins - cost))
        val newLvl = existing.quantityOrLevel + 1
        dao.upsertInventoryItem(existing.copy(quantityOrLevel = newLvl))
        dao.insertRewardHistory(RewardHistoryEntity(source = "Upgrade", summary = "${booster.title} -> Lv $newLvl"))
        true
    }

    suspend fun buyOrEquipCannon(cannonId: String): String = txMutex.withLock {
        val cannon = GameCatalog.cannons.firstOrNull { it.id == cannonId } ?: return@withLock "Invalid cannon"
        val key = "CANNON:${cannon.id}"
        val existing = dao.getInventoryItem(key)
        val p = dao.getProfileOnce() ?: return@withLock "Missing profile"
        if (existing?.unlocked == true || cannon.id == "classic") {
            dao.upsertProfile(p.copy(equippedCannonId = cannon.id))
            return@withLock "Equipped ${cannon.name}"
        }
        if (cannon.unlockCoins > 0) {
            if (p.coins < cannon.unlockCoins) return@withLock "Need ${cannon.unlockCoins} Coins"
            dao.upsertProfile(p.copy(coins = p.coins - cannon.unlockCoins, equippedCannonId = cannon.id))
        } else if (cannon.unlockGems > 0) {
            if (p.gems < cannon.unlockGems) return@withLock "Need ${cannon.unlockGems} Gems"
            dao.upsertProfile(p.copy(gems = p.gems - cannon.unlockGems, equippedCannonId = cannon.id))
        }
        dao.upsertInventoryItem(InventoryItemEntity(key, "CANNON", 1, true))
        dao.insertRewardHistory(RewardHistoryEntity(source = "Cannon Unlocked", summary = cannon.name))
        "Unlocked & equipped ${cannon.name}"
    }

    suspend fun buyOrEquipSkin(skinId: String): String = txMutex.withLock {
        val skin = GameCatalog.bubbleSkins.firstOrNull { it.id == skinId } ?: return@withLock "Invalid skin"
        val key = "SKIN:${skin.id}"
        val existing = dao.getInventoryItem(key)
        val p = dao.getProfileOnce() ?: return@withLock "Missing profile"
        if (existing?.unlocked == true || skin.id == "classic") {
            dao.upsertProfile(p.copy(equippedBubbleSkinId = skin.id))
            return@withLock "Equipped ${skin.name}"
        }
        if (skin.unlockCoins > 0) {
            if (p.coins < skin.unlockCoins) return@withLock "Need ${skin.unlockCoins} Coins"
            dao.upsertProfile(p.copy(coins = p.coins - skin.unlockCoins, equippedBubbleSkinId = skin.id))
        } else if (skin.unlockGems > 0) {
            if (p.gems < skin.unlockGems) return@withLock "Need ${skin.unlockGems} Gems"
            dao.upsertProfile(p.copy(gems = p.gems - skin.unlockGems, equippedBubbleSkinId = skin.id))
        }
        dao.upsertInventoryItem(InventoryItemEntity(key, "SKIN", 1, true))
        dao.insertRewardHistory(RewardHistoryEntity(source = "Skin Unlocked", summary = skin.name))
        "Unlocked & equipped ${skin.name}"
    }

    suspend fun buyExtraMovesInDefeat(coinCost: Int = 150): Boolean = txMutex.withLock {
        val p = dao.getProfileOnce() ?: return@withLock false
        if (p.coins < coinCost) return@withLock false
        dao.upsertProfile(p.copy(coins = p.coins - coinCost))
        true
    }

    suspend fun claimDailyReward(nowMs: Long = System.currentTimeMillis()): String? = txMutex.withLock {
        val p = dao.getProfileOnce() ?: return@withLock null
        val cooldownMs = 24L * 60L * 60L * 1000L
        if (p.lastDailyClaimMs > 0 && nowMs - p.lastDailyClaimMs < cooldownMs) return@withLock null
        val nextDayIndex = (p.dailyStreak % 7) // 0..6
        var newCoins = p.coins
        var newGems = p.gems
        var newGoldenKeys = p.goldenKeys
        val rewardText: String
        when (nextDayIndex) {
            0 -> { newCoins += 100; rewardText = "+100 Coins" }
            1 -> { newCoins += 200; rewardText = "+200 Coins" }
            2 -> {
                val key = "BOOSTER:${BoosterType.BOMB_SHOT.name}"
                val b = dao.getInventoryItem(key) ?: InventoryItemEntity(key, "BOOSTER", 0, true)
                dao.upsertInventoryItem(b.copy(quantityOrLevel = b.quantityOrLevel + 1))
                rewardText = "+1 Bomb Shot Booster"
            }
            3 -> { newCoins += 300; rewardText = "+300 Coins" }
            4 -> { newGems += 10; rewardText = "+10 Gems" }
            5 -> { newCoins += 500; rewardText = "+500 Coins" }
            else -> { newGoldenKeys += 1; rewardText = "+1 Golden Chest Key" }
        }
        val gainedCoins = (newCoins - p.coins).coerceAtLeast(0)
        dao.upsertProfile(
            p.copy(
                coins = newCoins,
                gems = newGems,
                goldenKeys = newGoldenKeys,
                dailyStreak = p.dailyStreak + 1,
                lastDailyClaimMs = nowMs,
                totalCoinsEarned = p.totalCoinsEarned + gainedCoins
            )
        )
        dao.insertRewardHistory(RewardHistoryEntity(source = "Daily Reward Day ${nextDayIndex + 1}", summary = rewardText))
        rewardText
    }

    fun pickWeightedSpinSlice(roll: Int = Random.nextInt(100)): LuckySpinSlice {
        var cumulative = 0
        for (slice in GameCatalog.luckySpinSlices) {
            cumulative += slice.probabilityPercent
            if (roll < cumulative) return slice
        }
        return GameCatalog.luckySpinSlices.first()
    }

    suspend fun spinLuckyWheel(nowMs: Long = System.currentTimeMillis(), forceFreeForTest: Boolean = false): LuckySpinSlice? = txMutex.withLock {
        val p = dao.getProfileOnce() ?: return@withLock null
        val cooldownMs = 24L * 60L * 60L * 1000L
        if (!forceFreeForTest && p.lastLuckySpinMs > 0 && nowMs - p.lastLuckySpinMs < cooldownMs) return@withLock null

        val chosen = pickWeightedSpinSlice()
        var coins = p.coins + chosen.coins
        val gems = p.gems + chosen.gems
        chosen.booster?.let { booster ->
            val key = "BOOSTER:${booster.name}"
            val item = dao.getInventoryItem(key) ?: InventoryItemEntity(key, "BOOSTER", 0, true)
            dao.upsertInventoryItem(item.copy(quantityOrLevel = item.quantityOrLevel + 1))
        }
        chosen.epicSkinId?.let { skinId ->
            val key = "SKIN:$skinId"
            val item = dao.getInventoryItem(key)
            if (item?.unlocked == true) {
                coins += 800 // fallback duplicate protection
            } else {
                dao.upsertInventoryItem(InventoryItemEntity(key, "SKIN", 1, true))
            }
        }
        dao.upsertProfile(
            p.copy(
                coins = coins,
                gems = gems,
                lastLuckySpinMs = nowMs,
                totalCoinsEarned = p.totalCoinsEarned + chosen.coins
            )
        )
        dao.insertRewardHistory(RewardHistoryEntity(source = "Lucky Spin", summary = chosen.label))
        chosen
    }

    suspend fun openChest(chestType: ChestType, useKeyIfAvailable: Boolean = true): ChestOpenResult? = txMutex.withLock {
        val p = dao.getProfileOnce() ?: return@withLock null
        var wooden = p.woodenKeys
        var golden = p.goldenKeys
        var diamond = p.diamondKeys
        var gems = p.gems

        val usedKey = when (chestType) {
            ChestType.WOODEN -> if (useKeyIfAvailable && wooden > 0) { wooden--; true } else false
            ChestType.GOLDEN -> if (useKeyIfAvailable && golden > 0) { golden--; true } else false
            ChestType.DIAMOND -> if (useKeyIfAvailable && diamond > 0) { diamond--; true } else false
        }
        if (!usedKey) {
            if (gems < chestType.gemCost) return@withLock null
            gems -= chestType.gemCost
        }

        val rng = Random.Default
        val rewardCoins = when (chestType) {
            ChestType.WOODEN -> rng.nextInt(120, 260)
            ChestType.GOLDEN -> rng.nextInt(350, 750)
            ChestType.DIAMOND -> rng.nextInt(900, 1800)
        }
        val rewardGems = when (chestType) {
            ChestType.WOODEN -> rng.nextInt(1, 5)
            ChestType.GOLDEN -> rng.nextInt(6, 16)
            ChestType.DIAMOND -> rng.nextInt(20, 45)
        }
        val rewardBooster = when (chestType) {
            ChestType.WOODEN -> if (rng.nextFloat() < 0.45f) BoosterType.AIM_GUIDE else null
            ChestType.GOLDEN -> BoosterType.entries[rng.nextInt(BoosterType.entries.size)]
            ChestType.DIAMOND -> BoosterType.RAINBOW_SHOT
        }
        var unlockedSkinId: String? = null
        if (chestType == ChestType.DIAMOND && rng.nextFloat() < 0.35f) {
            val lockedSkins = GameCatalog.bubbleSkins.filter { skin ->
                dao.getInventoryItem("SKIN:${skin.id}")?.unlocked != true && skin.id != "classic"
            }
            if (lockedSkins.isNotEmpty()) {
                val chosenSkin = lockedSkins[rng.nextInt(lockedSkins.size)]
                dao.upsertInventoryItem(InventoryItemEntity("SKIN:${chosenSkin.id}", "SKIN", 1, true))
                unlockedSkinId = chosenSkin.id
            }
        }
        rewardBooster?.let { b ->
            val key = "BOOSTER:${b.name}"
            val item = dao.getInventoryItem(key) ?: InventoryItemEntity(key, "BOOSTER", 0, true)
            dao.upsertInventoryItem(item.copy(quantityOrLevel = item.quantityOrLevel + 1))
        }

        val openedCount = p.chestsOpened + 1
        dao.upsertProfile(
            p.copy(
                coins = p.coins + rewardCoins,
                gems = gems + rewardGems,
                woodenKeys = wooden,
                goldenKeys = golden,
                diamondKeys = diamond,
                chestsOpened = openedCount,
                totalCoinsEarned = p.totalCoinsEarned + rewardCoins
            )
        )
        updateAchievementMaxLocked("a_treasure_lover", openedCount)
        updateAchievementMaxLocked("a_millionaire", p.totalCoinsEarned + rewardCoins)
        dao.insertRewardHistory(
            RewardHistoryEntity(
                source = chestType.title,
                summary = "+$rewardCoins Coins, +$rewardGems Gems" + (rewardBooster?.let { ", +1 ${it.title}" } ?: "")
            )
        )
        ChestOpenResult(chestType, rewardCoins, rewardGems, rewardBooster, unlockedSkinId)
    }

    suspend fun claimMission(missionId: String): Boolean = txMutex.withLock {
        val def = (GameCatalog.dailyMissions + GameCatalog.weeklyMissions).firstOrNull { it.id == missionId }
            ?: return@withLock false
        val state = dao.getMission(missionId) ?: return@withLock false
        if (state.claimed || state.progress < def.target) return@withLock false
        val p = dao.getProfileOnce() ?: return@withLock false

        def.rewardBooster?.let { b ->
            val key = "BOOSTER:${b.name}"
            val item = dao.getInventoryItem(key) ?: InventoryItemEntity(key, "BOOSTER", 0, true)
            dao.upsertInventoryItem(item.copy(quantityOrLevel = item.quantityOrLevel + 1))
        }
        dao.upsertMission(state.copy(claimed = true))
        dao.upsertProfile(
            p.copy(
                coins = p.coins + def.rewardCoins,
                gems = p.gems + def.rewardGems,
                totalCoinsEarned = p.totalCoinsEarned + def.rewardCoins
            )
        )
        dao.insertRewardHistory(RewardHistoryEntity(source = "Mission Claimed", summary = def.title))
        true
    }

    suspend fun claimAchievement(achievementId: String): Boolean = txMutex.withLock {
        val def = GameCatalog.achievements.firstOrNull { it.id == achievementId } ?: return@withLock false
        val state = dao.getAchievement(achievementId) ?: return@withLock false
        if (state.claimed || state.progress < def.target) return@withLock false
        val p = dao.getProfileOnce() ?: return@withLock false
        dao.upsertAchievement(state.copy(claimed = true))
        dao.upsertProfile(
            p.copy(
                coins = p.coins + def.rewardCoins,
                gems = p.gems + def.rewardGems,
                totalCoinsEarned = p.totalCoinsEarned + def.rewardCoins
            )
        )
        dao.insertRewardHistory(RewardHistoryEntity(source = "Achievement: ${def.title}", summary = "+${def.rewardCoins} Coins, +${def.rewardGems} Gems"))
        true
    }

    suspend fun recordLevelVictory(
        levelNumber: Int,
        score: Int,
        stars: Int,
        bubblesPopped: Int,
        combosCreated: Int,
        maxComboInRun: Int,
        bossDefeated: Boolean,
        elapsedSec: Int,
        bonusCoinsFromGoldBubbles: Int
    ): Pair<Int, Int> = txMutex.withLock {
        syncMissionCyclesLocked()
        val p = dao.getProfileOnce() ?: PlayerProfileEntity()
        val oldRec = dao.getLevelRecord(levelNumber)
        val bestStars = maxOf(oldRec?.stars ?: 0, stars)
        val starDiff = (bestStars - (oldRec?.stars ?: 0)).coerceAtLeast(0)
        val bestScore = maxOf(oldRec?.highScore ?: 0, score)
        val bestTime = if ((oldRec?.bestTimeSec ?: 0) == 0) elapsedSec else minOf(oldRec!!.bestTimeSec, elapsedSec)

        dao.upsertLevelRecord(
            LevelRecordEntity(
                levelNumber = levelNumber,
                stars = bestStars,
                highScore = bestScore,
                completed = true,
                bestTimeSec = bestTime
            )
        )

        val starBonus = when (stars) {
            1 -> 10
            2 -> 25
            3 -> 50
            else -> 0
        }
        val bossBonus = if (bossDefeated) 200 else 0
        val coinsEarned = 50 + starBonus + bossBonus + bonusCoinsFromGoldBubbles
        val gemsEarned = if (bossDefeated) 10 else if (levelNumber % 25 == 0) 5 else 0

        val wasFirstClear = oldRec?.completed != true
        val newUnlocked = if (levelNumber >= p.highestUnlockedLevel && levelNumber < 500) levelNumber + 1 else p.highestUnlockedLevel
        val newXp = p.xp + 40 + stars * 20
        val newPlayerLevel = (newXp / 250) + 1
        val newRankPts = p.rankPoints + 25 + stars * 15 + (if (bossDefeated) 80 else 0)
        val newTotalPopped = p.totalBubblesPopped + bubblesPopped
        val newTotalStars = p.totalStars + starDiff
        val newBosses = p.totalBossesDefeated + if (bossDefeated) 1 else 0
        val newPerfects = p.perfectLevelsCount + if (stars == 3 && (oldRec?.stars ?: 0) < 3) 1 else 0
        val newHighestCombo = maxOf(p.highestCombo, maxComboInRun)
        val newBestScore = maxOf(p.bestSingleScore, score)
        val newFastest = if (p.fastestClearSec == 0) elapsedSec else minOf(p.fastestClearSec, elapsedSec)
        val newTotalCoins = p.totalCoinsEarned + coinsEarned

        // Award a Wooden Key every 5 levels cleared, Golden Key on boss defeat
        val extraWoodenKey = if (wasFirstClear && levelNumber % 5 == 0) 1 else 0
        val extraGoldenKey = if (bossDefeated) 1 else 0

        dao.upsertProfile(
            p.copy(
                playerLevel = newPlayerLevel,
                xp = newXp,
                rankPoints = newRankPts,
                coins = p.coins + coinsEarned,
                gems = p.gems + gemsEarned,
                woodenKeys = p.woodenKeys + extraWoodenKey,
                goldenKeys = p.goldenKeys + extraGoldenKey,
                highestUnlockedLevel = newUnlocked,
                totalLevelsCompleted = p.totalLevelsCompleted + if (wasFirstClear) 1 else 0,
                totalBubblesPopped = newTotalPopped,
                totalStars = newTotalStars,
                totalBossesDefeated = newBosses,
                highestCombo = newHighestCombo,
                totalCoinsEarned = newTotalCoins,
                perfectLevelsCount = newPerfects,
                bestSingleScore = newBestScore,
                fastestClearSec = newFastest
            )
        )

        // Update Daily & Weekly missions
        incrementMissionLocked("d_levels", 1)
        incrementMissionLocked("w_levels", 1)
        incrementMissionLocked("d_pop", bubblesPopped)
        incrementMissionLocked("w_pop", bubblesPopped)
        incrementMissionLocked("d_combos", combosCreated)
        incrementMissionLocked("w_combos", combosCreated)
        if (stars > 0) {
            incrementMissionLocked("d_stars", stars)
            incrementMissionLocked("w_stars", stars)
        }
        if (bossDefeated) {
            incrementMissionLocked("w_bosses", 1)
        }

        // Update Achievements
        updateAchievementMaxLocked("a_first_pop", newTotalPopped)
        updateAchievementMaxLocked("a_bubble_master", newTotalPopped)
        updateAchievementMaxLocked("a_combo_king", newHighestCombo)
        updateAchievementMaxLocked("a_boss_hunter", newBosses)
        updateAchievementMaxLocked("a_star_collector", newTotalStars)
        if (levelNumber == 500) updateAchievementMaxLocked("a_legendary_player", 500)
        updateAchievementMaxLocked("a_perfect_shooter", newPerfects)
        updateAchievementMaxLocked("a_millionaire", newTotalCoins)

        // Record Local Leaderboard entries
        dao.insertLeaderboardEntry(
            LocalLeaderboardEntity(
                tournamentType = TournamentType.HIGHEST_SCORE.name,
                playerName = p.username,
                avatarIndex = p.avatarIndex,
                value = score
            )
        )
        dao.insertRewardHistory(
            RewardHistoryEntity(
                source = "Level $levelNumber Cleared",
                summary = "+$coinsEarned Coins" + (if (gemsEarned > 0) ", +$gemsEarned Gems" else "")
            )
        )
        coinsEarned to gemsEarned
    }

    private suspend fun incrementMissionLocked(id: String, delta: Int) {
        if (delta <= 0) return
        val m = dao.getMission(id) ?: return
        dao.upsertMission(m.copy(progress = m.progress + delta))
    }

    private suspend fun updateAchievementMaxLocked(id: String, value: Int) {
        val a = dao.getAchievement(id) ?: return
        if (value > a.progress) {
            dao.upsertAchievement(a.copy(progress = value))
        }
    }
}

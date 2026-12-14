package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEffect
import com.example.audio.SoundEngine
import com.example.data.AchievementProgressEntity
import com.example.data.BubblozaDatabase
import com.example.data.ChestOpenResult
import com.example.data.GameRepository
import com.example.data.GameSettingsEntity
import com.example.data.InventoryItemEntity
import com.example.data.LevelRecordEntity
import com.example.data.LocalLeaderboardEntity
import com.example.data.MissionProgressEntity
import com.example.data.PlayerProfileEntity
import com.example.data.RewardHistoryEntity
import com.example.model.BoosterType
import com.example.model.ChestType
import com.example.model.GameMode
import com.example.model.LuckySpinSlice
import com.example.model.SeasonalEventDef
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class MainTab(val label: String) {
    HOME("Home"),
    LEVELS("Levels"),
    MISSIONS("Missions"),
    SHOP("Shop"),
    PROFILE("Profile")
}

sealed interface AppDestination {
    data object Splash : AppDestination
    data class MainTabs(val tab: MainTab = MainTab.HOME) : AppDestination
    data class Gameplay(
        val levelNumber: Int,
        val modeOverride: GameMode? = null,
        val seasonalEvent: SeasonalEventDef? = null
    ) : AppDestination
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val db = BubblozaDatabase.getInstance(application)
    val repository = GameRepository(db.dao())
    val soundEngine = SoundEngine(application)

    val profile: StateFlow<PlayerProfileEntity> = repository.profileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PlayerProfileEntity())

    val levelRecords: StateFlow<Map<Int, LevelRecordEntity>> = repository.levelRecordsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val inventory: StateFlow<Map<String, InventoryItemEntity>> = repository.inventoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val missions: StateFlow<Map<String, MissionProgressEntity>> = repository.missionsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val achievements: StateFlow<Map<String, AchievementProgressEntity>> = repository.achievementsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val rewardHistory: StateFlow<List<RewardHistoryEntity>> = repository.rewardHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val leaderboard: StateFlow<List<LocalLeaderboardEntity>> = repository.leaderboardFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<GameSettingsEntity> = repository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), GameSettingsEntity())

    private val _destination = MutableStateFlow<AppDestination>(AppDestination.Splash)
    val destination: StateFlow<AppDestination> = _destination.asStateFlow()

    private val _selectedWorldIndex = MutableStateFlow(0)
    val selectedWorldIndex: StateFlow<Int> = _selectedWorldIndex.asStateFlow()

    private val _showDailyRewards = MutableStateFlow(false)
    val showDailyRewards: StateFlow<Boolean> = _showDailyRewards.asStateFlow()

    private val _showLuckySpin = MutableStateFlow(false)
    val showLuckySpin: StateFlow<Boolean> = _showLuckySpin.asStateFlow()

    private val _showSettings = MutableStateFlow(false)
    val showSettings: StateFlow<Boolean> = _showSettings.asStateFlow()

    private val _showGameModes = MutableStateFlow(false)
    val showGameModes: StateFlow<Boolean> = _showGameModes.asStateFlow()

    private val _showLeaderboard = MutableStateFlow(false)
    val showLeaderboard: StateFlow<Boolean> = _showLeaderboard.asStateFlow()

    private val _lastSpinResult = MutableStateFlow<LuckySpinSlice?>(null)
    val lastSpinResult: StateFlow<LuckySpinSlice?> = _lastSpinResult.asStateFlow()

    private val _lastChestResult = MutableStateFlow<ChestOpenResult?>(null)
    val lastChestResult: StateFlow<ChestOpenResult?> = _lastChestResult.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
            repository.settingsFlow.collectLatest { s ->
                soundEngine.soundEnabled = s.soundEnabled
                soundEngine.vibrationEnabled = s.vibrationEnabled
                soundEngine.updateMusicState(s.musicEnabled)
            }
        }
    }

    fun finishSplash() {
        _destination.value = AppDestination.MainTabs(MainTab.HOME)
    }

    fun selectTab(tab: MainTab) {
        soundEngine.play(SoundEffect.CLICK)
        _destination.value = AppDestination.MainTabs(tab)
    }

    fun selectWorld(worldIndex: Int) {
        soundEngine.play(SoundEffect.CLICK)
        _selectedWorldIndex.value = worldIndex.coerceIn(0, 9)
    }

    fun launchLevel(levelNumber: Int, modeOverride: GameMode? = null, seasonalEvent: SeasonalEventDef? = null) {
        soundEngine.play(SoundEffect.CLICK)
        _showGameModes.value = false
        _destination.value = AppDestination.Gameplay(levelNumber, modeOverride, seasonalEvent)
    }

    fun exitGameplayTo(tab: MainTab = MainTab.HOME) {
        _destination.value = AppDestination.MainTabs(tab)
    }

    fun openDailyRewards(open: Boolean) {
        if (open) soundEngine.play(SoundEffect.CLICK)
        _showDailyRewards.value = open
    }

    fun openLuckySpin(open: Boolean) {
        if (open) soundEngine.play(SoundEffect.CLICK)
        _lastSpinResult.value = null
        _showLuckySpin.value = open
    }

    fun openSettings(open: Boolean) {
        if (open) soundEngine.play(SoundEffect.CLICK)
        _showSettings.value = open
    }

    fun openGameModes(open: Boolean) {
        if (open) soundEngine.play(SoundEffect.CLICK)
        _showGameModes.value = open
    }

    fun openLeaderboard(open: Boolean) {
        if (open) soundEngine.play(SoundEffect.CLICK)
        _showLeaderboard.value = open
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun clearChestResult() {
        _lastChestResult.value = null
    }

    fun claimDailyReward() {
        viewModelScope.launch {
            val res = repository.claimDailyReward()
            if (res != null) {
                soundEngine.play(SoundEffect.COIN)
                _statusMessage.value = "Daily Reward Claimed: $res"
            } else {
                _statusMessage.value = "Next daily reward unlocks after 24h cooldown"
            }
        }
    }

    fun triggerLuckySpin(onResult: (LuckySpinSlice) -> Unit) {
        viewModelScope.launch {
            val res = repository.spinLuckyWheel()
            if (res != null) {
                _lastSpinResult.value = res
                onResult(res)
            } else {
                _statusMessage.value = "Free spin available once every 24 hours"
            }
        }
    }

    fun announceSpinSettled(slice: LuckySpinSlice) {
        soundEngine.play(if (slice.gems > 0 || slice.epicSkinId != null) SoundEffect.GEM else SoundEffect.COIN)
        _statusMessage.value = "Lucky Spin Won: ${slice.label}!"
    }

    fun openChest(chestType: ChestType) {
        viewModelScope.launch {
            val res = repository.openChest(chestType)
            if (res != null) {
                soundEngine.play(SoundEffect.GEM)
                _lastChestResult.value = res
            } else {
                _statusMessage.value = "Need a key or ${chestType.gemCost} Gems to open ${chestType.title}"
            }
        }
    }

    fun buyBooster(booster: BoosterType) {
        viewModelScope.launch {
            if (repository.buyBooster(booster)) {
                soundEngine.play(SoundEffect.SHOP)
                _statusMessage.value = "Purchased +1 ${booster.title}!"
            } else {
                _statusMessage.value = "Not enough Coins (${booster.coinPrice} needed)"
            }
        }
    }

    fun upgradeBooster(booster: BoosterType) {
        viewModelScope.launch {
            if (repository.upgradeBooster(booster)) {
                soundEngine.play(SoundEffect.COMBO)
                _statusMessage.value = "Upgraded ${booster.title}!"
            } else {
                _statusMessage.value = "Max level reached or insufficient Coins"
            }
        }
    }

    fun buyOrEquipCannon(cannonId: String) {
        viewModelScope.launch {
            val msg = repository.buyOrEquipCannon(cannonId)
            soundEngine.play(SoundEffect.SHOP)
            _statusMessage.value = msg
        }
    }

    fun buyOrEquipSkin(skinId: String) {
        viewModelScope.launch {
            val msg = repository.buyOrEquipSkin(skinId)
            soundEngine.play(SoundEffect.SHOP)
            _statusMessage.value = msg
        }
    }

    fun claimMission(missionId: String) {
        viewModelScope.launch {
            if (repository.claimMission(missionId)) {
                soundEngine.play(SoundEffect.COIN)
                _statusMessage.value = "Mission reward claimed!"
            }
        }
    }

    fun claimAchievement(achievementId: String) {
        viewModelScope.launch {
            if (repository.claimAchievement(achievementId)) {
                soundEngine.play(SoundEffect.GEM)
                _statusMessage.value = "Achievement reward claimed!"
            }
        }
    }

    fun updateProfileMeta(username: String, avatarIndex: Int) {
        viewModelScope.launch {
            repository.updateProfileMeta(username, avatarIndex)
            soundEngine.play(SoundEffect.CLICK)
            _statusMessage.value = "Profile saved!"
        }
    }

    fun updateSettings(transform: (GameSettingsEntity) -> GameSettingsEntity) {
        viewModelScope.launch {
            repository.updateSettings(transform)
        }
    }
}

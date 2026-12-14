package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEffect
import com.example.audio.SoundEngine
import com.example.data.GameRepository
import com.example.data.InventoryItemEntity
import com.example.engine.BubblePhysicsEngine
import com.example.engine.GameOutcome
import com.example.engine.GameSessionState
import com.example.model.BoosterType
import com.example.model.GameMode
import com.example.model.LevelGenerator
import com.example.model.SeasonalEventDef
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class VictoryRewardSummary(
    val coinsEarned: Int,
    val gemsEarned: Int,
    val stars: Int,
    val score: Int
)

class GameplayViewModel(
    private val repository: GameRepository,
    private val soundEngine: SoundEngine
) : ViewModel() {

    private val _session = MutableStateFlow<GameSessionState?>(null)
    val session: StateFlow<GameSessionState?> = _session.asStateFlow()

    private val _victoryReward = MutableStateFlow<VictoryRewardSummary?>(null)
    val victoryReward: StateFlow<VictoryRewardSummary?> = _victoryReward.asStateFlow()

    private var currentLevel = 1
    private var currentModeOverride: GameMode? = null
    private var currentSeasonalEvent: SeasonalEventDef? = null
    private var settledThisRun = false
    private var lastInventory: Map<String, InventoryItemEntity> = emptyMap()
    private var aimSensitivity: Float = 1.0f

    init {
        viewModelScope.launch {
            repository.inventoryFlow.collect { lastInventory = it }
        }
        viewModelScope.launch {
            repository.settingsFlow.collect { aimSensitivity = it.aimSensitivity }
        }
        // 60 FPS deterministic physics ticker
        viewModelScope.launch {
            var lastNs = System.nanoTime()
            while (isActive) {
                delay(16L)
                val now = System.nanoTime()
                val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0.004f, 0.04f)
                lastNs = now
                val cur = _session.value ?: continue
                if (cur.outcome == GameOutcome.PLAYING) {
                    val upgrades = BoosterType.entries.associateWith { b ->
                        lastInventory["UPGRADE:${b.name}"]?.quantityOrLevel ?: 1
                    }
                    val step = BubblePhysicsEngine.stepFrame(cur, dt, upgrades)
                    _session.value = step.state
                    step.soundEvents.forEach { soundEngine.play(it) }
                    if (step.vibrateMs > 0) soundEngine.vibrate(step.vibrateMs)
                    if (step.state.outcome == GameOutcome.VICTORY && !settledThisRun) {
                        settleVictory(step.state)
                    }
                }
            }
        }
    }

    fun startLevel(levelNumber: Int, modeOverride: GameMode? = null, seasonalEvent: SeasonalEventDef? = null) {
        currentLevel = levelNumber
        currentModeOverride = modeOverride
        currentSeasonalEvent = seasonalEvent
        settledThisRun = false
        _victoryReward.value = null
        val spec = LevelGenerator.generateLevel(levelNumber, modeOverride, seasonalEvent)
        _session.value = BubblePhysicsEngine.createInitialState(spec)
    }

    fun restartLevel() {
        soundEngine.play(SoundEffect.CLICK)
        startLevel(currentLevel, currentModeOverride, currentSeasonalEvent)
    }

    fun pauseGame() {
        val cur = _session.value ?: return
        if (cur.outcome == GameOutcome.PLAYING) {
            _session.value = cur.copy(outcome = GameOutcome.PAUSED, isAiming = false)
        }
    }

    fun resumeGame() {
        soundEngine.play(SoundEffect.CLICK)
        val cur = _session.value ?: return
        if (cur.outcome == GameOutcome.PAUSED) {
            _session.value = cur.copy(outcome = GameOutcome.PLAYING)
        }
    }

    fun onAimDrag(normX: Float, normY: Float) {
        val cur = _session.value ?: return
        if (cur.outcome != GameOutcome.PLAYING || cur.removeModeActive) return
        val angle = BubblePhysicsEngine.computeAimAngle(normX, normY, aimSensitivity)
        _session.value = cur.copy(aimAngleRad = angle, isAiming = true)
    }

    fun onAimRelease() {
        val cur = _session.value ?: return
        if (cur.outcome != GameOutcome.PLAYING || !cur.isAiming) return
        val result = BubblePhysicsEngine.shoot(cur)
        _session.value = result.state
        result.soundEvents.forEach { soundEngine.play(it) }
        if (result.vibrateMs > 0) soundEngine.vibrate(result.vibrateMs)
    }

    fun onBoardTap(normX: Float, normY: Float) {
        val cur = _session.value ?: return
        if (cur.outcome != GameOutcome.PLAYING) return
        if (cur.removeModeActive) {
            val lv = lastInventory["UPGRADE:${BoosterType.BUBBLE_REMOVE.name}"]?.quantityOrLevel ?: 1
            val res = BubblePhysicsEngine.removeBubbleAtPoint(cur, normX, normY, lv)
            _session.value = res.state
            res.soundEvents.forEach { soundEngine.play(it) }
            if (res.vibrateMs > 0) soundEngine.vibrate(res.vibrateMs)
            if (res.state.outcome == GameOutcome.VICTORY && !settledThisRun) {
                settleVictory(res.state)
            }
        }
    }

    fun swapAmmo() {
        val cur = _session.value ?: return
        soundEngine.play(SoundEffect.CLICK)
        _session.value = BubblePhysicsEngine.swapAmmo(cur)
    }

    fun requestBooster(booster: BoosterType, onInsufficient: (String) -> Unit) {
        val cur = _session.value ?: return
        if (cur.outcome != GameOutcome.PLAYING) return
        val qty = lastInventory["BOOSTER:${booster.name}"]?.quantityOrLevel ?: 0
        if (qty <= 0) {
            onInsufficient("No ${booster.title} left — grab more in the Shop!")
            return
        }
        if (booster.isExpensiveConfirm) {
            _session.value = cur.copy(pendingConfirmBooster = booster)
        } else {
            activateBoosterConfirmed(booster)
        }
    }

    fun dismissBoosterConfirm() {
        val cur = _session.value ?: return
        _session.value = cur.copy(pendingConfirmBooster = null)
    }

    fun activateBoosterConfirmed(booster: BoosterType) {
        val cur = _session.value ?: return
        _session.value = cur.copy(pendingConfirmBooster = null)
        viewModelScope.launch {
            if (repository.consumeBooster(booster)) {
                val lv = lastInventory["UPGRADE:${booster.name}"]?.quantityOrLevel ?: 1
                soundEngine.play(SoundEffect.SPECIAL)
                _session.value?.let { latest ->
                    _session.value = BubblePhysicsEngine.applyBooster(latest, booster, lv)
                }
            }
        }
    }

    fun buyExtraMovesOnDefeat(onFailed: () -> Unit) {
        val cur = _session.value ?: return
        if (cur.outcome != GameOutcome.DEFEAT) return
        viewModelScope.launch {
            if (repository.buyExtraMovesInDefeat(150)) {
                soundEngine.play(SoundEffect.SHOP)
                _session.value = cur.copy(
                    shotsRemaining = cur.shotsRemaining + 5,
                    outcome = GameOutcome.PLAYING
                )
            } else {
                onFailed()
            }
        }
    }

    private fun settleVictory(state: GameSessionState) {
        settledThisRun = true
        viewModelScope.launch {
            val (coins, gems) = repository.recordLevelVictory(
                levelNumber = state.levelSpec.levelNumber,
                score = state.score,
                stars = state.starsPreview,
                bubblesPopped = state.bubblesPopped,
                combosCreated = state.combosCreated,
                maxComboInRun = state.maxComboReached,
                bossDefeated = state.levelSpec.boss != null && state.bossHp <= 0,
                elapsedSec = state.elapsedSec.toInt().coerceAtLeast(1),
                bonusCoinsFromGoldBubbles = state.bonusCoinsEarned
            )
            _victoryReward.value = VictoryRewardSummary(
                coinsEarned = coins,
                gemsEarned = gems,
                stars = state.starsPreview,
                score = state.score
            )
        }
    }
}

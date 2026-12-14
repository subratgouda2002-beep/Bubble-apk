package com.example.engine

import androidx.compose.ui.graphics.Color
import com.example.model.BoosterType
import com.example.model.BossInfo
import com.example.model.BubbleColor
import com.example.model.GameMode
import com.example.model.LevelSpec
import com.example.model.ObstacleType
import com.example.model.SpecialBubbleType

data class GridBubble(
    val id: Long,
    val row: Int,
    val col: Int,
    val color: BubbleColor,
    val special: SpecialBubbleType = SpecialBubbleType.NONE,
    val obstacle: ObstacleType = ObstacleType.NONE,
    val hp: Int = 1,
    val hasCritter: Boolean = false,
    val hasKey: Boolean = false,
    val movingDir: Int = 1
)

data class ShotBubble(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val color: BubbleColor,
    val special: SpecialBubbleType = SpecialBubbleType.NONE,
    val pierceLeft: Int = 0
)

data class FallingBubble(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val color: BubbleColor,
    val special: SpecialBubbleType,
    val alpha: Float = 1f
)

data class PopParticle(
    var active: Boolean = false,
    var x: Float = 0f,
    var y: Float = 0f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var radius: Float = 0.01f,
    var color: Color = Color.White,
    var life: Float = 0f,
    var maxLife: Float = 0.45f
)

data class FloatingText(
    val id: Long,
    val x: Float,
    val y: Float,
    val text: String,
    val color: Color,
    val life: Float = 1.0f
)

enum class GameOutcome {
    PLAYING,
    PAUSED,
    VICTORY,
    DEFEAT
}

data class GameSessionState(
    val levelSpec: LevelSpec,
    val grid: List<GridBubble> = emptyList(),
    val activeProjectile: ShotBubble? = null,
    val currentAmmoColor: BubbleColor = BubbleColor.SKY_BLUE,
    val currentAmmoSpecial: SpecialBubbleType = SpecialBubbleType.NONE,
    val nextAmmoColor: BubbleColor = BubbleColor.PINK,
    val nextAmmoSpecial: SpecialBubbleType = SpecialBubbleType.NONE,
    val aimAngleRad: Float = -Math.PI.toFloat() / 2f,
    val isAiming: Boolean = false,
    val aimGuideShotsLeft: Int = 0,
    val shotsRemaining: Int = 25,
    val shotsTaken: Int = 0,
    val timeRemainingSec: Float = 75f,
    val score: Int = 0,
    val starsPreview: Int = 0,
    val comboStreak: Int = 0,
    val maxComboReached: Int = 0,
    val combosCreated: Int = 0,
    val comboBannerText: String? = null,
    val comboBannerTimer: Float = 0f,
    val specialActivationText: String? = null,
    val specialActivationTimer: Float = 0f,
    val bubblesPopped: Int = 0,
    val crittersRescued: Int = 0,
    val bonusCoinsEarned: Int = 0,
    val bossHp: Int = 0,
    val bossMaxHp: Int = 0,
    val bossX: Float = 0.5f,
    val bossDir: Int = 1,
    val bossAttackFlash: Float = 0f,
    val bossHitFlash: Float = 0f,
    val cannonRecoil: Float = 0f,
    val screenShake: Float = 0f,
    val fallingBubbles: List<FallingBubble> = emptyList(),
    val particles: List<PopParticle> = List(120) { PopParticle() },
    val floatingTexts: List<FloatingText> = emptyList(),
    val survivalWave: Int = 1,
    val endlessDescentTimer: Float = 0f,
    val outcome: GameOutcome = GameOutcome.PLAYING,
    val elapsedSec: Float = 0f,
    val removeModeActive: Boolean = false,
    val pendingConfirmBooster: BoosterType? = null
) {
    val ceilingTopOffset: Float
        get() = if (levelSpec.boss != null) 0.16f else 0.03f

    val dangerLineY: Float
        get() = 1.18f
}

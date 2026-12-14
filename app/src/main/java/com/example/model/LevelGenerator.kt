package com.example.model

import kotlin.random.Random

data class GridBubbleSpec(
    val row: Int,
    val col: Int,
    val color: BubbleColor,
    val special: SpecialBubbleType = SpecialBubbleType.NONE,
    val obstacle: ObstacleType = ObstacleType.NONE,
    val hp: Int = 1,
    val hasCritter: Boolean = false,
    val hasKey: Boolean = false
)

data class LevelSpec(
    val levelNumber: Int,
    val world: WorldInfo,
    val mode: GameMode,
    val specialTag: LevelSpecialTag,
    val boss: BossInfo? = null,
    val shotLimit: Int,
    val timeLimitSec: Int? = null,
    val targetCritters: Int = 0,
    val targetScore: Int,
    val twoStarScore: Int,
    val threeStarScore: Int,
    val availableColors: List<BubbleColor>,
    val initialBubbles: List<GridBubbleSpec>,
    val title: String
)

object LevelGenerator {
    const val GRID_COLS = 11

    fun colsForRow(row: Int): Int = if (row % 2 == 0) GRID_COLS else GRID_COLS - 1

    fun generateLevel(
        levelNumber: Int,
        modeOverride: GameMode? = null,
        seasonalEvent: SeasonalEventDef? = null
    ): LevelSpec {
        val clamped = levelNumber.coerceIn(1, 500)
        val world = GameCatalog.worldForLevel(clamped)
        val specialTag = GameCatalog.specialTagForLevel(clamped)
        val boss = if (modeOverride == GameMode.BOSS_BATTLE) {
            GameCatalog.bosses[((clamped - 1) / 50).coerceIn(0, 9)]
        } else {
            GameCatalog.bossForLevel(clamped)
        }

        val mode = modeOverride ?: when {
            boss != null -> GameMode.BOSS_BATTLE
            clamped % 15 == 0 -> GameMode.TIME_ATTACK
            clamped % 9 == 0 -> GameMode.RESCUE
            clamped % 7 == 0 -> GameMode.PUZZLE
            specialTag == LevelSpecialTag.BONUS -> GameMode.CHALLENGE
            else -> GameMode.CLASSIC
        }

        val seed = (clamped * 7919) + (mode.ordinal * 313) + (seasonalEvent?.eventLevelOffset ?: 0)
        val rng = Random(seed)

        val colorCount = when {
            clamped <= 20 -> 3
            clamped <= 80 -> 4
            clamped <= 250 -> 5
            else -> 6
        }
        val colors = BubbleColor.entries.take(colorCount)

        val rowCount = when {
            boss != null -> 5
            clamped <= 15 -> 5
            clamped <= 60 -> 6
            clamped <= 180 -> 7
            else -> 8
        }

        val pattern = clamped % 7
        val specs = mutableListOf<GridBubbleSpec>()
        var lockedCount = 0
        var critterCount = 0

        for (r in 0 until rowCount) {
            val cols = colsForRow(r)
            for (c in 0 until cols) {
                val include = when (pattern) {
                    0 -> true // Full wall
                    1 -> (c + r) % 2 == 0 || r < 3 // Checkerboard lattice
                    2 -> kotlin.math.abs(c - cols / 2) <= (r + 2).coerceAtMost(cols / 2) // Pyramid / Arch
                    3 -> c != cols / 2 || r < 2 // Twin pillars
                    4 -> r < 2 || kotlin.math.abs(c - cols / 2) >= 2 // Gate valley
                    5 -> (c % 3 != 1) || r % 2 == 0 // Columns
                    else -> r < 3 || ((c + r) % 3 != 0) // Wave formation
                }
                if (!include) continue

                val color = colors[(r * 2 + c + rng.nextInt(colorCount)) % colorCount]
                var special = SpecialBubbleType.NONE
                var obstacle = ObstacleType.NONE
                var hp = 1
                var hasCritter = false
                var hasKey = false

                // Introduce obstacles progressively
                val obsRoll = rng.nextFloat()
                when {
                    clamped >= 25 && obsRoll < 0.05f && r in 1 until rowCount - 1 -> {
                        obstacle = ObstacleType.EXPLOSIVE
                    }
                    clamped >= 18 && obsRoll < 0.11f && r in 1 until rowCount - 1 -> {
                        obstacle = ObstacleType.MYSTERY
                    }
                    clamped >= 10 && obsRoll < 0.18f && r > 0 -> {
                        obstacle = if (clamped >= 140 && rng.nextBoolean()) ObstacleType.ICE_2 else ObstacleType.ICE_1
                        hp = obstacle.defaultHp
                    }
                    clamped >= 40 && obsRoll < 0.22f && r == rowCount - 1 -> {
                        obstacle = ObstacleType.MOVING
                    }
                    clamped >= 60 && obsRoll < 0.26f && r in 1..2 && c in 2 until cols - 2 -> {
                        obstacle = ObstacleType.STONE
                        hp = 99
                    }
                    clamped >= 120 && obsRoll < 0.29f && r == 1 && c % 3 == 1 -> {
                        obstacle = ObstacleType.METAL
                        hp = 99
                    }
                    clamped >= 35 && obsRoll < 0.32f && r in 1..2 && lockedCount < 2 -> {
                        obstacle = ObstacleType.LOCKED
                        lockedCount++
                    }
                }

                // Special bubbles scattered naturally by unlock level
                if (obstacle == ObstacleType.NONE) {
                    val unlockedSpecials = SpecialBubbleType.entries.filter {
                        it != SpecialBubbleType.NONE && clamped >= it.unlockLevel
                    }
                    val spChance = when {
                        specialTag == LevelSpecialTag.TREASURE -> 0.22f
                        specialTag == LevelSpecialTag.LEGENDARY -> 0.18f
                        else -> 0.08f
                    }
                    if (unlockedSpecials.isNotEmpty() && rng.nextFloat() < spChance) {
                        special = if (specialTag == LevelSpecialTag.TREASURE && rng.nextFloat() < 0.65f) {
                            SpecialBubbleType.GOLDEN
                        } else {
                            unlockedSpecials[rng.nextInt(unlockedSpecials.size)]
                        }
                    }
                }

                // Rescue critters on Rescue mode
                if (mode == GameMode.RESCUE && r in 0..2 && c % 3 == 1 && critterCount < 4) {
                    hasCritter = true
                    critterCount++
                }

                specs += GridBubbleSpec(
                    row = r,
                    col = c,
                    color = color,
                    special = special,
                    obstacle = obstacle,
                    hp = hp,
                    hasCritter = hasCritter,
                    hasKey = hasKey
                )
            }
        }

        // Guarantee at least 1 Key Bubble if any Locked obstacle exists
        if (lockedCount > 0) {
            val idx = specs.indexOfLast { it.obstacle == ObstacleType.NONE && !it.hasCritter }
            if (idx >= 0) {
                specs[idx] = specs[idx].copy(hasKey = true)
            }
        }

        // Ensure Rescue mode always has at least 2 critters
        if (mode == GameMode.RESCUE && critterCount == 0 && specs.isNotEmpty()) {
            val first = specs.first()
            specs[0] = first.copy(hasCritter = true)
            critterCount = 1
        }

        // Ensure level has clearable bubbles
        val clearableCount = specs.count { it.obstacle != ObstacleType.STONE && it.obstacle != ObstacleType.METAL }
        val baseShots = when (mode) {
            GameMode.PUZZLE -> (clearableCount / 3 + 10).coerceIn(14, 24)
            GameMode.BOSS_BATTLE -> 36 + (boss?.id ?: 1) * 2
            GameMode.ENDLESS, GameMode.SURVIVAL -> 999
            else -> (clearableCount / 2 + 16).coerceIn(22, 46)
        }

        val targetScore = (clearableCount * 90 + (boss?.maxHp ?: 0) * 150).coerceAtLeast(1200)
        val title = when {
            seasonalEvent != null -> seasonalEvent.title
            boss != null -> "Boss: ${boss.name}"
            specialTag != LevelSpecialTag.NORMAL -> "${specialTag.label} #$clamped"
            else -> "${world.name} • Lv $clamped"
        }

        return LevelSpec(
            levelNumber = clamped,
            world = world,
            mode = mode,
            specialTag = specialTag,
            boss = boss,
            shotLimit = baseShots,
            timeLimitSec = if (mode == GameMode.TIME_ATTACK) 75 else null,
            targetCritters = critterCount,
            targetScore = targetScore,
            twoStarScore = (targetScore * 1.35f).toInt(),
            threeStarScore = (targetScore * 1.75f).toInt(),
            availableColors = colors,
            initialBubbles = specs,
            title = title
        )
    }
}

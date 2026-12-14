package com.example.engine

import androidx.compose.ui.graphics.Color
import com.example.audio.SoundEffect
import com.example.model.BoosterType
import com.example.model.BubbleColor
import com.example.model.GameMode
import com.example.model.LevelGenerator
import com.example.model.LevelSpec
import com.example.model.ObstacleType
import com.example.model.SpecialBubbleType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class EngineStepResult(
    val state: GameSessionState,
    val soundEvents: List<SoundEffect> = emptyList(),
    val vibrateMs: Long = 0L
)

object BubblePhysicsEngine {
    const val GRID_COLS = LevelGenerator.GRID_COLS
    const val BUBBLE_DIAMETER = 1.0f / GRID_COLS
    const val BUBBLE_RADIUS = BUBBLE_DIAMETER / 2f
    private val ROW_STEP = BUBBLE_RADIUS * sqrt(3f)
    const val CANNON_X = 0.5f
    const val CANNON_Y = 1.32f
    private const val SHOT_SPEED = 2.45f
    private var nextIdCounter = 1L

    private fun nextId(): Long = nextIdCounter++

    fun centerOf(row: Int, col: Int, topOffset: Float): Pair<Float, Float> {
        val x = if (row % 2 == 0) {
            BUBBLE_RADIUS + col * BUBBLE_DIAMETER
        } else {
            BUBBLE_DIAMETER + col * BUBBLE_DIAMETER
        }
        val y = topOffset + BUBBLE_RADIUS + row * ROW_STEP
        return x to y
    }

    fun createInitialState(spec: LevelSpec): GameSessionState {
        val grid = spec.initialBubbles.map {
            GridBubble(
                id = nextId(),
                row = it.row,
                col = it.col,
                color = it.color,
                special = it.special,
                obstacle = it.obstacle,
                hp = it.hp,
                hasCritter = it.hasCritter,
                hasKey = it.hasKey
            )
        }
        val c1 = pickSmartAmmoColor(grid, spec.availableColors)
        val c2 = pickSmartAmmoColor(grid, spec.availableColors)
        return GameSessionState(
            levelSpec = spec,
            grid = grid,
            currentAmmoColor = c1,
            nextAmmoColor = c2,
            shotsRemaining = spec.shotLimit,
            timeRemainingSec = (spec.timeLimitSec ?: 75).toFloat(),
            bossHp = spec.boss?.maxHp ?: 0,
            bossMaxHp = spec.boss?.maxHp ?: 0
        )
    }

    fun pickSmartAmmoColor(grid: List<GridBubble>, fallback: List<BubbleColor>): BubbleColor {
        val activeColors = grid
            .filter { it.obstacle != ObstacleType.STONE && it.obstacle != ObstacleType.METAL }
            .map { it.color }
            .distinct()
        val pool = if (activeColors.isNotEmpty()) activeColors else fallback
        return pool[Random.nextInt(pool.size)]
    }

    fun computeAimTrajectory(
        state: GameSessionState,
        maxSegments: Int
    ): List<Pair<Float, Float>> {
        val pts = mutableListOf(CANNON_X to CANNON_Y)
        var x = CANNON_X
        var y = CANNON_Y
        var vx = cos(state.aimAngleRad)
        var vy = sin(state.aimAngleRad)
        if (vy > -0.12f) vy = -0.12f

        val topY = state.ceilingTopOffset + BUBBLE_RADIUS
        val step = 0.015f
        var bounces = 0
        val maxSteps = 160
        for (i in 0 until maxSteps) {
            x += vx * step
            y += vy * step
            if (x <= BUBBLE_RADIUS) {
                x = BUBBLE_RADIUS
                pts += x to y
                vx = -vx
                bounces++
                if (bounces > maxSegments) break
            } else if (x >= 1f - BUBBLE_RADIUS) {
                x = 1f - BUBBLE_RADIUS
                pts += x to y
                vx = -vx
                bounces++
                if (bounces > maxSegments) break
            }
            if (y <= topY) {
                pts += x to topY
                break
            }
            val hit = state.grid.any { b ->
                val (bx, by) = centerOf(b.row, b.col, state.ceilingTopOffset)
                hypot(x - bx, y - by) <= BUBBLE_DIAMETER * 0.92f
            }
            if (hit) {
                pts += x to y
                break
            }
            if (i == maxSteps - 1) pts += x to y
        }
        return pts
    }

    fun shoot(state: GameSessionState): EngineStepResult {
        if (state.outcome != GameOutcome.PLAYING || state.activeProjectile != null || state.shotsRemaining <= 0) {
            return EngineStepResult(state)
        }
        val angle = state.aimAngleRad.coerceIn((-PI + 0.16).toFloat(), (-0.16).toFloat())
        val pierce = when (state.currentAmmoSpecial) {
            SpecialBubbleType.LASER -> 4
            SpecialBubbleType.ROCKET -> 12
            SpecialBubbleType.GHOST -> 2
            else -> 0
        }
        val proj = ShotBubble(
            x = CANNON_X,
            y = CANNON_Y,
            vx = cos(angle) * SHOT_SPEED,
            vy = sin(angle) * SHOT_SPEED,
            color = state.currentAmmoColor,
            special = state.currentAmmoSpecial,
            pierceLeft = pierce
        )
        val newGuideShots = (state.aimGuideShotsLeft - 1).coerceAtLeast(0)
        val nextColor = state.nextAmmoColor
        val nextSpecial = state.nextAmmoSpecial
        val upcomingColor = pickSmartAmmoColor(state.grid, state.levelSpec.availableColors)

        val updated = state.copy(
            activeProjectile = proj,
            currentAmmoColor = nextColor,
            currentAmmoSpecial = nextSpecial,
            nextAmmoColor = upcomingColor,
            nextAmmoSpecial = SpecialBubbleType.NONE,
            aimGuideShotsLeft = newGuideShots,
            shotsRemaining = if (state.levelSpec.mode == GameMode.ENDLESS || state.levelSpec.mode == GameMode.SURVIVAL) {
                state.shotsRemaining
            } else {
                state.shotsRemaining - 1
            },
            shotsTaken = state.shotsTaken + 1,
            cannonRecoil = 1f,
            isAiming = false
        )
        return EngineStepResult(updated, listOf(SoundEffect.SHOOT), 15L)
    }

    fun swapAmmo(state: GameSessionState): GameSessionState {
        if (state.outcome != GameOutcome.PLAYING || state.activeProjectile != null) return state
        return state.copy(
            currentAmmoColor = state.nextAmmoColor,
            currentAmmoSpecial = state.nextAmmoSpecial,
            nextAmmoColor = state.currentAmmoColor,
            nextAmmoSpecial = state.currentAmmoSpecial
        )
    }

    fun applyBooster(
        state: GameSessionState,
        booster: BoosterType,
        upgradeLevel: Int
    ): GameSessionState {
        if (state.outcome != GameOutcome.PLAYING) return state
        return when (booster) {
            BoosterType.AIM_GUIDE -> state.copy(aimGuideShotsLeft = 3 + upgradeLevel)
            BoosterType.EXTRA_SHOT -> state.copy(shotsRemaining = state.shotsRemaining + 4 + upgradeLevel)
            BoosterType.COLOUR_SWITCH -> {
                val targetColor = findMostCommonColor(state.grid) ?: state.currentAmmoColor
                state.copy(
                    currentAmmoColor = targetColor,
                    score = state.score + upgradeLevel * 25
                )
            }
            BoosterType.BOMB_SHOT -> state.copy(currentAmmoSpecial = SpecialBubbleType.BOMB)
            BoosterType.RAINBOW_SHOT -> state.copy(currentAmmoSpecial = SpecialBubbleType.RAINBOW)
            BoosterType.FIRE_SHOT -> state.copy(currentAmmoSpecial = SpecialBubbleType.FIRE)
            BoosterType.SHUFFLE -> {
                val palette = state.grid
                    .filter { it.obstacle == ObstacleType.NONE }
                    .map { it.color }
                    .shuffled()
                var idx = 0
                val newGrid = state.grid.map { b ->
                    if (b.obstacle == ObstacleType.NONE && idx < palette.size) {
                        b.copy(color = palette[idx++])
                    } else b
                }
                state.copy(
                    grid = newGrid,
                    specialActivationText = "BOARD SHUFFLED!",
                    specialActivationTimer = 1.4f
                )
            }
            BoosterType.BUBBLE_REMOVE -> state.copy(
                removeModeActive = true,
                specialActivationText = "TAP A BUBBLE TO ZAP!",
                specialActivationTimer = 2.0f
            )
        }
    }

    fun removeBubbleAtPoint(
        state: GameSessionState,
        normX: Float,
        normY: Float,
        upgradeLevel: Int
    ): EngineStepResult {
        if (!state.removeModeActive) return EngineStepResult(state)
        val target = state.grid.minByOrNull { b ->
            val (bx, by) = centerOf(b.row, b.col, state.ceilingTopOffset)
            hypot(bx - normX, by - normY)
        } ?: return EngineStepResult(state.copy(removeModeActive = false))

        val (tx, ty) = centerOf(target.row, target.col, state.ceilingTopOffset)
        if (hypot(tx - normX, ty - normY) > BUBBLE_DIAMETER * 2.2f) {
            return EngineStepResult(state)
        }

        val radius = (1.1f + upgradeLevel * 0.3f) * BUBBLE_DIAMETER
        val toRemove = state.grid.filter { b ->
            val (bx, by) = centerOf(b.row, b.col, state.ceilingTopOffset)
            hypot(bx - tx, by - ty) <= radius
        }.map { it.id }.toSet()

        val particles = state.particles.map { it.copy() }.toMutableList()
        state.grid.filter { it.id in toRemove }.forEach { b ->
            val (bx, by) = centerOf(b.row, b.col, state.ceilingTopOffset)
            spawnParticles(particles, bx, by, b.color.primaryColor, 8)
        }
        val remaining = state.grid.filterNot { it.id in toRemove }
        val (anchored, fallen) = splitUnsupported(remaining, state.ceilingTopOffset)
        val extraScore = (toRemove.size + fallen.size) * 100
        val newState = checkWinLose(
            state.copy(
                grid = anchored,
                fallingBubbles = state.fallingBubbles + fallen,
                particles = particles,
                score = state.score + extraScore,
                bubblesPopped = state.bubblesPopped + toRemove.size + fallen.size,
                removeModeActive = false,
                specialActivationText = "ZAP x${toRemove.size}!",
                specialActivationTimer = 1.2f
            )
        )
        return EngineStepResult(newState, listOf(SoundEffect.SPECIAL), 30L)
    }

    private fun findMostCommonColor(grid: List<GridBubble>): BubbleColor? =
        grid.filter { it.obstacle == ObstacleType.NONE }
            .groupingBy { it.color }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key

    fun stepFrame(
        state: GameSessionState,
        dtSec: Float,
        boosterUpgrades: Map<BoosterType, Int>
    ): EngineStepResult {
        if (state.outcome != GameOutcome.PLAYING) return EngineStepResult(state)
        val dt = dtSec.coerceIn(0.001f, 0.05f)
        val sounds = mutableListOf<SoundEffect>()
        var vibrateMs = 0L

        var current = state.copy(
            elapsedSec = state.elapsedSec + dt,
            cannonRecoil = (state.cannonRecoil - dt * 5.5f).coerceAtLeast(0f),
            screenShake = (state.screenShake - dt * 4.0f).coerceAtLeast(0f),
            bossHitFlash = (state.bossHitFlash - dt * 3.0f).coerceAtLeast(0f),
            bossAttackFlash = (state.bossAttackFlash - dt * 2.0f).coerceAtLeast(0f),
            comboBannerTimer = (state.comboBannerTimer - dt).coerceAtLeast(0f),
            specialActivationTimer = (state.specialActivationTimer - dt).coerceAtLeast(0f)
        )

        if (current.comboBannerTimer <= 0f && current.comboBannerText != null) {
            current = current.copy(comboBannerText = null)
        }
        if (current.specialActivationTimer <= 0f && current.specialActivationText != null) {
            current = current.copy(specialActivationText = null)
        }

        // Time Attack countdown
        if (current.levelSpec.mode == GameMode.TIME_ATTACK) {
            val left = (current.timeRemainingSec - dt).coerceAtLeast(0f)
            current = current.copy(timeRemainingSec = left)
            if (left <= 0f) {
                return EngineStepResult(current.copy(outcome = GameOutcome.DEFEAT), listOf(SoundEffect.DEFEAT))
            }
        }

        // Boss patrol movement
        if (current.levelSpec.boss != null && current.bossHp > 0) {
            var bx = current.bossX + current.bossDir * dt * 0.16f
            var bdir = current.bossDir
            if (bx > 0.78f) { bx = 0.78f; bdir = -1 }
            if (bx < 0.22f) { bx = 0.22f; bdir = 1 }
            current = current.copy(bossX = bx, bossDir = bdir)
        }

        // Endless / Survival gradual descent
        if (current.levelSpec.mode == GameMode.ENDLESS || current.levelSpec.mode == GameMode.SURVIVAL) {
            val period = if (current.levelSpec.mode == GameMode.SURVIVAL) 13f else 17f
            val newTimer = current.endlessDescentTimer + dt
            if (newTimer >= period) {
                current = pushRowDown(current, current.survivalWave + 1).copy(
                    endlessDescentTimer = 0f,
                    survivalWave = current.survivalWave + 1
                )
            } else {
                current = current.copy(endlessDescentTimer = newTimer)
            }
        }

        // Update falling bubbles
        if (current.fallingBubbles.isNotEmpty()) {
            val nextFall = current.fallingBubbles.mapNotNull { fb ->
                val ny = fb.y + fb.vy * dt
                val nvy = fb.vy + 2.8f * dt
                val nx = fb.x + fb.vx * dt
                val na = fb.alpha - dt * 0.9f
                if (ny > 1.48f || na <= 0f) null
                else fb.copy(x = nx, y = ny, vy = nvy, alpha = na)
            }
            current = current.copy(fallingBubbles = nextFall)
        }

        // Update floating score texts
        if (current.floatingTexts.isNotEmpty()) {
            val nextTexts = current.floatingTexts.mapNotNull { ft ->
                val nl = ft.life - dt * 1.15f
                if (nl <= 0f) null else ft.copy(y = ft.y - dt * 0.12f, life = nl)
            }
            current = current.copy(floatingTexts = nextTexts)
        }

        // Update particles
        val particles = current.particles.map { p ->
            if (!p.active) p
            else {
                val nl = p.life - dt
                if (nl <= 0f) p.copy(active = false)
                else p.copy(
                    x = p.x + p.vx * dt,
                    y = p.y + p.vy * dt,
                    vy = p.vy + 0.9f * dt,
                    life = nl
                )
            }
        }
        current = current.copy(particles = particles)

        // Sub-step active projectile
        val proj = current.activeProjectile
        if (proj != null) {
            val stepResult = stepProjectile(current, proj, dt, boosterUpgrades)
            current = stepResult.state
            sounds += stepResult.soundEvents
            if (stepResult.vibrateMs > vibrateMs) vibrateMs = stepResult.vibrateMs
        }

        return EngineStepResult(current, sounds, vibrateMs)
    }

    private fun stepProjectile(
        state: GameSessionState,
        initialProj: ShotBubble,
        dt: Float,
        boosterUpgrades: Map<BoosterType, Int>
    ): EngineStepResult {
        var proj = initialProj
        var current = state
        val subSteps = 4
        val subDt = dt / subSteps
        val topY = current.ceilingTopOffset + BUBBLE_RADIUS
        val sounds = mutableListOf<SoundEffect>()
        var vibrateMs = 0L

        for (s in 0 until subSteps) {
            var nx = proj.x + proj.vx * subDt
            var ny = proj.y + proj.vy * subDt
            var nvx = proj.vx
            if (nx <= BUBBLE_RADIUS) {
                nx = BUBBLE_RADIUS
                nvx = abs(nvx)
            } else if (nx >= 1f - BUBBLE_RADIUS) {
                nx = 1f - BUBBLE_RADIUS
                nvx = -abs(nvx)
            }
            proj = proj.copy(x = nx, y = ny, vx = nvx)

            // Check Boss direct hit at top
            if (current.levelSpec.boss != null && current.bossHp > 0) {
                val bossY = 0.085f
                if (hypot(proj.x - current.bossX, proj.y - bossY) <= 0.11f) {
                    val dmg = if (proj.special != SpecialBubbleType.NONE) 3 else 1
                    val nextHp = (current.bossHp - dmg).coerceAtLeast(0)
                    val mParticles = current.particles.toMutableList()
                    spawnParticles(mParticles, proj.x, proj.y, current.levelSpec.boss!!.secondaryColor, 18)
                    val texts = (current.floatingTexts + FloatingText(nextId(), proj.x, proj.y, "-$dmg BOSS HP!", Color(0xFFFFC72C))).takeLast(14)
                    current = current.copy(
                        activeProjectile = null,
                        bossHp = nextHp,
                        bossHitFlash = 1f,
                        screenShake = 0.7f,
                        score = current.score + 250 * dmg,
                        particles = mParticles,
                        floatingTexts = texts
                    )
                    sounds += SoundEffect.BOSS_HIT
                    vibrateMs = 45L
                    return EngineStepResult(checkWinLose(current), sounds, vibrateMs)
                }
            }

            // Check bubble collision
            val hitBubble = current.grid.firstOrNull { b ->
                val (bx, by) = centerOf(b.row, b.col, current.ceilingTopOffset)
                hypot(proj.x - bx, proj.y - by) <= BUBBLE_DIAMETER * 0.90f
            }

            if (hitBubble != null) {
                // Handle piercing (Rocket / Laser / Ghost)
                if (proj.pierceLeft > 0) {
                    if (proj.special == SpecialBubbleType.GHOST &&
                        (hitBubble.obstacle == ObstacleType.STONE || hitBubble.obstacle == ObstacleType.METAL)
                    ) {
                        // Ghost passes right through Stone/Metal obstacles!
                        continue
                    }
                    if (proj.special == SpecialBubbleType.LASER || proj.special == SpecialBubbleType.ROCKET) {
                        val mParticles = current.particles.toMutableList()
                        val (bx, by) = centerOf(hitBubble.row, hitBubble.col, current.ceilingTopOffset)
                        spawnParticles(mParticles, bx, by, hitBubble.color.primaryColor, 10)
                        current = current.copy(
                            grid = current.grid.filterNot { it.id == hitBubble.id },
                            particles = mParticles,
                            score = current.score + 120,
                            bubblesPopped = current.bubblesPopped + 1
                        )
                        proj = proj.copy(pierceLeft = proj.pierceLeft - 1)
                        sounds += SoundEffect.POP
                        if (proj.pierceLeft <= 0) {
                            return resolveImpact(current, proj, hitBubble, boosterUpgrades)
                        }
                        continue
                    }
                }
                return resolveImpact(current, proj, hitBubble, boosterUpgrades)
            }

            // Check ceiling hit
            if (proj.y <= topY) {
                proj = proj.copy(y = topY)
                return resolveImpact(current, proj, null, boosterUpgrades)
            }
        }

        return EngineStepResult(current.copy(activeProjectile = proj), sounds, vibrateMs)
    }

    private fun resolveImpact(
        state: GameSessionState,
        proj: ShotBubble,
        hitBubble: GridBubble?,
        boosterUpgrades: Map<BoosterType, Int>
    ): EngineStepResult {
        val sounds = mutableListOf<SoundEffect>()
        var vibrateMs = 20L
        val mGrid = state.grid.toMutableList()
        val mParticles = state.particles.toMutableList()
        val mTexts = state.floatingTexts.toMutableList()

        // Find nearest unoccupied hex cell to snap projectile
        val (snapRow, snapCol) = findNearestEmptyCell(proj.x, proj.y, mGrid, state.ceilingTopOffset)
        val placed = GridBubble(
            id = nextId(),
            row = snapRow,
            col = snapCol,
            color = proj.color,
            special = proj.special
        )
        mGrid += placed
        val (px, py) = centerOf(snapRow, snapCol, state.ceilingTopOffset)

        val toPopIds = mutableSetOf<Long>()
        val unlockedIds = mutableSetOf<Long>()
        var specialBanner: String? = null
        var bonusCoins = 0
        var bossBonusDmg = 0

        // Activate special bubble if projectile OR hitBubble is special!
        val triggeredSpecial = when {
            proj.special != SpecialBubbleType.NONE -> proj.special
            hitBubble != null && hitBubble.special != SpecialBubbleType.NONE -> hitBubble.special
            else -> SpecialBubbleType.NONE
        }

        val effectiveSpecial = if (triggeredSpecial == SpecialBubbleType.MAGIC) {
            listOf(
                SpecialBubbleType.FIRE,
                SpecialBubbleType.LIGHTNING,
                SpecialBubbleType.BOMB,
                SpecialBubbleType.STAR,
                SpecialBubbleType.GOLDEN
            )[Random.nextInt(5)]
        } else triggeredSpecial

        if (effectiveSpecial != SpecialBubbleType.NONE) {
            specialBanner = "${effectiveSpecial.title.uppercase()}!"
            sounds += SoundEffect.SPECIAL
            vibrateMs = 45L
            val bombLv = boosterUpgrades[BoosterType.BOMB_SHOT] ?: 1
            val fireLv = boosterUpgrades[BoosterType.FIRE_SHOT] ?: 1
            when (effectiveSpecial) {
                SpecialBubbleType.FIRE -> {
                    val r = (1.6f + fireLv * 0.45f) * BUBBLE_DIAMETER
                    mGrid.filter { dist(it, px, py, state.ceilingTopOffset) <= r }.forEach { toPopIds += it.id }
                    bossBonusDmg += 2
                }
                SpecialBubbleType.BOMB -> {
                    val r = (1.25f + bombLv * 0.45f) * BUBBLE_DIAMETER
                    mGrid.filter { dist(it, px, py, state.ceilingTopOffset) <= r }.forEach { toPopIds += it.id }
                    bossBonusDmg += 2
                }
                SpecialBubbleType.MEGA -> {
                    val r = 3.5f * BUBBLE_DIAMETER
                    mGrid.filter { dist(it, px, py, state.ceilingTopOffset) <= r }.forEach { toPopIds += it.id }
                    bossBonusDmg += 3
                }
                SpecialBubbleType.LIGHTNING -> {
                    mGrid.filter { it.row == snapRow || (hitBubble != null && it.row == hitBubble.row) }
                        .forEach { toPopIds += it.id }
                    bossBonusDmg += 2
                }
                SpecialBubbleType.THUNDER -> {
                    val targetRow = hitBubble?.row ?: snapRow
                    mGrid.filter { abs(it.row - targetRow) <= 1 && abs(it.col - snapCol) <= 3 }
                        .forEach { toPopIds += it.id }
                    bossBonusDmg += 2
                }
                SpecialBubbleType.ICE_BLAST -> {
                    val r = 2.4f * BUBBLE_DIAMETER
                    mGrid.filter { dist(it, px, py, state.ceilingTopOffset) <= r }.forEach { toPopIds += it.id }
                }
                SpecialBubbleType.STAR -> {
                    val matchColor = hitBubble?.color ?: proj.color
                    mGrid.filter {
                        it.id == placed.id || (it.color == matchColor && dist(it, px, py, state.ceilingTopOffset) <= 4.0f * BUBBLE_DIAMETER)
                    }.forEach { toPopIds += it.id }
                }
                SpecialBubbleType.BLACK_HOLE -> {
                    val r = 2.9f * BUBBLE_DIAMETER
                    mGrid.filter { dist(it, px, py, state.ceilingTopOffset) <= r }.forEach { toPopIds += it.id }
                    bossBonusDmg += 2
                }
                SpecialBubbleType.POISON -> {
                    val r = 2.0f * BUBBLE_DIAMETER
                    mGrid.filter { dist(it, px, py, state.ceilingTopOffset) <= r }.forEach { toPopIds += it.id }
                }
                SpecialBubbleType.GOLDEN -> {
                    bonusCoins += 25
                    toPopIds += placed.id
                    hitBubble?.let { toPopIds += it.id }
                    mTexts += FloatingText(nextId(), px, py, "+25 COINS!", Color(0xFFFFB800))
                }
                SpecialBubbleType.RAINBOW -> {
                    val neighbors = neighborsOf(placed, mGrid)
                    val bestColor = neighbors
                        .filter { it.obstacle != ObstacleType.STONE && it.obstacle != ObstacleType.METAL }
                        .groupingBy { it.color }
                        .eachCount()
                        .maxByOrNull { it.value }
                        ?.key
                    if (bestColor != null) {
                        val cluster = findConnectedColorCluster(placed.copy(color = bestColor), mGrid)
                        toPopIds += cluster.map { it.id }
                    }
                    toPopIds += placed.id
                }
                SpecialBubbleType.LASER, SpecialBubbleType.ROCKET, SpecialBubbleType.GHOST -> {
                    toPopIds += placed.id
                    hitBubble?.let { toPopIds += it.id }
                }
                else -> {}
            }
        }

        // Standard Match-3+ BFS check (when not purely cleared by special)
        if (effectiveSpecial == SpecialBubbleType.NONE || effectiveSpecial == SpecialBubbleType.GOLDEN || effectiveSpecial == SpecialBubbleType.GHOST) {
            val cluster = findConnectedColorCluster(placed, mGrid)
            if (cluster.size >= 3) {
                toPopIds += cluster.map { it.id }
            }
        }

        // Chain reactions: Explosive bubbles, Mystery bubbles, Key bubbles, and Ice armor damage
        if (toPopIds.isNotEmpty()) {
            val queue = ArrayDeque(toPopIds)
            val visitedChain = toPopIds.toMutableSet()
            while (queue.isNotEmpty()) {
                val id = queue.removeFirst()
                val b = mGrid.firstOrNull { it.id == id } ?: continue
                val (bx, by) = centerOf(b.row, b.col, state.ceilingTopOffset)

                if (b.special == SpecialBubbleType.GOLDEN && effectiveSpecial != SpecialBubbleType.GOLDEN) {
                    bonusCoins += 20
                    mTexts += FloatingText(nextId(), bx, by, "+20 COINS!", Color(0xFFFFB800))
                }
                if (b.hasKey) {
                    mGrid.filter { it.obstacle == ObstacleType.LOCKED }.forEach { unlockedIds += it.id }
                    mTexts += FloatingText(nextId(), bx, by, "KEY UNLOCKED!", Color(0xFF14B8A6))
                }
                if (b.obstacle == ObstacleType.MYSTERY) {
                    bonusCoins += 15
                    mTexts += FloatingText(nextId(), bx, by, "MYSTERY +15!", Color(0xFFD946EF))
                }
                if (b.obstacle == ObstacleType.EXPLOSIVE) {
                    mGrid.filter { dist(it, bx, by, state.ceilingTopOffset) <= 2.2f * BUBBLE_DIAMETER }
                        .forEach { nb ->
                            if (visitedChain.add(nb.id)) {
                                toPopIds += nb.id
                                queue.addLast(nb.id)
                            }
                        }
                }
            }
        }

        // Damage Ice / Locked neighbors of popped bubbles; Stone/Metal stay unless hit by Bomb/Fire/Mega/Lightning/BlackHole
        val allowBreakHardObstacles = effectiveSpecial in setOf(
            SpecialBubbleType.BOMB, SpecialBubbleType.FIRE, SpecialBubbleType.MEGA,
            SpecialBubbleType.LIGHTNING, SpecialBubbleType.THUNDER, SpecialBubbleType.BLACK_HOLE
        )

        val survivingGrid = mutableListOf<GridBubble>()
        var poppedNow = 0
        var crittersNow = 0

        for (b in mGrid) {
            if (b.id in unlockedIds) {
                survivingGrid += b.copy(obstacle = ObstacleType.NONE)
                continue
            }
            if (b.id in toPopIds) {
                if ((b.obstacle == ObstacleType.STONE || b.obstacle == ObstacleType.METAL) && !allowBreakHardObstacles && b.id != placed.id) {
                    survivingGrid += b
                    continue
                }
                if (b.obstacle == ObstacleType.ICE_2 && b.hp > 1 && !allowBreakHardObstacles) {
                    survivingGrid += b.copy(obstacle = ObstacleType.ICE_1, hp = 1)
                    continue
                }
                val (bx, by) = centerOf(b.row, b.col, state.ceilingTopOffset)
                spawnParticles(mParticles, bx, by, b.color.primaryColor, 9)
                poppedNow++
                if (b.hasCritter) crittersNow++
            } else {
                // Shift Moving bubbles laterally every shot
                if (b.obstacle == ObstacleType.MOVING) {
                    val maxCol = LevelGenerator.colsForRow(b.row) - 1
                    var nc = b.col + b.movingDir
                    var nd = b.movingDir
                    if (nc < 0 || nc > maxCol || mGrid.any { it.row == b.row && it.col == nc && it.id !in toPopIds }) {
                        nd = -nd
                        nc = b.col
                    }
                    survivingGrid += b.copy(col = nc, movingDir = nd)
                } else {
                    survivingGrid += b
                }
            }
        }

        // Drop unsupported hanging bubbles!
        val (anchored, fallen) = splitUnsupported(survivingGrid, state.ceilingTopOffset)
        val fallenCount = fallen.size
        crittersNow += fallen.count { b ->
            // Any critter in dropped group counted via survivingGrid diff below
            false
        }
        val origCritters = state.grid.count { it.hasCritter }
        val leftCritters = anchored.count { it.hasCritter }
        val totalCrittersFreed = (origCritters - leftCritters).coerceAtLeast(crittersNow)

        // Combo & Score calculation
        val didPop = poppedNow > 0 || fallenCount > 0
        val newCombo = if (didPop) state.comboStreak + 1 else 0
        val multiplier = 1f + (newCombo - 1).coerceAtLeast(0) * 0.25f
        val basePoints = poppedNow * 80 + fallenCount * 150 + totalCrittersFreed * 300
        val earnedScore = (basePoints * multiplier).toInt()

        if (didPop) {
            sounds += if (newCombo >= 2) SoundEffect.COMBO else SoundEffect.POP
            if (earnedScore > 0) {
                mTexts += FloatingText(nextId(), px, py, "+$earnedScore", Color.White)
            }
        }

        val comboText = when {
            newCombo >= 10 -> "LEGENDARY POP! x$newCombo"
            newCombo >= 5 -> "MEGA POP! x$newCombo"
            newCombo >= 3 -> "SUPER POP! x$newCombo"
            newCombo == 2 -> "DOUBLE POP!"
            else -> null
        }

        // Boss counter-attack & indirect damage from top-row pops
        var nextBossHp = state.bossHp
        var bossAttackFlash = state.bossAttackFlash
        var finalGrid = anchored
        if (state.levelSpec.boss != null && nextBossHp > 0) {
            val indirectDmg = (poppedNow + fallenCount) / 5 + bossBonusDmg
            nextBossHp = (nextBossHp - indirectDmg).coerceAtLeast(0)
            if (nextBossHp > 0 && state.shotsTaken % 4 == 0) {
                // Boss attack: drops 2 obstacle bubbles at row 1/2
                bossAttackFlash = 1f
                val extraColors = state.levelSpec.availableColors
                val c1 = Random.nextInt(GRID_COLS - 1)
                if (finalGrid.none { it.row == 0 && it.col == c1 }) {
                    finalGrid = finalGrid + GridBubble(
                        id = nextId(),
                        row = 0,
                        col = c1,
                        color = extraColors[Random.nextInt(extraColors.size)],
                        obstacle = ObstacleType.ICE_1
                    )
                }
                specialBanner = "${state.levelSpec.boss!!.name.uppercase()}: ${state.levelSpec.boss!!.attackName}!"
            }
        }

        var nextState = state.copy(
            grid = finalGrid,
            activeProjectile = null,
            fallingBubbles = state.fallingBubbles + fallen,
            particles = mParticles,
            floatingTexts = mTexts.takeLast(14),
            score = state.score + earnedScore,
            comboStreak = newCombo,
            maxComboReached = maxOf(state.maxComboReached, newCombo),
            combosCreated = state.combosCreated + if (newCombo == 2) 1 else 0,
            comboBannerText = comboText ?: state.comboBannerText,
            comboBannerTimer = if (comboText != null) 1.3f else state.comboBannerTimer,
            specialActivationText = specialBanner ?: state.specialActivationText,
            specialActivationTimer = if (specialBanner != null) 1.5f else state.specialActivationTimer,
            bubblesPopped = state.bubblesPopped + poppedNow + fallenCount,
            crittersRescued = state.crittersRescued + totalCrittersFreed,
            bonusCoinsEarned = state.bonusCoinsEarned + bonusCoins,
            bossHp = nextBossHp,
            bossAttackFlash = bossAttackFlash,
            screenShake = if (effectiveSpecial != SpecialBubbleType.NONE || fallenCount >= 4) 0.6f else state.screenShake
        )

        nextState = checkWinLose(nextState)
        if (nextState.outcome == GameOutcome.VICTORY) sounds += SoundEffect.VICTORY
        if (nextState.outcome == GameOutcome.DEFEAT) sounds += SoundEffect.DEFEAT

        return EngineStepResult(nextState, sounds, vibrateMs)
    }

    private fun checkWinLose(state: GameSessionState): GameSessionState {
        if (state.outcome != GameOutcome.PLAYING) return state
        val spec = state.levelSpec
        val clearableLeft = state.grid.count {
            it.obstacle != ObstacleType.STONE && it.obstacle != ObstacleType.METAL
        }
        val crittersLeft = state.grid.count { it.hasCritter }

        val won = when (spec.mode) {
            GameMode.BOSS_BATTLE -> state.bossHp <= 0
            GameMode.RESCUE -> crittersLeft == 0 || clearableLeft == 0
            GameMode.ENDLESS, GameMode.SURVIVAL -> false
            else -> clearableLeft == 0
        }

        if (won) {
            val remainingBonus = if (spec.mode != GameMode.ENDLESS && spec.mode != GameMode.SURVIVAL) {
                state.shotsRemaining * 150
            } else 0
            val totalScore = state.score + remainingBonus
            val stars = when {
                totalScore >= spec.threeStarScore -> 3
                totalScore >= spec.twoStarScore -> 2
                else -> 1
            }
            return state.copy(
                score = totalScore,
                starsPreview = stars,
                outcome = GameOutcome.VICTORY
            )
        }

        // Check danger line breach
        val breached = state.grid.any { b ->
            val (_, by) = centerOf(b.row, b.col, state.ceilingTopOffset)
            by + BUBBLE_RADIUS >= state.dangerLineY
        }
        if (breached) {
            return state.copy(outcome = GameOutcome.DEFEAT)
        }

        // Check out of shots
        if (spec.mode != GameMode.ENDLESS && spec.mode != GameMode.SURVIVAL && state.shotsRemaining <= 0) {
            return state.copy(outcome = GameOutcome.DEFEAT)
        }

        return state
    }

    private fun pushRowDown(state: GameSessionState, wave: Int): GameSessionState {
        val shifted = state.grid.map { it.copy(row = it.row + 1) }
        val colors = state.levelSpec.availableColors
        val newTop = (0 until GRID_COLS).map { col ->
            GridBubble(
                id = nextId(),
                row = 0,
                col = col,
                color = colors[(col + wave + Random.nextInt(colors.size)) % colors.size]
            )
        }
        return checkWinLose(
            state.copy(
                grid = newTop + shifted,
                specialActivationText = "WAVE $wave!",
                specialActivationTimer = 1.4f
            )
        )
    }

    private fun dist(b: GridBubble, x: Float, y: Float, topOffset: Float): Float {
        val (bx, by) = centerOf(b.row, b.col, topOffset)
        return hypot(bx - x, by - y)
    }

    private fun findNearestEmptyCell(
        x: Float,
        y: Float,
        grid: List<GridBubble>,
        topOffset: Float
    ): Pair<Int, Int> {
        val occupied = grid.map { it.row to it.col }.toSet()
        var bestRow = 0
        var bestCol = 0
        var bestDist = Float.MAX_VALUE
        for (r in 0..16) {
            val cols = LevelGenerator.colsForRow(r)
            for (c in 0 until cols) {
                if ((r to c) in occupied) continue
                val (cx, cy) = centerOf(r, c, topOffset)
                val d = hypot(cx - x, cy - y)
                if (d < bestDist) {
                    bestDist = d
                    bestRow = r
                    bestCol = c
                }
            }
        }
        return bestRow to bestCol
    }

    private fun neighborsOf(target: GridBubble, grid: List<GridBubble>): List<GridBubble> {
        val offsets = if (target.row % 2 == 0) {
            listOf(-1 to -1, -1 to 0, 0 to -1, 0 to 1, 1 to -1, 1 to 0)
        } else {
            listOf(-1 to 0, -1 to 1, 0 to -1, 0 to 1, 1 to 0, 1 to 1)
        }
        val map = grid.associateBy { it.row to it.col }
        return offsets.mapNotNull { (dr, dc) -> map[(target.row + dr) to (target.col + dc)] }
    }

    fun findConnectedColorCluster(start: GridBubble, grid: List<GridBubble>): List<GridBubble> {
        if (start.obstacle == ObstacleType.STONE || start.obstacle == ObstacleType.METAL) return emptyList()
        val result = mutableListOf<GridBubble>()
        val visited = mutableSetOf<Long>()
        val queue = ArrayDeque<GridBubble>()
        queue.addLast(start)
        visited += start.id
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            result += cur
            for (nb in neighborsOf(cur, grid)) {
                if (nb.id !in visited &&
                    nb.obstacle != ObstacleType.STONE &&
                    nb.obstacle != ObstacleType.METAL &&
                    (nb.color == start.color || nb.special == SpecialBubbleType.RAINBOW)
                ) {
                    visited += nb.id
                    queue.addLast(nb)
                }
            }
        }
        return result
    }

    fun splitUnsupported(
        grid: List<GridBubble>,
        topOffset: Float
    ): Pair<List<GridBubble>, List<FallingBubble>> {
        val connected = mutableSetOf<Long>()
        val queue = ArrayDeque<GridBubble>()
        for (b in grid) {
            if (b.row == 0) {
                connected += b.id
                queue.addLast(b)
            }
        }
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            for (nb in neighborsOf(cur, grid)) {
                if (nb.id !in connected) {
                    connected += nb.id
                    queue.addLast(nb)
                }
            }
        }
        val anchored = mutableListOf<GridBubble>()
        val fallen = mutableListOf<FallingBubble>()
        for (b in grid) {
            if (b.id in connected) {
                anchored += b
            } else {
                val (bx, by) = centerOf(b.row, b.col, topOffset)
                fallen += FallingBubble(
                    x = bx,
                    y = by,
                    vx = (Random.nextFloat() - 0.5f) * 0.45f,
                    vy = -0.15f,
                    color = b.color,
                    special = b.special
                )
            }
        }
        return anchored to fallen
    }

    private fun spawnParticles(
        pool: MutableList<PopParticle>,
        x: Float,
        y: Float,
        color: Color,
        count: Int
    ) {
        var spawned = 0
        for (i in pool.indices) {
            if (!pool[i].active) {
                val ang = Random.nextFloat() * 2f * PI.toFloat()
                val spd = 0.25f + Random.nextFloat() * 0.55f
                pool[i] = PopParticle(
                    active = true,
                    x = x,
                    y = y,
                    vx = cos(ang) * spd,
                    vy = sin(ang) * spd - 0.12f,
                    radius = 0.008f + Random.nextFloat() * 0.012f,
                    color = color,
                    life = 0.35f + Random.nextFloat() * 0.2f
                )
                spawned++
                if (spawned >= count) break
            }
        }
    }

    fun computeAimAngle(touchX: Float, touchY: Float, sensitivity: Float): Float {
        val dx = (touchX - CANNON_X) * sensitivity
        val dy = (touchY - CANNON_Y)
        val raw = atan2(dy, dx)
        return raw.coerceIn((-PI + 0.16).toFloat(), (-0.16).toFloat())
    }
}

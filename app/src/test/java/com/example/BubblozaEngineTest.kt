package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.BubblozaDatabase
import com.example.data.GameRepository
import com.example.engine.BubblePhysicsEngine
import com.example.engine.GameOutcome
import com.example.engine.GridBubble
import com.example.model.BoosterType
import com.example.model.BubbleColor
import com.example.model.GameCatalog
import com.example.model.LevelGenerator
import com.example.model.LevelSpecialTag
import com.example.model.ObstacleType
import com.example.model.SpecialBubbleType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BubblozaEngineTest {
    private lateinit var db: BubblozaDatabase
    private lateinit var repo: GameRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, BubblozaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = GameRepository(db.dao())
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun `all 500 levels generate cleanly across 10 worlds with special tags and bosses`() {
        assertEquals(10, GameCatalog.worlds.size)
        assertEquals(10, GameCatalog.bosses.size)
        for (lvl in 1..500) {
            val spec = LevelGenerator.generateLevel(lvl)
            assertTrue("Level $lvl must have initial bubbles", spec.initialBubbles.isNotEmpty())
            assertTrue("Level $lvl must have positive shot limit", spec.shotLimit > 0)
            if (lvl % 50 == 0) {
                assertNotNull("Level $lvl must have a boss", spec.boss)
            }
            if (lvl % 100 == 0) {
                assertEquals(LevelSpecialTag.LEGENDARY, spec.specialTag)
            } else if (lvl % 25 == 0 && lvl % 50 != 0) {
                assertEquals(LevelSpecialTag.TREASURE, spec.specialTag)
            }
        }
    }

    @Test
    fun `match 3 cluster pops bubbles and drops unsupported hanging bubbles`() {
        val grid = listOf(
            GridBubble(1L, 0, 0, BubbleColor.SKY_BLUE),
            GridBubble(2L, 0, 1, BubbleColor.SKY_BLUE),
            GridBubble(3L, 1, 0, BubbleColor.PINK) // hanging only from (0,0)/(0,1)
        )
        val cluster = BubblePhysicsEngine.findConnectedColorCluster(grid[0], grid)
        assertEquals(2, cluster.size)

        // Removing the top two leaves row 1 bubble unsupported
        val remaining = listOf(grid[2])
        val (anchored, fallen) = BubblePhysicsEngine.splitUnsupported(remaining, 0.03f)
        assertTrue(anchored.isEmpty())
        assertEquals(1, fallen.size)
    }

    @Test
    fun `shooting projectile advances and collides accurately`() {
        val spec = LevelGenerator.generateLevel(1)
        var state = BubblePhysicsEngine.createInitialState(spec)
        state = state.copy(aimAngleRad = -Math.PI.toFloat() / 2f)
        val shotRes = BubblePhysicsEngine.shoot(state)
        assertNotNull(shotRes.state.activeProjectile)
        assertEquals(spec.shotLimit - 1, shotRes.state.shotsRemaining)

        var current = shotRes.state
        var steps = 0
        while (current.activeProjectile != null && steps < 180) {
            current = BubblePhysicsEngine.stepFrame(current, 0.016f, emptyMap()).state
            steps++
        }
        assertNull("Projectile should collide and settle within 180 frames", current.activeProjectile)
    }

    @Test
    fun `lucky spin probability weights sum to 100 and match exact slices`() {
        val sum = GameCatalog.luckySpinSlices.sumOf { it.probabilityPercent }
        assertEquals(100, sum)
        assertEquals("100 Coins", repo.pickWeightedSpinSlice(0).label)
        assertEquals("100 Coins", repo.pickWeightedSpinSlice(34).label)
        assertEquals("250 Coins", repo.pickWeightedSpinSlice(35).label)
        assertEquals("Epic Skin", repo.pickWeightedSpinSlice(99).label)
    }

    @Test
    fun `repository prevents negative coins, enforces daily cooldown, and unlocks next level`() = runBlocking {
        repo.ensureInitialized()
        val initial = repo.profileFlow.first()
        assertEquals(600, initial.coins)
        assertEquals(1, initial.highestUnlockedLevel)

        // Daily reward claim works once, then blocked by 24h cooldown
        val now = 1_700_000_000_000L
        assertNotNull(repo.claimDailyReward(now))
        assertNull(repo.claimDailyReward(now + 1000L))

        // Buy Aim Guide (100 coins)
        assertTrue(repo.buyBooster(BoosterType.AIM_GUIDE))
        // Cannot buy items costing more than balance
        assertEquals("Need 2000 Coins", repo.buyOrEquipCannon("golden"))

        // Level 1 Victory unlocks Level 2 and awards coins + stars
        val (coinsEarned, _) = repo.recordLevelVictory(
            levelNumber = 1,
            score = 5000,
            stars = 3,
            bubblesPopped = 24,
            combosCreated = 2,
            maxComboInRun = 3,
            bossDefeated = false,
            elapsedSec = 18,
            bonusCoinsFromGoldBubbles = 25
        )
        assertTrue(coinsEarned >= 100)
        val after = repo.profileFlow.first()
        assertEquals(2, after.highestUnlockedLevel)
        assertEquals(3, after.totalStars)
    }
}

package com.example.model

import androidx.compose.ui.graphics.Color

enum class BubbleColor(
    val displayName: String,
    val primaryColor: Color,
    val lightColor: Color,
    val darkColor: Color
) {
    SKY_BLUE("Sky Blue", Color(0xFF2B7FFF), Color(0xFF8CC5FF), Color(0xFF1450B8)),
    PURPLE("Purple", Color(0xFF8B5CF6), Color(0xFFC4B5FD), Color(0xFF5B21B6)),
    PINK("Pink", Color(0xFFEC4899), Color(0xFFF9A8D4), Color(0xFF9D174D)),
    ORANGE("Orange", Color(0xFFFF7A2F), Color(0xFFFFB784), Color(0xFFC2410C)),
    YELLOW("Yellow", Color(0xFFFFC72C), Color(0xFFFFEA8A), Color(0xFFCA8A04)),
    TURQUOISE("Turquoise", Color(0xFF14B8A6), Color(0xFF7AF0E1), Color(0xFF0F766E))
}

enum class SpecialBubbleType(
    val title: String,
    val description: String,
    val unlockLevel: Int,
    val badgeChar: String,
    val accentColor: Color
) {
    NONE("", "", 1, "", Color.Transparent),
    FIRE("Fire Bubble", "Burns nearby bubbles in a fiery blast", 3, "F", Color(0xFFFF5722)),
    LIGHTNING("Lightning Bubble", "Destroys the entire horizontal row", 5, "L", Color(0xFF00E5FF)),
    RAINBOW("Rainbow Bubble", "Matches any bubble color on impact", 2, "R", Color(0xFFEC4899)),
    BOMB("Bomb Bubble", "Creates an explosive blast around impact", 8, "B", Color(0xFF334155)),
    ICE_BLAST("Ice Bubble", "Freezes and shatters surrounding bubbles", 12, "I", Color(0xFF38BDF8)),
    STAR("Star Bubble", "Destroys matching-color bubbles in a large area", 16, "S", Color(0xFFFACC15)),
    THUNDER("Thunder Bubble", "Creates a wide electrical storm explosion", 22, "T", Color(0xFF6366F1)),
    BLACK_HOLE("Black Hole Bubble", "Pulls nearby bubbles toward its center and crushes them", 28, "H", Color(0xFF4C1D95)),
    GOLDEN("Golden Bubble", "Awards bonus coins when popped", 4, "G", Color(0xFFFFB800)),
    LASER("Laser Bubble", "Pierces upward through multiple bubbles", 34, "Z", Color(0xFF10B981)),
    POISON("Poison Bubble", "Dissolves a small surrounding cluster", 40, "P", Color(0xFF84CC16)),
    MAGIC("Magic Bubble", "Triggers a random special bubble effect", 46, "M", Color(0xFFD946EF)),
    ROCKET("Rocket Bubble", "Blasts straight upward clearing a column path", 55, "^", Color(0xFFF97316)),
    GHOST("Ghost Bubble", "Phases through obstacles to reach targets behind", 65, "O", Color(0xFFE2E8F0)),
    MEGA("Mega Bubble", "Unleashes a massive wide-area shockwave", 80, "*", Color(0xFFE11D48))
}

enum class ObstacleType(
    val title: String,
    val description: String,
    val defaultHp: Int
) {
    NONE("", "", 1),
    STONE("Stone", "Requires special bubbles or dropping to clear", 99),
    ICE_1("Cracked Ice", "Requires 1 hit to break ice, then match", 1),
    ICE_2("Thick Ice", "Requires 2 hits to thaw", 2),
    METAL("Metal", "Resistant to normal shots — drop or blast it!", 99),
    LOCKED("Locked", "Pop a Key Bubble or hit with special to unlock", 1),
    MYSTERY("Mystery", "Reveals a random bonus or special bubble!", 1),
    MOVING("Moving", "Shifts sideways along its row every shot", 1),
    EXPLOSIVE("Explosive", "Triggers a chain explosion on any adjacent pop!", 1)
}

enum class LevelSpecialTag(val label: String, val badgeColor: Color) {
    NORMAL("", Color.Transparent),
    BONUS("BONUS CHALLENGE", Color(0xFF14B8A6)),
    TREASURE("TREASURE LEVEL", Color(0xFFFFB800)),
    BOSS("BOSS BATTLE", Color(0xFFEF4444)),
    LEGENDARY("LEGENDARY CHALLENGE", Color(0xFF8B5CF6))
}

enum class GameMode(
    val title: String,
    val subtitle: String,
    val unlockLevel: Int,
    val accentColor: Color
) {
    CLASSIC("Classic", "Aim, match 3+, and clear the board", 1, Color(0xFF2B7FFF)),
    TIME_ATTACK("Time Attack", "Beat the 75-second clock!", 3, Color(0xFFFF7A2F)),
    RESCUE("Rescue", "Free cute critters trapped in bubbles", 5, Color(0xFFEC4899)),
    CHALLENGE("Challenge", "Complete special target objectives", 8, Color(0xFF14B8A6)),
    PUZZLE("Puzzle", "Precision moves with tight shot counts", 10, Color(0xFF8B5CF6)),
    BOSS_BATTLE("Boss Battle", "Defeat mighty Bubble Bosses!", 12, Color(0xFFEF4444)),
    ENDLESS("Endless", "Hold back the descending ceiling", 15, Color(0xFF0EA5E9)),
    SURVIVAL("Survival", "Survive escalating bubble waves", 20, Color(0xFFF59E0B))
}

enum class BoosterType(
    val title: String,
    val description: String,
    val coinPrice: Int,
    val isExpensiveConfirm: Boolean,
    val upgradeBaseCost: Int
) {
    AIM_GUIDE("Aim Guide", "Extended multi-bounce targeting laser", 100, false, 250),
    EXTRA_SHOT("Extra Shot", "Gain +5 extra shots immediately", 150, false, 300),
    COLOUR_SWITCH("Colour Switch", "Cycle cannon to the optimal board color", 100, false, 250),
    BOMB_SHOT("Bomb Shot", "Loads an explosive Bomb Bubble", 200, true, 400),
    RAINBOW_SHOT("Rainbow Shot", "Loads a wild Rainbow Bubble", 250, true, 450),
    FIRE_SHOT("Fire Shot", "Loads a blazing Fire Bubble", 200, true, 400),
    SHUFFLE("Shuffle", "Scrambles remaining bubbles cleanly", 150, false, 300),
    BUBBLE_REMOVE("Bubble Remove", "Tap to zap away the lowest threat cluster", 250, true, 450);

    fun upgradeEffectText(level: Int): String = when (this) {
        BOMB_SHOT -> when (level) {
            1 -> "Small explosion (radius 1.6)"
            2 -> "Medium explosion (radius 2.1)"
            3 -> "Large explosion (radius 2.6)"
            4 -> "Mega explosion (radius 3.2)"
            else -> "Ultimate explosion (radius 3.8 + bonus)"
        }
        FIRE_SHOT -> "Burns ${2 + level} surrounding rings"
        RAINBOW_SHOT -> "Wild match + ${level * 50} bonus score"
        AIM_GUIDE -> "${level + 1} wall bounce reflections"
        EXTRA_SHOT -> "+${4 + level} extra shots per use"
        COLOUR_SWITCH -> "Switches color + ${level * 25} combo boost"
        SHUFFLE -> "Smart shuffle + ${level} free matches"
        BUBBLE_REMOVE -> "Removes ${2 + level} threat bubbles"
    }
}

data class WorldInfo(
    val id: Int,
    val name: String,
    val levelStart: Int,
    val levelEnd: Int,
    val difficultyLabel: String,
    val topGradient: Color,
    val bottomGradient: Color,
    val accentColor: Color,
    val atmosphereTag: String
)

data class BossInfo(
    val id: Int,
    val worldId: Int,
    val levelNumber: Int,
    val name: String,
    val title: String,
    val maxHp: Int,
    val primaryColor: Color,
    val secondaryColor: Color,
    val attackName: String
)

data class CannonSkin(
    val id: String,
    val name: String,
    val primaryColor: Color,
    val accentColor: Color,
    val unlockCoins: Int,
    val unlockGems: Int,
    val unlockDescription: String
)

data class BubbleSkin(
    val id: String,
    val name: String,
    val styleTag: String,
    val previewColor: Color,
    val unlockCoins: Int,
    val unlockGems: Int
)

enum class ChestType(val title: String, val gemCost: Int, val color: Color) {
    WOODEN("Wooden Chest", 15, Color(0xFFB45309)),
    GOLDEN("Golden Chest", 40, Color(0xFFFFB800)),
    DIAMOND("Diamond Chest", 90, Color(0xFF06B6D4))
}

enum class RankTier(val title: String, val minPoints: Int, val color: Color) {
    BRONZE("Bronze", 0, Color(0xFFCD7F32)),
    SILVER("Silver", 500, Color(0xFF94A3B8)),
    GOLD("Gold", 1500, Color(0xFFFFB800)),
    PLATINUM("Platinum", 3000, Color(0xFF14B8A6)),
    DIAMOND("Diamond", 6000, Color(0xFF38BDF8)),
    MASTER("Master", 10000, Color(0xFF8B5CF6)),
    GRANDMASTER("Grandmaster", 20000, Color(0xFFEC4899)),
    LEGENDARY("Legendary", 35000, Color(0xFFFF5722));

    companion object {
        fun forPoints(points: Int): RankTier =
            entries.lastOrNull { points >= it.minPoints } ?: BRONZE
    }
}

data class LuckySpinSlice(
    val index: Int,
    val label: String,
    val probabilityPercent: Int,
    val color: Color,
    val coins: Int = 0,
    val gems: Int = 0,
    val booster: BoosterType? = null,
    val epicSkinId: String? = null
)

data class MissionDef(
    val id: String,
    val title: String,
    val target: Int,
    val isWeekly: Boolean,
    val rewardCoins: Int,
    val rewardGems: Int,
    val rewardBooster: BoosterType? = null
)

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val target: Int,
    val rewardCoins: Int,
    val rewardGems: Int
)

data class SeasonalEventDef(
    val id: String,
    val title: String,
    val subtitle: String,
    val themeColor: Color,
    val secondaryColor: Color,
    val eventLevelOffset: Int,
    val daysRemaining: Int,
    val exclusiveSkinId: String,
    val rewardCoins: Int,
    val rewardGems: Int
)

enum class TournamentType(val title: String, val metricLabel: String) {
    HIGHEST_SCORE("Highest Score", "Best Single Score"),
    MOST_POPPED("Most Bubbles Popped", "Total Bubbles Popped"),
    FASTEST_CLEAR("Fastest Level Clear", "Fastest Seconds"),
    BOSS_CHALLENGE("Boss Battle Challenge", "Bosses Defeated"),
    WEEKLY_STARS("Weekly Star Competition", "Stars Collected")
}

object GameCatalog {
    val worlds: List<WorldInfo> = listOf(
        WorldInfo(1, "Bubble Garden", 1, 50, "Beginner", Color(0xFF93E5FF), Color(0xFFE6FFE8), Color(0xFF22C55E), "Sunlit Meadows"),
        WorldInfo(2, "Candy Kingdom", 51, 100, "Easy", Color(0xFFFFB5E8), Color(0xFFFFF1E6), Color(0xFFEC4899), "Sugar Clouds"),
        WorldInfo(3, "Frozen Valley", 101, 150, "Easy", Color(0xFFA5F3FC), Color(0xFFF0F9FF), Color(0xFF0EA5E9), "Sparkling Frost"),
        WorldInfo(4, "Lava Land", 151, 200, "Normal", Color(0xFFFFB784), Color(0xFFFFE4D6), Color(0xFFFF5722), "Ember Peaks"),
        WorldInfo(5, "Ocean World", 201, 250, "Normal", Color(0xFF67E8F9), Color(0xFFDBEAFE), Color(0xFF0284C7), "Coral Reef"),
        WorldInfo(6, "Jungle Mystery", 251, 300, "Normal", Color(0xFF86EFAC), Color(0xFFFEF9C3), Color(0xFF16A34A), "Emerald Canopy"),
        WorldInfo(7, "Crystal Cave", 301, 350, "Hard", Color(0xFFD8B4FE), Color(0xFFE0E7FF), Color(0xFF8B5CF6), "Prism Caverns"),
        WorldInfo(8, "Sky Kingdom", 351, 400, "Hard", Color(0xFF7DD3FC), Color(0xFFFEF3C7), Color(0xFF2B7FFF), "Cloud Citadels"),
        WorldInfo(9, "Shadow World", 401, 450, "Expert", Color(0xFFC4B5FD), Color(0xFFEDE9FE), Color(0xFF6D28D9), "Twilight Mist"),
        WorldInfo(10, "Cosmic Galaxy", 451, 500, "Expert", Color(0xFFA5B4FC), Color(0xFFFCE7F3), Color(0xFF4F46E5), "Starlight Nebula")
    )

    val bosses: List<BossInfo> = listOf(
        BossInfo(1, 1, 50, "Bubble Dragon", "Guardian of the Garden", 12, Color(0xFF22C55E), Color(0xFFFFC72C), "Vine Bubble Drop"),
        BossInfo(2, 2, 100, "Candy Monster", "Sweet-Tooth Giant", 16, Color(0xFFEC4899), Color(0xFFF472B6), "Sugar Frosting"),
        BossInfo(3, 3, 150, "Ice King", "Monarch of Frost", 20, Color(0xFF0EA5E9), Color(0xFFBAE6FD), "Glacier Freeze"),
        BossInfo(4, 4, 200, "Lava Beast", "Magma Titan", 24, Color(0xFFFF5722), Color(0xFFFACC15), "Cinder Surge"),
        BossInfo(5, 5, 250, "Ocean Guardian", "Tidal Leviathan", 28, Color(0xFF14B8A6), Color(0xFF38BDF8), "Whirlpool Shift"),
        BossInfo(6, 6, 300, "Jungle Titan", "Ancient Totem", 32, Color(0xFF16A34A), Color(0xFFA3E635), "Stone Barrage"),
        BossInfo(7, 7, 350, "Crystal Golem", "Prism Colossus", 36, Color(0xFF8B5CF6), Color(0xFFE879F9), "Crystal Lock"),
        BossInfo(8, 8, 400, "Sky Phoenix", "Solar Wing", 40, Color(0xFFF59E0B), Color(0xFF38BDF8), "Feather Storm"),
        BossInfo(9, 9, 450, "Shadow Lord", "Dusk Phantom", 45, Color(0xFF6D28D9), Color(0xFFEC4899), "Mirage Veil"),
        BossInfo(10, 10, 500, "Cosmic Bubble King", "Ruler of the Stars", 52, Color(0xFF4F46E5), Color(0xFFFFC72C), "Supernova Descent")
    )

    val cannons: List<CannonSkin> = listOf(
        CannonSkin("classic", "Classic Cannon", Color(0xFF2B7FFF), Color(0xFFFFC72C), 0, 0, "Unlocked at start"),
        CannonSkin("fire", "Fire Cannon", Color(0xFFFF5722), Color(0xFFFACC15), 500, 0, "500 Coins"),
        CannonSkin("ice", "Ice Cannon", Color(0xFF0EA5E9), Color(0xFFE0F2FE), 800, 0, "800 Coins"),
        CannonSkin("lightning", "Lightning Cannon", Color(0xFF6366F1), Color(0xFF38BDF8), 1200, 0, "1,200 Coins"),
        CannonSkin("golden", "Golden Cannon", Color(0xFFFFB800), Color(0xFFFFFBEB), 2000, 0, "2,000 Coins"),
        CannonSkin("rainbow", "Rainbow Cannon", Color(0xFFEC4899), Color(0xFF14B8A6), 0, 35, "35 Gems"),
        CannonSkin("dragon", "Dragon Cannon", Color(0xFF16A34A), Color(0xFFFF7A2F), 0, 50, "50 Gems"),
        CannonSkin("galaxy", "Galaxy Cannon", Color(0xFF4F46E5), Color(0xFFA78BFA), 0, 75, "75 Gems"),
        CannonSkin("crystal", "Crystal Cannon", Color(0xFF06B6D4), Color(0xFFF472B6), 0, 100, "100 Gems"),
        CannonSkin("legendary", "Legendary Cannon", Color(0xFF8B5CF6), Color(0xFFFFC72C), 0, 150, "150 Gems")
    )

    val bubbleSkins: List<BubbleSkin> = listOf(
        BubbleSkin("classic", "Rainbow Classic", "Glossy Orb", Color(0xFF2B7FFF), 0, 0),
        BubbleSkin("neon", "Neon Bubble", "Electric Glow", Color(0xFFEC4899), 400, 0),
        BubbleSkin("cartoon", "Cartoon Bubble", "Playful Comic", Color(0xFFFF7A2F), 600, 0),
        BubbleSkin("fire", "Fire Bubble", "Ember Core", Color(0xFFFF5722), 900, 0),
        BubbleSkin("ice", "Ice Bubble", "Frosted Glass", Color(0xFF38BDF8), 1100, 0),
        BubbleSkin("golden", "Golden Bubble", "24K Shine", Color(0xFFFFB800), 1800, 0),
        BubbleSkin("crystal", "Crystal Bubble", "Faceted Gem", Color(0xFF14B8A6), 0, 30),
        BubbleSkin("galaxy", "Galaxy Bubble", "Starry Swirl", Color(0xFF7C3AED), 0, 50),
        BubbleSkin("diamond", "Diamond Bubble", "Prism Sparkle", Color(0xFF06B6D4), 0, 80),
        BubbleSkin("legendary", "Legendary Bubble", "Mythic Crown", Color(0xFFE11D48), 0, 120)
    )

    // Exact sum = 100%
    val luckySpinSlices: List<LuckySpinSlice> = listOf(
        LuckySpinSlice(0, "100 Coins", 35, Color(0xFF2B7FFF), coins = 100),
        LuckySpinSlice(1, "250 Coins", 25, Color(0xFF14B8A6), coins = 250),
        LuckySpinSlice(2, "500 Coins", 18, Color(0xFFFF7A2F), coins = 500),
        LuckySpinSlice(3, "5 Gems", 10, Color(0xFF06B6D4), gems = 5),
        LuckySpinSlice(4, "1 Booster", 7, Color(0xFF8B5CF6), booster = BoosterType.BOMB_SHOT),
        LuckySpinSlice(5, "1,000 Coins", 4, Color(0xFFFFC72C), coins = 1000),
        LuckySpinSlice(6, "Epic Skin", 1, Color(0xFFEC4899), epicSkinId = "galaxy")
    )

    val dailyRewardsSummary = listOf(
        "Day 1" to "100 Coins",
        "Day 2" to "200 Coins",
        "Day 3" to "1 Bomb Shot",
        "Day 4" to "300 Coins",
        "Day 5" to "10 Gems",
        "Day 6" to "500 Coins",
        "Day 7" to "Golden Chest"
    )

    val dailyMissions: List<MissionDef> = listOf(
        MissionDef("d_levels", "Complete 5 levels", 5, false, 200, 0),
        MissionDef("d_pop", "Pop 300 bubbles", 300, false, 150, 0),
        MissionDef("d_combos", "Create 10 combos", 10, false, 100, 0),
        MissionDef("d_powerups", "Use 3 power-ups", 3, false, 0, 0, BoosterType.RAINBOW_SHOT),
        MissionDef("d_stars", "Earn 15 stars", 15, false, 0, 10)
    )

    val weeklyMissions: List<MissionDef> = listOf(
        MissionDef("w_levels", "Complete 50 levels", 50, true, 1500, 15),
        MissionDef("w_pop", "Pop 5,000 bubbles", 5000, true, 1200, 10),
        MissionDef("w_bosses", "Defeat 2 bosses", 2, true, 1000, 20, BoosterType.BOMB_SHOT),
        MissionDef("w_stars", "Earn 100 stars", 100, true, 1400, 15),
        MissionDef("w_combos", "Create 30 combos", 30, true, 800, 10, BoosterType.FIRE_SHOT)
    )

    val achievements: List<AchievementDef> = listOf(
        AchievementDef("a_first_pop", "First Pop", "Pop your very first bubble", 1, 50, 2),
        AchievementDef("a_bubble_master", "Bubble Master", "Pop 10,000 bubbles", 10000, 1000, 25),
        AchievementDef("a_combo_king", "Combo King", "Create a 20x combo chain", 20, 500, 15),
        AchievementDef("a_boss_hunter", "Boss Hunter", "Defeat 10 major bosses", 10, 1500, 40),
        AchievementDef("a_treasure_lover", "Treasure Lover", "Open 50 treasure chests", 50, 1000, 30),
        AchievementDef("a_star_collector", "Star Collector", "Collect 500 level stars", 500, 1200, 35),
        AchievementDef("a_legendary_player", "Legendary Player", "Complete Level 500", 500, 5000, 100),
        AchievementDef("a_perfect_shooter", "Perfect Shooter", "Earn 3 stars on 50 levels", 50, 1000, 25),
        AchievementDef("a_power_expert", "Power Expert", "Use 500 power-up boosters", 500, 800, 20),
        AchievementDef("a_millionaire", "Millionaire", "Collect 1,000,000 total coins", 1000000, 2500, 75)
    )

    val seasonalEvents: List<SeasonalEventDef> = listOf(
        SeasonalEventDef("halloween", "Halloween Bubble Festival", "Spooky ghost & pumpkin bubbles", Color(0xFFFF7A2F), Color(0xFF7C3AED), 901, 6, "neon", 400, 15),
        SeasonalEventDef("christmas", "Christmas Bubble Party", "Snowy ice globes & gift drops", Color(0xFF22C55E), Color(0xFFEF4444), 902, 12, "ice", 450, 20),
        SeasonalEventDef("newyear", "New Year Bubble Challenge", "Fireworks & golden star bursts", Color(0xFFFFC72C), Color(0xFF2B7FFF), 903, 18, "golden", 500, 25),
        SeasonalEventDef("summer", "Summer Bubble Adventure", "Tropical beach splash pops", Color(0xFF14B8A6), Color(0xFFFF7A2F), 904, 24, "cartoon", 400, 15),
        SeasonalEventDef("galaxy_champ", "Galaxy Bubble Championship", "Cosmic nebula high-speed wave", Color(0xFF4F46E5), Color(0xFFEC4899), 905, 30, "galaxy", 600, 30)
    )

    fun worldForLevel(level: Int): WorldInfo =
        worlds.firstOrNull { level in it.levelStart..it.levelEnd } ?: worlds.last()

    fun specialTagForLevel(level: Int): LevelSpecialTag = when {
        level % 100 == 0 -> LevelSpecialTag.LEGENDARY
        level % 50 == 0 -> LevelSpecialTag.BOSS
        level % 25 == 0 -> LevelSpecialTag.TREASURE
        level % 10 == 0 -> LevelSpecialTag.BONUS
        else -> LevelSpecialTag.NORMAL
    }

    fun bossForLevel(level: Int): BossInfo? =
        bosses.firstOrNull { it.levelNumber == level }
}

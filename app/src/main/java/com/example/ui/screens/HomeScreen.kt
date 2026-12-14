package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PlayerProfileEntity
import com.example.model.GameCatalog
import com.example.model.RankTier
import com.example.ui.components.ArcadeGradientButton
import com.example.ui.theme.BubblozaOrange
import com.example.ui.theme.BubblozaPink
import com.example.ui.theme.BubblozaPurple
import com.example.ui.theme.BubblozaTurquoise
import com.example.ui.theme.BubblozaYellow
import com.example.ui.theme.DeepNavyText
import com.example.ui.theme.MutedSlateText
import com.example.ui.theme.SkyBlue
import com.example.viewmodel.MainTab

@Composable
fun HomeScreen(
    profile: PlayerProfileEntity,
    onPlayCurrentLevel: () -> Unit,
    onOpenGameModes: () -> Unit,
    onOpenDailyRewards: () -> Unit,
    onOpenLuckySpin: () -> Unit,
    onNavigateTab: (MainTab) -> Unit,
    onOpenLeaderboard: () -> Unit
) {
    val world = GameCatalog.worldForLevel(profile.highestUnlockedLevel)
    val rank = RankTier.forPoints(profile.rankPoints)
    val infinite = rememberInfiniteTransition(label = "play_pulse")
    val playScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
        label = "play_scale"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            // Hero Banner Card
            Card(
                shape = RoundedCornerShape(28.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
            ) {
                Box(modifier = Modifier.height(190.dp).fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_bubbloza_banner_1795144107474),
                        contentDescription = "Bubbloza World Banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, Color(0xCC162044))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp)
                    ) {
                        Surface(
                            color = BubblozaYellow,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = "WORLD ${world.id}: ${world.name.uppercase()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = DeepNavyText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Level ${profile.highestUnlockedLevel} Ready!",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Text(
                            text = "${rank.title} Rank • ${profile.totalStars} Stars Collected",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }
            }
        }

        item {
            ArcadeGradientButton(
                text = "PLAY LEVEL ${profile.highestUnlockedLevel}",
                colors = listOf(SkyBlue, BubblozaPurple, BubblozaPink),
                icon = Icons.Filled.PlayArrow,
                height = 64.dp,
                onClick = onPlayCurrentLevel,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .scale(playScale),
                testTag = "home_play_button"
            )
        }

        item {
            Column(
                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HomeTileCard(
                        title = "Game Modes",
                        subtitle = "8 Play Styles",
                        icon = Icons.Filled.SportsEsports,
                        colors = listOf(BubblozaPurple, SkyBlue),
                        onClick = onOpenGameModes,
                        modifier = Modifier.weight(1f),
                        tag = "tile_game_modes"
                    )
                    HomeTileCard(
                        title = "Daily Rewards",
                        subtitle = "Day ${(profile.dailyStreak % 7) + 1} Cycle",
                        icon = Icons.Filled.CardGiftcard,
                        colors = listOf(BubblozaOrange, BubblozaYellow),
                        onClick = onOpenDailyRewards,
                        modifier = Modifier.weight(1f),
                        tag = "tile_daily_rewards"
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HomeTileCard(
                        title = "Lucky Spin",
                        subtitle = "Free Daily Wheel",
                        icon = Icons.Filled.Casino,
                        colors = listOf(BubblozaPink, BubblozaOrange),
                        onClick = onOpenLuckySpin,
                        modifier = Modifier.weight(1f),
                        tag = "tile_lucky_spin"
                    )
                    HomeTileCard(
                        title = "Missions",
                        subtitle = "Daily & Weekly",
                        icon = Icons.Filled.TaskAlt,
                        colors = listOf(BubblozaTurquoise, SkyBlue),
                        onClick = { onNavigateTab(MainTab.MISSIONS) },
                        modifier = Modifier.weight(1f),
                        tag = "tile_missions"
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HomeTileCard(
                        title = "Shop & Chests",
                        subtitle = "Skins & Upgrades",
                        icon = Icons.Filled.ShoppingBag,
                        colors = listOf(Color(0xFF22C55E), BubblozaTurquoise),
                        onClick = { onNavigateTab(MainTab.SHOP) },
                        modifier = Modifier.weight(1f),
                        tag = "tile_shop"
                    )
                    HomeTileCard(
                        title = "Tournaments",
                        subtitle = "Local Leaderboard",
                        icon = Icons.Filled.EmojiEvents,
                        colors = listOf(Color(0xFF6366F1), BubblozaPurple),
                        onClick = onOpenLeaderboard,
                        modifier = Modifier.weight(1f),
                        tag = "tile_tournaments"
                    )
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .clickable { onNavigateTab(MainTab.LEVELS) }
                    .testTag("tile_world_explorer")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(world.accentColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Explore, contentDescription = null, tint = world.accentColor)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "500-Level World Map",
                            style = MaterialTheme.typography.titleLarge,
                            color = DeepNavyText
                        )
                        Text(
                            text = "10 Worlds • Boss battles every 50 levels",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSlateText
                        )
                    }
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = BubblozaYellow)
                }
            }
        }
    }
}

@Composable
private fun HomeTileCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    colors: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(colors))
                .padding(16.dp)
        ) {
            Column {
                Icon(icon, contentDescription = title, tint = Color.White, modifier = Modifier.size(30.dp))
                Spacer(Modifier.height(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f),
                    maxLines = 1
                )
            }
        }
    }
}

package com.example.ui.screens

import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AchievementProgressEntity
import com.example.data.PlayerProfileEntity
import com.example.model.GameCatalog
import com.example.model.RankTier
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.theme.BubblozaPurple
import com.example.ui.theme.BubblozaYellow
import com.example.ui.theme.DeepNavyText
import com.example.ui.theme.MutedSlateText
import com.example.ui.theme.SkyBlue

@Composable
fun ProfileScreen(
    profile: PlayerProfileEntity,
    achievements: Map<String, AchievementProgressEntity>,
    onSaveProfileMeta: (String, Int) -> Unit,
    onOpenDailyRewards: () -> Unit,
    onOpenLuckySpin: () -> Unit,
    onOpenLeaderboard: () -> Unit
) {
    val rank = RankTier.forPoints(profile.rankPoints)
    val nextRank = RankTier.entries.firstOrNull { it.minPoints > rank.minPoints }
    val rankProgress = if (nextRank == null) 1f else {
        ((profile.rankPoints - rank.minPoints).toFloat() / (nextRank.minPoints - rank.minPoints)).coerceIn(0f, 1f)
    }
    val unlockedAchievements = achievements.values.count { it.claimed }
    val equippedCannon = GameCatalog.cannons.firstOrNull { it.id == profile.equippedCannonId }?.name ?: "Classic Cannon"
    val equippedSkin = GameCatalog.bubbleSkins.firstOrNull { it.id == profile.equippedBubbleSkinId }?.name ?: "Rainbow Classic"

    var showEditDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("profile_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        PlayerAvatarBadge(avatarIndex = profile.avatarIndex, size = 84.dp)
                        IconButton(
                            onClick = { showEditDialog = true },
                            modifier = Modifier
                                .clip(CircleShape)
                                .testTag("edit_profile_button")
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit Profile", tint = SkyBlue)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(profile.username, style = MaterialTheme.typography.headlineMedium, color = DeepNavyText)
                    Text(
                        text = "Player Level ${profile.playerLevel} • ${profile.xp} XP",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlateText
                    )
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = rank.color.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "${rank.title} Rank (${profile.rankPoints} pts)",
                            style = MaterialTheme.typography.titleMedium,
                            color = rank.color,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { rankProgress },
                        modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(6.dp)),
                        color = rank.color
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (nextRank != null) "${nextRank.minPoints - profile.rankPoints} pts to ${nextRank.title}" else "Maximum Legendary Rank!",
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlateText
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenDailyRewards,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.CardGiftcard, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Daily")
                }
                OutlinedButton(
                    onClick = onOpenLuckySpin,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.Casino, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Spin")
                }
                OutlinedButton(
                    onClick = onOpenLeaderboard,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Ranks")
                }
            }
        }

        item {
            val stats = listOf(
                "Levels Completed" to "${profile.totalLevelsCompleted} / 500",
                "Total Bubbles Popped" to "${profile.totalBubblesPopped}",
                "Total Stars" to "${profile.totalStars} / 1500",
                "Bosses Defeated" to "${profile.totalBossesDefeated} / 10",
                "Achievements Claimed" to "$unlockedAchievements / 10",
                "Highest Combo" to "${profile.highestCombo}x",
                "Best Single Score" to "${profile.bestSingleScore}",
                "Equipped Cannon" to equippedCannon,
                "Equipped Skin" to equippedSkin
            )
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Career Stats & Loadout", style = MaterialTheme.typography.titleLarge, color = DeepNavyText)
                    stats.forEach { (k, v) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(k, style = MaterialTheme.typography.bodyMedium, color = MutedSlateText)
                            Text(v, style = MaterialTheme.typography.titleMedium, color = DeepNavyText)
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        var nameInput by remember { mutableStateOf(profile.username) }
        var avatarInput by remember { mutableIntStateOf(profile.avatarIndex) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Customize Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("Username") },
                        singleLine = true
                    )
                    Text("Select Avatar", style = MaterialTheme.typography.labelLarge)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items((0..7).toList()) { idx ->
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .border(
                                        width = if (avatarInput == idx) 3.dp else 0.dp,
                                        color = if (avatarInput == idx) BubblozaYellow else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { avatarInput = idx }
                            ) {
                                PlayerAvatarBadge(avatarIndex = idx, size = 46.dp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveProfileMeta(nameInput, avatarInput)
                    showEditDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )
    }
}

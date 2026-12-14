package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.LevelRecordEntity
import com.example.data.PlayerProfileEntity
import com.example.model.GameCatalog
import com.example.model.LevelSpecialTag
import com.example.ui.theme.BubblozaYellow
import com.example.ui.theme.DeepNavyText
import com.example.ui.theme.MutedSlateText

@Composable
fun LevelMapScreen(
    profile: PlayerProfileEntity,
    levelRecords: Map<Int, LevelRecordEntity>,
    selectedWorldIndex: Int,
    onSelectWorld: (Int) -> Unit,
    onLaunchLevel: (Int) -> Unit
) {
    val world = GameCatalog.worlds[selectedWorldIndex.coerceIn(0, GameCatalog.worlds.lastIndex)]
    val worldLevels = (world.levelStart..world.levelEnd).toList()
    val worldStars = worldLevels.sumOf { levelRecords[it]?.stars ?: 0 }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("level_map_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 10-World Horizontal Selector
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            itemsIndexed(GameCatalog.worlds) { idx, w ->
                val active = idx == selectedWorldIndex
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (active) w.accentColor else Color.White,
                    shadowElevation = if (active) 4.dp else 1.dp,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { onSelectWorld(idx) }
                        .testTag("world_tab_${w.id}")
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Text(
                            text = "W${w.id}: ${w.name}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) Color.White else DeepNavyText
                        )
                        Text(
                            text = "Lv ${w.levelStart}–${w.levelEnd} • ${w.difficultyLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) Color.White.copy(alpha = 0.9f) else MutedSlateText
                        )
                    }
                }
            }
        }

        // World Summary Header
        Card(
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 620.dp)
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(world.topGradient, world.bottomGradient)))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = world.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = DeepNavyText
                    )
                    Text(
                        text = "${world.atmosphereTag} • ${world.difficultyLabel}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DeepNavyText.copy(alpha = 0.78f)
                    )
                }
                Surface(shape = RoundedCornerShape(14.dp), color = Color.White.copy(alpha = 0.9f)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Star, contentDescription = null, tint = BubblozaYellow, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("$worldStars / 150", style = MaterialTheme.typography.labelLarge, color = DeepNavyText)
                    }
                }
            }
        }

        // 50-Level Grid for Selected World
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 68.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
        ) {
            items(worldLevels) { lvl ->
                val unlocked = lvl <= profile.highestUnlockedLevel
                val rec = levelRecords[lvl]
                val specialTag = GameCatalog.specialTagForLevel(lvl)
                val bgColor = when {
                    !unlocked -> Color(0xFFE2E8F0)
                    specialTag == LevelSpecialTag.BOSS -> Color(0xFFEF4444)
                    specialTag == LevelSpecialTag.LEGENDARY -> Color(0xFF8B5CF6)
                    specialTag == LevelSpecialTag.TREASURE -> Color(0xFFFFB800)
                    specialTag == LevelSpecialTag.BONUS -> Color(0xFF14B8A6)
                    lvl == profile.highestUnlockedLevel -> world.accentColor
                    else -> Color.White
                }
                val fgColor = if (!unlocked) MutedSlateText else if (bgColor == Color.White) DeepNavyText else Color.White

                Card(
                    shape = RoundedCornerShape(18.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (unlocked) 3.dp else 0.dp),
                    colors = CardDefaults.cardColors(containerColor = bgColor),
                    modifier = Modifier
                        .height(74.dp)
                        .border(
                            width = if (lvl == profile.highestUnlockedLevel) 2.5.dp else 0.dp,
                            color = if (lvl == profile.highestUnlockedLevel) BubblozaYellow else Color.Transparent,
                            shape = RoundedCornerShape(18.dp)
                        )
                        .clickable(enabled = unlocked) { onLaunchLevel(lvl) }
                        .testTag("level_node_$lvl")
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (!unlocked) {
                            Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = MutedSlateText, modifier = Modifier.size(18.dp))
                            Text("$lvl", style = MaterialTheme.typography.labelSmall, color = MutedSlateText)
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (specialTag == LevelSpecialTag.BOSS) {
                                    Icon(Icons.Filled.Whatshot, contentDescription = "Boss", tint = fgColor, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(2.dp))
                                }
                                Text(
                                    text = "$lvl",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = fgColor,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                                val stars = rec?.stars ?: 0
                                for (s in 1..3) {
                                    Icon(
                                        Icons.Filled.Star,
                                        contentDescription = null,
                                        tint = if (s <= stars) BubblozaYellow else fgColor.copy(alpha = 0.25f),
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

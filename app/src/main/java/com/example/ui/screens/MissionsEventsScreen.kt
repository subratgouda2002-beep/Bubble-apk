package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AchievementProgressEntity
import com.example.data.MissionProgressEntity
import com.example.model.GameCatalog
import com.example.model.SeasonalEventDef
import com.example.ui.theme.BubblozaOrange
import com.example.ui.theme.BubblozaPink
import com.example.ui.theme.BubblozaPurple
import com.example.ui.theme.BubblozaYellow
import com.example.ui.theme.DeepNavyText
import com.example.ui.theme.MutedSlateText
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessGreen

@Composable
fun MissionsEventsScreen(
    missions: Map<String, MissionProgressEntity>,
    achievements: Map<String, AchievementProgressEntity>,
    onClaimMission: (String) -> Unit,
    onClaimAchievement: (String) -> Unit,
    onPlaySeasonalEvent: (SeasonalEventDef) -> Unit
) {
    var selectedSection by remember { mutableIntStateOf(0) }
    val tabs = listOf("Missions", "Achievements", "Events")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("missions_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                FilterChip(
                    selected = selectedSection == idx,
                    onClick = { selectedSection = idx },
                    label = { Text(label) },
                    modifier = Modifier.weight(1f).testTag("missions_tab_$idx")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 600.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedSection) {
                0 -> {
                    item {
                        Text("Daily Missions (Resets Daily)", style = MaterialTheme.typography.titleLarge, color = DeepNavyText)
                    }
                    items(GameCatalog.dailyMissions) { def ->
                        val state = missions[def.id]
                        MissionCard(
                            title = def.title,
                            progress = state?.progress ?: 0,
                            target = def.target,
                            claimed = state?.claimed ?: false,
                            rewardText = buildString {
                                if (def.rewardCoins > 0) append("+${def.rewardCoins} Coins ")
                                if (def.rewardGems > 0) append("+${def.rewardGems} Gems ")
                                def.rewardBooster?.let { append("+1 ${it.title}") }
                            },
                            accent = SkyBlue,
                            onClaim = { onClaimMission(def.id) }
                        )
                    }
                    item {
                        Spacer(Modifier.height(6.dp))
                        Text("Weekly Missions (Resets Weekly)", style = MaterialTheme.typography.titleLarge, color = DeepNavyText)
                    }
                    items(GameCatalog.weeklyMissions) { def ->
                        val state = missions[def.id]
                        MissionCard(
                            title = def.title,
                            progress = state?.progress ?: 0,
                            target = def.target,
                            claimed = state?.claimed ?: false,
                            rewardText = buildString {
                                if (def.rewardCoins > 0) append("+${def.rewardCoins} Coins ")
                                if (def.rewardGems > 0) append("+${def.rewardGems} Gems ")
                                def.rewardBooster?.let { append("+1 ${it.title}") }
                            },
                            accent = BubblozaPurple,
                            onClaim = { onClaimMission(def.id) }
                        )
                    }
                }
                1 -> {
                    item {
                        Text("10 Career Achievements", style = MaterialTheme.typography.titleLarge, color = DeepNavyText)
                    }
                    items(GameCatalog.achievements) { ach ->
                        val st = achievements[ach.id]
                        val prog = (st?.progress ?: 0).coerceAtMost(ach.target)
                        val claimed = st?.claimed ?: false
                        val ready = prog >= ach.target && !claimed
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(if (claimed) SuccessGreen.copy(alpha = 0.16f) else BubblozaYellow.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        if (claimed) Icons.Filled.CheckCircle else Icons.Filled.EmojiEvents,
                                        contentDescription = null,
                                        tint = if (claimed) SuccessGreen else BubblozaOrange
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ach.title, style = MaterialTheme.typography.titleLarge, color = DeepNavyText)
                                    Text(ach.description, style = MaterialTheme.typography.bodyMedium, color = MutedSlateText)
                                    Spacer(Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { (prog.toFloat() / ach.target).coerceIn(0f, 1f) },
                                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                        color = if (claimed) SuccessGreen else BubblozaPink
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "$prog / ${ach.target} • Reward: +${ach.rewardCoins} Coins, +${ach.rewardGems} Gems",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MutedSlateText
                                    )
                                }
                                if (ready) {
                                    Spacer(Modifier.width(8.dp))
                                    Button(
                                        onClick = { onClaimAchievement(ach.id) },
                                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) { Text("Claim") }
                                }
                            }
                        }
                    }
                }
                else -> {
                    item {
                        Text("Limited-Time Seasonal Events", style = MaterialTheme.typography.titleLarge, color = DeepNavyText)
                    }
                    items(GameCatalog.seasonalEvents) { ev ->
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Brush.horizontalGradient(listOf(ev.themeColor, ev.secondaryColor)))
                                    .padding(18.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Surface(shape = RoundedCornerShape(10.dp), color = Color.White.copy(alpha = 0.25f)) {
                                            Text(
                                                "${ev.daysRemaining} Days Left",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(ev.title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                                        Text(ev.subtitle, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.9f))
                                        Text(
                                            "Reward: +${ev.rewardCoins} Coins, +${ev.rewardGems} Gems",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = BubblozaYellow
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Button(
                                        onClick = { onPlaySeasonalEvent(ev) },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = DeepNavyText),
                                        modifier = Modifier.minimumInteractiveComponentSize()
                                    ) {
                                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                                        Text("Play")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MissionCard(
    title: String,
    progress: Int,
    target: Int,
    claimed: Boolean,
    rewardText: String,
    accent: Color,
    onClaim: () -> Unit
) {
    val capped = progress.coerceAtMost(target)
    val canClaim = capped >= target && !claimed
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (claimed) Icons.Filled.CheckCircle else Icons.Filled.TaskAlt,
                contentDescription = null,
                tint = if (claimed) SuccessGreen else accent,
                modifier = Modifier.size(30.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = DeepNavyText)
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { (capped.toFloat() / target).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = if (claimed) SuccessGreen else accent
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "$capped / $target • $rewardText",
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedSlateText
                )
            }
            Spacer(Modifier.width(8.dp))
            if (canClaim) {
                Button(
                    onClick = onClaim,
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) { Text("Claim") }
            } else if (claimed) {
                Icon(Icons.Filled.Celebration, contentDescription = "Claimed", tint = SuccessGreen)
            }
        }
    }
}

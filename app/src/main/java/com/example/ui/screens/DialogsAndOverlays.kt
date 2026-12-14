package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.GameSettingsEntity
import com.example.data.LocalLeaderboardEntity
import com.example.data.PlayerProfileEntity
import com.example.model.GameCatalog
import com.example.model.GameMode
import com.example.model.LuckySpinSlice
import com.example.model.TournamentType
import com.example.ui.theme.BubblozaOrange
import com.example.ui.theme.BubblozaPink
import com.example.ui.theme.BubblozaPurple
import com.example.ui.theme.BubblozaYellow
import com.example.ui.theme.DeepNavyText
import com.example.ui.theme.MutedSlateText
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessGreen
import kotlinx.coroutines.launch

@Composable
fun GameModesDialog(
    highestUnlockedLevel: Int,
    onSelectMode: (GameMode) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(26.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(modifier = Modifier.padding(18.dp).heightIn(max = 540.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("8 Game Modes", style = MaterialTheme.typography.headlineMedium, color = DeepNavyText)
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Close") }
                }
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(GameMode.entries) { mode ->
                        val unlocked = highestUnlockedLevel >= mode.unlockLevel
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (unlocked) mode.accentColor.copy(alpha = 0.12f) else Color(0xFFF1F5F9),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = unlocked) { onSelectMode(mode) }
                                .testTag("mode_${mode.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(mode.title, style = MaterialTheme.typography.titleLarge, color = DeepNavyText)
                                    Text(
                                        if (unlocked) mode.subtitle else "Unlocks at Level ${mode.unlockLevel}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MutedSlateText
                                    )
                                }
                                Icon(
                                    imageVector = if (unlocked) Icons.Filled.PlayArrow else Icons.Filled.Lock,
                                    contentDescription = null,
                                    tint = if (unlocked) mode.accentColor else MutedSlateText
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DailyRewardsDialog(
    profile: PlayerProfileEntity,
    onClaim: () -> Unit,
    onDismiss: () -> Unit
) {
    val cooldownMs = 24L * 60L * 60L * 1000L
    val elapsed = System.currentTimeMillis() - profile.lastDailyClaimMs
    val canClaim = profile.lastDailyClaimMs == 0L || elapsed >= cooldownMs
    val currentDayIdx = profile.dailyStreak % 7

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("7-Day Daily Rewards") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Current Streak: ${profile.dailyStreak} days", style = MaterialTheme.typography.titleMedium, color = SkyBlue)
                GameCatalog.dailyRewardsSummary.forEachIndexed { idx, (day, reward) ->
                    val claimedPast = idx < currentDayIdx
                    val isToday = idx == currentDayIdx
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = when {
                            isToday && canClaim -> BubblozaYellow.copy(alpha = 0.25f)
                            claimedPast -> SuccessGreen.copy(alpha = 0.14f)
                            else -> Color(0xFFF1F5F9)
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(day, style = MaterialTheme.typography.labelLarge, color = DeepNavyText)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(reward, style = MaterialTheme.typography.bodyMedium, color = DeepNavyText)
                                if (claimedPast) {
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
                if (!canClaim) {
                    val hrsLeft = ((cooldownMs - elapsed) / 3600000L).coerceAtLeast(1L)
                    Text("Next claim available in ~${hrsLeft}h", style = MaterialTheme.typography.labelMedium, color = MutedSlateText)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onClaim,
                enabled = canClaim,
                modifier = Modifier.testTag("claim_daily_reward_button")
            ) { Text(if (canClaim) "Claim Reward" else "Claimed") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun LuckySpinDialog(
    profile: PlayerProfileEntity,
    onSpinRequest: (onResult: (LuckySpinSlice) -> Unit) -> Unit,
    onSpinAnimationFinished: (LuckySpinSlice) -> Unit,
    onDismiss: () -> Unit
) {
    val cooldownMs = 24L * 60L * 60L * 1000L
    val canSpin = profile.lastLuckySpinMs == 0L || (System.currentTimeMillis() - profile.lastLuckySpinMs) >= cooldownMs
    val wheelRotation = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var spinning by remember { mutableStateOf(false) }
    var settledSlice by remember { mutableStateOf<LuckySpinSlice?>(null) }

    Dialog(onDismissRequest = { if (!spinning) onDismiss() }) {
        Card(shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Lucky Spin Wheel", style = MaterialTheme.typography.headlineMedium, color = DeepNavyText)
                Text("1 Free Spin every 24 hours", style = MaterialTheme.typography.bodyMedium, color = MutedSlateText)

                // Wheel graphic with proportional visual slices & exact alignment
                Box(contentAlignment = Alignment.TopCenter) {
                    Canvas(modifier = Modifier.size(210.dp).padding(top = 12.dp)) {
                        val totalSlices = GameCatalog.luckySpinSlices.size
                        val sweep = 360f / totalSlices
                        rotate(wheelRotation.value) {
                            GameCatalog.luckySpinSlices.forEachIndexed { idx, slice ->
                                drawArc(
                                    color = slice.color,
                                    startAngle = -90f - sweep / 2f + idx * sweep,
                                    sweepAngle = sweep,
                                    useCenter = true,
                                    topLeft = Offset.Zero,
                                    size = Size(size.width, size.height)
                                )
                            }
                        }
                        drawCircle(Color.White, radius = 24f, center = center)
                    }
                    // Pointer triangle at top
                    Surface(shape = RoundedCornerShape(6.dp), color = BubblozaYellow) {
                        Text("▼", style = MaterialTheme.typography.titleLarge, color = DeepNavyText, modifier = Modifier.padding(horizontal = 6.dp))
                    }
                }

                // Exact Probability Odds Legend
                Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
                    GameCatalog.luckySpinSlices.forEach { s ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(s.color))
                                Spacer(Modifier.width(6.dp))
                                Text(s.label, style = MaterialTheme.typography.labelMedium, color = DeepNavyText)
                            }
                            Text("${s.probabilityPercent}%", style = MaterialTheme.typography.labelMedium, color = MutedSlateText)
                        }
                    }
                }

                settledSlice?.let { won ->
                    Text("Won: ${won.label}!", style = MaterialTheme.typography.titleLarge, color = SuccessGreen)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onDismiss, enabled = !spinning, modifier = Modifier.weight(1f)) { Text("Close") }
                    Button(
                        onClick = {
                            if (!spinning && canSpin) {
                                spinning = true
                                settledSlice = null
                                onSpinRequest { slice ->
                                    scope.launch {
                                        val sweep = 360f / GameCatalog.luckySpinSlices.size
                                        val targetAngle = 1440f - (slice.index * sweep)
                                        wheelRotation.snapTo(0f)
                                        wheelRotation.animateTo(
                                            targetValue = targetAngle,
                                            animationSpec = tween(2200, easing = CubicBezierEasing(0.15f, 0.85f, 0.25f, 1f))
                                        )
                                        settledSlice = slice
                                        spinning = false
                                        onSpinAnimationFinished(slice)
                                    }
                                }
                            }
                        },
                        enabled = canSpin && !spinning,
                        colors = ButtonDefaults.buttonColors(containerColor = BubblozaPink),
                        modifier = Modifier.weight(1.4f).minimumInteractiveComponentSize().testTag("spin_wheel_button")
                    ) {
                        Text(if (spinning) "Spinning..." else if (canSpin) "SPIN FREE!" else "24h Cooldown")
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsDialog(
    settings: GameSettingsEntity,
    onUpdateSettings: ((GameSettingsEntity) -> GameSettingsEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var infoText by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(26.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(
                modifier = Modifier.padding(20.dp).heightIn(max = 580.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Settings", style = MaterialTheme.typography.headlineMedium, color = DeepNavyText)
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Close") }
                }

                SettingSwitch("Music", settings.musicEnabled) { onUpdateSettings { s -> s.copy(musicEnabled = it) } }
                SettingSwitch("Sound Effects", settings.soundEnabled) { onUpdateSettings { s -> s.copy(soundEnabled = it) } }
                SettingSwitch("Vibration", settings.vibrationEnabled) { onUpdateSettings { s -> s.copy(vibrationEnabled = it) } }
                SettingSwitch("Notifications", settings.notificationsEnabled) { onUpdateSettings { s -> s.copy(notificationsEnabled = it) } }

                Text("Aiming Sensitivity: ${String.format("%.1fx", settings.aimSensitivity)}", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = settings.aimSensitivity,
                    onValueChange = { v -> onUpdateSettings { s -> s.copy(aimSensitivity = v) } },
                    valueRange = 0.6f..1.5f
                )

                Text("Graphics Quality", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Low", "Medium", "High").forEach { q ->
                        FilterChip(
                            selected = settings.graphicsQuality == q,
                            onClick = { onUpdateSettings { s -> s.copy(graphicsQuality = q) } },
                            label = { Text(q) }
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = { infoText = "Privacy Policy: Bubbloza stores your game progress locally on your device without selling personal data." }) {
                        Text("Privacy")
                    }
                    TextButton(onClick = { infoText = "Terms & Support: Enjoy 500 levels offline! Contact support via your app store listing." }) {
                        Text("Terms & Support")
                    }
                    TextButton(onClick = { infoText = "Restore Purchases: Connect Google Play Billing in production builds to restore eligible non-consumable items." }) {
                        Text("Restore")
                    }
                }
            }
        }
    }

    infoText?.let { msg ->
        AlertDialog(
            onDismissRequest = { infoText = null },
            title = { Text("Information") },
            text = { Text(msg) },
            confirmButton = { TextButton(onClick = { infoText = null }) { Text("OK") } }
        )
    }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = DeepNavyText)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun LocalLeaderboardDialog(
    profile: PlayerProfileEntity,
    entries: List<LocalLeaderboardEntity>,
    onDismiss: () -> Unit
) {
    var selectedIdx by remember { mutableIntStateOf(0) }
    val types = TournamentType.entries
    val selectedType = types[selectedIdx]

    Dialog(onDismissRequest = onDismiss) {
        Card(shape = RoundedCornerShape(26.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
            Column(
                modifier = Modifier.padding(18.dp).heightIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Local Leaderboard", style = MaterialTheme.typography.headlineMedium, color = DeepNavyText)
                        Text("Offline device records (online tournaments require server sync)", style = MaterialTheme.typography.labelSmall, color = MutedSlateText)
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Close") }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    types.take(3).forEachIndexed { idx, t ->
                        FilterChip(
                            selected = selectedIdx == idx,
                            onClick = { selectedIdx = idx },
                            label = { Text(t.title.split(" ").first()) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                val metricValue = when (selectedType) {
                    TournamentType.HIGHEST_SCORE -> profile.bestSingleScore
                    TournamentType.MOST_POPPED -> profile.totalBubblesPopped
                    TournamentType.FASTEST_CLEAR -> profile.fastestClearSec
                    TournamentType.BOSS_CHALLENGE -> profile.totalBossesDefeated
                    TournamentType.WEEKLY_STARS -> profile.totalStars
                }
                Surface(shape = RoundedCornerShape(14.dp), color = SkyBlue.copy(alpha = 0.12f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Your ${selectedType.metricLabel}:", style = MaterialTheme.typography.titleMedium, color = DeepNavyText)
                        Text("$metricValue", style = MaterialTheme.typography.titleLarge, color = SkyBlue, fontWeight = FontWeight.Bold)
                    }
                }

                val filtered = entries.filter { it.tournamentType == selectedType.name || selectedType == TournamentType.HIGHEST_SCORE }
                if (filtered.isEmpty()) {
                    Text(
                        "No local runs recorded yet for this category. Complete levels to post your personal bests!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlateText,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(filtered.take(15)) { i, row ->
                            Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFFF8FAFC)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("#${i + 1} ${row.playerName}", style = MaterialTheme.typography.titleMedium, color = DeepNavyText)
                                    Text("${row.value}", style = MaterialTheme.typography.titleMedium, color = BubblozaPurple)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.GameSettingsEntity
import com.example.data.InventoryItemEntity
import com.example.engine.BubblePhysicsEngine
import com.example.engine.GameOutcome
import com.example.model.BoosterType
import com.example.model.GameMode
import com.example.ui.components.ArcadeGradientButton
import com.example.ui.components.renderBubbleBoard
import com.example.ui.theme.BubblozaOrange
import com.example.ui.theme.BubblozaPink
import com.example.ui.theme.BubblozaPurple
import com.example.ui.theme.BubblozaTurquoise
import com.example.ui.theme.BubblozaYellow
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DeepNavyText
import com.example.ui.theme.GemCyan
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.MutedSlateText
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessGreen
import com.example.viewmodel.GameplayViewModel
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun GameplayScreen(
    viewModel: GameplayViewModel,
    equippedCannonId: String,
    equippedSkinId: String,
    inventory: Map<String, InventoryItemEntity>,
    settings: GameSettingsEntity,
    onUpdateSettings: ((GameSettingsEntity) -> GameSettingsEntity) -> Unit,
    onNotify: (String) -> Unit,
    onNextLevel: (Int) -> Unit,
    onExitHome: () -> Unit
) {
    val session by viewModel.session.collectAsStateWithLifecycle()
    val victoryReward by viewModel.victoryReward.collectAsStateWithLifecycle()
    val state = session ?: return

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                viewModel.pauseGame()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    BackHandler {
        if (state.outcome == GameOutcome.PLAYING) {
            viewModel.pauseGame()
        } else {
            onExitHome()
        }
    }

    var pulsePhase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { ns ->
                pulsePhase = (ns / 1_000_000_000f)
            }
        }
    }

    val world = state.levelSpec.world

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(world.topGradient, world.bottomGradient)))
            .testTag("gameplay_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Game HUD
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { viewModel.pauseGame() },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.92f))
                        .testTag("pause_button")
                ) {
                    Icon(Icons.Filled.Pause, contentDescription = "Pause", tint = DeepNavyText)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f).padding(horizontal = 8.dp)) {
                    Text(
                        text = state.levelSpec.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = DeepNavyText,
                        maxLines = 1
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Score: ${state.score}",
                            style = MaterialTheme.typography.labelLarge,
                            color = SkyBlue
                        )
                        if (state.levelSpec.mode == GameMode.RESCUE) {
                            val left = state.grid.count { it.hasCritter }
                            Text(
                                text = "Critters Left: $left",
                                style = MaterialTheme.typography.labelMedium,
                                color = BubblozaPink
                            )
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.94f),
                    shadowElevation = 2.dp
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        val counterText = when (state.levelSpec.mode) {
                            GameMode.TIME_ATTACK -> "${state.timeRemainingSec.toInt()}s"
                            GameMode.ENDLESS, GameMode.SURVIVAL -> "Wave ${state.survivalWave}"
                            else -> "${state.shotsRemaining}"
                        }
                        val counterLabel = when (state.levelSpec.mode) {
                            GameMode.TIME_ATTACK -> "TIME"
                            GameMode.ENDLESS, GameMode.SURVIVAL -> "MODE"
                            else -> "SHOTS"
                        }
                        Text(counterText, style = MaterialTheme.typography.titleLarge, color = if (state.shotsRemaining <= 5) DangerRed else DeepNavyText)
                        Text(counterLabel, style = MaterialTheme.typography.labelSmall, color = MutedSlateText)
                    }
                }
            }

            // Boss Health Bar if Boss Battle
            state.levelSpec.boss?.let { boss ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.9f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 600.dp)
                        .padding(horizontal = 16.dp, vertical = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${boss.name} (${boss.title})", style = MaterialTheme.typography.labelLarge, color = DangerRed)
                            Text("${state.bossHp} / ${state.bossMaxHp} HP", style = MaterialTheme.typography.labelMedium, color = DeepNavyText)
                        }
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { (state.bossHp.toFloat() / state.bossMaxHp.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(6.dp)),
                            color = DangerRed,
                            trackColor = Color(0xFFFEE2E2)
                        )
                    }
                }
            }

            // Interactive 60 FPS Bubble Board Canvas
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                val density = LocalDensity.current
                val boardWidthPx = with(density) { maxWidth.toPx() }
                val boardHeightPx = with(density) { maxHeight.toPx() }
                // Fit normalized height (CANNON_Y + margin ~ 1.44) inside available aspect ratio
                val unitPx = minOf(boardWidthPx, boardHeightPx / 1.44f)

                Box(
                    modifier = Modifier
                        .size(
                            width = with(density) { unitPx.toDp() },
                            height = with(density) { (unitPx * 1.44f).toDp() }
                        )
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color.White.copy(alpha = 0.24f))
                        .border(2.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
                        .pointerInput(state.removeModeActive, state.outcome) {
                            detectDragGestures(
                                onDragStart = { pos ->
                                    viewModel.onAimDrag(pos.x / unitPx, pos.y / unitPx)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    viewModel.onAimDrag(change.position.x / unitPx, change.position.y / unitPx)
                                },
                                onDragEnd = { viewModel.onAimRelease() },
                                onDragCancel = { viewModel.onAimRelease() }
                            )
                        }
                        .pointerInput(state.removeModeActive, state.outcome) {
                            detectTapGestures { pos ->
                                val nx = pos.x / unitPx
                                val ny = pos.y / unitPx
                                val nextX = BubblePhysicsEngine.CANNON_X - BubblePhysicsEngine.BUBBLE_RADIUS * 3.1f
                                val nextY = BubblePhysicsEngine.CANNON_Y + BubblePhysicsEngine.BUBBLE_RADIUS * 0.35f
                                if (hypot(nx - nextX, ny - nextY) <= BubblePhysicsEngine.BUBBLE_DIAMETER * 1.4f ||
                                    hypot(nx - BubblePhysicsEngine.CANNON_X, ny - BubblePhysicsEngine.CANNON_Y) <= BubblePhysicsEngine.BUBBLE_DIAMETER * 1.2f
                                ) {
                                    viewModel.swapAmmo()
                                } else if (state.removeModeActive) {
                                    viewModel.onBoardTap(nx, ny)
                                } else {
                                    viewModel.onAimDrag(nx, ny)
                                    viewModel.onAimRelease()
                                }
                            }
                        }
                        .testTag("game_board_canvas")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        renderBubbleBoard(
                            state = state,
                            cannonSkinId = equippedCannonId,
                            bubbleSkinId = equippedSkinId,
                            pulsePhase = pulsePhase
                        )
                    }

                    // Floating score texts
                    state.floatingTexts.forEach { ft ->
                        Text(
                            text = ft.text,
                            style = MaterialTheme.typography.labelLarge,
                            color = ft.color,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.offset {
                                IntOffset(
                                    (ft.x * unitPx - 36f).roundToInt(),
                                    (ft.y * unitPx).roundToInt()
                                )
                            }
                        )
                    }

                    // Combo & Special Activation Callouts
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AnimatedVisibility(
                            visible = state.comboBannerText != null,
                            enter = scaleIn() + fadeIn(),
                            exit = scaleOut() + fadeOut()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = BubblozaPurple.copy(alpha = 0.92f),
                                shadowElevation = 6.dp
                            ) {
                                Text(
                                    text = state.comboBannerText.orEmpty(),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = BubblozaYellow,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        AnimatedVisibility(
                            visible = state.specialActivationText != null,
                            enter = scaleIn() + fadeIn(),
                            exit = scaleOut() + fadeOut()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = BubblozaOrange.copy(alpha = 0.92f)
                            ) {
                                Text(
                                    text = state.specialActivationText.orEmpty(),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // Quick Swap Ammo chip at bottom-right of board
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.92f),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .size(46.dp)
                            .clickable { viewModel.swapAmmo() }
                            .testTag("swap_bubble_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.SwapHoriz, contentDescription = "Swap Bubble", tint = SkyBlue)
                        }
                    }
                }
            }

            // 8-Booster Action Strip
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().widthIn(max = 640.dp)
            ) {
                items(BoosterType.entries) { booster ->
                    val qty = inventory["BOOSTER:${booster.name}"]?.quantityOrLevel ?: 0
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (qty > 0) Color.White else Color.White.copy(alpha = 0.6f),
                        shadowElevation = if (qty > 0) 3.dp else 0.dp,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { viewModel.requestBooster(booster, onNotify) }
                            .testTag("booster_${booster.name.lowercase()}")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = booster.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = DeepNavyText,
                                maxLines = 1
                            )
                            Text(
                                text = "x$qty",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (qty > 0) SkyBlue else DangerRed,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Confirmation dialog for expensive boosters
        state.pendingConfirmBooster?.let { booster ->
            AlertDialog(
                onDismissRequest = { viewModel.dismissBoosterConfirm() },
                title = { Text("Use ${booster.title}?") },
                text = { Text("${booster.description}\nValue: ${booster.coinPrice} Coins. Activate now?") },
                confirmButton = {
                    Button(
                        onClick = { viewModel.activateBoosterConfirmed(booster) },
                        modifier = Modifier.testTag("confirm_booster_use")
                    ) { Text("Activate") }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissBoosterConfirm() }) { Text("Cancel") }
                }
            )
        }

        // Pause Overlay
        if (state.outcome == GameOutcome.PAUSED) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x990F172A)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .widthIn(max = 400.dp)
                        .testTag("pause_dialog")
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("PAUSED", style = MaterialTheme.typography.displayMedium, color = DeepNavyText)
                        PauseToggleRow(Icons.Filled.VolumeUp, "Sound Effects", settings.soundEnabled) {
                            onUpdateSettings { s -> s.copy(soundEnabled = it) }
                        }
                        PauseToggleRow(Icons.Filled.MusicNote, "Music", settings.musicEnabled) {
                            onUpdateSettings { s -> s.copy(musicEnabled = it) }
                        }
                        PauseToggleRow(Icons.Filled.Vibration, "Vibration", settings.vibrationEnabled) {
                            onUpdateSettings { s -> s.copy(vibrationEnabled = it) }
                        }
                        Spacer(Modifier.height(4.dp))
                        ArcadeGradientButton(
                            text = "Resume",
                            colors = listOf(SuccessGreen, BubblozaTurquoise),
                            icon = Icons.Filled.PlayArrow,
                            onClick = { viewModel.resumeGame() },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "resume_button"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.restartLevel() },
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Restart")
                            }
                            OutlinedButton(
                                onClick = onExitHome,
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                            ) {
                                Icon(Icons.Filled.Home, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Home")
                            }
                        }
                    }
                }
            }
        }

        // Victory Celebration Overlay
        if (state.outcome == GameOutcome.VICTORY) {
            val stars = victoryReward?.stars ?: state.starsPreview
            val coins = victoryReward?.coinsEarned ?: 60
            val gems = victoryReward?.gemsEarned ?: 0
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x990F172A)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(30.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .widthIn(max = 420.dp)
                        .testTag("victory_dialog")
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("LEVEL COMPLETED!", style = MaterialTheme.typography.headlineLarge, color = SuccessGreen, textAlign = TextAlign.Center)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (s in 1..3) {
                                Icon(
                                    Icons.Filled.Star,
                                    contentDescription = "Star $s",
                                    tint = if (s <= stars) BubblozaYellow else Color(0xFFE2E8F0),
                                    modifier = Modifier.size(46.dp)
                                )
                            }
                        }
                        Text("Total Score: ${state.score}", style = MaterialTheme.typography.headlineMedium, color = DeepNavyText)
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Surface(shape = RoundedCornerShape(14.dp), color = GoldCoin.copy(alpha = 0.16f)) {
                                Text("+$coins Coins", style = MaterialTheme.typography.titleLarge, color = DeepNavyText, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                            }
                            if (gems > 0) {
                                Surface(shape = RoundedCornerShape(14.dp), color = GemCyan.copy(alpha = 0.16f)) {
                                    Text("+$gems Gems", style = MaterialTheme.typography.titleLarge, color = DeepNavyText, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                                }
                            }
                        }
                        if (state.levelSpec.levelNumber < 500) {
                            ArcadeGradientButton(
                                text = "Next Level",
                                colors = listOf(SkyBlue, BubblozaPurple),
                                icon = Icons.Filled.ArrowForward,
                                onClick = { onNextLevel(state.levelSpec.levelNumber + 1) },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "victory_next_button"
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { viewModel.restartLevel() },
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                            ) { Text("Replay") }
                            OutlinedButton(
                                onClick = onExitHome,
                                modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
                            ) { Text("Home") }
                        }
                    }
                }
            }
        }

        // Defeat Overlay
        if (state.outcome == GameOutcome.DEFEAT) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x990F172A)),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    shape = RoundedCornerShape(30.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .widthIn(max = 420.dp)
                        .testTag("defeat_dialog")
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("LEVEL FAILED", style = MaterialTheme.typography.headlineLarge, color = DangerRed)
                        Text("Final Score: ${state.score}", style = MaterialTheme.typography.titleLarge, color = DeepNavyText)
                        Button(
                            onClick = {
                                viewModel.buyExtraMovesOnDefeat {
                                    onNotify("Need 150 Coins for +5 extra moves")
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = BubblozaOrange),
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                        ) {
                            Text("+5 Extra Moves (150 Coins)")
                        }
                        ArcadeGradientButton(
                            text = "Retry",
                            colors = listOf(SkyBlue, BubblozaPurple),
                            icon = Icons.Filled.Refresh,
                            onClick = { viewModel.restartLevel() },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "defeat_retry_button"
                        )
                        OutlinedButton(
                            onClick = onExitHome,
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                        ) { Text("Home") }
                    }
                }
            }
        }
    }
}

@Composable
private fun PauseToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = SkyBlue)
            Spacer(Modifier.width(10.dp))
            Text(label, style = MaterialTheme.typography.bodyLarge, color = DeepNavyText)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

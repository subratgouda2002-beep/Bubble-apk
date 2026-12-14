package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.BubblozaBottomNav
import com.example.ui.components.TopHudBar
import com.example.ui.screens.DailyRewardsDialog
import com.example.ui.screens.GameModesDialog
import com.example.ui.screens.GameplayScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LevelMapScreen
import com.example.ui.screens.LocalLeaderboardDialog
import com.example.ui.screens.LuckySpinDialog
import com.example.ui.screens.MissionsEventsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsDialog
import com.example.ui.screens.ShopScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.BubblozaTheme
import com.example.ui.theme.CloudWhite
import com.example.ui.theme.SkyBluePale
import com.example.viewmodel.AppDestination
import com.example.viewmodel.GameplayViewModel
import com.example.viewmodel.MainTab
import com.example.viewmodel.MainViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BubblozaTheme {
                BubblozaRootApp()
            }
        }
    }
}

@Composable
fun BubblozaRootApp(
    mainViewModel: MainViewModel = viewModel()
) {
    val destination by mainViewModel.destination.collectAsStateWithLifecycle()
    val profile by mainViewModel.profile.collectAsStateWithLifecycle()
    val levelRecords by mainViewModel.levelRecords.collectAsStateWithLifecycle()
    val inventory by mainViewModel.inventory.collectAsStateWithLifecycle()
    val missions by mainViewModel.missions.collectAsStateWithLifecycle()
    val achievements by mainViewModel.achievements.collectAsStateWithLifecycle()
    val rewardHistory by mainViewModel.rewardHistory.collectAsStateWithLifecycle()
    val leaderboard by mainViewModel.leaderboard.collectAsStateWithLifecycle()
    val settings by mainViewModel.settings.collectAsStateWithLifecycle()
    val selectedWorldIndex by mainViewModel.selectedWorldIndex.collectAsStateWithLifecycle()

    val showDailyRewards by mainViewModel.showDailyRewards.collectAsStateWithLifecycle()
    val showLuckySpin by mainViewModel.showLuckySpin.collectAsStateWithLifecycle()
    val showSettings by mainViewModel.showSettings.collectAsStateWithLifecycle()
    val showGameModes by mainViewModel.showGameModes.collectAsStateWithLifecycle()
    val showLeaderboard by mainViewModel.showLeaderboard.collectAsStateWithLifecycle()
    val lastChestResult by mainViewModel.lastChestResult.collectAsStateWithLifecycle()
    val statusMessage by mainViewModel.statusMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(statusMessage) {
        statusMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            mainViewModel.clearStatusMessage()
        }
    }

    val gameplayViewModel = remember(mainViewModel) {
        GameplayViewModel(mainViewModel.repository, mainViewModel.soundEngine)
    }

    when (val dest = destination) {
        is AppDestination.Splash -> {
            SplashScreen(onFinished = { mainViewModel.finishSplash() })
        }

        is AppDestination.Gameplay -> {
            LaunchedEffect(dest.levelNumber, dest.modeOverride, dest.seasonalEvent) {
                gameplayViewModel.startLevel(dest.levelNumber, dest.modeOverride, dest.seasonalEvent)
            }
            Box(modifier = Modifier.fillMaxSize()) {
                GameplayScreen(
                    viewModel = gameplayViewModel,
                    equippedCannonId = profile.equippedCannonId,
                    equippedSkinId = profile.equippedBubbleSkinId,
                    inventory = inventory,
                    settings = settings,
                    onUpdateSettings = { mainViewModel.updateSettings(it) },
                    onNotify = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                    onNextLevel = { nextLvl ->
                        mainViewModel.launchLevel(nextLvl, dest.modeOverride, dest.seasonalEvent)
                    },
                    onExitHome = { mainViewModel.exitGameplayTo(MainTab.HOME) }
                )
                SnackbarHost(hostState = snackbarHostState)
            }
        }

        is AppDestination.MainTabs -> {
            if (dest.tab != MainTab.HOME) {
                BackHandler { mainViewModel.selectTab(MainTab.HOME) }
            }

            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopHudBar(
                        profile = profile,
                        onAvatarClick = { mainViewModel.selectTab(MainTab.PROFILE) },
                        onSettingsClick = { mainViewModel.openSettings(true) }
                    )
                },
                bottomBar = {
                    BubblozaBottomNav(
                        selectedTab = dest.tab,
                        onSelectTab = { mainViewModel.selectTab(it) }
                    )
                },
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(SkyBluePale, CloudWhite)))
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    when (dest.tab) {
                        MainTab.HOME -> HomeScreen(
                            profile = profile,
                            onPlayCurrentLevel = { mainViewModel.launchLevel(profile.highestUnlockedLevel) },
                            onOpenGameModes = { mainViewModel.openGameModes(true) },
                            onOpenDailyRewards = { mainViewModel.openDailyRewards(true) },
                            onOpenLuckySpin = { mainViewModel.openLuckySpin(true) },
                            onNavigateTab = { mainViewModel.selectTab(it) },
                            onOpenLeaderboard = { mainViewModel.openLeaderboard(true) }
                        )
                        MainTab.LEVELS -> LevelMapScreen(
                            profile = profile,
                            levelRecords = levelRecords,
                            selectedWorldIndex = selectedWorldIndex,
                            onSelectWorld = { mainViewModel.selectWorld(it) },
                            onLaunchLevel = { lvl -> mainViewModel.launchLevel(lvl) }
                        )
                        MainTab.MISSIONS -> MissionsEventsScreen(
                            missions = missions,
                            achievements = achievements,
                            onClaimMission = { mainViewModel.claimMission(it) },
                            onClaimAchievement = { mainViewModel.claimAchievement(it) },
                            onPlaySeasonalEvent = { ev ->
                                mainViewModel.launchLevel(profile.highestUnlockedLevel, seasonalEvent = ev)
                            }
                        )
                        MainTab.SHOP -> ShopScreen(
                            profile = profile,
                            inventory = inventory,
                            rewardHistory = rewardHistory,
                            lastChestResult = lastChestResult,
                            onClearChestResult = { mainViewModel.clearChestResult() },
                            onBuyBooster = { mainViewModel.buyBooster(it) },
                            onUpgradeBooster = { mainViewModel.upgradeBooster(it) },
                            onBuyOrEquipCannon = { mainViewModel.buyOrEquipCannon(it) },
                            onBuyOrEquipSkin = { mainViewModel.buyOrEquipSkin(it) },
                            onOpenChest = { mainViewModel.openChest(it) }
                        )
                        MainTab.PROFILE -> ProfileScreen(
                            profile = profile,
                            achievements = achievements,
                            onSaveProfileMeta = { name, av -> mainViewModel.updateProfileMeta(name, av) },
                            onOpenDailyRewards = { mainViewModel.openDailyRewards(true) },
                            onOpenLuckySpin = { mainViewModel.openLuckySpin(true) },
                            onOpenLeaderboard = { mainViewModel.openLeaderboard(true) }
                        )
                    }
                }
            }
        }
    }

    if (showGameModes) {
        GameModesDialog(
            highestUnlockedLevel = profile.highestUnlockedLevel,
            onSelectMode = { mode -> mainViewModel.launchLevel(profile.highestUnlockedLevel, modeOverride = mode) },
            onDismiss = { mainViewModel.openGameModes(false) }
        )
    }

    if (showDailyRewards) {
        DailyRewardsDialog(
            profile = profile,
            onClaim = { mainViewModel.claimDailyReward() },
            onDismiss = { mainViewModel.openDailyRewards(false) }
        )
    }

    if (showLuckySpin) {
        LuckySpinDialog(
            profile = profile,
            onSpinRequest = { cb -> mainViewModel.triggerLuckySpin(cb) },
            onSpinAnimationFinished = { slice -> mainViewModel.announceSpinSettled(slice) },
            onDismiss = { mainViewModel.openLuckySpin(false) }
        )
    }

    if (showSettings) {
        SettingsDialog(
            settings = settings,
            onUpdateSettings = { mainViewModel.updateSettings(it) },
            onDismiss = { mainViewModel.openSettings(false) }
        )
    }

    if (showLeaderboard) {
        LocalLeaderboardDialog(
            profile = profile,
            entries = leaderboard,
            onDismiss = { mainViewModel.openLeaderboard(false) }
        )
    }
}

package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.PlayerProfileEntity
import com.example.ui.theme.BubblozaOrange
import com.example.ui.theme.BubblozaPink
import com.example.ui.theme.BubblozaPurple
import com.example.ui.theme.BubblozaTurquoise
import com.example.ui.theme.BubblozaYellow
import com.example.ui.theme.DeepNavyText
import com.example.ui.theme.GemCyan
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.SkyBlue
import com.example.viewmodel.MainTab

private val avatarPalette = listOf(
    SkyBlue, BubblozaPink, BubblozaPurple, BubblozaOrange,
    BubblozaTurquoise, BubblozaYellow, Color(0xFF22C55E), Color(0xFF6366F1)
)

private val avatarIcons = listOf(
    Icons.Filled.Face,
    Icons.Filled.Pets,
    Icons.Filled.RocketLaunch,
    Icons.Filled.Star,
    Icons.Filled.EmojiEvents,
    Icons.Filled.Favorite,
    Icons.Filled.Explore,
    Icons.Filled.Person
)

@Composable
fun PlayerAvatarBadge(
    avatarIndex: Int,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val idx = avatarIndex.coerceIn(0, avatarPalette.lastIndex)
    val bg = avatarPalette[idx]
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(bg, bg.copy(alpha = 0.72f))))
            .border(2.dp, Color.White, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = avatarIcons[idx],
            contentDescription = "Player avatar",
            tint = Color.White,
            modifier = Modifier.size(size * 0.56f)
        )
    }
}

@Composable
fun TopHudBar(
    profile: PlayerProfileEntity,
    onAvatarClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(Color.White.copy(alpha = 0.92f))
                .clickable(onClick = onAvatarClick)
                .padding(end = 12.dp, start = 4.dp, top = 4.dp, bottom = 4.dp)
                .testTag("hud_profile_pill")
        ) {
            PlayerAvatarBadge(avatarIndex = profile.avatarIndex, size = 38.dp)
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = profile.username,
                    style = MaterialTheme.typography.labelLarge,
                    color = DeepNavyText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Lv ${profile.playerLevel}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SkyBlue
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CurrencyChip(
                icon = Icons.Filled.MonetizationOn,
                value = formatCompact(profile.coins),
                tint = GoldCoin,
                tag = "hud_coins"
            )
            CurrencyChip(
                icon = Icons.Filled.Star,
                value = formatCompact(profile.gems),
                tint = GemCyan,
                tag = "hud_gems"
            )
            IconButton(
                onClick = onSettingsClick,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.92f))
                    .testTag("settings_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Settings",
                    tint = DeepNavyText
                )
            }
        }
    }
}

@Composable
fun CurrencyChip(
    icon: ImageVector,
    value: String,
    tint: Color,
    tag: String
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White.copy(alpha = 0.94f),
        shadowElevation = 2.dp,
        modifier = Modifier.testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = DeepNavyText,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun ArcadeGradientButton(
    text: String,
    colors: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    height: Dp = 54.dp,
    testTag: String = "arcade_btn"
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(height)
            .shadow(6.dp, RoundedCornerShape(24.dp), ambientColor = colors.first(), spotColor = colors.first())
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.horizontalGradient(colors))
            .border(2.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
fun BubblozaBottomNav(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    NavigationBar(
        containerColor = Color.White,
        tonalElevation = 8.dp,
        modifier = Modifier.navigationBarsPadding()
    ) {
        MainTab.entries.forEach { tab ->
            val selected = tab == selectedTab
            val icon = when (tab) {
                MainTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                MainTab.LEVELS -> if (selected) Icons.Filled.Map else Icons.Outlined.Map
                MainTab.MISSIONS -> if (selected) Icons.Filled.TaskAlt else Icons.Outlined.TaskAlt
                MainTab.SHOP -> if (selected) Icons.Filled.ShoppingBag else Icons.Outlined.ShoppingBag
                MainTab.PROFILE -> if (selected) Icons.Filled.Person else Icons.Outlined.Person
            }
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = { Icon(icon, contentDescription = tab.label) },
                label = {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = SkyBlue,
                    selectedTextColor = SkyBlue,
                    indicatorColor = SkyBlue.copy(alpha = 0.14f)
                ),
                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
            )
        }
    }
}

fun formatCompact(value: Int): String = when {
    value >= 1_000_000 -> String.format("%.1fM", value / 1_000_000f)
    value >= 10_000 -> String.format("%.1fK", value / 1_000f)
    else -> value.toString()
}

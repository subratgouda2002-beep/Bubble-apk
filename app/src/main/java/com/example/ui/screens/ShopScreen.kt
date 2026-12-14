package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.ChestOpenResult
import com.example.data.InventoryItemEntity
import com.example.data.PlayerProfileEntity
import com.example.data.RewardHistoryEntity
import com.example.model.BoosterType
import com.example.model.ChestType
import com.example.model.GameCatalog
import com.example.ui.theme.BubblozaOrange
import com.example.ui.theme.BubblozaPink
import com.example.ui.theme.BubblozaPurple
import com.example.ui.theme.BubblozaTurquoise
import com.example.ui.theme.DeepNavyText
import com.example.ui.theme.GemCyan
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.MutedSlateText
import com.example.ui.theme.SkyBlue
import com.example.ui.theme.SuccessGreen

@Composable
fun ShopScreen(
    profile: PlayerProfileEntity,
    inventory: Map<String, InventoryItemEntity>,
    rewardHistory: List<RewardHistoryEntity>,
    lastChestResult: ChestOpenResult?,
    onClearChestResult: () -> Unit,
    onBuyBooster: (BoosterType) -> Unit,
    onUpgradeBooster: (BoosterType) -> Unit,
    onBuyOrEquipCannon: (String) -> Unit,
    onBuyOrEquipSkin: (String) -> Unit,
    onOpenChest: (ChestType) -> Unit
) {
    val categories = listOf("Boosters", "Upgrades", "Cannons", "Skins", "Chests", "Packages")
    var selectedCat by remember { mutableIntStateOf(0) }
    var billingInfoPackage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("shop_screen"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            itemsIndexed(categories) { idx, title ->
                FilterChip(
                    selected = selectedCat == idx,
                    onClick = { selectedCat = idx },
                    label = { Text(title) },
                    modifier = Modifier.testTag("shop_cat_${title.lowercase()}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 620.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedCat) {
                0 -> {
                    item { Text("Power-Up Boosters", style = MaterialTheme.typography.titleLarge, color = DeepNavyText) }
                    items(BoosterType.entries) { booster ->
                        val qty = inventory["BOOSTER:${booster.name}"]?.quantityOrLevel ?: 0
                        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(44.dp).clip(CircleShape).background(SkyBlue.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) { Icon(Icons.Filled.Bolt, contentDescription = null, tint = SkyBlue) }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${booster.title} (Owned: $qty)", style = MaterialTheme.typography.titleMedium, color = DeepNavyText)
                                    Text(booster.description, style = MaterialTheme.typography.bodyMedium, color = MutedSlateText)
                                }
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = { onBuyBooster(booster) },
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldCoin, contentColor = DeepNavyText),
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("buy_${booster.name.lowercase()}")
                                ) {
                                    Text("${booster.coinPrice} C")
                                }
                            }
                        }
                    }
                }
                1 -> {
                    item { Text("Power-Up Upgrades (Level 1 → 5)", style = MaterialTheme.typography.titleLarge, color = DeepNavyText) }
                    items(BoosterType.entries) { booster ->
                        val lv = inventory["UPGRADE:${booster.name}"]?.quantityOrLevel ?: 1
                        val cost = booster.upgradeBaseCost * lv
                        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(44.dp).clip(CircleShape).background(BubblozaPurple.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) { Icon(Icons.Filled.Upgrade, contentDescription = null, tint = BubblozaPurple) }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${booster.title} • Lv $lv / 5", style = MaterialTheme.typography.titleMedium, color = DeepNavyText)
                                    Text("Current: ${booster.upgradeEffectText(lv)}", style = MaterialTheme.typography.bodyMedium, color = MutedSlateText)
                                    if (lv < 5) {
                                        Text("Next: ${booster.upgradeEffectText(lv + 1)}", style = MaterialTheme.typography.labelSmall, color = SkyBlue)
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = { onUpgradeBooster(booster) },
                                    enabled = lv < 5,
                                    colors = ButtonDefaults.buttonColors(containerColor = BubblozaPurple),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(if (lv >= 5) "MAX" else "$cost C")
                                }
                            }
                        }
                    }
                }
                2 -> {
                    item { Text("10 Cosmetic Cannons (Zero Pay-to-Win)", style = MaterialTheme.typography.titleLarge, color = DeepNavyText) }
                    items(GameCatalog.cannons) { cannon ->
                        val unlocked = cannon.id == "classic" || inventory["CANNON:${cannon.id}"]?.unlocked == true
                        val equipped = profile.equippedCannonId == cannon.id
                        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(Brush.radialGradient(listOf(cannon.accentColor, cannon.primaryColor)))
                                        .border(2.dp, Color.White, CircleShape)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cannon.name, style = MaterialTheme.typography.titleMedium, color = DeepNavyText)
                                    Text(cannon.unlockDescription, style = MaterialTheme.typography.bodyMedium, color = MutedSlateText)
                                }
                                Button(
                                    onClick = { onBuyOrEquipCannon(cannon.id) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = when {
                                            equipped -> SuccessGreen
                                            unlocked -> SkyBlue
                                            else -> BubblozaOrange
                                        }
                                    ),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(
                                        when {
                                            equipped -> "Equipped"
                                            unlocked -> "Equip"
                                            cannon.unlockCoins > 0 -> "${cannon.unlockCoins} C"
                                            else -> "${cannon.unlockGems} G"
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                3 -> {
                    item { Text("10 Bubble Skins Collection", style = MaterialTheme.typography.titleLarge, color = DeepNavyText) }
                    items(GameCatalog.bubbleSkins) { skin ->
                        val unlocked = skin.id == "classic" || inventory["SKIN:${skin.id}"]?.unlocked == true
                        val equipped = profile.equippedBubbleSkinId == skin.id
                        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(Brush.radialGradient(listOf(Color.White, skin.previewColor)))
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(skin.name, style = MaterialTheme.typography.titleMedium, color = DeepNavyText)
                                    Text(skin.styleTag, style = MaterialTheme.typography.bodyMedium, color = MutedSlateText)
                                }
                                Button(
                                    onClick = { onBuyOrEquipSkin(skin.id) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = when {
                                            equipped -> SuccessGreen
                                            unlocked -> SkyBlue
                                            else -> BubblozaPink
                                        }
                                    ),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Text(
                                        when {
                                            equipped -> "Equipped"
                                            unlocked -> "Equip"
                                            skin.unlockCoins > 0 -> "${skin.unlockCoins} C"
                                            else -> "${skin.unlockGems} G"
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                4 -> {
                    item {
                        Text(
                            "Your Keys: Wooden (${profile.woodenKeys}) • Golden (${profile.goldenKeys}) • Diamond (${profile.diamondKeys})",
                            style = MaterialTheme.typography.titleMedium,
                            color = DeepNavyText
                        )
                    }
                    items(ChestType.entries) { chest ->
                        val keyCount = when (chest) {
                            ChestType.WOODEN -> profile.woodenKeys
                            ChestType.GOLDEN -> profile.goldenKeys
                            ChestType.DIAMOND -> profile.diamondKeys
                        }
                        Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(50.dp).clip(RoundedCornerShape(14.dp)).background(chest.color.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) { Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = chest.color) }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(chest.title, style = MaterialTheme.typography.titleLarge, color = DeepNavyText)
                                    Text(
                                        if (keyCount > 0) "Keys available: $keyCount" else "Open for ${chest.gemCost} Gems",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MutedSlateText
                                    )
                                }
                                Button(
                                    onClick = { onOpenChest(chest) },
                                    colors = ButtonDefaults.buttonColors(containerColor = chest.color),
                                    modifier = Modifier.minimumInteractiveComponentSize().testTag("open_${chest.name.lowercase()}")
                                ) {
                                    Text(if (keyCount > 0) "Use Key" else "${chest.gemCost} G")
                                }
                            }
                        }
                    }
                    item {
                        Text("Recent Reward History", style = MaterialTheme.typography.titleMedium, color = DeepNavyText)
                    }
                    items(rewardHistory.take(8)) { h ->
                        Surface(shape = RoundedCornerShape(14.dp), color = Color.White) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(h.source, style = MaterialTheme.typography.labelLarge, color = DeepNavyText)
                                Text(h.summary, style = MaterialTheme.typography.bodyMedium, color = BubblozaTurquoise)
                            }
                        }
                    }
                }
                else -> {
                    item {
                        Surface(shape = RoundedCornerShape(16.dp), color = SkyBlue.copy(alpha = 0.12f)) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Info, contentDescription = null, tint = SkyBlue)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Store packages require Google Play Billing console product IDs in production. Virtual Coins & Gems earned in-game work immediately.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DeepNavyText
                                )
                            }
                        }
                    }
                    val packages = listOf(
                        "Starter Coin Pack (1,000 Coins)" to "Play Billing SKU: coins_1000",
                        "Small Coin Pack (5,000 Coins)" to "Play Billing SKU: coins_5000",
                        "Medium Coin Pack (12,000 Coins)" to "Play Billing SKU: coins_12000",
                        "Large Coin Pack (30,000 Coins)" to "Play Billing SKU: coins_30000",
                        "Mega Coin Pack (75,000 Coins)" to "Play Billing SKU: coins_75000",
                        "Gem Packs (50 / 150 / 400 / 1,000 / 2,500 Gems)" to "Play Billing SKU: gems_pack",
                        "Remove Ads / Cosmetic Bundle / Event Bundle" to "Play Billing SKU: premium_bundle"
                    )
                    items(packages) { (title, sku) ->
                        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(title, style = MaterialTheme.typography.titleMedium, color = DeepNavyText)
                                    Text(sku, style = MaterialTheme.typography.labelSmall, color = MutedSlateText)
                                }
                                OutlinedButton(
                                    onClick = { billingInfoPackage = title },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) { Text("Info") }
                            }
                        }
                    }
                }
            }
        }
    }

    lastChestResult?.let { res ->
        AlertDialog(
            onDismissRequest = onClearChestResult,
            title = { Text("${res.chestType.title} Opened!") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("+${res.coins} Coins", style = MaterialTheme.typography.titleLarge, color = GoldCoin)
                    Text("+${res.gems} Gems", style = MaterialTheme.typography.titleLarge, color = GemCyan)
                    res.booster?.let { Text("+1 ${it.title} Booster", style = MaterialTheme.typography.bodyLarge) }
                    res.skinId?.let { Text("Bonus Rare Skin Unlocked: $it!", style = MaterialTheme.typography.bodyLarge, color = BubblozaPink) }
                }
            },
            confirmButton = {
                Button(onClick = onClearChestResult) {
                    Icon(Icons.Filled.Check, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Collect")
                }
            }
        )
    }

    billingInfoPackage?.let { pkg ->
        AlertDialog(
            onDismissRequest = { billingInfoPackage = null },
            title = { Text("Google Play Billing Required") },
            text = {
                Text("$pkg uses Google Play Billing for real-money purchase verification and acknowledgement. Connect your Play Console merchant SKU to enable live checkout.")
            },
            confirmButton = {
                TextButton(onClick = { billingInfoPackage = null }) { Text("Got it") }
            }
        )
    }
}

package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AccessoryItem
import com.example.data.FighterConfig
import com.example.data.MutationItem
import com.example.data.PlayerProgress
import com.example.data.ShowLoreCatalog
import com.example.game.StickmanPreviewCanvas
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CrimsonBlaze
import com.example.ui.theme.CrispBone
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SolarGold

@Composable
fun MetaHubScreens(
    initialTab: Int,
    progress: PlayerProgress,
    playerFighter: FighterConfig?,
    canClaimDaily: Boolean,
    onBuyOrEquipAccessory: (AccessoryItem) -> Unit,
    onBuyOrEquipMutation: (MutationItem) -> Unit,
    onBuyPotion: () -> Unit,
    onBuyMoneyBoost: () -> Unit,
    onBuyStrengthBoost: () -> Unit,
    onToggleHighGraphics: () -> Unit,
    onUnlockPremiumPass: () -> Unit,
    onClaimPassTier: (Int, Boolean) -> Unit,
    onClaimDaily: () -> Unit,
    onClaimQuest: (String) -> Unit,
    onClaimEgg: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var tab by remember(initialTab) { mutableIntStateOf(initialTab) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.size(38.dp).testTag("meta_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CrispBone)
                }
                Text("ARMORY, PASS & REWARDS", style = MaterialTheme.typography.titleLarge, color = CrispBone, fontWeight = FontWeight.Bold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TabPill("CUSTOMIZE", tab == 0, ElectricCyan) { tab = 0 }
                TabPill("POTIONS & BOOSTS", tab == 1, EmeraldPulse) { tab = 1 }
                TabPill("BATTLE PASS", tab == 2, SolarGold) { tab = 2 }
                TabPill("QUESTS & DAILY", tab == 3, NeonViolet) { tab = 3 }
                Surface(shape = RoundedCornerShape(4.dp), color = CharcoalSurface, border = BorderStroke(1.dp, SolarGold)) {
                    Text(
                        text = if (progress.infiniteCoins) "∞ COINS" else "${progress.coins}c",
                        style = MaterialTheme.typography.labelLarge,
                        color = SolarGold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        when (tab) {
            0 -> CustomizeTab(progress, playerFighter, onBuyOrEquipAccessory, onBuyOrEquipMutation, onToggleHighGraphics)
            1 -> PotionsTab(progress, onBuyPotion, onBuyMoneyBoost, onBuyStrengthBoost)
            2 -> BattlePassTab(progress, onUnlockPremiumPass, onClaimPassTier)
            else -> QuestsDailyTab(progress, canClaimDaily, onClaimDaily, onClaimQuest, onClaimEgg)
        }
    }
}

@Composable
private fun CustomizeTab(
    progress: PlayerProgress,
    playerFighter: FighterConfig?,
    onAccessory: (AccessoryItem) -> Unit,
    onMutation: (MutationItem) -> Unit,
    onToggleHighGraphics: () -> Unit
) {
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = CharcoalSurface,
            border = BorderStroke(1.dp, OutlineSubtle),
            modifier = Modifier.weight(0.36f).fillMaxHeight()
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(playerFighter?.name?.uppercase() ?: "FIGHTER", style = MaterialTheme.typography.titleMedium, color = ElectricCyan, fontWeight = FontWeight.Bold)
                if (playerFighter != null) {
                    StickmanPreviewCanvas(
                        fighter = playerFighter,
                        accessory = progress.accessoryEnum,
                        mutation = progress.mutationEnum,
                        highGraphics = progress.highGraphics,
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("High Graphics", style = MaterialTheme.typography.bodySmall, color = CrispBone)
                    Switch(checked = progress.highGraphics, onCheckedChange = { onToggleHighGraphics() })
                }
            }
        }

        LazyColumn(modifier = Modifier.weight(0.64f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            item { Text("ACCESSORIES", style = MaterialTheme.typography.labelLarge, color = SolarGold) }
            items(AccessoryItem.entries) { acc ->
                val owned = acc.id in progress.ownedAccessories || acc == AccessoryItem.NONE
                val equipped = progress.equippedAccessory == acc.id
                ItemActionRow(
                    title = acc.displayName,
                    subtitle = acc.description,
                    accent = acc.accentColor,
                    btnText = when {
                        equipped -> "EQUIPPED"
                        owned -> "EQUIP"
                        else -> "BUY ${acc.priceCoins}c"
                    },
                    highlighted = equipped
                ) { onAccessory(acc) }
            }
            item { Spacer(Modifier.height(6.dp)); Text("MUTATIONS", style = MaterialTheme.typography.labelLarge, color = NeonViolet) }
            items(MutationItem.entries) { mut ->
                val owned = mut.id in progress.ownedMutations || mut == MutationItem.NONE
                val equipped = progress.equippedMutation == mut.id
                ItemActionRow(
                    title = mut.displayName,
                    subtitle = mut.perkSummary,
                    accent = if (mut.auraTint == Color.Transparent) MutedSlate else mut.auraTint,
                    btnText = when {
                        equipped -> "ACTIVE"
                        owned -> "EQUIP"
                        else -> "MUTATE ${mut.priceCoins}c"
                    },
                    highlighted = equipped
                ) { onMutation(mut) }
            }
        }
    }
}

@Composable
private fun PotionsTab(
    progress: PlayerProgress,
    onBuyPotion: () -> Unit,
    onBuyMoney: () -> Unit,
    onBuyStrength: () -> Unit
) {
    val (eventTitle, eventSub, eventMult) = ShowLoreCatalog.currentHolidayBanner()
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = CharcoalSurface,
            border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text("$eventTitle (${eventMult}x COINS)", style = MaterialTheme.typography.titleMedium, color = SolarGold, fontWeight = FontWeight.Bold)
                Text(eventSub, style = MaterialTheme.typography.bodySmall, color = CrispBone)
            }
        }
        Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ShopPotionCard("HEALING POTION", "Tap H in battle to restore 42% HP!\nOwned: ${progress.healingPotions}", 90, EmeraldPulse, Modifier.weight(1f).fillMaxHeight(), onBuyPotion)
            ShopPotionCard("2X MONEY BOOST", "Doubles match coin rewards!\nRemaining Matches: ${progress.moneyBoostMatches}", 140, SolarGold, Modifier.weight(1f).fillMaxHeight(), onBuyMoney)
            ShopPotionCard("2X STRENGTH ELIXIR", "Doubles attack damage for 1 match!\nRemaining Matches: ${progress.strengthBoostMatches}", 160, CrimsonBlaze, Modifier.weight(1f).fillMaxHeight(), onBuyStrength)
        }
    }
}

@Composable
private fun ShopPotionCard(title: String, body: String, price: Int, accent: Color, modifier: Modifier, onBuy: () -> Unit) {
    Surface(shape = RoundedCornerShape(6.dp), color = CharcoalSurface, border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)), modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = accent, fontWeight = FontWeight.Bold)
                Text(body, style = MaterialTheme.typography.bodySmall, color = CrispBone)
            }
            Button(
                onClick = onBuy,
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = ObsidianBg),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("BUY • ${price}c", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun BattlePassTab(
    progress: PlayerProgress,
    onUnlockPremium: () -> Unit,
    onClaimTier: (Int, Boolean) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text("SEASON 1 PASS • ${progress.battlePassXp} BP XP", style = MaterialTheme.typography.titleMedium, color = SolarGold, fontWeight = FontWeight.Bold)
                LinearProgressIndicator(
                    progress = { (progress.battlePassXp / 1500f).coerceIn(0f, 1f) },
                    color = SolarGold,
                    trackColor = OutlineSubtle,
                    modifier = Modifier.fillMaxWidth().height(6.dp).padding(top = 2.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            if (!progress.battlePassPremium) {
                Button(
                    onClick = onUnlockPremium,
                    colors = ButtonDefaults.buttonColors(containerColor = SolarGold, contentColor = ObsidianBg),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text("UNLOCK PREMIUM • 600c", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            } else {
                Text("PREMIUM ACTIVE", style = MaterialTheme.typography.labelLarge, color = EmeraldPulse)
            }
        }

        LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(ShowLoreCatalog.battlePassTiers) { tier ->
                val unlocked = progress.battlePassXp >= tier.requiredXp
                val freeKey = "free_${tier.tier}"
                val premKey = "prem_${tier.tier}"
                val freeClaimed = freeKey in progress.claimedPassTiers
                val premClaimed = premKey in progress.claimedPassTiers
                Surface(shape = RoundedCornerShape(6.dp), color = CharcoalSurface, border = BorderStroke(1.dp, if (unlocked) SolarGold else OutlineSubtle), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("T${tier.tier}\n${tier.requiredXp}XP", style = MaterialTheme.typography.labelSmall, color = SolarGold, fontWeight = FontWeight.Bold)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("FREE: ${tier.freeLabel}", style = MaterialTheme.typography.bodySmall, color = CrispBone)
                            Text("PREMIUM: ${tier.premiumLabel}", style = MaterialTheme.typography.bodySmall, color = NeonViolet)
                        }
                        Button(
                            onClick = { onClaimTier(tier.tier, false) },
                            enabled = unlocked && !freeClaimed,
                            shape = RoundedCornerShape(4.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg)
                        ) {
                            Text(if (freeClaimed) "CLAIMED" else "FREE", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { onClaimTier(tier.tier, true) },
                            enabled = unlocked && progress.battlePassPremium && !premClaimed,
                            shape = RoundedCornerShape(4.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SolarGold, contentColor = ObsidianBg)
                        ) {
                            Text(if (premClaimed) "CLAIMED" else "PREM", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestsDailyTab(
    progress: PlayerProgress,
    canClaimDaily: Boolean,
    onClaimDaily: () -> Unit,
    onClaimQuest: (String) -> Unit,
    onClaimEgg: (String) -> Unit
) {
    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            val nextDayIdx = (progress.claimedDailyDay % 7)
            val daily = ShowLoreCatalog.dailyRewards[nextDayIdx]
            Surface(shape = RoundedCornerShape(6.dp), color = CharcoalSurface, border = BorderStroke(1.2.dp, SolarGold), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("DAILY REWARD • DAY ${daily.day}/7: ${daily.title}", style = MaterialTheme.typography.titleMedium, color = SolarGold, fontWeight = FontWeight.Bold)
                        Text("+${daily.coins}c" + if (daily.potions > 0) " • +${daily.potions} Potions" else "", style = MaterialTheme.typography.bodySmall, color = CrispBone)
                    }
                    Button(
                        onClick = onClaimDaily,
                        enabled = canClaimDaily,
                        colors = ButtonDefaults.buttonColors(containerColor = SolarGold, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(if (canClaimDaily) "CLAIM DAILY" else "CLAIMED TODAY", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
            }
        }
        item { Text("EMMANUEL'S QUEST BOARD", style = MaterialTheme.typography.labelLarge, color = ElectricCyan) }
        items(ShowLoreCatalog.quests) { q ->
            val done = q.checkCompleted(progress)
            val claimed = q.id in progress.completedQuests
            ItemActionRow(
                title = "${q.title} (${q.authorTag})",
                subtitle = "${q.description} • +${q.rewardCoins}c / +${q.rewardXp} XP",
                accent = if (done) EmeraldPulse else ElectricCyan,
                btnText = when {
                    claimed -> "CLAIMED"
                    done -> "CLAIM"
                    else -> "LOCKED"
                },
                highlighted = claimed,
                enabled = done && !claimed
            ) { onClaimQuest(q.id) }
        }
        item { Text("EASTER EGGS", style = MaterialTheme.typography.labelLarge, color = NeonViolet) }
        items(ShowLoreCatalog.easterEggs) { egg ->
            val claimed = egg.id in progress.claimedEasterEggs
            val autoUnlock = egg.id == "egg_high_gfx" && progress.highGraphics && progress.equippedMutation != "NONE"
            ItemActionRow(
                title = egg.title,
                subtitle = "${egg.hint} (+${egg.rewardCoins}c)",
                accent = NeonViolet,
                btnText = if (claimed) "FOUND!" else if (autoUnlock) "CLAIM" else "HINT",
                highlighted = claimed,
                enabled = !claimed && autoUnlock
            ) { onClaimEgg(egg.id) }
        }
    }
}

@Composable
private fun ItemActionRow(
    title: String,
    subtitle: String,
    accent: Color,
    btnText: String,
    highlighted: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = CharcoalSurface,
        border = BorderStroke(1.dp, if (highlighted) accent else OutlineSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = accent, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MutedSlate, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Button(
                onClick = onClick,
                enabled = enabled,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (highlighted) EmeraldPulse else accent,
                    contentColor = ObsidianBg
                ),
                shape = RoundedCornerShape(4.dp)
            ) {
                Text(btnText, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
        }
    }
}

package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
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
import com.example.data.DuelMatchDoc
import com.example.data.FighterConfig
import com.example.data.LiveEventDoc
import com.example.data.LiveStockDropDoc
import com.example.data.PlayerProgress
import com.example.data.RankedProfileDoc
import com.example.data.ShowLoreCatalog
import com.example.data.TradeListingDoc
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
fun OnlineServerScreen(
    initialTab: Int,
    currentUid: String,
    isGuest: Boolean,
    isVerifiedAdmin: Boolean,
    progress: PlayerProgress,
    roster: List<FighterConfig>,
    leaderboard: List<RankedProfileDoc>,
    openDuels: List<DuelMatchDoc>,
    openTrades: List<TradeListingDoc>,
    liveEvents: List<LiveEventDoc>,
    liveStock: List<LiveStockDropDoc>,
    statusBanner: String?,
    onQuickRankedDuel: (RankedProfileDoc?) -> Unit,
    onCreateOpenDuel: () -> Unit,
    onAcceptDuel: (DuelMatchDoc) -> Unit,
    onPostTrade: (fighter: FighterConfig, askingCoins: Int) -> Unit,
    onBuyTrade: (TradeListingDoc) -> Unit,
    onCancelTrade: (TradeListingDoc) -> Unit,
    onBuyLiveStock: (LiveStockDropDoc) -> Unit,
    onAdminDropStock: (fighter: FighterConfig, price: Int, stock: Int, note: String) -> Unit,
    onAdminPublishEvent: (title: String, subtitle: String, versionTag: String, fighterId: String) -> Unit,
    onAdminGrantPack: () -> Unit,
    onAdminUnlockShowCast: () -> Unit,
    onToggleHitboxes: () -> Unit,
    onSwitchToGoogleSignIn: () -> Unit,
    onOpenCodeDialog: () -> Unit = {},
    onOpenAdminPanel: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var tab by remember(initialTab, progress.adminMenuUnlocked) {
        mutableIntStateOf(if (initialTab == 3 && !progress.adminMenuUnlocked) 3 else initialTab)
    }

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
                IconButton(onClick = onBack, modifier = Modifier.size(38.dp).testTag("online_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CrispBone)
                }
                Text("ONLINE ARENA & LIVE SERVER", style = MaterialTheme.typography.titleLarge, color = CrispBone, fontWeight = FontWeight.Bold)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                TabPill("DUELS & RANK", tab == 0, ElectricCyan) { tab = 0 }
                TabPill("TRADING", tab == 1, SolarGold) { tab = 1 }
                TabPill("LIVE DROPS", tab == 2, CrimsonBlaze) { tab = 2 }
                if (progress.adminMenuUnlocked) {
                    TabPill("DEV / ADMIN", tab == 3, NeonViolet) { tab = 3 }
                }
                Surface(shape = RoundedCornerShape(4.dp), color = CharcoalSurface, border = BorderStroke(1.dp, SolarGold)) {
                    Text("${progress.coins}c • ${progress.rankPoints} RP", style = MaterialTheme.typography.labelSmall, color = SolarGold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
                }
            }
        }

        if (isGuest) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = SolarGold.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, SolarGold),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("GUEST MODE (OFFLINE)", style = MaterialTheme.typography.labelLarge, color = SolarGold, fontWeight = FontWeight.Bold)
                        Text("Quick Duel works locally. Sign in with Google for Ranked, Trading & Live Drops!", style = MaterialTheme.typography.bodySmall, color = CrispBone, fontSize = 10.sp)
                    }
                    Button(
                        onClick = onSwitchToGoogleSignIn,
                        colors = ButtonDefaults.buttonColors(containerColor = SolarGold, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.testTag("online_guest_signin_button")
                    ) {
                        Text("SIGN IN", fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                    }
                }
            }
        }

        if (statusBanner != null) {
            Surface(shape = RoundedCornerShape(4.dp), color = ElectricCyan.copy(alpha = 0.14f), border = BorderStroke(1.dp, ElectricCyan), modifier = Modifier.fillMaxWidth()) {
                Text(statusBanner, style = MaterialTheme.typography.bodySmall, color = ElectricCyan, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
            }
        }

        when (tab) {
            0 -> DuelsRankedTab(currentUid, progress, leaderboard, openDuels, onQuickRankedDuel, onCreateOpenDuel, onAcceptDuel)
            1 -> TradingServerTab(currentUid, progress, roster, openTrades, onPostTrade, onBuyTrade, onCancelTrade)
            2 -> LiveEventsStockTab(progress, liveEvents, liveStock, onBuyLiveStock)
            else -> if (progress.adminMenuUnlocked) {
                DevAdminTab(isVerifiedAdmin, progress, roster, onAdminDropStock, onAdminPublishEvent, onAdminGrantPack, onAdminUnlockShowCast, onToggleHitboxes, onOpenAdminPanel)
            } else {
                DevPanelLockedNotice(onOpenCodeDialog)
            }
        }
    }
}

@Composable
private fun DuelsRankedTab(
    currentUid: String,
    progress: PlayerProgress,
    leaderboard: List<RankedProfileDoc>,
    openDuels: List<DuelMatchDoc>,
    onQuickDuel: (RankedProfileDoc?) -> Unit,
    onCreateDuel: () -> Unit,
    onAcceptDuel: (DuelMatchDoc) -> Unit
) {
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(modifier = Modifier.weight(0.52f).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onQuickDuel(leaderboard.firstOrNull { it.userId != currentUid }) },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonBlaze, contentColor = CrispBone),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.weight(1f).height(44.dp).testTag("quick_duel_button")
                ) {
                    Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("QUICK DUEL", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onCreateDuel,
                    border = BorderStroke(1.dp, ElectricCyan),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Text("HOST OPEN DUEL", color = ElectricCyan, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }
            Text("OPEN DUEL CHALLENGES (NO CODES NEEDED)", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
            LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(openDuels, key = { it.id }) { duel ->
                    val isMine = duel.userId == currentUid
                    Surface(shape = RoundedCornerShape(6.dp), color = CharcoalSurface, border = BorderStroke(1.dp, OutlineSubtle), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${duel.challengerName} • ${duel.challengerFighterId.removePrefix("show_").uppercase()}", style = MaterialTheme.typography.titleMedium, color = CrispBone, fontSize = 13.sp)
                                Text(if (isMine) "Waiting for opponent..." else "Tap Fight to enter Ranked 1v1!", style = MaterialTheme.typography.bodySmall, color = MutedSlate, fontSize = 10.sp)
                            }
                            Button(
                                onClick = { onAcceptDuel(duel) },
                                colors = ButtonDefaults.buttonColors(containerColor = if (isMine) SolarGold else ElectricCyan, contentColor = ObsidianBg),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(if (isMine) "SPAR" else "ACCEPT DUEL", fontWeight = FontWeight.Bold, fontSize = 10.sp)
                            }
                        }
                    }
                }
            }
        }

        Column(modifier = Modifier.weight(0.48f).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("RANKED LEADERBOARD (YOUR RP: ${progress.rankPoints})", style = MaterialTheme.typography.labelSmall, color = SolarGold)
            LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                items(leaderboard, key = { it.id }) { prof ->
                    val idx = leaderboard.indexOf(prof) + 1
                    Surface(shape = RoundedCornerShape(6.dp), color = CharcoalSurface, border = BorderStroke(1.dp, if (prof.userId == currentUid) ElectricCyan else OutlineSubtle), modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("#$idx  ${prof.fighterName}", style = MaterialTheme.typography.titleMedium, color = CrispBone, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Lv.${prof.level} • ${prof.wins} Wins", style = MaterialTheme.typography.bodySmall, color = MutedSlate, fontSize = 10.sp)
                            }
                            Text("${prof.rankPoints} RP", style = MaterialTheme.typography.labelLarge, color = SolarGold, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TradingServerTab(
    currentUid: String,
    progress: PlayerProgress,
    roster: List<FighterConfig>,
    openTrades: List<TradeListingDoc>,
    onPostTrade: (FighterConfig, Int) -> Unit,
    onBuyTrade: (TradeListingDoc) -> Unit,
    onCancelTrade: (TradeListingDoc) -> Unit
) {
    val ownedFighters = remember(roster, progress.ownedFighterIds) {
        roster.filter { it.id in progress.ownedFighterIds }
    }
    var postIdx by remember { mutableIntStateOf(0) }
    var askPriceText by remember { mutableStateOf("200") }
    val pickedFighter = ownedFighters.getOrNull(postIdx.coerceIn(0, (ownedFighters.size - 1).coerceAtLeast(0)))

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(shape = RoundedCornerShape(6.dp), color = CharcoalSurface, border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.6f)), modifier = Modifier.weight(0.36f).fillMaxSize()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("POST TO TRADING SERVER", style = MaterialTheme.typography.titleMedium, color = SolarGold, fontWeight = FontWeight.Bold)
                Text("Fighter: ${pickedFighter?.name ?: "None"}", style = MaterialTheme.typography.bodyMedium, color = CrispBone)
                OutlinedButton(onClick = { if (ownedFighters.isNotEmpty()) postIdx = (postIdx + 1) % ownedFighters.size }, shape = RoundedCornerShape(4.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("CYCLE OWNED FIGHTER", color = ElectricCyan, fontSize = 11.sp)
                }
                OutlinedTextField(
                    value = askPriceText,
                    onValueChange = { askPriceText = it.filter { ch -> ch.isDigit() }.take(5) },
                    label = { Text("Asking Coins", fontSize = 11.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SolarGold, unfocusedBorderColor = OutlineSubtle, focusedTextColor = CrispBone, unfocusedTextColor = CrispBone),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        val fighter = pickedFighter ?: return@Button
                        val coins = askPriceText.toIntOrNull()?.coerceIn(10, 50000) ?: 200
                        onPostTrade(fighter, coins)
                    },
                    enabled = pickedFighter != null,
                    colors = ButtonDefaults.buttonColors(containerColor = SolarGold, contentColor = ObsidianBg),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("LIST FIGHTER", fontWeight = FontWeight.Bold)
                }
            }
        }

        LazyColumn(modifier = Modifier.weight(0.64f).fillMaxSize(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(openTrades, key = { it.id }) { trade ->
                val isMine = trade.sellerUid == currentUid
                Surface(shape = RoundedCornerShape(6.dp), color = CharcoalSurface, border = BorderStroke(1.dp, OutlineSubtle), modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(trade.offeredItemLabel, style = MaterialTheme.typography.titleMedium, color = CrispBone, fontSize = 13.sp)
                            Text("Seller: ${trade.sellerName}", style = MaterialTheme.typography.bodySmall, color = MutedSlate, fontSize = 10.sp)
                        }
                        if (isMine) {
                            OutlinedButton(onClick = { onCancelTrade(trade) }, border = BorderStroke(1.dp, CrimsonBlaze), shape = RoundedCornerShape(4.dp)) {
                                Text("CANCEL", color = CrimsonBlaze, fontSize = 10.sp)
                            }
                        } else {
                            Button(
                                onClick = { onBuyTrade(trade) },
                                enabled = progress.coins >= trade.askingCoins,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse, contentColor = ObsidianBg),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text("BUY ${trade.askingCoins}c", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveEventsStockTab(
    progress: PlayerProgress,
    liveEvents: List<LiveEventDoc>,
    liveStock: List<LiveStockDropDoc>,
    onBuyLiveStock: (LiveStockDropDoc) -> Unit
) {
    val (holTitle, holSub, holMult) = ShowLoreCatalog.currentHolidayBanner()
    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            Surface(shape = RoundedCornerShape(6.dp), color = CrimsonBlaze.copy(alpha = 0.16f), border = BorderStroke(1.2.dp, SolarGold), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(ShowLoreCatalog.ADMIN_ABUSE_SCHEDULE, style = MaterialTheme.typography.titleMedium, color = SolarGold, fontWeight = FontWeight.ExtraBold)
                    if (progress.globalAnnouncementText.isNotBlank()) {
                        Text(progress.globalAnnouncementText, style = MaterialTheme.typography.bodySmall, color = ElectricCyan, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(6.dp), color = CharcoalSurface, border = BorderStroke(1.2.dp, SolarGold), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("$holTitle • ${holMult}x COINS", style = MaterialTheme.typography.titleMedium, color = SolarGold, fontWeight = FontWeight.Bold)
                    Text(holSub, style = MaterialTheme.typography.bodySmall, color = CrispBone)
                }
            }
        }
        items(liveEvents, key = { it.id }) { ev ->
            Surface(shape = RoundedCornerShape(6.dp), color = CharcoalSurface, border = BorderStroke(1.dp, ElectricCyan), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text("[${ev.versionTag}] ${ev.title} (${ev.bonusCoinsMult}x)", style = MaterialTheme.typography.titleMedium, color = ElectricCyan, fontWeight = FontWeight.Bold)
                    Text(ev.subtitle, style = MaterialTheme.typography.bodySmall, color = CrispBone)
                }
            }
        }
        item { Text("LIMITED OWNER STOCK DROPS", style = MaterialTheme.typography.labelLarge, color = CrimsonBlaze) }
        if (liveStock.isEmpty()) {
            item {
                Text("No limited stock drops right now. Admins can drop rare fighters in the Dev / Admin tab!", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
            }
        }
        items(liveStock, key = { it.id }) { drop ->
            val owned = drop.fighterId in progress.ownedFighterIds
            Surface(shape = RoundedCornerShape(6.dp), color = CharcoalSurface, border = BorderStroke(1.dp, CrimsonBlaze.copy(alpha = 0.7f)), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${drop.fighterName} [${drop.rarity}]", style = MaterialTheme.typography.titleMedium, color = SolarGold, fontWeight = FontWeight.Bold)
                        Text("${drop.updateNote} • Stock: ${drop.remainingStock}/${drop.maxStock}", style = MaterialTheme.typography.bodySmall, color = CrispBone, fontSize = 11.sp)
                    }
                    Button(
                        onClick = { onBuyLiveStock(drop) },
                        enabled = !owned && drop.remainingStock > 0 && progress.coins >= drop.priceCoins,
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonBlaze, contentColor = CrispBone),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            when {
                                owned -> "OWNED"
                                drop.remainingStock <= 0 -> "SOLD OUT"
                                else -> "CLAIM ${drop.priceCoins}c"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DevPanelLockedNotice(onOpenCodeDialog: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = CharcoalSurface,
        border = BorderStroke(1.dp, CrimsonBlaze),
        modifier = Modifier.fillMaxWidth().testTag("dev_panel_locked_notice")
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("DEV PANEL LOCKED", style = MaterialTheme.typography.titleLarge, color = CrimsonBlaze, fontWeight = FontWeight.ExtraBold)
            Text(
                "Tap CODE on the Hub (or below) and enter code legoatboi to unlock the Developer & Admin Panel.",
                style = MaterialTheme.typography.bodyMedium,
                color = CrispBone
            )
            Button(
                onClick = onOpenCodeDialog,
                colors = ButtonDefaults.buttonColors(containerColor = SolarGold, contentColor = ObsidianBg),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.testTag("dev_locked_enter_code_button")
            ) {
                Text("ENTER CODE", fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun DevAdminTab(
    isVerifiedAdmin: Boolean,
    progress: PlayerProgress,
    roster: List<FighterConfig>,
    onAdminDropStock: (FighterConfig, Int, Int, String) -> Unit,
    onAdminPublishEvent: (String, String, String, String) -> Unit,
    onAdminGrantPack: () -> Unit,
    onAdminUnlockShowCast: () -> Unit,
    onToggleHitboxes: () -> Unit,
    onOpenAdminPanel: () -> Unit
) {
    val rarePool = remember(roster) { roster.filter { it.isShowCast || it.number >= 100 }.ifEmpty { roster } }
    var dropIdx by remember { mutableIntStateOf(6) }
    val selectedDrop = rarePool.getOrNull(dropIdx.coerceIn(0, (rarePool.size - 1).coerceAtLeast(0)))
    var noteText by remember { mutableStateOf("Season 1 Update Drop!") }

    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(shape = RoundedCornerShape(6.dp), color = CharcoalSurface, border = BorderStroke(1.dp, NeonViolet), modifier = Modifier.weight(0.52f).fillMaxSize()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("OWNER LIVE EVENT & STOCK DROP", style = MaterialTheme.typography.titleMedium, color = NeonViolet, fontWeight = FontWeight.Bold)
                Text(
                    text = if (isVerifiedAdmin) "Verified Owner Admin Connected" else "Owner Live Stock writes require verified owner account (lebrontothedino@gmail.com). Unlocked Admin/Dev tools active!",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isVerifiedAdmin) EmeraldPulse else MutedSlate,
                    fontSize = 10.sp
                )
                Text("Rare Fighter: ${selectedDrop?.name ?: "Zavalon"} (${selectedDrop?.rarity?.label ?: "Mythic"})", style = MaterialTheme.typography.bodyMedium, color = SolarGold)
                OutlinedButton(onClick = { if (rarePool.isNotEmpty()) dropIdx = (dropIdx + 1) % rarePool.size }, shape = RoundedCornerShape(4.dp), modifier = Modifier.fillMaxWidth()) {
                    Text("CYCLE RARE FIGHTER", color = ElectricCyan, fontSize = 11.sp)
                }
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it.take(80) },
                    label = { Text("Update Note", fontSize = 11.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonViolet, unfocusedBorderColor = OutlineSubtle, focusedTextColor = CrispBone, unfocusedTextColor = CrispBone),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { selectedDrop?.let { onAdminDropStock(it, 350, 10, noteText) } },
                        enabled = isVerifiedAdmin && selectedDrop != null,
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonBlaze, contentColor = CrispBone),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("DROP STOCK (10)", fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    }
                    Button(
                        onClick = {
                            onAdminPublishEvent("Update Drop: ${selectedDrop?.name ?: "Zavalon"}", noteText, "v3.2 LIVE", selectedDrop?.id ?: "show_zavalon")
                        },
                        enabled = isVerifiedAdmin,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("PUSH EVENT", fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    }
                }
            }
        }

        Surface(shape = RoundedCornerShape(6.dp), color = CharcoalSurface, border = BorderStroke(1.dp, OutlineSubtle), modifier = Modifier.weight(0.48f).fillMaxSize()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("DEVELOPER TOOLS", style = MaterialTheme.typography.titleMedium, color = ElectricCyan, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Live Hitboxes Debug", style = MaterialTheme.typography.bodySmall, color = CrispBone)
                    Switch(checked = progress.showHitboxesDefault, onCheckedChange = { onToggleHitboxes() })
                }
                Button(
                    onClick = onAdminGrantPack,
                    colors = ButtonDefaults.buttonColors(containerColor = SolarGold, contentColor = ObsidianBg),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("+1000 COINS • +500 XP • +3 POTIONS", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
                OutlinedButton(
                    onClick = onAdminUnlockShowCast,
                    border = BorderStroke(1.dp, ElectricCyan),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("UNLOCK ALL SHOW CHARACTERS", color = ElectricCyan, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
                Button(
                    onClick = onOpenAdminPanel,
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonBlaze, contentColor = CrispBone),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.fillMaxWidth().testTag("dev_tab_open_admin_button")
                ) {
                    Text("OPEN FULL ADMIN MOD MENU", fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                }
            }
        }
    }
}

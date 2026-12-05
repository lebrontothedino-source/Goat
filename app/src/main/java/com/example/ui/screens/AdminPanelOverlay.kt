package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Terminal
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
import androidx.compose.runtime.mutableFloatStateOf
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
import com.example.data.ArenaStage
import com.example.data.Difficulty
import com.example.data.FighterConfig
import com.example.data.FinisherStyle
import com.example.data.GameMode
import com.example.data.PlayerProgress
import com.example.data.ShowLoreCatalog
import com.example.data.SignatureType
import com.example.data.WeaponCategory
import com.example.data.WeaponType
import com.example.game.AdminBotStyle
import com.example.game.AdminBotTargeting
import com.example.game.AdminModsState
import com.example.game.CombatSnapshot
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CrimsonBlaze
import com.example.ui.theme.CrispBone
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SolarGold

@Composable
fun CodeRedeemDialog(
    adminUnlocked: Boolean,
    activeAdminName: String = "",
    onRedeemCode: (String) -> String,
    onSelectAdminName: (String) -> Unit = {},
    onOpenAdminMenu: () -> Unit,
    onDismiss: () -> Unit
) {
    var codeText by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg.copy(alpha = 0.80f))
                .clickable(onClick = onDismiss)
        )
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = CharcoalSurface,
            border = BorderStroke(1.5.dp, ElectricCyan),
            modifier = Modifier
                .width(440.dp)
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent().changes.forEach { it.consume() }
                        }
                    }
                }
                .testTag("code_redeem_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Terminal, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                        Text("REDEEM CODE", style = MaterialTheme.typography.titleLarge, color = CrispBone, fontWeight = FontWeight.ExtraBold)
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = MutedSlate, modifier = Modifier.size(16.dp))
                    }
                }

                Text(
                    "Enter a Clash promo or creator code below.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSlate
                )

                OutlinedTextField(
                    value = codeText,
                    onValueChange = { codeText = it },
                    placeholder = { Text("Enter code...", color = MutedSlate, fontSize = 12.sp) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = OutlineSubtle,
                        focusedTextColor = CrispBone,
                        unfocusedTextColor = CrispBone
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("code_input_field")
                )

                if (feedback != null) {
                    Text(
                        text = feedback!!,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (feedback!!.contains("UNLOCKED", ignoreCase = true) || feedback!!.contains("ACCEPTED", ignoreCase = true)) EmeraldPulse else SolarGold
                    )
                }

                if (adminUnlocked) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ObsidianBg.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_name_prompt")
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                "WHAT'S YOUR NAME?",
                                style = MaterialTheme.typography.labelLarge,
                                color = SolarGold,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                "Select your Admin name to unlock Admin Abuse, crate luck & coins boost:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSlate,
                                fontSize = 10.sp
                            )
                            FlowChipRow(
                                items = ShowLoreCatalog.adminCrewNames,
                                isSelected = { it.equals(activeAdminName, ignoreCase = true) },
                                labelOf = { it },
                                accentOf = { SolarGold },
                                tagOf = { "admin_name_chip_${it.lowercase()}" },
                                onSelect = { picked ->
                                    onSelectAdminName(picked)
                                    feedback = "Welcome $picked! Admin Abuse & Top-Left GUI ready!"
                                }
                            )
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { feedback = onRedeemCode(codeText) },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("code_redeem_submit_button")
                    ) {
                        Text("REDEEM", fontWeight = FontWeight.ExtraBold)
                    }
                    if (adminUnlocked) {
                        Button(
                            onClick = {
                                onDismiss()
                                onOpenAdminMenu()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SolarGold, contentColor = ObsidianBg),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .testTag("code_open_admin_button")
                        ) {
                            Text(
                                text = if (activeAdminName.isNotBlank()) "OPEN GUI ($activeAdminName)" else "OPEN ADMIN GUI",
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LightningRkMovesetDialog(
    selectedWeapon: WeaponType,
    selectedSignature: SignatureType,
    selectedFinisher: FinisherStyle,
    onSelectWeapon: (WeaponType) -> Unit,
    onSelectSignature: (SignatureType) -> Unit,
    onSelectFinisher: (FinisherStyle) -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg.copy(alpha = 0.85f))
                .clickable(onClick = onDismiss)
        )
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = CharcoalSurface,
            border = BorderStroke(1.5.dp, ElectricCyan),
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .fillMaxHeight(0.86f)
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent().changes.forEach { it.consume() }
                        }
                    }
                }
                .testTag("lightning_rk_moveset_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, tint = SolarGold, modifier = Modifier.size(20.dp))
                        Column {
                            Text("LIGHTNING RK • OMNI-MOVESET STUDIO", style = MaterialTheme.typography.titleMedium, color = ElectricCyan, fontWeight = FontWeight.ExtraBold)
                            Text("0.1% Mythic • Equip ANY weapon, skill, and ultimate in Clash", style = MaterialTheme.typography.labelSmall, color = MutedSlate, fontSize = 10.sp)
                        }
                    }
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = SolarGold, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(4.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text("DONE", fontWeight = FontWeight.ExtraBold, fontSize = 11.sp)
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("1. WEAPON & FIGHTING STYLE (${selectedWeapon.displayName.uppercase()})", style = MaterialTheme.typography.labelLarge, color = CrispBone)
                    FlowChipRow(
                        items = WeaponType.entries,
                        isSelected = { it == selectedWeapon },
                        labelOf = { "${it.displayName} (${it.category.label.take(1)})" },
                        accentOf = {
                            when (it.category) {
                                WeaponCategory.SPECIAL -> SolarGold
                                WeaponCategory.RANGED -> NeonViolet
                                WeaponCategory.MELEE -> ElectricCyan
                            }
                        },
                        onSelect = onSelectWeapon
                    )

                    Text("2. SIGNATURE SKILL [Y] (${selectedSignature.displayName.uppercase()})", style = MaterialTheme.typography.labelLarge, color = CrispBone)
                    FlowChipRow(
                        items = SignatureType.entries,
                        isSelected = { it == selectedSignature },
                        labelOf = { it.displayName },
                        accentOf = { ElectricCyan },
                        onSelect = onSelectSignature
                    )

                    Text("3. ULTIMATE FINISHER [F] (${selectedFinisher.displayName.uppercase()})", style = MaterialTheme.typography.labelLarge, color = CrispBone)
                    FlowChipRow(
                        items = FinisherStyle.entries,
                        isSelected = { it == selectedFinisher },
                        labelOf = { it.displayName },
                        accentOf = { SolarGold },
                        onSelect = onSelectFinisher
                    )
                }
            }
        }
    }
}

@Composable
fun AdminPanelOverlay(
    roster: List<FighterConfig>,
    progress: PlayerProgress,
    isInBattle: Boolean,
    isOnlinePublicMatch: Boolean,
    isPaused: Boolean,
    combatSnapshot: CombatSnapshot?,
    adminMods: AdminModsState,
    onSpawnAlly: (FighterConfig, Int, Float, Float) -> Unit,
    onSpawnBot: (FighterConfig, Int, Float, Float) -> Unit,
    onKickLastBot: () -> Unit,
    onEquipWeapon: (WeaponType) -> Unit,
    onUpdateMods: (AdminModsState) -> Unit,
    onTogglePause: () -> Unit,
    onTeleport: (Boolean, Float, Float) -> Unit,
    onChangeGameMode: (GameMode) -> Unit,
    onChangeDifficulty: (Difficulty) -> Unit,
    onEditScoreboard: (pWinsDelta: Int, cpuWinsDelta: Int, koDelta: Int, resetTimer: Boolean) -> Unit,
    onLoadMap: (ArenaStage) -> Unit,
    onTriggerWinText: (String) -> Unit,
    onHealAll: () -> Unit,
    onToggleInfiniteCoins: () -> Unit,
    onToggleInfiniteLuck: () -> Unit,
    onSetForcedRngFighter: (String) -> Unit,
    onSavePreset: (String) -> Unit,
    onLoadPreset: (String) -> Unit,
    onDeletePreset: (String) -> Unit,
    onOpenLightningStudio: () -> Unit,
    onSelectAdminName: (String) -> Unit = {},
    onSendGlobalText: (String) -> Unit = {},
    onImproveCoins: (Int) -> Unit = {},
    onSetCoinMultiplier: (Int) -> Unit = {},
    onSetCrateLuckMultiplier: (Int) -> Unit = {},
    onBoostCrewMember: (String, Int, Int) -> Unit = { _, _, _ -> },
    onTriggerAdminAbuse: () -> Unit = {},
    onDismiss: () -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("ADMIN ABUSE", "WEAPONS", "SPAWN", "MODS", "CONTROL", "EXTRAS & RNG")

    var spawnFighterIdx by remember { mutableIntStateOf(0) }
    var spawnHp by remember { mutableIntStateOf(150) }
    var spawnSpd by remember { mutableFloatStateOf(1.2f) }
    var spawnAtk by remember { mutableFloatStateOf(1.25f) }
    var weaponCat by remember { mutableStateOf(WeaponCategory.MELEE) }
    var customWinInput by remember { mutableStateOf(adminMods.customWinText ?: "NADO ADMIN VICTORY!") }
    var globalTextInput by remember {
        mutableStateOf(
            progress.globalAnnouncementText.ifBlank {
                "SATURDAY ADMIN ABUSE LIVE! 25x LUCK & COINS — unless we are buzy"
            }
        )
    }
    var selectedBoostTarget by remember { mutableStateOf("All Crew") }
    var presetNameInput by remember { mutableStateOf("God Sandbox") }
    var actionNote by remember { mutableStateOf<String?>(null) }

    val selectedSpawnFighter = roster.getOrNull(spawnFighterIdx % roster.size.coerceAtLeast(1))

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg.copy(alpha = 0.72f))
                .clickable(onClick = onDismiss)
        )
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = CharcoalSurface.copy(alpha = 0.96f),
            border = BorderStroke(1.5.dp, SolarGold),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.92f)
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            awaitPointerEvent().changes.forEach { it.consume() }
                        }
                    }
                }
                .testTag("admin_menu_overlay")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Header with Top-Left Close GUI button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onDismiss,
                            border = BorderStroke(1.dp, CrimsonBlaze),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.height(28.dp).testTag("admin_panel_top_left_close")
                        ) {
                            Text("CLOSE GUI", color = CrimsonBlaze, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                        }
                        Icon(Icons.Filled.Terminal, contentDescription = null, tint = SolarGold, modifier = Modifier.size(18.dp))
                        Text(
                            text = "ADMIN GUI • ${progress.activeAdminName.ifBlank { "LEGOATBOI" }.uppercase()}",
                            style = MaterialTheme.typography.titleMedium,
                            color = SolarGold,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (actionNote != null) {
                            Text("• $actionNote", style = MaterialTheme.typography.labelSmall, color = EmeraldPulse, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if ("show_lightning_rk" in progress.ownedFighterIds || progress.adminMenuUnlocked) {
                            OutlinedButton(
                                onClick = onOpenLightningStudio,
                                border = BorderStroke(1.dp, ElectricCyan),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(28.dp)
                            ) {
                                Text("LIGHTNING RK MOVES", color = ElectricCyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp).testTag("admin_close_button")) {
                            Icon(Icons.Filled.Close, contentDescription = "Close Admin Menu", tint = CrispBone, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                // Online Cheat Restriction Banner
                if (isOnlinePublicMatch) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = CrimsonBlaze.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, CrimsonBlaze),
                        modifier = Modifier.fillMaxWidth().testTag("admin_online_locked_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = CrimsonBlaze)
                            Text(
                                "ADMIN CHEATS RESTRICTED IN PUBLIC RANKED DUELS — Exit to private/offline modes (1v1, Brawl, Training) to use admin tools.",
                                style = MaterialTheme.typography.bodySmall,
                                color = CrispBone,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    // Tab Strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        tabs.forEachIndexed { idx, label ->
                            val selected = idx == activeTab
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = if (selected) SolarGold.copy(alpha = 0.22f) else ObsidianBg.copy(alpha = 0.7f),
                                border = BorderStroke(1.dp, if (selected) SolarGold else OutlineSubtle),
                                modifier = Modifier
                                    .height(30.dp)
                                    .clickable { activeTab = idx }
                                    .testTag("admin_tab_${idx}")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                    Text(label, style = MaterialTheme.typography.labelSmall, color = if (selected) SolarGold else MutedSlate, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                }
                            }
                        }
                    }

                    // Tab Body
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        when (activeTab) {
                            0 -> {
                                // ADMIN ABUSE TAB (Global Text, Crew Identity, Crate Luck, Coins, Saturday Schedule)
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = SolarGold.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, SolarGold),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = ShowLoreCatalog.ADMIN_ABUSE_SCHEDULE,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = SolarGold,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.testTag("admin_abuse_schedule_text")
                                        )
                                        Text(
                                            text = "Active Admin: ${progress.activeAdminName.ifBlank { "Pick Name" }} • Crate Luck: ${if (progress.infiniteLuck) "∞" else "${progress.crateLuckMultiplier}x"} • Coins: ${if (progress.infiniteCoins) "∞" else "${progress.coins} (${progress.coinMultiplier}x)"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CrispBone,
                                            fontSize = 11.sp
                                        )
                                    }
                                }

                                Text("WHAT'S YOUR NAME? (ADMIN CREW)", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                    ShowLoreCatalog.adminCrewNames.forEach { crewName ->
                                        AdminChip(crewName, progress.activeAdminName.equals(crewName, ignoreCase = true), SolarGold) {
                                            onSelectAdminName(crewName)
                                            actionNote = "Admin: $crewName"
                                        }
                                    }
                                }

                                Text("GLOBAL TEXT & LIVE EVENTS TOP BAR", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = globalTextInput,
                                        onValueChange = { globalTextInput = it },
                                        singleLine = true,
                                        placeholder = { Text("Type global banner message...", color = MutedSlate, fontSize = 11.sp) },
                                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan, unfocusedBorderColor = OutlineSubtle, focusedTextColor = CrispBone, unfocusedTextColor = CrispBone),
                                        modifier = Modifier.weight(1f).testTag("admin_global_text_input")
                                    )
                                    Button(
                                        onClick = {
                                            onSendGlobalText(globalTextInput)
                                            actionNote = "Global Text Sent!"
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
                                        shape = RoundedCornerShape(4.dp),
                                        modifier = Modifier.testTag("admin_send_global_text_button")
                                    ) {
                                        Text("SEND GLOBAL TEXT", fontWeight = FontWeight.ExtraBold, fontSize = 10.sp)
                                    }
                                }

                                Text("IMPROVE CRATE LUCK & COINS", style = MaterialTheme.typography.labelLarge, color = SolarGold)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .horizontalScroll(rememberScrollState())
                                        .testTag("admin_abuse_luck_row")
                                ) {
                                    Text("LUCK:", color = MutedSlate, fontSize = 11.sp, modifier = Modifier.align(Alignment.CenterVertically))
                                    listOf(1, 5, 25, 100, 500).forEach { mult ->
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = if (progress.crateLuckMultiplier == mult) NeonViolet.copy(alpha = 0.25f) else ObsidianBg.copy(alpha = 0.68f),
                                            border = BorderStroke(1.dp, if (progress.crateLuckMultiplier == mult) NeonViolet else OutlineSubtle),
                                            modifier = Modifier
                                                .clickable {
                                                    onSetCrateLuckMultiplier(mult)
                                                    actionNote = "Crate Luck ${mult}x!"
                                                }
                                                .testTag("admin_luck_${mult}x")
                                        ) {
                                            Text(
                                                "${mult}x Luck",
                                                color = if (progress.crateLuckMultiplier == mult) CrispBone else MutedSlate,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                    AdminChip("∞ LUCK", progress.infiniteLuck, NeonViolet) { onToggleInfiniteLuck() }
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .horizontalScroll(rememberScrollState())
                                        .testTag("admin_abuse_coins_row")
                                ) {
                                    Text("COINS:", color = MutedSlate, fontSize = 11.sp, modifier = Modifier.align(Alignment.CenterVertically))
                                    listOf(1000, 10000, 50000).forEach { amt ->
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = EmeraldPulse.copy(alpha = 0.18f),
                                            border = BorderStroke(1.dp, EmeraldPulse),
                                            modifier = Modifier
                                                .clickable {
                                                    onImproveCoins(amt)
                                                    actionNote = "+$amt Coins!"
                                                }
                                                .testTag("admin_add_${amt}_coins")
                                        ) {
                                            Text(
                                                "+${amt}c",
                                                color = EmeraldPulse,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 10.sp,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                    listOf(2, 5, 10).forEach { cm ->
                                        AdminChip("${cm}x Match Coins", progress.coinMultiplier == cm, SolarGold) {
                                            onSetCoinMultiplier(cm)
                                            actionNote = "${cm}x Match Coins!"
                                        }
                                    }
                                    AdminChip("∞ COINS", progress.infiniteCoins, SolarGold) { onToggleInfiniteCoins() }
                                }

                                Text("BOOST CREW & LAUNCH ADMIN ABUSE", style = MaterialTheme.typography.labelLarge, color = CrimsonBlaze)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                    (listOf("All Crew") + ShowLoreCatalog.adminCrewNames).forEach { target ->
                                        AdminChip(target, selectedBoostTarget == target, ElectricCyan) { selectedBoostTarget = target }
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            onBoostCrewMember(selectedBoostTarget, 2500, 25)
                                            actionNote = "Boosted $selectedBoostTarget!"
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = NeonViolet, contentColor = CrispBone),
                                        shape = RoundedCornerShape(4.dp),
                                        modifier = Modifier.weight(1f).testTag("admin_boost_crew_button")
                                    ) {
                                        Text("BOOST $selectedBoostTarget (+2.5k & 25x)", fontWeight = FontWeight.Bold, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Button(
                                        onClick = {
                                            onTriggerAdminAbuse()
                                            actionNote = "ADMIN ABUSE WAVE ACTIVE!"
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonBlaze, contentColor = CrispBone),
                                        shape = RoundedCornerShape(4.dp),
                                        modifier = Modifier.weight(1f).testTag("admin_launch_abuse_button")
                                    ) {
                                        Text("LAUNCH ADMIN ABUSE WAVE", fontWeight = FontWeight.ExtraBold, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                            1 -> {
                                // WEAPONS TAB ([Melee] [Ranged] [Special] including Turtle Gun & Rocket Fists!)
                                Text("WEAPON SELECTION", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    WeaponCategory.entries.forEach { cat ->
                                        AdminChip("[${cat.label}]", weaponCat == cat, SolarGold) { weaponCat = cat }
                                    }
                                }
                                val weaponsInCat = WeaponType.entries.filter { it.category == weaponCat }
                                FlowChipRow(
                                    items = weaponsInCat,
                                    isSelected = { combatSnapshot?.player?.config?.weapon == it },
                                    labelOf = { w ->
                                        when (w) {
                                            WeaponType.TURTLE_GUN -> "Turtle Gun (Shell)"
                                            WeaponType.ROCKET_FISTS -> "Rocket Fists (Jet)"
                                            else -> w.displayName
                                        }
                                    },
                                    accentOf = { if (weaponCat == WeaponCategory.SPECIAL) SolarGold else ElectricCyan },
                                    onSelect = { w ->
                                        onEquipWeapon(w)
                                        actionNote = "Equipped ${w.displayName}"
                                    }
                                )
                            }
                            2 -> {
                                // SPAWN TAB
                                Text("SPAWN PLAYER / BOT (CUSTOM STATS)", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                    val showChoices = roster.filter { it.isShowCast }.ifEmpty { roster.take(8) }
                                    showChoices.forEach { f ->
                                        val idx = roster.indexOf(f).coerceAtLeast(0)
                                        AdminChip(f.name, spawnFighterIdx == idx, Color(f.rarity.colorHex)) { spawnFighterIdx = idx }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("HP:", color = MutedSlate, fontSize = 11.sp)
                                    listOf(120, 220, 500).forEach { v -> AdminChip("$v", spawnHp == v, ElectricCyan) { spawnHp = v } }
                                    Text("SPD:", color = MutedSlate, fontSize = 11.sp)
                                    listOf(1.0f, 1.4f, 2.0f).forEach { v -> AdminChip("${v}x", spawnSpd == v, SolarGold) { spawnSpd = v } }
                                    Text("ATK:", color = MutedSlate, fontSize = 11.sp)
                                    listOf(1.0f, 1.5f, 2.5f).forEach { v -> AdminChip("${v}x", spawnAtk == v, CrimsonBlaze) { spawnAtk = v } }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        enabled = isInBattle && selectedSpawnFighter != null,
                                        onClick = {
                                            selectedSpawnFighter?.let {
                                                onSpawnAlly(it, spawnHp, spawnSpd, spawnAtk)
                                                actionNote = "Spawned Player Ally: ${it.name}"
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
                                        shape = RoundedCornerShape(4.dp),
                                        modifier = Modifier.weight(1f).testTag("admin_spawn_player_button")
                                    ) {
                                        Text(if (isInBattle) "[Spawn Player]" else "[Start Match to Spawn]", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }
                                    Button(
                                        enabled = isInBattle && selectedSpawnFighter != null,
                                        onClick = {
                                            selectedSpawnFighter?.let {
                                                onSpawnBot(it, spawnHp, spawnSpd, spawnAtk)
                                                actionNote = "Spawned Bot: ${it.name}"
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonBlaze, contentColor = CrispBone),
                                        shape = RoundedCornerShape(4.dp),
                                        modifier = Modifier.weight(1f).testTag("admin_spawn_bot_button")
                                    ) {
                                        Text(if (isInBattle) "[Spawn Bot]" else "[Start Match to Spawn]", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }
                                    OutlinedButton(
                                        enabled = isInBattle,
                                        onClick = {
                                            onKickLastBot()
                                            actionNote = "Kicked Bot"
                                        },
                                        border = BorderStroke(1.dp, SolarGold),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text("[Kick]", color = SolarGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Spacer(Modifier.height(4.dp))
                                Text("BOT AI CONTROL (DIFFICULTY / TARGETING / COMBAT STYLE)", style = MaterialTheme.typography.labelLarge, color = CrispBone)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                    Difficulty.entries.forEach { d ->
                                        AdminChip(d.label, progress.difficulty == d, CrimsonBlaze) { onChangeDifficulty(d) }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                    AdminBotStyle.entries.forEach { st ->
                                        AdminChip(st.label, adminMods.botStyle == st, NeonViolet) {
                                            onUpdateMods(adminMods.copy(botStyle = st))
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                    AdminBotTargeting.entries.forEach { tgt ->
                                        AdminChip(tgt.label, adminMods.botTargeting == tgt, ElectricCyan) {
                                            onUpdateMods(adminMods.copy(botTargeting = tgt))
                                        }
                                    }
                                }
                            }
                            3 -> {
                                // MODS TAB ([Infinite Ammo] [No Recoil] [Fly] + God Mode + Multipliers)
                                Text("USER MODS & ABILITIES", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                                AdminSwitchRow("[Infinite Ammo] (0 Energy Cost / Skill Spam)", adminMods.infiniteAmmo) {
                                    onUpdateMods(adminMods.copy(infiniteAmmo = it))
                                }
                                AdminSwitchRow("[No Recoil] (Zero Self-Knockback & Fast Recovery)", adminMods.noRecoil) {
                                    onUpdateMods(adminMods.copy(noRecoil = it))
                                }
                                AdminSwitchRow("[Fly] (Free Aerial Flight via Joystick & J)", adminMods.flyEnabled) {
                                    onUpdateMods(adminMods.copy(flyEnabled = it))
                                }
                                AdminSwitchRow("[God Mode] (Take 0 HP Damage)", adminMods.godMode) {
                                    onUpdateMods(adminMods.copy(godMode = it))
                                }
                                Text("DAMAGE MULTIPLIER", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(0.5f, 1f, 2f, 5f, 10f).forEach { mult ->
                                        AdminChip("${mult}x", adminMods.damageMultiplier == mult, CrimsonBlaze) {
                                            onUpdateMods(adminMods.copy(damageMultiplier = mult))
                                        }
                                    }
                                }
                                Text("ARENA GRAVITY", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(0.25f, 0.5f, 1f, 1.8f).forEach { g ->
                                        AdminChip("${g}x", adminMods.gravityScale == g, NeonViolet) {
                                            onUpdateMods(adminMods.copy(gravityScale = g))
                                        }
                                    }
                                }
                            }
                            4 -> {
                                // CONTROL TAB ([Pause] [Teleport] [Kick] + Scoreboard & Game Mode)
                                Text("GAMEPLAY CONTROL", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        enabled = isInBattle,
                                        onClick = onTogglePause,
                                        colors = ButtonDefaults.buttonColors(containerColor = SolarGold, contentColor = ObsidianBg),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(if (isPaused) "[Resume]" else "[Pause]", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }
                                    OutlinedButton(
                                        enabled = isInBattle,
                                        onClick = {
                                            onKickLastBot()
                                            actionNote = "Kicked Opponent"
                                        },
                                        border = BorderStroke(1.dp, CrimsonBlaze),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text("[Kick Bot]", color = CrimsonBlaze, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Text("TELEPORT PLAYER / BOT", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                    AdminChip("P1 -> Left", false, ElectricCyan) { onTeleport(true, -0.68f, 0f) }
                                    AdminChip("P1 -> Center", false, ElectricCyan) { onTeleport(true, 0f, 0f) }
                                    AdminChip("P1 -> Sky", false, ElectricCyan) { onTeleport(true, 0f, 0.72f) }
                                    AdminChip("P1 -> Right", false, ElectricCyan) { onTeleport(true, 0.68f, 0f) }
                                    AdminChip("Bot -> Center", false, CrimsonBlaze) { onTeleport(false, 0.15f, 0f) }
                                }

                                Text("CHANGE GAME MODE", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                    listOf(GameMode.DUEL_1V1, GameMode.ARENA_BRAWL, GameMode.TRAINING_DOJO, GameMode.ARCADE_GAUNTLET).forEach { m ->
                                        AdminChip(m.displayName, combatSnapshot?.mode == m, SolarGold) { onChangeGameMode(m) }
                                    }
                                }

                                Text("REAL-TIME SCOREBOARD & STATS", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                    AdminChip("+1 P1 Round", false, ElectricCyan) { onEditScoreboard(1, 0, 0, false) }
                                    AdminChip("+1 CPU Round", false, CrimsonBlaze) { onEditScoreboard(0, 1, 0, false) }
                                    AdminChip("+1 KO Count", false, SolarGold) { onEditScoreboard(0, 0, 1, false) }
                                    AdminChip("Reset Timer 99s", false, EmeraldPulse) { onEditScoreboard(0, 0, 0, true) }
                                }
                            }
                            else -> {
                                // EXTRAS & RNG TAB ([Load Map] [Win Text] [Heal] + Infinite Coins + Infinite Luck + Forced RNG + Presets)
                                Text("EXTRAS & SPECIAL EFFECTS", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                    ArenaStage.entries.forEach { st ->
                                        AdminChip(st.displayName, (combatSnapshot?.arenaStage ?: progress.arenaStage) == st, Color(st.accentHex)) {
                                            onLoadMap(st)
                                            actionNote = "Loaded ${st.displayName}"
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = customWinInput,
                                        onValueChange = { customWinInput = it },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = SolarGold, unfocusedBorderColor = OutlineSubtle, focusedTextColor = CrispBone, unfocusedTextColor = CrispBone),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = {
                                            onTriggerWinText(customWinInput.ifBlank { "GG EZ!" })
                                            actionNote = "Win Text Fired!"
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = SolarGold, contentColor = ObsidianBg),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text("[Win Text]", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }
                                    Button(
                                        enabled = isInBattle,
                                        onClick = {
                                            onHealAll()
                                            actionNote = "Full Heal!"
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse, contentColor = ObsidianBg),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text("[Heal]", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }
                                }

                                Spacer(Modifier.height(4.dp))
                                Text("ECONOMY & RNG CRATE CONTROL", style = MaterialTheme.typography.labelLarge, color = SolarGold)
                                AdminSwitchRow("Infinite Coins (Free Crates, Armory & Pass)", progress.infiniteCoins) { onToggleInfiniteCoins() }
                                AdminSwitchRow("Infinite Luck (Boosted Mythic + 0.1% Lightning RK Odds)", progress.infiniteLuck) { onToggleInfiniteLuck() }

                                Text("SET GUARANTEED RNG CRATE DROP:", style = MaterialTheme.typography.labelMedium, color = MutedSlate)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                    AdminChip("Random Roll", progress.forcedRngFighterId.isBlank(), CrispBone) { onSetForcedRngFighter("") }
                                    roster.filter { it.isShowCast }.forEach { f ->
                                        AdminChip(f.name, progress.forcedRngFighterId == f.id, Color(f.rarity.colorHex)) {
                                            onSetForcedRngFighter(f.id)
                                        }
                                    }
                                }

                                Spacer(Modifier.height(4.dp))
                                Text("SAVE / LOAD ADMIN CONFIGURATIONS", style = MaterialTheme.typography.labelLarge, color = NeonViolet)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = presetNameInput,
                                        onValueChange = { presetNameInput = it },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonViolet, unfocusedBorderColor = OutlineSubtle, focusedTextColor = CrispBone, unfocusedTextColor = CrispBone),
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = {
                                            onSavePreset(presetNameInput.ifBlank { "Preset" })
                                            actionNote = "Saved Preset!"
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = NeonViolet, contentColor = CrispBone),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("SAVE", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }
                                }
                                if (progress.savedAdminPresets.isNotEmpty()) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                        progress.savedAdminPresets.forEach { raw ->
                                            val name = raw.substringBefore("|")
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = ElevatedCard,
                                                border = BorderStroke(1.dp, NeonViolet)
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                                                    Text(name, color = CrispBone, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable {
                                                        onLoadPreset(raw)
                                                        actionNote = "Loaded $name"
                                                    })
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("×", color = CrimsonBlaze, fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable {
                                                        onDeletePreset(raw)
                                                    })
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
        }
    }
}

@Composable
private fun AdminSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianBg.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = CrispBone, fontSize = 11.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun AdminChip(label: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = if (selected) accent.copy(alpha = 0.24f) else ObsidianBg.copy(alpha = 0.68f),
        border = BorderStroke(1.dp, if (selected) accent else OutlineSubtle),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) CrispBone else MutedSlate,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun <T> FlowChipRow(
    items: List<T>,
    isSelected: (T) -> Boolean,
    labelOf: (T) -> String,
    accentOf: (T) -> Color,
    tagOf: ((T) -> String)? = null,
    onSelect: (T) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        items.chunked(4).forEach { rowItems ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                rowItems.forEach { item ->
                    val selected = isSelected(item)
                    val accent = accentOf(item)
                    val itemTag = tagOf?.invoke(item)
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (selected) accent.copy(alpha = 0.24f) else ObsidianBg.copy(alpha = 0.68f),
                        border = BorderStroke(1.dp, if (selected) accent else OutlineSubtle),
                        modifier = Modifier
                            .weight(1f)
                            .then(if (itemTag != null) Modifier.testTag(itemTag) else Modifier)
                            .clickable { onSelect(item) }
                    ) {
                        Text(
                            text = labelOf(item),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) CrispBone else MutedSlate,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp)
                        )
                    }
                }
                repeat(4 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

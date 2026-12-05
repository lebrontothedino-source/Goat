package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ArenaStage
import com.example.data.Difficulty
import com.example.data.FighterConfig
import com.example.data.GameMode
import com.example.data.PlayerProgress
import com.example.data.ShowLoreCatalog
import com.example.game.FighterAction
import com.example.game.StickmanPreviewCanvas
import com.example.game.movementProfile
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
import kotlinx.coroutines.delay

@Composable
fun HubScreen(
    player: FighterConfig?,
    opponent: FighterConfig?,
    progress: PlayerProgress,
    selectedMode: GameMode,
    displayName: String,
    isGuest: Boolean,
    sfxEnabled: Boolean,
    onSelectMode: (GameMode) -> Unit,
    onSelectDifficulty: (Difficulty) -> Unit,
    onSelectArena: (ArenaStage) -> Unit,
    onSwapFighters: () -> Unit,
    onRandomizeMatchup: () -> Unit,
    onToggleSfx: () -> Unit,
    onOpenRoster: () -> Unit,
    onOpenStory: () -> Unit,
    onOpenRng: () -> Unit,
    onOpenMetaTab: (Int) -> Unit,
    onOpenOnlineTab: (Int) -> Unit,
    onStartDuels: () -> Unit,
    onStartFight: () -> Unit,
    onStartTutorial: () -> Unit,
    onLogoEasterEggTap: () -> Unit,
    onSignOut: () -> Unit,
    onReplayIntro: () -> Unit,
    onOpenCodeDialog: () -> Unit = {},
    onOpenAdminMenu: () -> Unit = {},
    onOpenLightningStudio: () -> Unit = {}
) {
    var p1PreviewAction by remember { mutableStateOf(FighterAction.IDLE) }
    var cpuPreviewAction by remember { mutableStateOf(FighterAction.IDLE) }
    var logoTapCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(p1PreviewAction) {
        if (p1PreviewAction != FighterAction.IDLE) {
            delay(480)
            p1PreviewAction = FighterAction.IDLE
        }
    }
    LaunchedEffect(cpuPreviewAction) {
        if (cpuPreviewAction != FighterAction.IDLE) {
            delay(480)
            cpuPreviewAction = FighterAction.IDLE
        }
    }

    val (eventTitle, _, eventMult) = ShowLoreCatalog.currentHolidayBanner()

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // LEFT COLUMN: Clean Top Status + Interactive VS Arena + 6-Map Strip + Roster
        Column(
            modifier = Modifier.weight(1.22f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.nado_studios_logo),
                        contentDescription = "Nado Studios Logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .clickable {
                                logoTapCount++
                                if (logoTapCount >= 5) {
                                    logoTapCount = 0
                                    onLogoEasterEggTap()
                                }
                            }
                            .testTag("hub_studio_logo")
                    )
                    Text("CLASH", style = MaterialTheme.typography.headlineMedium, color = CrispBone, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp)
                    Surface(shape = RoundedCornerShape(4.dp), color = CharcoalSurface, border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f))) {
                        Text("LV.${progress.level}", style = MaterialTheme.typography.labelSmall, color = ElectricCyan, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp))
                    }
                    Surface(shape = RoundedCornerShape(4.dp), color = CharcoalSurface, border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.65f))) {
                        Text(
                            text = if (progress.infiniteCoins) "∞" else "${progress.coins}c",
                            style = MaterialTheme.typography.labelSmall,
                            color = SolarGold,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = SolarGold.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.78f)),
                        modifier = Modifier.height(28.dp).clickable(onClick = onOpenCodeDialog).testTag("hub_code_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(horizontal = 6.dp)) {
                            Icon(Icons.Filled.Terminal, contentDescription = "Code", tint = SolarGold, modifier = Modifier.size(13.dp))
                            Text("CODE", style = MaterialTheme.typography.labelSmall, color = SolarGold, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                        }
                    }
                    if (progress.adminMenuUnlocked) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = CrimsonBlaze.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, CrimsonBlaze.copy(alpha = 0.85f)),
                            modifier = Modifier.height(28.dp).clickable(onClick = onOpenAdminMenu).testTag("hub_unlocked_admin_button")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(horizontal = 6.dp)) {
                                Icon(Icons.Filled.Bolt, contentDescription = "Admin Menu", tint = CrimsonBlaze, modifier = Modifier.size(13.dp))
                                Text("ADMIN", style = MaterialTheme.typography.labelSmall, color = CrispBone, fontWeight = FontWeight.ExtraBold, fontSize = 9.sp)
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = ElectricCyan.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                        modifier = Modifier.height(28.dp).clickable(onClick = onStartTutorial).testTag("tutorial_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.padding(horizontal = 7.dp)) {
                            Icon(Icons.Filled.School, contentDescription = "Tutorial", tint = ElectricCyan, modifier = Modifier.size(13.dp))
                            Text("TUTORIAL", style = MaterialTheme.typography.labelSmall, color = ElectricCyan, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                        }
                    }
                    if (isGuest) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = SolarGold.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.7f)),
                            modifier = Modifier.height(26.dp).clickable(onClick = onSignOut).testTag("hub_guest_badge")
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                Text("GUEST • SIGN IN", style = MaterialTheme.typography.labelSmall, color = SolarGold, fontWeight = FontWeight.Bold, fontSize = 9.sp)
                            }
                        }
                    } else {
                        Text(displayName.take(10), style = MaterialTheme.typography.labelSmall, color = MutedSlate, fontSize = 9.sp)
                    }
                    IconButton(onClick = onToggleSfx, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = if (sfxEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = "SFX",
                            tint = if (sfxEnabled) ElectricCyan else MutedSlate,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(onClick = onReplayIntro, modifier = Modifier.size(28.dp).testTag("replay_intro_button")) {
                        Icon(Icons.Filled.Replay, contentDescription = stringResource(R.string.hub_replay_intro), tint = MutedSlate, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onSignOut, modifier = Modifier.size(28.dp).testTag("sign_out_button")) {
                        Icon(
                            imageVector = if (isGuest) Icons.AutoMirrored.Filled.Login else Icons.AutoMirrored.Filled.Logout,
                            contentDescription = if (isGuest) "Sign In with Google" else "Sign Out",
                            tint = if (isGuest) SolarGold else CrimsonBlaze,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Interactive VS Stage
            Surface(
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, Color(progress.arenaStage.accentHex).copy(alpha = 0.45f)),
                color = CharcoalSurface,
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    val bgRes = when (progress.arenaStage) {
                        ArenaStage.CYBER_DOJO, ArenaStage.BLOSSOM_BRIDGE, ArenaStage.VOLCANIC_FORGE, ArenaStage.FOREST_ROYALE -> R.drawable.img_arena_dojo_1796339306354
                        else -> R.drawable.img_arena_nexus_1796339306419
                    }
                    Image(painter = painterResource(id = bgRes), contentDescription = progress.arenaStage.displayName, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    Box(
                        modifier = Modifier.fillMaxSize().background(
                            Brush.verticalGradient(listOf(ObsidianBg.copy(alpha = 0.25f), Color(progress.arenaStage.accentHex).copy(alpha = 0.14f), ObsidianBg.copy(alpha = 0.90f)))
                        )
                    )

                    // Top Live Event strip
                    Surface(
                        shape = RoundedCornerShape(3.dp),
                        color = ObsidianBg.copy(alpha = 0.72f),
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp).clickable { onOpenOnlineTab(2) }
                    ) {
                        Text(
                            text = "$eventTitle • ${eventMult}x COINS • TAP FOR LIVE DROPS",
                            style = MaterialTheme.typography.labelSmall,
                            color = SolarGold,
                            fontSize = 9.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight().clickable {
                                p1PreviewAction = when (p1PreviewAction) {
                                    FighterAction.IDLE -> FighterAction.LIGHT_COMBO_2
                                    FighterAction.LIGHT_COMBO_2 -> FighterAction.LIGHT_COMBO_3
                                    else -> FighterAction.HEAVY_ATTACK
                                }
                            },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            if (player != null) {
                                StickmanPreviewCanvas(
                                    fighter = player,
                                    facing = 1f,
                                    action = p1PreviewAction,
                                    accessory = progress.accessoryEnum,
                                    mutation = progress.mutationEnum,
                                    highGraphics = progress.highGraphics,
                                    modifier = Modifier.fillMaxWidth().weight(1f)
                                )
                                Text("P1 • ${player.name.uppercase()}", style = MaterialTheme.typography.titleMedium, color = CrispBone, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${player.weapon.movementProfile().styleName} • ${progress.mutationEnum.displayName}", style = MaterialTheme.typography.bodySmall, color = ElectricCyan, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (player.isOmniMoveSet) {
                                    Spacer(Modifier.height(3.dp))
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = SolarGold.copy(alpha = 0.18f),
                                        border = BorderStroke(1.dp, SolarGold),
                                        modifier = Modifier.clickable(onClick = onOpenLightningStudio).testTag("hub_lightning_moves_button")
                                    ) {
                                        Text("OMNI MOVESET • EDIT", style = MaterialTheme.typography.labelSmall, color = SolarGold, fontWeight = FontWeight.Bold, fontSize = 8.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                    }
                                }
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 4.dp)) {
                            Text("VS", style = MaterialTheme.typography.headlineLarge, color = SolarGold, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(onClick = onSwapFighters, modifier = Modifier.size(34.dp).background(ObsidianBg.copy(alpha = 0.78f), RoundedCornerShape(4.dp)).testTag("swap_fighters_button")) {
                                    Icon(Icons.Filled.SwapHoriz, contentDescription = "Swap", tint = CrispBone, modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = onRandomizeMatchup, modifier = Modifier.size(34.dp).background(ObsidianBg.copy(alpha = 0.78f), RoundedCornerShape(4.dp)).testTag("randomize_matchup_button")) {
                                    Icon(Icons.Filled.Casino, contentDescription = "Random", tint = SolarGold, modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f).fillMaxHeight().clickable {
                                cpuPreviewAction = if (cpuPreviewAction == FighterAction.IDLE) FighterAction.LIGHT_COMBO_3 else FighterAction.HEAVY_ATTACK
                            },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            if (opponent != null) {
                                StickmanPreviewCanvas(
                                    fighter = opponent,
                                    facing = -1f,
                                    action = cpuPreviewAction,
                                    highGraphics = progress.highGraphics,
                                    modifier = Modifier.fillMaxWidth().weight(1f)
                                )
                                val cpuTag = if (selectedMode == GameMode.ARENA_BRAWL) "2v1" else "CPU"
                                Text("$cpuTag • ${opponent.name.uppercase()}", style = MaterialTheme.typography.titleMedium, color = CrispBone, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${opponent.signatureName} • ${opponent.finisherName}", style = MaterialTheme.typography.bodySmall, color = CrimsonBlaze, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            // Bottom Row: 6-Map Carousel + Roster Button
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                LazyRow(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    items(ArenaStage.entries) { stage ->
                        val selected = stage == progress.arenaStage
                        val accent = Color(stage.accentHex)
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (selected) ElevatedCard else CharcoalSurface,
                            border = BorderStroke(1.dp, if (selected) accent else OutlineSubtle),
                            modifier = Modifier.height(40.dp).clickable { onSelectArena(stage) }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                Text(stage.displayName.uppercase(), style = MaterialTheme.typography.labelSmall, color = if (selected) accent else MutedSlate, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onOpenRoster,
                    border = BorderStroke(1.dp, CrispBone.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrispBone),
                    shape = RoundedCornerShape(4.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier.height(40.dp).testTag("open_roster_button")
                ) {
                    Icon(Icons.Filled.Groups, contentDescription = null, tint = CrispBone, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(stringResource(R.string.hub_fighter_select), style = MaterialTheme.typography.labelLarge, fontSize = 10.sp)
                }
            }
        }

        // RIGHT COLUMN: Feature Quick-Launch Grid + Compact Mode List + Prominent DUELS + FIGHT NOW
        Column(
            modifier = Modifier.weight(0.92f).fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Feature Hub Tiles (Story, RNG Unbox, Armory/Mutate, Battle Pass, Trading, Dev/Admin)
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    HubTile("STORY", Icons.Filled.Movie, ElectricCyan, Modifier.weight(1f).testTag("hub_story_button"), onOpenStory)
                    HubTile("RNG ROLL", Icons.Filled.AutoAwesome, SolarGold, Modifier.weight(1f).testTag("hub_rng_button"), onOpenRng)
                    HubTile("ARMORY", Icons.Filled.Shield, NeonViolet, Modifier.weight(1f).testTag("hub_armory_button")) { onOpenMetaTab(0) }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    HubTile("PASS / QUEST", Icons.Filled.Bolt, EmeraldPulse, Modifier.weight(1f).testTag("hub_pass_button")) { onOpenMetaTab(2) }
                    HubTile("TRADING", Icons.Filled.Storefront, SolarGold, Modifier.weight(1f).testTag("hub_trading_button")) { onOpenOnlineTab(1) }
                    HubTile(
                        label = if (progress.adminMenuUnlocked) "DEV / LIVE" else "LIVE DROPS",
                        icon = Icons.Filled.Casino,
                        accent = CrimsonBlaze,
                        modifier = Modifier.weight(1f).testTag("hub_admin_button")
                    ) {
                        onOpenOnlineTab(if (progress.adminMenuUnlocked) 3 else 2)
                    }
                }
            }

            // Compact Mode Selector
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                val mainModes = remember { listOf(GameMode.DUEL_1V1, GameMode.ARCADE_GAUNTLET, GameMode.ARENA_BRAWL, GameMode.TRAINING_DOJO) }
                mainModes.forEach { mode ->
                    val selected = mode == selectedMode
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (selected) ElevatedCard else CharcoalSurface,
                        border = BorderStroke(1.dp, if (selected) CrispBone else OutlineSubtle),
                        modifier = Modifier.fillMaxWidth().clickable { onSelectMode(mode) }.testTag("mode_${mode.name.lowercase()}")
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 5.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(mode.displayName, style = MaterialTheme.typography.titleSmall, color = if (selected) CrispBone else MutedSlate, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            Text(mode.description, style = MaterialTheme.typography.bodySmall, color = MutedSlate, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }

            // CPU Difficulty + Prominent DUELS & FIGHT NOW CTA Row
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Difficulty.entries.forEach { diff ->
                        val active = diff == progress.difficulty
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (active) CrimsonBlaze.copy(alpha = 0.22f) else CharcoalSurface,
                            border = BorderStroke(1.dp, if (active) CrimsonBlaze else OutlineSubtle),
                            modifier = Modifier.weight(1f).height(30.dp).clickable { onSelectDifficulty(diff) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(diff.label.uppercase(), style = MaterialTheme.typography.labelSmall, color = if (active) CrispBone else MutedSlate, fontSize = 9.sp)
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Dedicated DUELS button replacing server codes!
                    Button(
                        onClick = onStartDuels,
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.weight(0.85f).height(46.dp).testTag("duels_button")
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.hub_duels_cta), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    }

                    Button(
                        onClick = onStartFight,
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonBlaze, contentColor = CrispBone),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier.weight(1.15f).height(46.dp).testTag("fight_now_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.hub_fight_now), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun HubTile(
    label: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = CharcoalSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = modifier.height(34.dp).clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = CrispBone, fontWeight = FontWeight.Bold, fontSize = 9.sp, maxLines = 1)
        }
    }
}

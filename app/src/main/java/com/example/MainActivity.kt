package com.example

import android.app.Application
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.GameMode
import com.example.data.LiveEventDoc
import com.example.data.ShowLoreCatalog
import com.example.ui.AppScreen
import com.example.ui.MainViewModel
import com.example.ui.MainViewModelFactory
import com.example.ui.screens.AdminPanelOverlay
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BattleScreen
import com.example.ui.screens.CodeRedeemDialog
import com.example.ui.screens.HubScreen
import com.example.ui.screens.IntroSplashScreen
import com.example.ui.screens.LightningRkMovesetDialog
import com.example.ui.screens.MetaHubScreens
import com.example.ui.screens.OnlineServerScreen
import com.example.ui.screens.RngUnboxScreen
import com.example.ui.screens.RosterScreen
import com.example.ui.screens.StoryScreen
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CrimsonBlaze
import com.example.ui.theme.CrispBone
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SolarGold
import com.example.ui.theme.StickmanBlitzTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(AndroidColor.WHITE, AndroidColor.WHITE),
            navigationBarStyle = SystemBarStyle.light(AndroidColor.WHITE, AndroidColor.WHITE)
        )
        setContent {
            StickmanBlitzTheme {
                var showIntro by remember { mutableStateOf(true) }
                var isGuestMode by rememberSaveable { mutableStateOf(false) }
                val auth = remember { Firebase.auth }
                var currentUser by remember { mutableStateOf(auth.currentUser) }

                DisposableEffect(auth) {
                    val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                        currentUser = firebaseAuth.currentUser
                        if (firebaseAuth.currentUser != null) {
                            isGuestMode = false
                        }
                    }
                    auth.addAuthStateListener(listener)
                    onDispose { auth.removeAuthStateListener(listener) }
                }

                LaunchedEffect(showIntro) {
                    if (showIntro) {
                        enableEdgeToEdge(
                            statusBarStyle = SystemBarStyle.light(AndroidColor.WHITE, AndroidColor.WHITE),
                            navigationBarStyle = SystemBarStyle.light(AndroidColor.WHITE, AndroidColor.WHITE)
                        )
                    } else {
                        enableEdgeToEdge(
                            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
                            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                        )
                    }
                }

                if (showIntro) {
                    IntroSplashScreen(onFinished = { showIntro = false })
                } else {
                    val user = currentUser
                    if (user == null && !isGuestMode) {
                        AuthScreen(
                            onSignedIn = { _, _ ->
                                isGuestMode = false
                                currentUser = auth.currentUser
                            },
                            onContinueAsGuest = {
                                isGuestMode = true
                            }
                        )
                    } else {
                        val activeUid = user?.uid ?: "guest_local"
                        val activeName = user?.displayName ?: if (isGuestMode) "Guest" else "Challenger"
                        val guestFlag = user == null && isGuestMode
                        key(activeUid) {
                            ClashAuthenticatedApp(
                                uid = activeUid,
                                displayName = activeName,
                                isGuest = guestFlag,
                                onExitGuestToSignIn = { isGuestMode = false },
                                onReplayIntro = { showIntro = true }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun GlobalTopBannerBar(
    adminUnlocked: Boolean,
    showAdminPanel: Boolean,
    activeAdminName: String,
    globalAnnouncementText: String,
    liveEvents: List<LiveEventDoc>,
    crateLuckMultiplier: Int,
    coinMultiplier: Int,
    onToggleAdminGui: () -> Unit
) {
    val (holTitle, holSub, _) = ShowLoreCatalog.currentHolidayBanner()
    val liveEv = liveEvents.firstOrNull()
    val headlineText = when {
        globalAnnouncementText.isNotBlank() -> globalAnnouncementText
        liveEv != null -> "LIVE EVENT [${liveEv.versionTag}]: ${liveEv.title} — ${liveEv.subtitle}"
        else -> "$holTitle — $holSub"
    }

    Surface(
        color = CharcoalSurface,
        border = BorderStroke(1.dp, SolarGold.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
            .testTag("huge_global_text_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            SolarGold.copy(alpha = 0.14f),
                            ElectricCyan.copy(alpha = 0.10f),
                            CrimsonBlaze.copy(alpha = 0.14f)
                        )
                    )
                )
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (adminUnlocked) {
                Button(
                    onClick = onToggleAdminGui,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (showAdminPanel) CrimsonBlaze else SolarGold,
                        contentColor = if (showAdminPanel) CrispBone else ObsidianBg
                    ),
                    shape = RoundedCornerShape(4.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier
                        .height(34.dp)
                        .testTag("top_left_gui_toggle")
                ) {
                    Icon(Icons.Filled.Terminal, contentDescription = null, modifier = Modifier.size(14.dp))
                    Text(
                        text = if (showAdminPanel) " CLOSE GUI" else " GUI (${activeAdminName.ifBlank { "ADMIN" }})",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = headlineText,
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = 14.sp,
                    color = CrispBone,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = ShowLoreCatalog.ADMIN_ABUSE_SCHEDULE,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = SolarGold,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (crateLuckMultiplier > 1 || coinMultiplier > 1) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (crateLuckMultiplier > 1) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = NeonViolet.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, NeonViolet)
                        ) {
                            Text(
                                text = "${crateLuckMultiplier}x LUCK",
                                color = CrispBone,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (coinMultiplier > 1) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = SolarGold.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, SolarGold)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Icon(Icons.Filled.Bolt, contentDescription = null, tint = SolarGold, modifier = Modifier.size(10.dp))
                                Text(
                                    text = "${coinMultiplier}x COINS",
                                    color = SolarGold,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold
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
private fun ClashAuthenticatedApp(
    uid: String,
    displayName: String,
    isGuest: Boolean,
    onExitGuestToSignIn: () -> Unit,
    onReplayIntro: () -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as Application
    val vm: MainViewModel = viewModel(
        key = uid,
        factory = MainViewModelFactory(app, uid, displayName, isGuest)
    )
    val state by vm.uiState.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        Column(modifier = Modifier.fillMaxSize()) {
            GlobalTopBannerBar(
                adminUnlocked = state.progress.adminMenuUnlocked,
                showAdminPanel = state.showAdminPanel,
                activeAdminName = state.progress.activeAdminName,
                globalAnnouncementText = state.progress.globalAnnouncementText,
                liveEvents = state.liveEvents,
                crateLuckMultiplier = state.progress.crateLuckMultiplier,
                coinMultiplier = state.progress.coinMultiplier,
                onToggleAdminGui = { vm.setShowAdminPanel(!state.showAdminPanel) }
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .consumeWindowInsets(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
            ) {
                when (state.screen) {
                    AppScreen.HUB -> {
                        HubScreen(
                            player = state.selectedPlayer,
                            opponent = state.selectedOpponent,
                            progress = state.progress,
                            selectedMode = state.selectedMode,
                            displayName = displayName,
                            isGuest = isGuest,
                            sfxEnabled = state.sfxEnabled,
                            onSelectMode = vm::selectMode,
                            onSelectDifficulty = vm::selectDifficulty,
                            onSelectArena = vm::selectArena,
                            onSwapFighters = vm::swapFighters,
                            onRandomizeMatchup = vm::randomizeMatchup,
                            onToggleSfx = vm::toggleSfx,
                            onOpenRoster = vm::openRoster,
                            onOpenStory = vm::openStory,
                            onOpenRng = vm::openRng,
                            onOpenMetaTab = vm::openMetaTab,
                            onOpenOnlineTab = vm::openOnlineTab,
                            onStartDuels = { vm.openOnlineTab(0) },
                            onStartFight = vm::startMatch,
                            onStartTutorial = vm::startTutorial,
                            onLogoEasterEggTap = { vm.claimEasterEgg("egg_logo_tap") },
                            onSignOut = {
                                if (isGuest) onExitGuestToSignIn() else vm.signOut(context)
                            },
                            onReplayIntro = onReplayIntro,
                            onOpenCodeDialog = { vm.setShowCodeDialog(true) },
                            onOpenAdminMenu = { vm.setShowAdminPanel(true) },
                            onOpenLightningStudio = { vm.setShowLightningStudio(true) }
                        )
                    }
                    AppScreen.ROSTER -> {
                        val resolvedRoster = remember(state.roster, state.progress.lightningRkWeapon, state.progress.lightningRkSignature, state.progress.lightningRkFinisher) {
                            state.roster.map { vm.resolveEffectiveFighter(it, state.progress) }
                        }
                        RosterScreen(
                            roster = resolvedRoster,
                            currentPlayerId = state.selectedPlayer?.id,
                            currentOpponentId = state.selectedOpponent?.id,
                            favoriteIds = state.progress.favoriteIds,
                            ownedFighterIds = state.progress.ownedFighterIds,
                            onToggleFavorite = vm::toggleFavorite,
                            onAssignPlayer = vm::setPlayerFighter,
                            onAssignOpponent = vm::setOpponentFighter,
                            onInspectNadoPrime = { vm.claimEasterEgg("egg_nado_prime") },
                            onCustomizeLightningRk = { vm.setShowLightningStudio(true) },
                            onBack = vm::closeSubScreen
                        )
                    }
                    AppScreen.STORY -> {
                        StoryScreen(
                            roster = state.roster,
                            completedChapterCount = state.progress.storyChapter,
                            onLaunchEpisode = vm::startStoryEpisode,
                            onBack = vm::closeSubScreen
                        )
                    }
                    AppScreen.RNG_UNBOX -> {
                        val forcedName = state.roster.find { it.id == state.progress.forcedRngFighterId }?.name
                        RngUnboxScreen(
                            coins = state.progress.coins,
                            ownedCount = state.progress.ownedFighterIds.size,
                            totalCount = state.roster.size,
                            lastResult = state.lastUnboxResult,
                            infiniteCoins = state.progress.infiniteCoins,
                            infiniteLuck = state.progress.infiniteLuck,
                            crateLuckMultiplier = state.progress.crateLuckMultiplier,
                            forcedFighterName = forcedName,
                            onRollCrate = vm::rollRngCrate,
                            onEquipRolled = vm::setPlayerFighter,
                            onCustomizeLightningRk = { vm.setShowLightningStudio(true) },
                            onDismissCutscene = vm::dismissUnboxCutscene,
                            onBack = vm::closeSubScreen
                        )
                    }
                    AppScreen.META_HUB -> {
                        MetaHubScreens(
                            initialTab = state.metaTab,
                            progress = state.progress,
                            playerFighter = state.selectedPlayer,
                            canClaimDaily = vm.canClaimDaily(state.progress),
                            onBuyOrEquipAccessory = vm::buyOrEquipAccessory,
                            onBuyOrEquipMutation = vm::buyOrEquipMutation,
                            onBuyPotion = vm::buyPotion,
                            onBuyMoneyBoost = vm::buyMoneyBoost,
                            onBuyStrengthBoost = vm::buyStrengthBoost,
                            onToggleHighGraphics = vm::toggleHighGraphics,
                            onUnlockPremiumPass = vm::unlockPremiumPass,
                            onClaimPassTier = vm::claimPassTier,
                            onClaimDaily = vm::claimDailyReward,
                            onClaimQuest = vm::claimQuest,
                            onClaimEgg = vm::claimEasterEgg,
                            onBack = vm::closeSubScreen
                        )
                    }
                    AppScreen.ONLINE_SERVER -> {
                        OnlineServerScreen(
                            initialTab = state.onlineTab,
                            currentUid = uid,
                            isGuest = isGuest,
                            isVerifiedAdmin = vm.isVerifiedAdmin,
                            progress = state.progress,
                            roster = state.roster,
                            leaderboard = state.leaderboard,
                            openDuels = state.openDuels,
                            openTrades = state.openTrades,
                            liveEvents = state.liveEvents,
                            liveStock = state.liveStock,
                            statusBanner = state.statusBanner,
                            onQuickRankedDuel = vm::startQuickRankedDuel,
                            onCreateOpenDuel = vm::createOpenDuel,
                            onAcceptDuel = vm::acceptDuelMatch,
                            onPostTrade = vm::postTrade,
                            onBuyTrade = vm::buyTrade,
                            onCancelTrade = vm::cancelTrade,
                            onBuyLiveStock = vm::buyLiveStock,
                            onAdminDropStock = vm::adminDropStock,
                            onAdminPublishEvent = vm::adminPublishEvent,
                            onAdminGrantPack = vm::adminGrantDevPack,
                            onAdminUnlockShowCast = vm::adminUnlockShowCast,
                            onToggleHitboxes = vm::toggleHitboxesDefault,
                            onSwitchToGoogleSignIn = onExitGuestToSignIn,
                            onOpenCodeDialog = { vm.setShowCodeDialog(true) },
                            onOpenAdminPanel = { vm.setShowAdminPanel(true) },
                            onBack = vm::closeSubScreen
                        )
                    }
                    AppScreen.BATTLE -> {
                        val snap = state.combatSnapshot
                        if (snap != null) {
                            BattleScreen(
                                snapshot = snap,
                                arenaStage = snap.arenaStage,
                                isPaused = state.isPaused,
                                sfxEnabled = state.sfxEnabled,
                                onStepCombat = vm::stepCombat,
                                onTogglePause = vm::togglePause,
                                onToggleHitboxes = vm::toggleHitboxesDefault,
                                onToggleHighGraphics = vm::toggleHighGraphics,
                                onToggleSfx = vm::toggleSfx,
                                onRestartMatch = vm::restartMatch,
                                onAdvanceArcade = vm::advanceArcadeStage,
                                onAdvanceTutorialStep = vm::advanceTutorialStep,
                                onExitBattle = vm::exitBattle,
                                adminMenuUnlocked = state.progress.adminMenuUnlocked,
                                onOpenAdminMenu = { vm.setShowAdminPanel(true) }
                            )
                        }
                    }
                }
            }
        }

        if (state.showCodeDialog) {
            CodeRedeemDialog(
                adminUnlocked = state.progress.adminMenuUnlocked,
                activeAdminName = state.progress.activeAdminName,
                onRedeemCode = vm::redeemCode,
                onSelectAdminName = vm::selectAdminName,
                onOpenAdminMenu = { vm.setShowAdminPanel(true) },
                onDismiss = { vm.setShowCodeDialog(false) }
            )
        }

        if (state.showAdminPanel && state.progress.adminMenuUnlocked) {
            val isInBattle = state.screen == AppScreen.BATTLE && state.combatSnapshot != null
            val isOnlineMatch = isInBattle && state.combatSnapshot?.mode == GameMode.ONLINE_DUEL
            AdminPanelOverlay(
                roster = state.roster,
                progress = state.progress,
                isInBattle = isInBattle,
                isOnlinePublicMatch = isOnlineMatch,
                isPaused = state.isPaused,
                combatSnapshot = state.combatSnapshot,
                adminMods = state.adminMods,
                onSpawnAlly = vm::adminSpawnAlly,
                onSpawnBot = vm::adminSpawnBot,
                onKickLastBot = vm::adminKickLastBot,
                onEquipWeapon = vm::adminEquipWeapon,
                onUpdateMods = vm::updateAdminMods,
                onTogglePause = vm::togglePause,
                onTeleport = vm::adminTeleport,
                onChangeGameMode = vm::adminChangeGameMode,
                onChangeDifficulty = vm::selectDifficulty,
                onEditScoreboard = vm::adminEditScoreboard,
                onLoadMap = vm::adminLoadMap,
                onTriggerWinText = vm::adminTriggerWinText,
                onHealAll = vm::adminHealAll,
                onToggleInfiniteCoins = vm::toggleInfiniteCoins,
                onToggleInfiniteLuck = vm::toggleInfiniteLuck,
                onSetForcedRngFighter = vm::setForcedRngFighter,
                onSavePreset = vm::saveAdminPreset,
                onLoadPreset = vm::loadAdminPreset,
                onDeletePreset = vm::deleteAdminPreset,
                onOpenLightningStudio = { vm.setShowLightningStudio(true) },
                onSelectAdminName = vm::selectAdminName,
                onSendGlobalText = vm::sendGlobalText,
                onImproveCoins = vm::improveCoins,
                onSetCoinMultiplier = vm::setCoinMultiplier,
                onSetCrateLuckMultiplier = vm::setCrateLuckMultiplier,
                onBoostCrewMember = vm::boostCrewMember,
                onTriggerAdminAbuse = vm::triggerAdminAbuseEvent,
                onDismiss = { vm.setShowAdminPanel(false) }
            )
        }

        if (state.showLightningStudio) {
            LightningRkMovesetDialog(
                selectedWeapon = state.progress.lightningRkWeapon,
                selectedSignature = state.progress.lightningRkSignature,
                selectedFinisher = state.progress.lightningRkFinisher,
                onSelectWeapon = vm::setLightningRkWeapon,
                onSelectSignature = vm::setLightningRkSignature,
                onSelectFinisher = vm::setLightningRkFinisher,
                onDismiss = { vm.setShowLightningStudio(false) }
            )
        }
    }
}

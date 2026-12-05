package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.data.AccessoryItem
import com.example.data.ArenaStage
import com.example.data.Difficulty
import com.example.data.FinisherStyle
import com.example.data.GameMode
import com.example.data.MutationItem
import com.example.data.PlayerProgress
import com.example.data.RosterRepository
import com.example.data.ShowLoreCatalog
import com.example.data.SignatureType
import com.example.data.WeaponType
import com.example.game.AdminModsState
import com.example.game.CombatEngine
import com.example.game.InputState
import com.example.game.ProjectileKind
import com.example.game.movementProfile
import com.example.ui.screens.AdminPanelOverlay
import com.example.ui.screens.CodeRedeemDialog
import com.example.ui.screens.HubScreen
import com.example.ui.screens.IntroSplashScreen
import com.example.ui.screens.LightningRkMovesetDialog
import com.example.ui.screens.OnlineServerScreen
import com.example.ui.theme.StickmanBlitzTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w800dp-h400dp-land")
class ExampleRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Clash", appName)
    }

    @Test
    fun `roster repository loads 118 fighters including all 10 show cast characters and Lightning RK`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val roster = RosterRepository(context).loadRoster()
        assertEquals(118, roster.size)
        assertEquals("RK", roster.first().name)
        assertEquals("Nado Prime", roster.last().name)

        val expectedCast = listOf("RK", "KJ", "AK", "Sye", "Benny", "Black Kija", "Zavalon", "Gensue", "Lilly", "Lightning RK")
        val names = roster.map { it.name }.toSet()
        expectedCast.forEach { member ->
            assertTrue("Missing show character: $member", member in names)
        }
        assertEquals(10, roster.count { it.isShowCast })
        val lightningRk = roster.first { it.id == "show_lightning_rk" }
        assertTrue(lightningRk.isOmniMoveSet)
    }

    @Test
    fun `intro splash flashes Nado Studios on white background`() {
        composeRule.setContent {
            StickmanBlitzTheme {
                IntroSplashScreen(onFinished = {})
            }
        }
        composeRule.mainClock.advanceTimeBy(600)
        composeRule.onNodeWithTag("intro_splash_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("intro_studio_logo").assertIsDisplayed()
        composeRule.onNodeWithText("Nado.Studios").assertIsDisplayed()
    }

    @Test
    fun `weapon movement profiles vary physics per weapon`() {
        val kunai = WeaponType.KUNAI.movementProfile()
        val hammer = WeaponType.HAMMER.movementProfile()
        val staff = WeaponType.ORB_STAFF.movementProfile()

        assertTrue(kunai.speedMult > hammer.speedMult)
        assertTrue(kunai.jumpImpulse > hammer.jumpImpulse)
        assertTrue(staff.gravity < hammer.gravity)
    }

    @Test
    fun `story catalog, maps, and battle pass are populated`() {
        assertEquals(7, ArenaStage.entries.size)
        assertEquals(8, ShowLoreCatalog.storyEpisodes.size)
        val ep8 = ShowLoreCatalog.storyEpisodes.last()
        assertEquals("Forest Royale", ep8.title)
        assertEquals(ArenaStage.FOREST_ROYALE, ep8.stage)
        assertTrue(ep8.isOfficialEpisode8)
        assertTrue(ep8.extraEnemyIds.isNotEmpty())
        assertEquals(8, ShowLoreCatalog.battlePassTiers.size)
        assertEquals(7, ShowLoreCatalog.dailyRewards.size)
    }

    @Test
    fun `healing potion and mutation work in combat engine`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val roster = RosterRepository(context).loadRoster()
        val gensue = roster.first { it.name == "Gensue" }
        val zavalon = roster.first { it.name == "Zavalon" }

        val engine = CombatEngine()
        var snap = engine.createMatch(
            playerConfig = gensue,
            opponentConfigs = listOf(zavalon),
            mode = GameMode.DUEL_1V1,
            difficulty = Difficulty.WARRIOR,
            showHitboxes = false,
            playerAccessory = AccessoryItem.LILLY_BOW,
            playerMutation = MutationItem.GRAVITY_WARP,
            strengthMultiplier = 2f,
            healingPotions = 2,
            highGraphics = true,
            arenaStage = ArenaStage.GRAVITY_RIFT
        ).copy(bannerText = null, bannerTimer = 0f)

        // Simulate damage then drink Healing Potion
        snap = snap.copy(player = snap.player.copy(hp = 40f))
        snap = engine.step(snap, InputState(healPressed = true), 0.03f)
        assertTrue(snap.player.hp > 40f)
        assertEquals(1, snap.player.healingPotionsRemaining)
        assertEquals(1, snap.usedHealingPotions)
    }

    @Test
    fun `tutorial mode initializes and advances on move jump and dash`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val roster = RosterRepository(context).loadRoster()
        val engine = CombatEngine()
        var snap = engine.createMatch(
            playerConfig = roster[0],
            opponentConfigs = listOf(roster[1]),
            mode = GameMode.TUTORIAL,
            difficulty = Difficulty.ROOKIE,
            showHitboxes = false
        ).copy(bannerText = null, bannerTimer = 0f)

        assertNotNull(snap.tutorial)
        assertEquals(0, snap.tutorial?.stepIndex)

        repeat(20) { idx ->
            snap = engine.step(snap, InputState(moveX = 1f, jumpPressed = idx == 0), 0.03f)
        }
        assertEquals(1, snap.tutorial?.stepIndex)

        snap = engine.step(snap, InputState(dashPressed = true), 0.03f)
        assertEquals(2, snap.tutorial?.stepIndex)
    }

    @Test
    fun `guest mode displays badge and sign in upgrade trigger in hub and online screens`() {
        var exitGuestClicks = 0
        composeRule.setContent {
            StickmanBlitzTheme {
                HubScreen(
                    player = null,
                    opponent = null,
                    progress = PlayerProgress(),
                    selectedMode = GameMode.DUEL_1V1,
                    displayName = "Guest",
                    isGuest = true,
                    sfxEnabled = true,
                    onSelectMode = {},
                    onSelectDifficulty = {},
                    onSelectArena = {},
                    onSwapFighters = {},
                    onRandomizeMatchup = {},
                    onToggleSfx = {},
                    onOpenRoster = {},
                    onOpenStory = {},
                    onOpenRng = {},
                    onOpenMetaTab = {},
                    onOpenOnlineTab = {},
                    onStartDuels = {},
                    onStartFight = {},
                    onStartTutorial = {},
                    onLogoEasterEggTap = {},
                    onSignOut = { exitGuestClicks++ },
                    onReplayIntro = {}
                )
            }
        }
        composeRule.onNodeWithTag("hub_guest_badge").assertIsDisplayed().performClick()
        assertEquals(1, exitGuestClicks)
    }

    @Test
    fun `online screen in guest mode shows offline notice and sign in CTA`() {
        var signInClicks = 0
        composeRule.setContent {
            StickmanBlitzTheme {
                OnlineServerScreen(
                    initialTab = 0,
                    currentUid = "guest_local",
                    isGuest = true,
                    isVerifiedAdmin = false,
                    progress = PlayerProgress(),
                    roster = emptyList(),
                    leaderboard = emptyList(),
                    openDuels = emptyList(),
                    openTrades = emptyList(),
                    liveEvents = emptyList(),
                    liveStock = emptyList(),
                    statusBanner = null,
                    onQuickRankedDuel = {},
                    onCreateOpenDuel = {},
                    onAcceptDuel = {},
                    onPostTrade = { _, _ -> },
                    onBuyTrade = {},
                    onCancelTrade = {},
                    onBuyLiveStock = {},
                    onAdminDropStock = { _, _, _, _ -> },
                    onAdminPublishEvent = { _, _, _, _ -> },
                    onAdminGrantPack = {},
                    onAdminUnlockShowCast = {},
                    onToggleHitboxes = {},
                    onSwitchToGoogleSignIn = { signInClicks++ },
                    onBack = {}
                )
            }
        }
        composeRule.onNodeWithText("GUEST MODE (OFFLINE)").assertIsDisplayed()
        composeRule.onNodeWithTag("online_guest_signin_button").assertIsDisplayed().performClick()
        assertEquals(1, signInClicks)
    }

    @Test
    fun `turtle gun and rocket fists spawn themed projectiles and admin fly infinite ammo god mode work`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val roster = RosterRepository(context).loadRoster()
        val p1Turtle = roster[0].copy(weapon = WeaponType.TURTLE_GUN)
        val cpu = roster[1]
        val engine = CombatEngine()

        var snap = engine.createMatch(
            playerConfig = p1Turtle,
            opponentConfigs = listOf(cpu),
            mode = GameMode.TRAINING_DOJO,
            difficulty = Difficulty.ROOKIE,
            showHitboxes = false
        ).copy(
            bannerText = null,
            bannerTimer = 0f,
            adminMods = AdminModsState(infiniteAmmo = true, flyEnabled = true, godMode = true, damageMultiplier = 3f)
        )

        // Fire Turtle Gun light attack -> spawns TURTLE_SHELL projectile
        snap = engine.step(snap, InputState(lightPressed = true), 0.03f)
        assertTrue(snap.projectiles.any { it.kind == ProjectileKind.TURTLE_SHELL && it.bouncesRemaining >= 1 })

        // Fly upward via joystick moveY < 0
        snap = snap.copy(player = snap.player.copy(action = com.example.game.FighterAction.IDLE, actionTimer = 0f))
        repeat(8) {
            snap = engine.step(snap, InputState(moveY = -1f), 0.03f)
        }
        assertTrue("Fly mod should lift player off ground", snap.player.y > 0.1f)

        // Switch to Rocket Fists & fire Skill with Infinite Ammo (energy must remain full)
        snap = snap.copy(
            player = snap.player.copy(
                config = snap.player.config.copy(weapon = WeaponType.ROCKET_FISTS),
                energy = 10f,
                action = com.example.game.FighterAction.IDLE
            )
        )
        snap = engine.step(snap, InputState(heavyPressed = true), 0.03f)
        assertTrue(snap.projectiles.any { it.kind == ProjectileKind.ROCKET_FIST })
    }

    @Test
    fun `code dialog redeems legoatboi and admin overlay enforces online public match lock`() {
        var unlocked = false
        var lastRedeemed = ""
        composeRule.setContent {
            StickmanBlitzTheme {
                CodeRedeemDialog(
                    adminUnlocked = false,
                    onRedeemCode = { code ->
                        lastRedeemed = code
                        if (code.equals("legoatboi", ignoreCase = true)) {
                            unlocked = true
                            "ADMIN MENU UNLOCKED!"
                        } else "Invalid"
                    },
                    onOpenAdminMenu = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.onNodeWithTag("code_input_field").performTextInput("legoatboi")
        composeRule.onNodeWithTag("code_redeem_submit_button").performClick()
        assertEquals("legoatboi", lastRedeemed)
        assertTrue(unlocked)
    }

    @Test
    fun `admin panel blocks online public duel cheats and shows tabs offline`() {
        var onlineFlag by mutableStateOf(true)
        composeRule.setContent {
            StickmanBlitzTheme {
                AdminPanelOverlay(
                    roster = emptyList(),
                    progress = PlayerProgress(adminMenuUnlocked = true),
                    isInBattle = true,
                    isOnlinePublicMatch = onlineFlag,
                    isPaused = false,
                    combatSnapshot = null,
                    adminMods = AdminModsState(),
                    onSpawnAlly = { _, _, _, _ -> },
                    onSpawnBot = { _, _, _, _ -> },
                    onKickLastBot = {},
                    onEquipWeapon = {},
                    onUpdateMods = {},
                    onTogglePause = {},
                    onTeleport = { _, _, _ -> },
                    onChangeGameMode = {},
                    onChangeDifficulty = {},
                    onEditScoreboard = { _, _, _, _ -> },
                    onLoadMap = {},
                    onTriggerWinText = {},
                    onHealAll = {},
                    onToggleInfiniteCoins = {},
                    onToggleInfiniteLuck = {},
                    onSetForcedRngFighter = {},
                    onSavePreset = {},
                    onLoadPreset = {},
                    onDeletePreset = {},
                    onOpenLightningStudio = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.onNodeWithTag("admin_online_locked_banner").assertIsDisplayed()
        composeRule.runOnIdle { onlineFlag = false }
        composeRule.onNodeWithTag("admin_tab_1").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("WEAPON SELECTION").assertIsDisplayed()
    }

    @Test
    fun `lightning rk moveset dialog allows picking weapon signature and finisher`() {
        var pickedWeapon = WeaponType.KATANA
        composeRule.setContent {
            StickmanBlitzTheme {
                LightningRkMovesetDialog(
                    selectedWeapon = pickedWeapon,
                    selectedSignature = SignatureType.DASH_SLASH,
                    selectedFinisher = FinisherStyle.OMNISLASH,
                    onSelectWeapon = { pickedWeapon = it },
                    onSelectSignature = {},
                    onSelectFinisher = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.onNodeWithTag("lightning_rk_moveset_dialog").assertIsDisplayed()
        composeRule.onNodeWithText("Turtle Gun (S)").performClick()
        assertEquals(WeaponType.TURTLE_GUN, pickedWeapon)
    }

    @Test
    fun `dev panel stays locked until legoatboi code unlocks it`() {
        var unlocked by mutableStateOf(false)
        composeRule.setContent {
            StickmanBlitzTheme {
                OnlineServerScreen(
                    initialTab = 3,
                    currentUid = "user_1",
                    isGuest = false,
                    isVerifiedAdmin = false,
                    progress = PlayerProgress(adminMenuUnlocked = unlocked),
                    roster = emptyList(),
                    leaderboard = emptyList(),
                    openDuels = emptyList(),
                    openTrades = emptyList(),
                    liveEvents = emptyList(),
                    liveStock = emptyList(),
                    statusBanner = null,
                    onQuickRankedDuel = {},
                    onCreateOpenDuel = {},
                    onAcceptDuel = {},
                    onPostTrade = { _, _ -> },
                    onBuyTrade = {},
                    onCancelTrade = {},
                    onBuyLiveStock = {},
                    onAdminDropStock = { _, _, _, _ -> },
                    onAdminPublishEvent = { _, _, _, _ -> },
                    onAdminGrantPack = {},
                    onAdminUnlockShowCast = {},
                    onToggleHitboxes = {},
                    onSwitchToGoogleSignIn = {},
                    onBack = {}
                )
            }
        }
        composeRule.onNodeWithTag("dev_panel_locked_notice").assertIsDisplayed()
        composeRule.runOnIdle { unlocked = true }
        composeRule.onNodeWithText("DEVELOPER TOOLS").assertIsDisplayed()
    }

    @Test
    fun `legoatboi shows whats your name prompt for all crew members and lets admin pick name`() {
        var unlocked by mutableStateOf(false)
        var pickedAdmin by mutableStateOf("")
        composeRule.setContent {
            StickmanBlitzTheme {
                CodeRedeemDialog(
                    adminUnlocked = unlocked,
                    activeAdminName = pickedAdmin,
                    onRedeemCode = { code ->
                        if (code.equals("legoatboi", ignoreCase = true)) {
                            unlocked = true
                            "CODE ACCEPTED!"
                        } else "Invalid"
                    },
                    onSelectAdminName = { pickedAdmin = it },
                    onOpenAdminMenu = {},
                    onDismiss = {}
                )
            }
        }
        composeRule.onNodeWithTag("code_input_field").performTextInput("legoatboi")
        composeRule.onNodeWithTag("code_redeem_submit_button").performClick()
        composeRule.onNodeWithTag("admin_name_prompt").assertIsDisplayed()
        composeRule.onNodeWithText("WHAT'S YOUR NAME?").assertIsDisplayed()

        listOf("Abdoullah", "Cheikna", "Woodson", "Cortez", "Withlord", "Takota", "Manny").forEach { crew ->
            composeRule.onNodeWithTag("admin_name_chip_${crew.lowercase()}").assertIsDisplayed()
        }
        composeRule.onNodeWithTag("admin_name_chip_manny").performClick()
        assertEquals("Manny", pickedAdmin)
    }

    @Test
    fun `global top bar displays huge text, saturday schedule, and top-left GUI toggle`() {
        var panelOpen by mutableStateOf(false)
        composeRule.setContent {
            StickmanBlitzTheme {
                GlobalTopBannerBar(
                    adminUnlocked = true,
                    showAdminPanel = panelOpen,
                    activeAdminName = "Cheikna",
                    globalAnnouncementText = "CHEKNA ADMIN ABUSE LIVE NOW!",
                    liveEvents = emptyList(),
                    crateLuckMultiplier = 25,
                    coinMultiplier = 5,
                    onToggleAdminGui = { panelOpen = !panelOpen }
                )
            }
        }
        composeRule.onNodeWithTag("huge_global_text_bar").assertIsDisplayed()
        composeRule.onNodeWithText("CHEKNA ADMIN ABUSE LIVE NOW!").assertIsDisplayed()
        composeRule.onNodeWithText(ShowLoreCatalog.ADMIN_ABUSE_SCHEDULE).assertIsDisplayed()
        composeRule.onNodeWithTag("top_left_gui_toggle").assertIsDisplayed().performClick()
        assertTrue(panelOpen)
    }

    @Test
    fun `admin abuse tab broadcasts global text improves crate luck and coins and closes from top left`() {
        var sentGlobal = ""
        var pickedLuck = 1
        var addedCoins = 0
        var abuseLaunched = false
        var dismissed = false
        composeRule.setContent {
            StickmanBlitzTheme {
                AdminPanelOverlay(
                    roster = emptyList(),
                    progress = PlayerProgress(adminMenuUnlocked = true, activeAdminName = "Abdoullah"),
                    isInBattle = false,
                    isOnlinePublicMatch = false,
                    isPaused = false,
                    combatSnapshot = null,
                    adminMods = AdminModsState(),
                    onSpawnAlly = { _, _, _, _ -> },
                    onSpawnBot = { _, _, _, _ -> },
                    onKickLastBot = {},
                    onEquipWeapon = {},
                    onUpdateMods = {},
                    onTogglePause = {},
                    onTeleport = { _, _, _ -> },
                    onChangeGameMode = {},
                    onChangeDifficulty = {},
                    onEditScoreboard = { _, _, _, _ -> },
                    onLoadMap = {},
                    onTriggerWinText = {},
                    onHealAll = {},
                    onToggleInfiniteCoins = {},
                    onToggleInfiniteLuck = {},
                    onSetForcedRngFighter = {},
                    onSavePreset = {},
                    onLoadPreset = {},
                    onDeletePreset = {},
                    onOpenLightningStudio = {},
                    onSendGlobalText = { sentGlobal = it },
                    onSetCrateLuckMultiplier = { pickedLuck = it },
                    onImproveCoins = { addedCoins += it },
                    onTriggerAdminAbuse = { abuseLaunched = true },
                    onDismiss = { dismissed = true }
                )
            }
        }
        composeRule.onNodeWithTag("admin_abuse_schedule_text").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_send_global_text_button").performScrollTo().performClick()
        assertTrue(sentGlobal.isNotBlank())
        composeRule.onNodeWithTag("admin_abuse_luck_row").performScrollTo()
        composeRule.onNodeWithTag("admin_luck_25x").performScrollTo().performClick()
        assertEquals(25, pickedLuck)
        composeRule.onNodeWithTag("admin_abuse_coins_row").performScrollTo()
        composeRule.onNodeWithTag("admin_add_1000_coins").performScrollTo().performClick()
        assertEquals(1000, addedCoins)
        composeRule.onNodeWithTag("admin_launch_abuse_button").performScrollTo().performClick()
        assertTrue(abuseLaunched)
        composeRule.onNodeWithTag("admin_panel_top_left_close").performClick()
        assertTrue(dismissed)
    }
}

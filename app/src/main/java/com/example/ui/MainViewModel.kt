package com.example.ui

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.compose.ui.graphics.Color
import com.example.data.AccessoryItem
import com.example.data.Archetype
import com.example.data.ArenaStage
import com.example.data.Difficulty
import com.example.data.DuelMatchDoc
import com.example.data.FighterConfig
import com.example.data.FighterRarity
import com.example.data.FinisherStyle
import com.example.data.FirebaseRepository
import com.example.data.GameMode
import com.example.data.LiveEventDoc
import com.example.data.LiveStockDropDoc
import com.example.data.MutationItem
import com.example.data.PlayerProgress
import com.example.data.ProgressionStore
import com.example.data.RankedProfileDoc
import com.example.data.RosterRepository
import com.example.data.ShowLoreCatalog
import com.example.data.SignatureType
import com.example.data.StoryEpisode
import com.example.data.TradeListingDoc
import com.example.data.WeaponType
import com.example.game.AdminBotStyle
import com.example.game.AdminBotTargeting
import com.example.game.AdminModsState
import com.example.game.CombatEngine
import com.example.game.CombatSnapshot
import com.example.game.FighterRuntime
import com.example.game.HitParticle
import com.example.game.InputState
import com.example.game.ShockwaveRing
import com.example.game.SoundEngine
import com.example.ui.screens.UnboxResult
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class AppScreen {
    HUB,
    ROSTER,
    STORY,
    RNG_UNBOX,
    META_HUB,
    ONLINE_SERVER,
    BATTLE
}

data class MainUiState(
    val screen: AppScreen = AppScreen.HUB,
    val metaTab: Int = 0,
    val onlineTab: Int = 0,
    val roster: List<FighterConfig> = emptyList(),
    val progress: PlayerProgress = PlayerProgress(),
    val selectedPlayer: FighterConfig? = null,
    val selectedOpponent: FighterConfig? = null,
    val selectedMode: GameMode = GameMode.DUEL_1V1,
    val isPaused: Boolean = false,
    val sfxEnabled: Boolean = true,
    val combatSnapshot: CombatSnapshot? = null,
    val arcadeQueue: List<FighterConfig> = emptyList(),
    val arcadeStageIndex: Int = 0,
    val activeStoryEpisode: StoryEpisode? = null,
    val activeDuelMatch: DuelMatchDoc? = null,
    val lastUnboxResult: UnboxResult? = null,
    val leaderboard: List<RankedProfileDoc> = emptyList(),
    val openDuels: List<DuelMatchDoc> = emptyList(),
    val openTrades: List<TradeListingDoc> = emptyList(),
    val liveEvents: List<LiveEventDoc> = emptyList(),
    val liveStock: List<LiveStockDropDoc> = emptyList(),
    val statusBanner: String? = null,
    val isGuest: Boolean = false,
    val adminMods: AdminModsState = AdminModsState(),
    val showCodeDialog: Boolean = false,
    val showAdminPanel: Boolean = false,
    val showLightningStudio: Boolean = false
)

class MainViewModel(
    application: Application,
    val uid: String,
    val displayName: String,
    val isGuest: Boolean = false
) : AndroidViewModel(application) {

    private val rosterRepo = RosterRepository(application)
    private val progressionStore = ProgressionStore(application)
    private val firebaseRepo = FirebaseRepository(application)
    private val combatEngine = CombatEngine()
    private val soundEngine = SoundEngine()

    private val _uiState = MutableStateFlow(MainUiState(isGuest = isGuest))
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private val listenerJobs = mutableListOf<Job>()
    private var recordedCurrentMatchResult = false
    private var syncedCloudInitially = false

    val isVerifiedAdmin: Boolean
        get() = !isGuest && firebaseRepo.isVerifiedOwnerAdmin()

    init {
        viewModelScope.launch {
            val roster = rosterRepo.loadRoster()
            val initialProgress = progressionStore.progressFlow.first()
            val p1Raw = roster.find { it.id == initialProgress.lastPlayerId } ?: roster.firstOrNull()
            val p1 = p1Raw?.let { resolveEffectiveFighter(it, initialProgress) }
            val cpu = roster.find { it.id == initialProgress.lastOpponentId } ?: roster.getOrNull(1) ?: p1

            _uiState.update {
                it.copy(roster = roster, progress = initialProgress, selectedPlayer = p1, selectedOpponent = cpu, isGuest = isGuest)
            }

            launch {
                progressionStore.progressFlow.collect { prog ->
                    _uiState.update { state ->
                        val updatedP1 = state.selectedPlayer?.let { curP1 ->
                            val raw = state.roster.find { it.id == curP1.id } ?: curP1
                            resolveEffectiveFighter(raw, prog)
                        }
                        state.copy(progress = prog, selectedPlayer = updatedP1)
                    }
                }
            }
            startFirestoreListeners()
        }
    }

    fun resolveEffectiveFighter(fighter: FighterConfig, prog: PlayerProgress): FighterConfig {
        if (!fighter.isOmniMoveSet) return fighter
        return fighter.copy(
            weapon = prog.lightningRkWeapon,
            signatureType = prog.lightningRkSignature,
            signatureName = "Omni ${prog.lightningRkSignature.displayName}",
            finisherStyle = prog.lightningRkFinisher,
            finisherName = "Tempest ${prog.lightningRkFinisher.displayName}"
        )
    }

    private fun startFirestoreListeners() {
        listenerJobs.forEach { it.cancel() }
        listenerJobs.clear()
        if (isGuest || uid.isBlank() || uid == "guest_local" || firebaseRepo.currentUserId().isNullOrBlank()) {
            return
        }

        listenerJobs += viewModelScope.launch {
            firebaseRepo.observeUserProfile(uid)
                .catch { e ->
                    if (e is CancellationException) throw e
                    Log.e("MainViewModel", "User profile listener failed", e)
                }
                .collect { doc ->
                    if (doc == null) {
                        if (!syncedCloudInitially) {
                            syncedCloudInitially = true
                            val cur = _uiState.value.progress
                            firebaseRepo.saveOrInitUserProfile(uid, displayName, cur)
                            firebaseRepo.syncRankedProfile(uid, displayName, cur)
                        }
                    } else if (!syncedCloudInitially) {
                        syncedCloudInitially = true
                        progressionStore.updateProgress { local ->
                            local.copy(
                                coins = maxOf(local.coins, doc.coins),
                                level = maxOf(local.level, doc.level),
                                xp = if (doc.level > local.level) doc.xp else maxOf(local.xp, doc.xp),
                                rankPoints = doc.rankPoints,
                                totalWins = maxOf(local.totalWins, doc.totalWins),
                                totalKos = maxOf(local.totalKos, doc.totalKos),
                                arcadeClears = maxOf(local.arcadeClears, doc.arcadeClears),
                                storyChapter = maxOf(local.storyChapter, doc.storyChapter),
                                battlePassXp = maxOf(local.battlePassXp, doc.battlePassXp),
                                battlePassPremium = local.battlePassPremium || doc.battlePassPremium,
                                claimedPassTiers = local.claimedPassTiers + doc.claimedPassTiers,
                                ownedFighterIds = local.ownedFighterIds + doc.ownedFighterIds,
                                ownedAccessories = local.ownedAccessories + doc.ownedAccessories,
                                ownedMutations = local.ownedMutations + doc.ownedMutations,
                                healingPotions = maxOf(local.healingPotions, doc.healingPotions),
                                completedQuests = local.completedQuests + doc.completedQuests,
                                claimedEasterEggs = local.claimedEasterEggs + doc.claimedEasterEggs
                            )
                        }
                    }
                }
        }

        listenerJobs += viewModelScope.launch {
            firebaseRepo.observeLeaderboard()
                .catch { e -> if (e is CancellationException) throw e else Log.w("MainVM", "LB: ${e.message}") }
                .collect { list -> _uiState.update { it.copy(leaderboard = list) } }
        }
        listenerJobs += viewModelScope.launch {
            firebaseRepo.observeOpenDuels()
                .catch { e -> if (e is CancellationException) throw e else Log.w("MainVM", "Duels: ${e.message}") }
                .collect { list -> _uiState.update { it.copy(openDuels = list) } }
        }
        listenerJobs += viewModelScope.launch {
            firebaseRepo.observeOpenTrades()
                .catch { e -> if (e is CancellationException) throw e else Log.w("MainVM", "Trades: ${e.message}") }
                .collect { list -> _uiState.update { it.copy(openTrades = list) } }
        }
        listenerJobs += viewModelScope.launch {
            firebaseRepo.observeLiveEvents()
                .catch { e -> if (e is CancellationException) throw e else Log.w("MainVM", "Events: ${e.message}") }
                .collect { list -> _uiState.update { it.copy(liveEvents = list) } }
        }
        listenerJobs += viewModelScope.launch {
            firebaseRepo.observeLiveStock()
                .catch { e -> if (e is CancellationException) throw e else Log.w("MainVM", "Stock: ${e.message}") }
                .collect { list -> _uiState.update { it.copy(liveStock = list) } }
        }
    }

    private fun pushCloudSync() {
        if (isGuest || uid.isBlank() || uid == "guest_local" || firebaseRepo.currentUserId().isNullOrBlank()) {
            return
        }
        viewModelScope.launch {
            val prog = progressionStore.progressFlow.first()
            firebaseRepo.saveOrInitUserProfile(uid, displayName, prog)
            firebaseRepo.syncRankedProfile(uid, displayName, prog)
        }
    }

    fun signOut(context: Context) {
        if (isGuest) return
        viewModelScope.launch {
            withContext(NonCancellable) {
                listenerJobs.forEach { it.cancel() }
                listenerJobs.clear()
                runCatching {
                    CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
                }
                Firebase.auth.signOut()
            }
        }
    }

    fun openRoster() = _uiState.update { it.copy(screen = AppScreen.ROSTER) }
    fun openStory() = _uiState.update { it.copy(screen = AppScreen.STORY) }
    fun openRng() = _uiState.update { it.copy(screen = AppScreen.RNG_UNBOX, lastUnboxResult = null) }
    fun openMetaTab(tab: Int) = _uiState.update { it.copy(screen = AppScreen.META_HUB, metaTab = tab) }
    fun openOnlineTab(tab: Int) = _uiState.update { it.copy(screen = AppScreen.ONLINE_SERVER, onlineTab = tab, statusBanner = null) }
    fun closeSubScreen() = _uiState.update { it.copy(screen = AppScreen.HUB, statusBanner = null) }
    fun selectMode(mode: GameMode) = _uiState.update { it.copy(selectedMode = mode) }

    fun toggleSfx() {
        val next = !_uiState.value.sfxEnabled
        soundEngine.enabled = next
        _uiState.update { it.copy(sfxEnabled = next) }
    }

    fun selectDifficulty(difficulty: Difficulty) {
        val state = _uiState.value
        val p1 = state.selectedPlayer ?: return
        val cpu = state.selectedOpponent ?: return
        viewModelScope.launch { progressionStore.saveSelection(p1.id, cpu.id, difficulty, state.progress.arenaStage) }
    }

    fun selectArena(stage: ArenaStage) {
        val state = _uiState.value
        val p1 = state.selectedPlayer ?: return
        val cpu = state.selectedOpponent ?: return
        viewModelScope.launch { progressionStore.saveSelection(p1.id, cpu.id, state.progress.difficulty, stage) }
    }

    fun setPlayerFighter(fighter: FighterConfig) {
        val state = _uiState.value
        if (fighter.id !in state.progress.ownedFighterIds) return
        val resolved = resolveEffectiveFighter(fighter, state.progress)
        val cpu = state.selectedOpponent ?: resolved
        _uiState.update { it.copy(selectedPlayer = resolved) }
        viewModelScope.launch { progressionStore.saveSelection(resolved.id, cpu.id, state.progress.difficulty, state.progress.arenaStage) }
    }

    fun setOpponentFighter(fighter: FighterConfig) {
        val state = _uiState.value
        val p1 = state.selectedPlayer ?: fighter
        _uiState.update { it.copy(selectedOpponent = fighter) }
        viewModelScope.launch { progressionStore.saveSelection(p1.id, fighter.id, state.progress.difficulty, state.progress.arenaStage) }
    }

    fun swapFighters() {
        val state = _uiState.value
        val p1 = state.selectedPlayer ?: return
        val cpu = state.selectedOpponent ?: return
        if (cpu.id !in state.progress.ownedFighterIds) return
        _uiState.update { it.copy(selectedPlayer = cpu, selectedOpponent = p1) }
        viewModelScope.launch { progressionStore.saveSelection(cpu.id, p1.id, state.progress.difficulty, state.progress.arenaStage) }
    }

    fun randomizeMatchup() {
        val state = _uiState.value
        val owned = state.roster.filter { it.id in state.progress.ownedFighterIds }.ifEmpty { state.roster }
        if (state.roster.size < 2) return
        val p1 = owned.random()
        val cpu = state.roster.filter { it.id != p1.id }.randomOrNull() ?: state.roster.first()
        _uiState.update { it.copy(selectedPlayer = p1, selectedOpponent = cpu) }
        viewModelScope.launch { progressionStore.saveSelection(p1.id, cpu.id, state.progress.difficulty, state.progress.arenaStage) }
    }

    fun toggleFavorite(fighterId: String) {
        viewModelScope.launch { progressionStore.toggleFavorite(fighterId) }
    }

    fun toggleHitboxesDefault() {
        val next = !_uiState.value.progress.showHitboxesDefault
        viewModelScope.launch { progressionStore.setShowHitboxesDefault(next) }
        _uiState.update { it.copy(combatSnapshot = it.combatSnapshot?.copy(showHitboxes = next)) }
    }

    fun toggleHighGraphics() {
        val next = !_uiState.value.progress.highGraphics
        viewModelScope.launch { progressionStore.setHighGraphics(next) }
        _uiState.update { it.copy(combatSnapshot = it.combatSnapshot?.copy(highGraphics = next)) }
    }

    fun startMatch() = launchCombat(_uiState.value.selectedMode, null, null)

    fun startTutorial() {
        _uiState.update { it.copy(selectedMode = GameMode.TUTORIAL) }
        launchCombat(GameMode.TUTORIAL, null, null)
    }

    fun startStoryEpisode(ep: StoryEpisode) = launchCombat(GameMode.STORY_EPISODE, ep, null)

    fun startQuickRankedDuel(targetOpponent: RankedProfileDoc?) {
        val state = _uiState.value
        val oppFighter = targetOpponent?.let { prof -> state.roster.find { it.id == prof.selectedFighterId } }
            ?: state.roster.filter { it.isShowCast && it.id != state.selectedPlayer?.id }.randomOrNull()
            ?: state.selectedOpponent
        if (oppFighter != null) _uiState.update { it.copy(selectedOpponent = oppFighter) }
        launchCombat(GameMode.ONLINE_DUEL, null, null)
    }

    fun acceptDuelMatch(duel: DuelMatchDoc) {
        val oppFighter = _uiState.value.roster.find { it.id == duel.challengerFighterId } ?: _uiState.value.selectedOpponent
        if (oppFighter != null) _uiState.update { it.copy(selectedOpponent = oppFighter) }
        launchCombat(GameMode.ONLINE_DUEL, null, duel)
    }

    private fun launchCombat(mode: GameMode, storyEp: StoryEpisode?, duelDoc: DuelMatchDoc?) {
        val state = _uiState.value
        val roster = state.roster
        val prog = state.progress
        val p1Base = if (storyEp != null) {
            roster.find { it.id == storyEp.playerFighterId } ?: state.selectedPlayer
        } else {
            state.selectedPlayer
        } ?: return
        val p1 = resolveEffectiveFighter(p1Base, prog)
        val cpu = if (storyEp != null) {
            roster.find { it.id == storyEp.enemyFighterId } ?: state.selectedOpponent
        } else {
            state.selectedOpponent
        } ?: return

        recordedCurrentMatchResult = false
        val strengthMult = if (prog.strengthBoostMatches > 0 && mode != GameMode.TUTORIAL && mode != GameMode.TRAINING_DOJO) 2f else 1f
        val arena = storyEp?.stage ?: prog.arenaStage
        val diff = storyEp?.difficulty ?: prog.difficulty
        // Restrict online cheats: NEVER carry adminMods into public ONLINE_DUEL matches!
        val activeMods = if (mode == GameMode.ONLINE_DUEL) AdminModsState() else state.adminMods

        if (p1.id == "show_benny" && "egg_benny_win" !in prog.claimedEasterEggs) {
            claimEasterEgg("egg_benny_win")
        }

        val snapshot = when (mode) {
            GameMode.ARCADE_GAUNTLET -> {
                val bosses = Archetype.entries.take(5).mapNotNull { arch ->
                    roster.filter { it.archetype == arch && it.id != p1.id }.randomOrNull()
                }.ifEmpty { listOf(cpu) }
                _uiState.update { it.copy(arcadeQueue = bosses, arcadeStageIndex = 0) }
                combatEngine.createMatch(
                    p1, listOf(bosses.first()), GameMode.ARCADE_GAUNTLET, diff, prog.showHitboxesDefault,
                    0, bosses.size, prog.accessoryEnum, prog.mutationEnum, strengthMult, prog.healingPotions, prog.highGraphics, arena
                )
            }
            GameMode.ARENA_BRAWL -> {
                val twin2 = roster.filter { it.id != p1.id && it.id != cpu.id }.randomOrNull() ?: cpu
                combatEngine.createMatch(
                    p1, listOf(cpu, twin2), GameMode.ARENA_BRAWL, diff, prog.showHitboxesDefault,
                    0, 1, prog.accessoryEnum, prog.mutationEnum, strengthMult, prog.healingPotions, prog.highGraphics, arena
                )
            }
            else -> {
                val extraFoes = storyEp?.extraEnemyIds.orEmpty().mapNotNull { id ->
                    roster.find { it.id == id }
                }
                combatEngine.createMatch(
                    p1, listOf(cpu) + extraFoes, mode, if (mode == GameMode.TUTORIAL) Difficulty.ROOKIE else diff,
                    if (mode == GameMode.TRAINING_DOJO) true else prog.showHitboxesDefault,
                    0, 1, prog.accessoryEnum, prog.mutationEnum, strengthMult, prog.healingPotions, prog.highGraphics, arena
                )
            }
        }.copy(adminMods = activeMods)

        _uiState.update {
            it.copy(
                screen = AppScreen.BATTLE,
                selectedMode = mode,
                isPaused = false,
                showAdminPanel = false,
                activeStoryEpisode = storyEp,
                activeDuelMatch = duelDoc,
                combatSnapshot = snapshot
            )
        }
    }

    fun advanceTutorialStep() {
        _uiState.update { state ->
            val snap = state.combatSnapshot ?: return@update state
            val tut = snap.tutorial ?: return@update state
            val nextIdx = (tut.stepIndex + 1).coerceAtMost(5)
            val updatedPlayer = if (nextIdx == 4) snap.player.copy(finisherMeter = 100f) else snap.player
            state.copy(combatSnapshot = snap.copy(player = updatedPlayer, tutorial = tut.copy(stepIndex = nextIdx)))
        }
    }

    fun advanceArcadeStage() {
        val state = _uiState.value
        val p1 = state.selectedPlayer ?: return
        val prog = state.progress
        val nextIndex = state.arcadeStageIndex + 1
        if (nextIndex >= state.arcadeQueue.size) {
            exitBattle()
            return
        }
        recordedCurrentMatchResult = false
        val nextBoss = state.arcadeQueue[nextIndex]
        val snapshot = combatEngine.createMatch(
            p1, listOf(nextBoss), GameMode.ARCADE_GAUNTLET, prog.difficulty, prog.showHitboxesDefault,
            nextIndex, state.arcadeQueue.size, prog.accessoryEnum, prog.mutationEnum, 1f, prog.healingPotions, prog.highGraphics, prog.arenaStage
        )
        _uiState.update { it.copy(arcadeStageIndex = nextIndex, isPaused = false, combatSnapshot = snapshot) }
    }

    fun restartMatch() = launchCombat(_uiState.value.selectedMode, _uiState.value.activeStoryEpisode, _uiState.value.activeDuelMatch)
    fun togglePause() = _uiState.update { it.copy(isPaused = !it.isPaused) }
    fun exitBattle() = _uiState.update { it.copy(screen = AppScreen.HUB, isPaused = false, combatSnapshot = null) }

    fun stepCombat(input: InputState, dt: Float) {
        val state = _uiState.value
        if (state.isPaused) return
        val snap = state.combatSnapshot ?: return
        val nextSnap = combatEngine.step(snap, input, dt, soundEngine::play)

        if (nextSnap.matchEnded && !recordedCurrentMatchResult &&
            nextSnap.mode != GameMode.TRAINING_DOJO && nextSnap.mode != GameMode.TUTORIAL
        ) {
            recordedCurrentMatchResult = true
            val clearedArcade = nextSnap.mode == GameMode.ARCADE_GAUNTLET &&
                nextSnap.playerWonMatch && nextSnap.arcadeStageIndex == nextSnap.arcadeTotalStages - 1
            val storyEp = state.activeStoryEpisode
            val duelDoc = state.activeDuelMatch
            val holidayMult = ShowLoreCatalog.currentHolidayBanner().third
            val liveEventMult = state.liveEvents.maxOfOrNull { it.bonusCoinsMult } ?: 1.0
            val eventMult = maxOf(holidayMult, liveEventMult)

            viewModelScope.launch {
                progressionStore.updateProgress { cur ->
                    val moneyMult = (if (cur.moneyBoostMatches > 0) 2.0 else 1.0) * cur.coinMultiplier.coerceAtLeast(1)
                    val baseCoins = if (nextSnap.playerWonMatch) {
                        storyEp?.rewardCoins ?: if (nextSnap.mode == GameMode.ONLINE_DUEL) 130 else 85
                    } else 25
                    val earnedCoins = (baseCoins * moneyMult * eventMult).toInt()
                    val earnedXp = if (nextSnap.playerWonMatch) (storyEp?.rewardXp ?: 75) else 25
                    val nextStory = if (storyEp != null && nextSnap.playerWonMatch) maxOf(cur.storyChapter, storyEp.index + 1) else cur.storyChapter
                    val unlocked = storyEp?.unlockFighterId?.takeIf { nextSnap.playerWonMatch }
                    val rpDelta = if (nextSnap.mode == GameMode.ONLINE_DUEL) (if (nextSnap.playerWonMatch) 28 else -12) else 0

                    cur.copy(
                        totalKos = cur.totalKos + nextSnap.totalKosInMatch,
                        totalFinisherKos = cur.totalFinisherKos + if (nextSnap.finisherKoAchieved) 1 else 0,
                        arcadeClears = cur.arcadeClears + if (clearedArcade) 1 else 0,
                        totalWins = cur.totalWins + if (nextSnap.playerWonMatch) 1 else 0,
                        coins = cur.coins + earnedCoins,
                        xp = cur.xp + earnedXp,
                        battlePassXp = cur.battlePassXp + earnedXp,
                        rankPoints = (cur.rankPoints + rpDelta).coerceAtLeast(0),
                        storyChapter = nextStory,
                        ownedFighterIds = if (unlocked != null) cur.ownedFighterIds + unlocked else cur.ownedFighterIds,
                        healingPotions = (cur.healingPotions - nextSnap.usedHealingPotions).coerceAtLeast(0),
                        moneyBoostMatches = (cur.moneyBoostMatches - 1).coerceAtLeast(0),
                        strengthBoostMatches = (cur.strengthBoostMatches - 1).coerceAtLeast(0)
                    )
                }
                if (!isGuest && duelDoc != null) {
                    val pFighter = state.selectedPlayer?.id ?: "show_rk"
                    val winner = if (nextSnap.playerWonMatch) uid else duelDoc.userId
                    firebaseRepo.completeDuelMatch(duelDoc.id, duelDoc.userId, uid, displayName, pFighter, winner, if (nextSnap.playerWonMatch) 28 else -12)
                }
                pushCloudSync()
            }
        }
        _uiState.update { it.copy(combatSnapshot = nextSnap) }
    }

    // --- RNG Unboxing, Armory, Pass, Quests, Daily & Easter Eggs ---
    fun rollRngCrate(tier: Int, cost: Int) {
        val state = _uiState.value
        val prog = state.progress
        val canAfford = prog.infiniteCoins || prog.coins >= cost
        if (!canAfford || state.roster.isEmpty()) return

        val forced = if (prog.forcedRngFighterId.isNotBlank()) {
            state.roster.find { it.id == prog.forcedRngFighterId }
        } else null

        val lightningRk = state.roster.find { it.id == "show_lightning_rk" }
        val effectiveLuck = if (prog.infiniteLuck) maxOf(prog.crateLuckMultiplier, 100) else prog.crateLuckMultiplier.coerceAtLeast(1)
        val lightningChance = (0.001 * effectiveLuck).coerceAtMost(0.50) // 0.1% base chance scaled by Admin Crate Luck!

        val chosen = when {
            forced != null -> forced
            lightningRk != null && Random.nextDouble() < lightningChance -> lightningRk
            else -> {
                val basePool = when (tier) {
                    2 -> state.roster.filter { it.rarity == FighterRarity.EPIC || it.rarity == FighterRarity.LEGENDARY || it.rarity == FighterRarity.MYTHIC }
                    1 -> state.roster.filter { it.rarity != FighterRarity.COMMON }
                    else -> state.roster
                }.filter { !it.isOmniMoveSet }.ifEmpty { state.roster }

                val totalWeight = basePool.sumOf { f ->
                    val luckBoost = if (effectiveLuck > 1 && (f.rarity == FighterRarity.MYTHIC || f.rarity == FighterRarity.LEGENDARY || f.rarity == FighterRarity.EPIC)) {
                        effectiveLuck.toDouble()
                    } else 1.0
                    (f.rarity.pullWeight.toDouble() * luckBoost).coerceAtLeast(1.0)
                }
                var roll = Random.nextDouble() * totalWeight
                var picked = basePool.first()
                for (f in basePool) {
                    val luckBoost = if (effectiveLuck > 1 && (f.rarity == FighterRarity.MYTHIC || f.rarity == FighterRarity.LEGENDARY || f.rarity == FighterRarity.EPIC)) {
                        effectiveLuck.toDouble()
                    } else 1.0
                    roll -= (f.rarity.pullWeight.toDouble() * luckBoost).coerceAtLeast(1.0)
                    if (roll <= 0.0) {
                        picked = f
                        break
                    }
                }
                picked
            }
        }
        val isDup = chosen.id in prog.ownedFighterIds
        val refund = if (isDup) chosen.rarity.duplicateCoins else 0

        viewModelScope.launch {
            progressionStore.updateProgress { cur ->
                val spentCoins = if (cur.infiniteCoins) cur.coins else (cur.coins - cost + refund).coerceAtLeast(0)
                cur.copy(
                    coins = spentCoins,
                    ownedFighterIds = cur.ownedFighterIds + chosen.id,
                    xp = cur.xp + 25,
                    battlePassXp = cur.battlePassXp + 25
                )
            }
            pushCloudSync()
        }
        _uiState.update { it.copy(lastUnboxResult = UnboxResult(chosen, isDup, refund)) }
    }

    fun dismissUnboxCutscene() = _uiState.update { it.copy(lastUnboxResult = null) }

    fun buyOrEquipAccessory(acc: AccessoryItem) {
        viewModelScope.launch {
            progressionStore.updateProgress { cur ->
                val owned = acc.id in cur.ownedAccessories || acc == AccessoryItem.NONE
                if (owned) {
                    cur.copy(equippedAccessory = acc.id)
                } else if (cur.infiniteCoins || cur.coins >= acc.priceCoins) {
                    val nextCoins = if (cur.infiniteCoins) cur.coins else cur.coins - acc.priceCoins
                    cur.copy(coins = nextCoins, ownedAccessories = cur.ownedAccessories + acc.id, equippedAccessory = acc.id)
                } else cur
            }
            pushCloudSync()
        }
    }

    fun buyOrEquipMutation(mut: MutationItem) {
        viewModelScope.launch {
            progressionStore.updateProgress { cur ->
                val owned = mut.id in cur.ownedMutations || mut == MutationItem.NONE
                if (owned) {
                    cur.copy(equippedMutation = mut.id)
                } else if (cur.infiniteCoins || cur.coins >= mut.priceCoins) {
                    val nextCoins = if (cur.infiniteCoins) cur.coins else cur.coins - mut.priceCoins
                    cur.copy(coins = nextCoins, ownedMutations = cur.ownedMutations + mut.id, equippedMutation = mut.id)
                } else cur
            }
            pushCloudSync()
        }
    }

    fun buyPotion() = buyConsumable(90) { it.copy(healingPotions = it.healingPotions + 1) }
    fun buyMoneyBoost() = buyConsumable(140) { it.copy(moneyBoostMatches = it.moneyBoostMatches + 1) }
    fun buyStrengthBoost() = buyConsumable(160) { it.copy(strengthBoostMatches = it.strengthBoostMatches + 1) }

    private fun buyConsumable(cost: Int, onBought: (PlayerProgress) -> PlayerProgress) {
        viewModelScope.launch {
            progressionStore.updateProgress { cur ->
                if (cur.infiniteCoins) onBought(cur)
                else if (cur.coins >= cost) onBought(cur.copy(coins = cur.coins - cost)) else cur
            }
            pushCloudSync()
        }
    }

    fun unlockPremiumPass() {
        viewModelScope.launch {
            progressionStore.updateProgress { cur ->
                if (!cur.battlePassPremium && (cur.infiniteCoins || cur.coins >= 600)) {
                    val nextCoins = if (cur.infiniteCoins) cur.coins else cur.coins - 600
                    cur.copy(coins = nextCoins, battlePassPremium = true)
                } else cur
            }
            pushCloudSync()
        }
    }

    fun claimPassTier(tierNum: Int, isPremium: Boolean) {
        val tier = ShowLoreCatalog.battlePassTiers.find { it.tier == tierNum } ?: return
        val key = if (isPremium) "prem_$tierNum" else "free_$tierNum"
        viewModelScope.launch {
            progressionStore.updateProgress { cur ->
                if (cur.battlePassXp < tier.requiredXp || key in cur.claimedPassTiers) return@updateProgress cur
                if (isPremium && !cur.battlePassPremium) return@updateProgress cur
                val addCoins = if (isPremium) tier.premiumCoins else tier.freeCoins
                val addPotions = if (!isPremium) tier.freePotions else 0
                val addBoosts = if (isPremium) tier.premiumBoosts else 0
                val acc = if (isPremium) tier.unlockAccessory?.id else null
                val mut = if (isPremium) tier.unlockMutation?.id else null
                val fig = tier.unlockFighterId
                cur.copy(
                    coins = cur.coins + addCoins,
                    healingPotions = cur.healingPotions + addPotions,
                    moneyBoostMatches = cur.moneyBoostMatches + addBoosts,
                    ownedAccessories = if (acc != null) cur.ownedAccessories + acc else cur.ownedAccessories,
                    ownedMutations = if (mut != null) cur.ownedMutations + mut else cur.ownedMutations,
                    ownedFighterIds = if (fig != null) cur.ownedFighterIds + fig else cur.ownedFighterIds,
                    claimedPassTiers = cur.claimedPassTiers + key
                )
            }
            pushCloudSync()
        }
    }

    fun canClaimDaily(prog: PlayerProgress): Boolean {
        val today = System.currentTimeMillis() / 86_400_000L
        return today > prog.lastDailyClaimEpochDay
    }

    fun claimDailyReward() {
        val today = System.currentTimeMillis() / 86_400_000L
        viewModelScope.launch {
            progressionStore.updateProgress { cur ->
                if (today <= cur.lastDailyClaimEpochDay) return@updateProgress cur
                val def = ShowLoreCatalog.dailyRewards[cur.claimedDailyDay % 7]
                cur.copy(
                    coins = cur.coins + def.coins,
                    healingPotions = cur.healingPotions + def.potions,
                    moneyBoostMatches = cur.moneyBoostMatches + def.moneyBoosts,
                    strengthBoostMatches = cur.strengthBoostMatches + def.strengthBoosts,
                    claimedDailyDay = cur.claimedDailyDay + 1,
                    lastDailyClaimEpochDay = today
                )
            }
            pushCloudSync()
        }
    }

    fun claimQuest(questId: String) {
        val q = ShowLoreCatalog.quests.find { it.id == questId } ?: return
        viewModelScope.launch {
            progressionStore.updateProgress { cur ->
                if (q.id in cur.completedQuests || !q.checkCompleted(cur)) return@updateProgress cur
                cur.copy(
                    coins = cur.coins + q.rewardCoins,
                    xp = cur.xp + q.rewardXp,
                    battlePassXp = cur.battlePassXp + q.rewardXp,
                    completedQuests = cur.completedQuests + q.id
                )
            }
            pushCloudSync()
        }
    }

    fun claimEasterEgg(eggId: String) {
        val egg = ShowLoreCatalog.easterEggs.find { it.id == eggId } ?: return
        viewModelScope.launch {
            progressionStore.updateProgress { cur ->
                if (egg.id in cur.claimedEasterEggs) return@updateProgress cur
                cur.copy(coins = cur.coins + egg.rewardCoins, claimedEasterEggs = cur.claimedEasterEggs + egg.id)
            }
            pushCloudSync()
        }
    }

    // --- Online Duels, Trading Server, Live Drops & Admin ---
    private fun requireOnlineAccount(): Boolean {
        if (!isGuest && !firebaseRepo.currentUserId().isNullOrBlank()) return true
        _uiState.update {
            it.copy(statusBanner = "Guest Mode is offline. Tap Sign in with Google to use Ranked Duels, Trading & Live Drops!")
        }
        return false
    }

    fun createOpenDuel() {
        if (!requireOnlineAccount()) return
        val fighterId = _uiState.value.selectedPlayer?.id ?: "show_rk"
        viewModelScope.launch {
            val res = firebaseRepo.createDuelMatch(uid, displayName, fighterId)
            _uiState.update { it.copy(statusBanner = if (res.isSuccess) "Open Duel posted to Arena!" else "Failed to post duel.") }
        }
    }

    fun postTrade(fighter: FighterConfig, askingCoins: Int) {
        if (!requireOnlineAccount()) return
        viewModelScope.launch {
            val label = "${fighter.name} [${fighter.rarity.label}]"
            val res = firebaseRepo.postTradeListing(uid, displayName, fighter.id, label, askingCoins, "")
            _uiState.update { it.copy(statusBanner = if (res.isSuccess) "Listed ${fighter.name} for $askingCoins coins!" else "Could not post trade.") }
        }
    }

    fun buyTrade(trade: TradeListingDoc) {
        if (!requireOnlineAccount()) return
        viewModelScope.launch {
            if (_uiState.value.progress.coins < trade.askingCoins) return@launch
            val res = firebaseRepo.buyTradeListing(trade.id, uid)
            if (res.isSuccess) {
                progressionStore.updateProgress { cur ->
                    cur.copy(
                        coins = (cur.coins - trade.askingCoins).coerceAtLeast(0),
                        ownedFighterIds = cur.ownedFighterIds + trade.offeredFighterId
                    )
                }
                pushCloudSync()
                _uiState.update { it.copy(statusBanner = "Traded! Unlocked ${trade.offeredItemLabel}!") }
            } else {
                _uiState.update { it.copy(statusBanner = "Trade was already claimed.") }
            }
        }
    }

    fun cancelTrade(trade: TradeListingDoc) {
        if (!requireOnlineAccount()) return
        viewModelScope.launch {
            firebaseRepo.cancelTradeListing(trade.id)
            _uiState.update { it.copy(statusBanner = "Trade listing cancelled.") }
        }
    }

    fun buyLiveStock(drop: LiveStockDropDoc) {
        if (!requireOnlineAccount()) return
        viewModelScope.launch {
            if (_uiState.value.progress.coins < drop.priceCoins || drop.fighterId in _uiState.value.progress.ownedFighterIds) return@launch
            val res = firebaseRepo.claimLiveStockUnit(drop.id)
            if (res.isSuccess) {
                progressionStore.updateProgress { cur ->
                    cur.copy(
                        coins = (cur.coins - drop.priceCoins).coerceAtLeast(0),
                        ownedFighterIds = cur.ownedFighterIds + drop.fighterId
                    )
                }
                pushCloudSync()
                _uiState.update { it.copy(statusBanner = "Claimed Live Stock Drop: ${drop.fighterName}!") }
            } else {
                _uiState.update { it.copy(statusBanner = "Stock sold out or unavailable.") }
            }
        }
    }

    fun adminDropStock(fighter: FighterConfig, price: Int, stock: Int, note: String) {
        if (!_uiState.value.progress.adminMenuUnlocked || !requireOnlineAccount()) return
        viewModelScope.launch {
            val res = firebaseRepo.dropRareFighterToStock(uid, fighter, price, stock, note)
            _uiState.update { it.copy(statusBanner = if (res.isSuccess) "Dropped ${fighter.name} (x$stock) to Live Stock!" else "Owner Admin role required for live drops.") }
        }
    }

    fun adminPublishEvent(title: String, subtitle: String, versionTag: String, fighterId: String) {
        if (!_uiState.value.progress.adminMenuUnlocked || !requireOnlineAccount()) return
        viewModelScope.launch {
            val res = firebaseRepo.publishLiveEvent(uid, title, subtitle, versionTag, "LIVE UPDATE", fighterId, 1.5)
            _uiState.update { it.copy(statusBanner = if (res.isSuccess) "Live Event pushed to all players!" else "Owner Admin role required.") }
        }
    }

    fun adminGrantDevPack() {
        if (!_uiState.value.progress.adminMenuUnlocked) return
        viewModelScope.launch {
            progressionStore.updateProgress { cur ->
                cur.copy(coins = cur.coins + 1000, xp = cur.xp + 500, battlePassXp = cur.battlePassXp + 400, healingPotions = cur.healingPotions + 3)
            }
            pushCloudSync()
            _uiState.update { it.copy(statusBanner = "Dev Pack Granted: +1000 Coins, +500 XP, +3 Potions!") }
        }
    }

    fun adminUnlockShowCast() {
        if (!_uiState.value.progress.adminMenuUnlocked) return
        val showIds = _uiState.value.roster.filter { it.isShowCast }.map { it.id }.toSet()
        viewModelScope.launch {
            progressionStore.updateProgress { cur -> cur.copy(ownedFighterIds = cur.ownedFighterIds + showIds) }
            pushCloudSync()
            _uiState.update { it.copy(statusBanner = "Unlocked all Clash Show Characters!") }
        }
    }

    // --- Code Redeem (`legoatboi`), Local Admin Sandbox & Lightning RK Omni-Moveset ---
    fun setShowCodeDialog(show: Boolean) = _uiState.update { it.copy(showCodeDialog = show) }
    fun setShowAdminPanel(show: Boolean) = _uiState.update { state ->
        state.copy(showAdminPanel = show && state.progress.adminMenuUnlocked)
    }
    fun setShowLightningStudio(show: Boolean) = _uiState.update { it.copy(showLightningStudio = show) }

    fun redeemCode(rawCode: String): String {
        val code = rawCode.trim()
        return if (code.equals("legoatboi", ignoreCase = true)) {
            viewModelScope.launch {
                progressionStore.updateProgress { cur -> cur.copy(adminMenuUnlocked = true) }
            }
            "CODE ACCEPTED! What's your name? Pick Abdoullah, Cheikna, Woodson, Cortez, Withlord, Takota, or Manny!"
        } else {
            "Invalid code \"$code\". Try again!"
        }
    }

    fun selectAdminName(name: String) {
        val clean = name.trim().ifBlank { "Abdoullah" }
        viewModelScope.launch {
            progressionStore.updateProgress { cur ->
                cur.copy(
                    adminMenuUnlocked = true,
                    activeAdminName = clean,
                    globalAnnouncementText = "$clean activated ADMIN ABUSE! Live Events annually every Saturday \"unless we are buzy\""
                )
            }
        }
    }

    fun sendGlobalText(rawText: String) {
        if (!_uiState.value.progress.adminMenuUnlocked) return
        val adminTag = _uiState.value.progress.activeAdminName.ifBlank { "ADMIN" }
        val clean = rawText.trim().ifBlank { "SATURDAY ADMIN ABUSE LIVE! (unless we are buzy)" }.take(140)
        val bannerLine = "[$adminTag] $clean"
        viewModelScope.launch {
            progressionStore.updateProgress { cur -> cur.copy(globalAnnouncementText = bannerLine) }
            if (isVerifiedAdmin) {
                val featured = _uiState.value.selectedPlayer?.id ?: "show_lightning_rk"
                firebaseRepo.publishLiveEvent(
                    adminUid = uid,
                    title = clean.take(80),
                    subtitle = "$adminTag Global Broadcast • Annually every Saturday \"unless we are buzy\"",
                    versionTag = "GLOBAL ADMIN",
                    holidayTheme = "SATURDAY ADMIN ABUSE",
                    featuredFighterId = featured,
                    bonusCoinsMult = _uiState.value.progress.coinMultiplier.toDouble().coerceIn(1.0, 5.0)
                )
            }
        }
        _uiState.update { state ->
            val snap = state.combatSnapshot
            state.copy(
                statusBanner = "Global Banner Updated: $bannerLine",
                combatSnapshot = snap?.copy(bannerText = bannerLine.uppercase(), bannerTimer = 2.8f)
            )
        }
    }

    fun improveCoins(addAmount: Int) {
        if (!_uiState.value.progress.adminMenuUnlocked) return
        viewModelScope.launch {
            progressionStore.updateProgress { cur ->
                cur.copy(coins = (cur.coins + addAmount).coerceAtLeast(0))
            }
            pushCloudSync()
        }
    }

    fun setCoinMultiplier(mult: Int) {
        if (!_uiState.value.progress.adminMenuUnlocked) return
        viewModelScope.launch {
            progressionStore.updateProgress { cur ->
                cur.copy(coinMultiplier = mult.coerceIn(1, 100))
            }
        }
    }

    fun setCrateLuckMultiplier(mult: Int) {
        if (!_uiState.value.progress.adminMenuUnlocked) return
        viewModelScope.launch {
            progressionStore.updateProgress { cur ->
                cur.copy(crateLuckMultiplier = mult.coerceIn(1, 500))
            }
        }
    }

    fun boostCrewMember(targetName: String, addCoins: Int, luckMult: Int) {
        if (!_uiState.value.progress.adminMenuUnlocked) return
        val sender = _uiState.value.progress.activeAdminName.ifBlank { "Admin" }
        val bannerLine = "[$sender -> $targetName] +${addCoins} COINS & ${luckMult}x CRATE LUCK BOOSTED!"
        viewModelScope.launch {
            progressionStore.updateProgress { cur ->
                cur.copy(
                    coins = (cur.coins + addCoins).coerceAtLeast(0),
                    crateLuckMultiplier = maxOf(cur.crateLuckMultiplier, luckMult),
                    globalAnnouncementText = bannerLine
                )
            }
            pushCloudSync()
        }
    }

    fun triggerAdminAbuseEvent() {
        if (!_uiState.value.progress.adminMenuUnlocked) return
        val sender = _uiState.value.progress.activeAdminName.ifBlank { "Admin" }
        val bannerLine = "$sender TRIGGERED ADMIN ABUSE! +5,000 COINS & 25x LUCK • Annually every Saturday \"unless we are buzy\""
        viewModelScope.launch {
            progressionStore.updateProgress { cur ->
                cur.copy(
                    coins = cur.coins + 5000,
                    crateLuckMultiplier = maxOf(cur.crateLuckMultiplier, 25),
                    coinMultiplier = maxOf(cur.coinMultiplier, 5),
                    globalAnnouncementText = bannerLine
                )
            }
            if (isVerifiedAdmin) {
                firebaseRepo.publishLiveEvent(
                    adminUid = uid,
                    title = "$sender ADMIN ABUSE LIVE!",
                    subtitle = "+5,000 Coins & 25x Crate Luck! Annually every Saturday \"unless we are buzy\"",
                    versionTag = "ADMIN ABUSE",
                    holidayTheme = "SATURDAY LIVE",
                    featuredFighterId = "show_lightning_rk",
                    bonusCoinsMult = 5.0
                )
            }
            pushCloudSync()
        }
        adminTriggerWinText("$sender ADMIN ABUSE!")
    }

    private fun isBattleOnlineLocked(): Boolean =
        _uiState.value.combatSnapshot?.mode == GameMode.ONLINE_DUEL

    fun adminSpawnAlly(fighter: FighterConfig, customHp: Int, speedMult: Float, atkMult: Float) {
        if (isBattleOnlineLocked()) return
        _uiState.update { state ->
            val snap = state.combatSnapshot ?: return@update state
            val cfg = resolveEffectiveFighter(fighter, state.progress).copy(
                hp = customHp,
                speed = (fighter.speed * speedMult).coerceIn(0.4f, 3.0f),
                attack = (fighter.attack * atkMult).coerceIn(0.4f, 4.0f)
            )
            val slot = "ally_${snap.spawnedAllies.size + 1}"
            val ally = FighterRuntime(
                slotId = slot,
                config = cfg,
                isPlayer = true,
                x = (snap.player.x - 0.18f).coerceIn(-0.85f, 0.85f),
                facing = snap.player.facing,
                hp = customHp.toFloat(),
                maxHp = customHp.toFloat(),
                trailingHp = customHp.toFloat(),
                energy = 100f
            )
            state.copy(combatSnapshot = snap.copy(spawnedAllies = snap.spawnedAllies + ally))
        }
    }

    fun adminSpawnBot(fighter: FighterConfig, customHp: Int, speedMult: Float, atkMult: Float) {
        if (isBattleOnlineLocked()) return
        _uiState.update { state ->
            val snap = state.combatSnapshot ?: return@update state
            val cfg = fighter.copy(
                hp = customHp,
                speed = (fighter.speed * speedMult).coerceIn(0.4f, 3.0f),
                attack = (fighter.attack * atkMult).coerceIn(0.4f, 4.0f)
            )
            val slot = "admin_bot_${snap.opponents.size + 1}"
            val bot = FighterRuntime(
                slotId = slot,
                config = cfg,
                isPlayer = false,
                x = (0.35f + (snap.opponents.size % 3) * 0.16f).coerceIn(-0.85f, 0.85f),
                facing = -1f,
                hp = customHp.toFloat(),
                maxHp = customHp.toFloat(),
                trailingHp = customHp.toFloat(),
                energy = 60f
            )
            state.copy(combatSnapshot = snap.copy(opponents = snap.opponents + bot))
        }
    }

    fun adminKickLastBot() {
        if (isBattleOnlineLocked()) return
        _uiState.update { state ->
            val snap = state.combatSnapshot ?: return@update state
            val nextOpps = if (snap.opponents.isNotEmpty()) snap.opponents.dropLast(1) else snap.opponents
            state.copy(combatSnapshot = snap.copy(opponents = nextOpps))
        }
    }

    fun adminEquipWeapon(weapon: WeaponType) {
        if (isBattleOnlineLocked()) return
        _uiState.update { state ->
            val snap = state.combatSnapshot
            val nextPlayer = snap?.player?.let { p ->
                p.copy(config = p.config.copy(weapon = weapon))
            }
            val nextSelected = state.selectedPlayer?.copy(weapon = weapon)
            state.copy(
                selectedPlayer = nextSelected,
                combatSnapshot = snap?.copy(player = nextPlayer ?: snap.player)
            )
        }
        if (_uiState.value.selectedPlayer?.isOmniMoveSet == true) {
            setLightningRkWeapon(weapon)
        }
    }

    fun updateAdminMods(mods: AdminModsState) {
        if (isBattleOnlineLocked()) return
        _uiState.update { state ->
            state.copy(
                adminMods = mods,
                combatSnapshot = state.combatSnapshot?.copy(adminMods = mods)
            )
        }
    }

    fun adminTeleport(isPlayerTarget: Boolean, x: Float, y: Float) {
        if (isBattleOnlineLocked()) return
        _uiState.update { state ->
            val snap = state.combatSnapshot ?: return@update state
            if (isPlayerTarget) {
                state.copy(combatSnapshot = snap.copy(player = snap.player.copy(x = x, y = y, vx = 0f, vy = 0f)))
            } else {
                val movedOpps = snap.opponents.mapIndexed { idx, opp ->
                    opp.copy(x = (x + idx * 0.14f).coerceIn(-0.90f, 0.90f), y = y, vx = 0f, vy = 0f)
                }
                state.copy(combatSnapshot = snap.copy(opponents = movedOpps))
            }
        }
    }

    fun adminChangeGameMode(mode: GameMode) {
        if (mode == GameMode.ONLINE_DUEL) return
        _uiState.update { state ->
            state.copy(
                selectedMode = mode,
                combatSnapshot = state.combatSnapshot?.copy(mode = mode)
            )
        }
    }

    fun adminEditScoreboard(pWinsDelta: Int, cpuWinsDelta: Int, koDelta: Int, resetTimer: Boolean) {
        if (isBattleOnlineLocked()) return
        _uiState.update { state ->
            val snap = state.combatSnapshot ?: return@update state
            state.copy(
                combatSnapshot = snap.copy(
                    playerRoundWins = (snap.playerRoundWins + pWinsDelta).coerceAtLeast(0),
                    cpuRoundWins = (snap.cpuRoundWins + cpuWinsDelta).coerceAtLeast(0),
                    totalKosInMatch = (snap.totalKosInMatch + koDelta).coerceAtLeast(0),
                    roundTimeSec = if (resetTimer) 99f else snap.roundTimeSec
                )
            )
        }
    }

    fun adminLoadMap(stage: ArenaStage) {
        selectArena(stage)
        if (isBattleOnlineLocked()) return
        _uiState.update { state ->
            state.copy(combatSnapshot = state.combatSnapshot?.copy(arenaStage = stage))
        }
    }

    fun adminTriggerWinText(text: String) {
        if (isBattleOnlineLocked()) return
        val nextMods = _uiState.value.adminMods.copy(customWinText = text)
        _uiState.update { state ->
            val snap = state.combatSnapshot
            if (snap == null) {
                state.copy(adminMods = nextMods)
            } else {
                val fireworks = List(28) { idx ->
                    val angle = idx * (2f * PI.toFloat() / 28f)
                    val spd = 0.65f + (idx % 4) * 0.3f
                    HitParticle(
                        x = snap.player.x,
                        y = snap.player.y + 0.45f,
                        vx = cos(angle) * spd,
                        vy = sin(angle) * spd + 0.4f,
                        size = 4.5f,
                        color = if (idx % 2 == 0) Color(0xFFFACC15) else Color(0xFF00F0FF),
                        life = 0.9f,
                        maxLife = 0.9f
                    )
                }
                state.copy(
                    adminMods = nextMods,
                    combatSnapshot = snap.copy(
                        adminMods = nextMods,
                        bannerText = text.uppercase(),
                        bannerTimer = 2.6f,
                        particles = snap.particles + fireworks,
                        shockwaves = snap.shockwaves + ShockwaveRing(snap.player.x, snap.player.y + 0.35f, 0.7f, Color(0xFFFACC15), 0.4f, 0.4f)
                    )
                )
            }
        }
    }

    fun adminHealAll() {
        if (isBattleOnlineLocked()) return
        _uiState.update { state ->
            val snap = state.combatSnapshot ?: return@update state
            state.copy(
                combatSnapshot = snap.copy(
                    player = snap.player.copy(hp = snap.player.maxHp, trailingHp = snap.player.maxHp, energy = 100f, finisherMeter = 100f),
                    opponents = snap.opponents.map { it.copy(hp = it.maxHp, trailingHp = it.maxHp, energy = 100f) },
                    spawnedAllies = snap.spawnedAllies.map { it.copy(hp = it.maxHp, trailingHp = it.maxHp, energy = 100f) }
                )
            )
        }
    }

    fun toggleInfiniteCoins() = viewModelScope.launch {
        progressionStore.updateProgress { it.copy(infiniteCoins = !it.infiniteCoins) }
    }

    fun toggleInfiniteLuck() = viewModelScope.launch {
        progressionStore.updateProgress { it.copy(infiniteLuck = !it.infiniteLuck) }
    }

    fun setForcedRngFighter(fighterId: String) = viewModelScope.launch {
        progressionStore.updateProgress { it.copy(forcedRngFighterId = fighterId) }
    }

    fun setLightningRkWeapon(w: WeaponType) = viewModelScope.launch {
        progressionStore.updateProgress { it.copy(lightningRkWeapon = w) }
        _uiState.update { state ->
            val snap = state.combatSnapshot
            if (snap != null && snap.player.config.isOmniMoveSet) {
                state.copy(combatSnapshot = snap.copy(player = snap.player.copy(config = snap.player.config.copy(weapon = w))))
            } else state
        }
    }

    fun setLightningRkSignature(s: SignatureType) = viewModelScope.launch {
        progressionStore.updateProgress { it.copy(lightningRkSignature = s) }
        _uiState.update { state ->
            val snap = state.combatSnapshot
            if (snap != null && snap.player.config.isOmniMoveSet) {
                state.copy(combatSnapshot = snap.copy(player = snap.player.copy(config = snap.player.config.copy(signatureType = s, signatureName = "Omni ${s.displayName}"))))
            } else state
        }
    }

    fun setLightningRkFinisher(f: FinisherStyle) = viewModelScope.launch {
        progressionStore.updateProgress { it.copy(lightningRkFinisher = f) }
        _uiState.update { state ->
            val snap = state.combatSnapshot
            if (snap != null && snap.player.config.isOmniMoveSet) {
                state.copy(combatSnapshot = snap.copy(player = snap.player.copy(config = snap.player.config.copy(finisherStyle = f, finisherName = "Tempest ${f.displayName}"))))
            } else state
        }
    }

    fun saveAdminPreset(name: String) {
        val cleanName = name.replace("|", "").trim().ifBlank { "Preset" }
        val mods = _uiState.value.adminMods
        val prog = _uiState.value.progress
        val serialized = listOf(
            cleanName,
            mods.infiniteAmmo,
            mods.noRecoil,
            mods.flyEnabled,
            mods.godMode,
            mods.damageMultiplier,
            mods.gravityScale,
            mods.botStyle.name,
            mods.botTargeting.name,
            prog.arenaStage.name,
            prog.infiniteCoins,
            prog.infiniteLuck
        ).joinToString("|")
        viewModelScope.launch {
            progressionStore.updateProgress { cur ->
                val filtered = cur.savedAdminPresets.filterNot { it.startsWith("$cleanName|") }.toSet()
                cur.copy(savedAdminPresets = filtered + serialized)
            }
        }
    }

    fun loadAdminPreset(raw: String) {
        val parts = raw.split("|")
        if (parts.size < 12) return
        val mods = AdminModsState(
            infiniteAmmo = parts[1].toBoolean(),
            noRecoil = parts[2].toBoolean(),
            flyEnabled = parts[3].toBoolean(),
            godMode = parts[4].toBoolean(),
            damageMultiplier = parts[5].toFloatOrNull() ?: 1f,
            gravityScale = parts[6].toFloatOrNull() ?: 1f,
            botStyle = runCatching { AdminBotStyle.valueOf(parts[7]) }.getOrDefault(AdminBotStyle.BALANCED),
            botTargeting = runCatching { AdminBotTargeting.valueOf(parts[8]) }.getOrDefault(AdminBotTargeting.PLAYER),
            customWinText = _uiState.value.adminMods.customWinText
        )
        val stage = runCatching { ArenaStage.valueOf(parts[9]) }.getOrDefault(_uiState.value.progress.arenaStage)
        val infC = parts[10].toBoolean()
        val infL = parts[11].toBoolean()
        updateAdminMods(mods)
        adminLoadMap(stage)
        viewModelScope.launch {
            progressionStore.updateProgress { it.copy(infiniteCoins = infC, infiniteLuck = infL) }
        }
    }

    fun deleteAdminPreset(raw: String) = viewModelScope.launch {
        progressionStore.updateProgress { cur -> cur.copy(savedAdminPresets = cur.savedAdminPresets - raw) }
    }
}

class MainViewModelFactory(
    private val application: Application,
    private val uid: String,
    private val displayName: String,
    private val isGuest: Boolean = false
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return MainViewModel(application, uid, displayName, isGuest) as T
    }
}

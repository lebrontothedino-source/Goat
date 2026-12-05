package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.blitzDataStore: DataStore<Preferences> by preferencesDataStore(name = "stickman_blitz_prefs")

enum class Difficulty(val label: String, val reactionMs: Float, val aggression: Float, val blockChance: Float) {
    ROOKIE("Rookie", 420f, 0.42f, 0.14f),
    WARRIOR("Warrior", 250f, 0.65f, 0.30f),
    MASTER("Master", 145f, 0.84f, 0.50f),
    NIGHTMARE("Nightmare", 85f, 0.96f, 0.68f)
}

enum class ArenaStage(val displayName: String, val subtitle: String, val accentHex: Long) {
    CYBER_DOJO("Neon Dojo", "Moonlit Rooftop Ring", 0xFFF4A261),
    NEXUS_COLOSSEUM("Nexus Core", "Hex-Grid Arena", 0xFF2EC4B6),
    GRAVITY_RIFT("Gravity Rift", "Gensue's Pink Singularity", 0xFFEC4899),
    OBSIDIAN_TEMPLE("Shadow Sanctum", "Black Kija's Void Hall", 0xFFA855F7),
    BLOSSOM_BRIDGE("Sakura Bridge", "Lilly & Benny Crossing", 0xFFF9A8D4),
    VOLCANIC_FORGE("Inferno Foundry", "Zavalon's Omega Crucible", 0xFFFF5722),
    FOREST_ROYALE("Forest Royale", "Clash S1 Ep. 8 Woodland Arena", 0xFF22C55E)
}

enum class GameMode(val displayName: String, val description: String) {
    DUEL_1V1("1v1 Duel", "Best of 3 rounds against AI"),
    STORY_EPISODE("Story Mode", "Fights happening in the show"),
    ONLINE_DUEL("Ranked Duels", "Online matches & rank points"),
    ARCADE_GAUNTLET("Arcade Gauntlet", "5 escalating archetype bosses"),
    ARENA_BRAWL("Arena Brawl (1v2)", "Survive simultaneous twin rivals"),
    TRAINING_DOJO("Training Dojo", "Infinite HP, full meter, hitboxes"),
    TUTORIAL("Tutorial", "Guided movement, combos & finisher")
}

data class PlayerProgress(
    val totalKos: Int = 0,
    val totalFinisherKos: Int = 0,
    val arcadeClears: Int = 0,
    val totalWins: Int = 0,
    val coins: Int = 450,
    val xp: Int = 0,
    val level: Int = 1,
    val rankPoints: Int = 1000,
    val storyChapter: Int = 0,
    val battlePassXp: Int = 0,
    val battlePassPremium: Boolean = false,
    val claimedPassTiers: Set<String> = emptySet(),
    val ownedFighterIds: Set<String> = setOf("show_rk", "show_kj", "show_benny", "f001", "f017", "f033", "f049"),
    val ownedAccessories: Set<String> = setOf("NONE"),
    val ownedMutations: Set<String> = setOf("NONE"),
    val equippedAccessory: String = "NONE",
    val equippedMutation: String = "NONE",
    val healingPotions: Int = 2,
    val moneyBoostMatches: Int = 1,
    val strengthBoostMatches: Int = 1,
    val claimedDailyDay: Int = 0,
    val lastDailyClaimEpochDay: Long = 0L,
    val completedQuests: Set<String> = emptySet(),
    val claimedEasterEggs: Set<String> = emptySet(),
    val favoriteIds: Set<String> = setOf("show_rk", "show_kj", "show_gensue", "show_lilly"),
    val lastPlayerId: String = "show_rk",
    val lastOpponentId: String = "show_kj",
    val difficulty: Difficulty = Difficulty.WARRIOR,
    val arenaStage: ArenaStage = ArenaStage.CYBER_DOJO,
    val showHitboxesDefault: Boolean = false,
    val highGraphics: Boolean = true,
    val developerModeEnabled: Boolean = false,
    val adminMenuUnlocked: Boolean = false,
    val infiniteCoins: Boolean = false,
    val infiniteLuck: Boolean = false,
    val forcedRngFighterId: String = "",
    val lightningRkWeapon: WeaponType = WeaponType.GAUNTLETS,
    val lightningRkSignature: SignatureType = SignatureType.ELEMENTAL_BEAM,
    val lightningRkFinisher: FinisherStyle = FinisherStyle.CHRONO_BREAKER,
    val savedAdminPresets: Set<String> = emptySet(),
    val activeAdminName: String = "",
    val crateLuckMultiplier: Int = 1,
    val coinMultiplier: Int = 1,
    val globalAnnouncementText: String = ""
) {
    val xpForNextLevel: Int get() = 100 + (level - 1) * 75

    val accessoryEnum: AccessoryItem
        get() = AccessoryItem.entries.find { it.id == equippedAccessory } ?: AccessoryItem.NONE

    val mutationEnum: MutationItem
        get() = MutationItem.entries.find { it.id == equippedMutation } ?: MutationItem.NONE
}

class ProgressionStore(private val context: Context) {

    private object Keys {
        val TOTAL_KOS = intPreferencesKey("total_kos")
        val TOTAL_FINISHER_KOS = intPreferencesKey("total_finisher_kos")
        val ARCADE_CLEARS = intPreferencesKey("arcade_clears")
        val TOTAL_WINS = intPreferencesKey("total_wins")
        val COINS = intPreferencesKey("coins")
        val XP = intPreferencesKey("xp")
        val LEVEL = intPreferencesKey("level")
        val RANK_POINTS = intPreferencesKey("rank_points")
        val STORY_CHAPTER = intPreferencesKey("story_chapter")
        val BP_XP = intPreferencesKey("bp_xp")
        val BP_PREMIUM = booleanPreferencesKey("bp_premium")
        val CLAIMED_PASS_TIERS = stringSetPreferencesKey("claimed_pass_tiers")
        val OWNED_FIGHTERS = stringSetPreferencesKey("owned_fighters")
        val OWNED_ACCESSORIES = stringSetPreferencesKey("owned_accessories")
        val OWNED_MUTATIONS = stringSetPreferencesKey("owned_mutations")
        val EQUIPPED_ACCESSORY = stringPreferencesKey("equipped_accessory")
        val EQUIPPED_MUTATION = stringPreferencesKey("equipped_mutation")
        val HEALING_POTIONS = intPreferencesKey("healing_potions")
        val MONEY_BOOSTS = intPreferencesKey("money_boosts")
        val STRENGTH_BOOSTS = intPreferencesKey("strength_boosts")
        val CLAIMED_DAILY_DAY = intPreferencesKey("claimed_daily_day")
        val LAST_DAILY_EPOCH = longPreferencesKey("last_daily_epoch")
        val COMPLETED_QUESTS = stringSetPreferencesKey("completed_quests")
        val CLAIMED_EGGS = stringSetPreferencesKey("claimed_eggs")
        val FAVORITE_IDS = stringSetPreferencesKey("favorite_ids")
        val LAST_PLAYER_ID = stringPreferencesKey("last_player_id")
        val LAST_OPPONENT_ID = stringPreferencesKey("last_opponent_id")
        val DIFFICULTY = stringPreferencesKey("difficulty")
        val ARENA_STAGE = stringPreferencesKey("arena_stage")
        val SHOW_HITBOXES = booleanPreferencesKey("show_hitboxes")
        val HIGH_GRAPHICS = booleanPreferencesKey("high_graphics")
        val DEV_MODE = booleanPreferencesKey("dev_mode")
        val ADMIN_MENU_UNLOCKED = booleanPreferencesKey("admin_menu_unlocked")
        val INFINITE_COINS = booleanPreferencesKey("infinite_coins")
        val INFINITE_LUCK = booleanPreferencesKey("infinite_luck")
        val FORCED_RNG_FIGHTER_ID = stringPreferencesKey("forced_rng_fighter_id")
        val LIGHTNING_RK_WEAPON = stringPreferencesKey("lightning_rk_weapon")
        val LIGHTNING_RK_SIGNATURE = stringPreferencesKey("lightning_rk_signature")
        val LIGHTNING_RK_FINISHER = stringPreferencesKey("lightning_rk_finisher")
        val SAVED_ADMIN_PRESETS = stringSetPreferencesKey("saved_admin_presets")
        val ACTIVE_ADMIN_NAME = stringPreferencesKey("active_admin_name")
        val CRATE_LUCK_MULT = intPreferencesKey("crate_luck_mult")
        val COIN_MULT = intPreferencesKey("coin_mult")
        val GLOBAL_ANNOUNCEMENT = stringPreferencesKey("global_announcement")
    }

    private val defaultOwnedFighters = setOf("show_rk", "show_kj", "show_benny", "f001", "f017", "f033", "f049")
    private val defaultFavs = setOf("show_rk", "show_kj", "show_gensue", "show_lilly")

    private fun decodeProgress(prefs: Preferences): PlayerProgress = PlayerProgress(
        totalKos = prefs[Keys.TOTAL_KOS] ?: 0,
        totalFinisherKos = prefs[Keys.TOTAL_FINISHER_KOS] ?: 0,
        arcadeClears = prefs[Keys.ARCADE_CLEARS] ?: 0,
        totalWins = prefs[Keys.TOTAL_WINS] ?: 0,
        coins = prefs[Keys.COINS] ?: 450,
        xp = prefs[Keys.XP] ?: 0,
        level = (prefs[Keys.LEVEL] ?: 1).coerceAtLeast(1),
        rankPoints = prefs[Keys.RANK_POINTS] ?: 1000,
        storyChapter = prefs[Keys.STORY_CHAPTER] ?: 0,
        battlePassXp = prefs[Keys.BP_XP] ?: 0,
        battlePassPremium = prefs[Keys.BP_PREMIUM] ?: false,
        claimedPassTiers = prefs[Keys.CLAIMED_PASS_TIERS] ?: emptySet(),
        ownedFighterIds = prefs[Keys.OWNED_FIGHTERS] ?: defaultOwnedFighters,
        ownedAccessories = prefs[Keys.OWNED_ACCESSORIES] ?: setOf("NONE"),
        ownedMutations = prefs[Keys.OWNED_MUTATIONS] ?: setOf("NONE"),
        equippedAccessory = prefs[Keys.EQUIPPED_ACCESSORY] ?: "NONE",
        equippedMutation = prefs[Keys.EQUIPPED_MUTATION] ?: "NONE",
        healingPotions = prefs[Keys.HEALING_POTIONS] ?: 2,
        moneyBoostMatches = prefs[Keys.MONEY_BOOSTS] ?: 1,
        strengthBoostMatches = prefs[Keys.STRENGTH_BOOSTS] ?: 1,
        claimedDailyDay = prefs[Keys.CLAIMED_DAILY_DAY] ?: 0,
        lastDailyClaimEpochDay = prefs[Keys.LAST_DAILY_EPOCH] ?: 0L,
        completedQuests = prefs[Keys.COMPLETED_QUESTS] ?: emptySet(),
        claimedEasterEggs = prefs[Keys.CLAIMED_EGGS] ?: emptySet(),
        favoriteIds = prefs[Keys.FAVORITE_IDS] ?: defaultFavs,
        lastPlayerId = prefs[Keys.LAST_PLAYER_ID] ?: "show_rk",
        lastOpponentId = prefs[Keys.LAST_OPPONENT_ID] ?: "show_kj",
        difficulty = prefs[Keys.DIFFICULTY]?.let { runCatching { Difficulty.valueOf(it) }.getOrNull() }
            ?: Difficulty.WARRIOR,
        arenaStage = prefs[Keys.ARENA_STAGE]?.let { runCatching { ArenaStage.valueOf(it) }.getOrNull() }
            ?: ArenaStage.CYBER_DOJO,
        showHitboxesDefault = prefs[Keys.SHOW_HITBOXES] ?: false,
        highGraphics = prefs[Keys.HIGH_GRAPHICS] ?: true,
        developerModeEnabled = prefs[Keys.DEV_MODE] ?: false,
        adminMenuUnlocked = prefs[Keys.ADMIN_MENU_UNLOCKED] ?: false,
        infiniteCoins = prefs[Keys.INFINITE_COINS] ?: false,
        infiniteLuck = prefs[Keys.INFINITE_LUCK] ?: false,
        forcedRngFighterId = prefs[Keys.FORCED_RNG_FIGHTER_ID] ?: "",
        lightningRkWeapon = prefs[Keys.LIGHTNING_RK_WEAPON]?.let { runCatching { WeaponType.valueOf(it) }.getOrNull() }
            ?: WeaponType.GAUNTLETS,
        lightningRkSignature = prefs[Keys.LIGHTNING_RK_SIGNATURE]?.let { runCatching { SignatureType.valueOf(it) }.getOrNull() }
            ?: SignatureType.ELEMENTAL_BEAM,
        lightningRkFinisher = prefs[Keys.LIGHTNING_RK_FINISHER]?.let { runCatching { FinisherStyle.valueOf(it) }.getOrNull() }
            ?: FinisherStyle.CHRONO_BREAKER,
        savedAdminPresets = prefs[Keys.SAVED_ADMIN_PRESETS] ?: emptySet(),
        activeAdminName = prefs[Keys.ACTIVE_ADMIN_NAME] ?: "",
        crateLuckMultiplier = (prefs[Keys.CRATE_LUCK_MULT] ?: 1).coerceIn(1, 500),
        coinMultiplier = (prefs[Keys.COIN_MULT] ?: 1).coerceIn(1, 100),
        globalAnnouncementText = prefs[Keys.GLOBAL_ANNOUNCEMENT] ?: ""
    )

    val progressFlow: Flow<PlayerProgress> = context.blitzDataStore.data.map(::decodeProgress)

    suspend fun updateProgress(transform: (PlayerProgress) -> PlayerProgress) {
        context.blitzDataStore.edit { prefs ->
            val cur = decodeProgress(prefs)
            val next = applyLevelUps(transform(cur))
            prefs[Keys.TOTAL_KOS] = next.totalKos
            prefs[Keys.TOTAL_FINISHER_KOS] = next.totalFinisherKos
            prefs[Keys.ARCADE_CLEARS] = next.arcadeClears
            prefs[Keys.TOTAL_WINS] = next.totalWins
            prefs[Keys.COINS] = next.coins.coerceAtLeast(0)
            prefs[Keys.XP] = next.xp.coerceAtLeast(0)
            prefs[Keys.LEVEL] = next.level.coerceAtLeast(1)
            prefs[Keys.RANK_POINTS] = next.rankPoints.coerceAtLeast(0)
            prefs[Keys.STORY_CHAPTER] = next.storyChapter.coerceAtLeast(0)
            prefs[Keys.BP_XP] = next.battlePassXp.coerceAtLeast(0)
            prefs[Keys.BP_PREMIUM] = next.battlePassPremium
            prefs[Keys.CLAIMED_PASS_TIERS] = next.claimedPassTiers
            prefs[Keys.OWNED_FIGHTERS] = next.ownedFighterIds
            prefs[Keys.OWNED_ACCESSORIES] = next.ownedAccessories
            prefs[Keys.OWNED_MUTATIONS] = next.ownedMutations
            prefs[Keys.EQUIPPED_ACCESSORY] = next.equippedAccessory
            prefs[Keys.EQUIPPED_MUTATION] = next.equippedMutation
            prefs[Keys.HEALING_POTIONS] = next.healingPotions.coerceAtLeast(0)
            prefs[Keys.MONEY_BOOSTS] = next.moneyBoostMatches.coerceAtLeast(0)
            prefs[Keys.STRENGTH_BOOSTS] = next.strengthBoostMatches.coerceAtLeast(0)
            prefs[Keys.CLAIMED_DAILY_DAY] = next.claimedDailyDay
            prefs[Keys.LAST_DAILY_EPOCH] = next.lastDailyClaimEpochDay
            prefs[Keys.COMPLETED_QUESTS] = next.completedQuests
            prefs[Keys.CLAIMED_EGGS] = next.claimedEasterEggs
            prefs[Keys.FAVORITE_IDS] = next.favoriteIds
            prefs[Keys.LAST_PLAYER_ID] = next.lastPlayerId
            prefs[Keys.LAST_OPPONENT_ID] = next.lastOpponentId
            prefs[Keys.DIFFICULTY] = next.difficulty.name
            prefs[Keys.ARENA_STAGE] = next.arenaStage.name
            prefs[Keys.SHOW_HITBOXES] = next.showHitboxesDefault
            prefs[Keys.HIGH_GRAPHICS] = next.highGraphics
            prefs[Keys.DEV_MODE] = next.developerModeEnabled
            prefs[Keys.ADMIN_MENU_UNLOCKED] = next.adminMenuUnlocked
            prefs[Keys.INFINITE_COINS] = next.infiniteCoins
            prefs[Keys.INFINITE_LUCK] = next.infiniteLuck
            prefs[Keys.FORCED_RNG_FIGHTER_ID] = next.forcedRngFighterId
            prefs[Keys.LIGHTNING_RK_WEAPON] = next.lightningRkWeapon.name
            prefs[Keys.LIGHTNING_RK_SIGNATURE] = next.lightningRkSignature.name
            prefs[Keys.LIGHTNING_RK_FINISHER] = next.lightningRkFinisher.name
            prefs[Keys.SAVED_ADMIN_PRESETS] = next.savedAdminPresets
            prefs[Keys.ACTIVE_ADMIN_NAME] = next.activeAdminName
            prefs[Keys.CRATE_LUCK_MULT] = next.crateLuckMultiplier.coerceIn(1, 500)
            prefs[Keys.COIN_MULT] = next.coinMultiplier.coerceIn(1, 100)
            prefs[Keys.GLOBAL_ANNOUNCEMENT] = next.globalAnnouncementText
        }
    }

    suspend fun toggleFavorite(fighterId: String) {
        updateProgress { cur ->
            val nextFavs = if (fighterId in cur.favoriteIds) cur.favoriteIds - fighterId else cur.favoriteIds + fighterId
            cur.copy(favoriteIds = nextFavs)
        }
    }

    suspend fun saveSelection(playerId: String, opponentId: String, difficulty: Difficulty, arena: ArenaStage) {
        updateProgress { cur ->
            cur.copy(
                lastPlayerId = playerId,
                lastOpponentId = opponentId,
                difficulty = difficulty,
                arenaStage = arena
            )
        }
    }

    suspend fun setShowHitboxesDefault(enabled: Boolean) {
        updateProgress { it.copy(showHitboxesDefault = enabled) }
    }

    suspend fun setHighGraphics(enabled: Boolean) {
        updateProgress { it.copy(highGraphics = enabled) }
    }

    companion object {
        fun applyLevelUps(p: PlayerProgress): PlayerProgress {
            var xp = p.xp.coerceAtLeast(0)
            var level = p.level.coerceAtLeast(1)
            while (xp >= 100 + (level - 1) * 75 && level < 999) {
                xp -= (100 + (level - 1) * 75)
                level++
            }
            return p.copy(xp = xp, level = level)
        }
    }
}

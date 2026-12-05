package com.example.data

import androidx.compose.ui.graphics.Color
import java.util.Calendar

enum class AccessoryItem(
    val id: String,
    val displayName: String,
    val description: String,
    val priceCoins: Int,
    val accentColor: Color
) {
    NONE("NONE", "Default Gear", "Standard fighter silhouette", 0, Color(0xFF94A3B8)),
    LILLY_BOW("LILLY_BOW", "Violet Ribbon Bow", "Lilly's iconic head bow accessory", 180, Color(0xFFF9A8D4)),
    Z_CREST("Z_CREST", "Zavalon Forehead Mark", "Glowing purple Z crest on forehead", 320, Color(0xFFA855F7)),
    GOLD_CROWN("GOLD_CROWN", "Champion Crown", "Royal golden stickman crown", 280, Color(0xFFFFB800)),
    CYBER_SHADES("CYBER_SHADES", "Neon Cyber Visor", "Cyan HUD eye visor", 220, Color(0xFF00F0FF)),
    FLAME_SCARF("FLAME_SCARF", "Blaze Flow Scarf", "Flowing ember combat scarf", 200, Color(0xFFFF6D00)),
    HALO_RING("HALO_RING", "Gravity Halo", "Floating radiant aura halo", 260, Color(0xFFEC4899))
}

enum class MutationItem(
    val id: String,
    val displayName: String,
    val perkSummary: String,
    val priceCoins: Int,
    val speedBonus: Float,
    val attackBonus: Float,
    val hpBonus: Int,
    val gravityMult: Float,
    val auraTint: Color
) {
    NONE("NONE", "Pure Form", "No genetic mutation", 0, 1f, 1f, 0, 1f, Color.Transparent),
    GRAVITY_WARP("GRAVITY_WARP", "Gensue Gravity Warp", "-14% gravity, +10% attack, floating orbit shards", 420, 1.04f, 1.10f, 5, 0.86f, Color(0xFFEC4899)),
    OVERCHARGED("OVERCHARGED", "KJ Overcharged", "+15% speed, +6% attack, lightning body sparks", 360, 1.15f, 1.06f, 0, 1f, Color(0xFF00F0FF)),
    CRIMSON_BERSERK("CRIMSON_BERSERK", "Crimson Berserk", "+18% attack power, blazing red body aura", 380, 1.03f, 1.18f, 0, 1f, Color(0xFFFF2A54)),
    TITAN_CORE("TITAN_CORE", "Titan Alloy Core", "+35 Max HP & heavy knockback resistance", 340, 0.96f, 1.08f, 35, 1.05f, Color(0xFFFFB800)),
    VOID_PHASE("VOID_PHASE", "Black Kija Phase", "+12% dash/move speed, shadow afterimage trail", 450, 1.12f, 1.12f, 10, 0.94f, Color(0xFFA855F7))
}

data class DialogueLine(
    val speakerId: String,
    val speakerName: String,
    val speakerColorHex: Long,
    val text: String
)

data class StoryEpisode(
    val index: Int,
    val episodeTag: String,
    val title: String,
    val showSummary: String,
    val stage: ArenaStage,
    val playerFighterId: String,
    val enemyFighterId: String,
    val extraEnemyIds: List<String> = emptyList(),
    val isOfficialEpisode8: Boolean = false,
    val difficulty: Difficulty,
    val rewardCoins: Int,
    val rewardXp: Int,
    val unlockFighterId: String?,
    val preBattleDialogue: List<DialogueLine>,
    val postBattleQuote: String
)

data class QuestDef(
    val id: String,
    val title: String,
    val description: String,
    val authorTag: String,
    val rewardCoins: Int,
    val rewardXp: Int,
    val checkCompleted: (PlayerProgress) -> Boolean
)

data class BattlePassTier(
    val tier: Int,
    val requiredXp: Int,
    val freeLabel: String,
    val freeCoins: Int,
    val freePotions: Int = 0,
    val premiumLabel: String,
    val premiumCoins: Int = 0,
    val premiumBoosts: Int = 0,
    val unlockFighterId: String? = null,
    val unlockAccessory: AccessoryItem? = null,
    val unlockMutation: MutationItem? = null
)

data class DailyRewardDef(
    val day: Int,
    val title: String,
    val coins: Int,
    val potions: Int = 0,
    val moneyBoosts: Int = 0,
    val strengthBoosts: Int = 0
)

data class EasterEggDef(
    val id: String,
    val title: String,
    val hint: String,
    val rewardCoins: Int
)

object ShowLoreCatalog {
    val storyEpisodes = listOf(
        StoryEpisode(
            index = 0,
            episodeTag = "S1 • EPISODE 1",
            title = "First Spark",
            showSummary = "Clash Season 1 begins (@nado.studios): Orange stickman RK faces Blue legend KJ in a friendly rooftop brawl that turns explosive.",
            stage = ArenaStage.CYBER_DOJO,
            playerFighterId = "show_rk",
            enemyFighterId = "show_kj",
            difficulty = Difficulty.ROOKIE,
            rewardCoins = 140,
            rewardXp = 110,
            unlockFighterId = null,
            preBattleDialogue = listOf(
                DialogueLine("show_rk", "RK", 0xFFFF6D00, "Alright KJ—everyone's watching! Show me that 21-Series speed!"),
                DialogueLine("show_kj", "KJ", 0xFF1D6BFF, "Don't blink, RK! Season 1 starts right here in the Dojo!")
            ),
            postBattleQuote = "KJ fist-bumps RK: \"Now we're warmed up—ready for whatever comes next!\""
        ),
        StoryEpisode(
            index = 1,
            episodeTag = "S1 • EPISODE 2",
            title = "Red Rival's Blade",
            showSummary = "Red stickman AK intercepts KJ with his crimson katana before joining the Clash squad.",
            stage = ArenaStage.CYBER_DOJO,
            playerFighterId = "show_kj",
            enemyFighterId = "show_ak",
            difficulty = Difficulty.ROOKIE,
            rewardCoins = 175,
            rewardXp = 135,
            unlockFighterId = "show_ak",
            preBattleDialogue = listOf(
                DialogueLine("show_ak", "AK", 0xFFFF1E38, "KJ! You stepped into my turf. Prove those blue fists can parry steel!"),
                DialogueLine("show_kj", "KJ", 0xFF1D6BFF, "I don't back down, AK. Let's settle this and see what you've got!"),
                DialogueLine("show_rk", "RK", 0xFFFF6D00, "Careful, KJ—that Crimson Draw hits hard!")
            ),
            postBattleQuote = "AK sheaths his katana: \"Alright KJ... you earned my respect. Count me in!\""
        ),
        StoryEpisode(
            index = 2,
            episodeTag = "S1 • EPISODE 3",
            title = "Cyan & Pink Ambush",
            showSummary = "Cyan speedster Sye and Pink striker Benny race across Sakura Bridge when Black Kija blocks their path.",
            stage = ArenaStage.BLOSSOM_BRIDGE,
            playerFighterId = "show_sye",
            enemyFighterId = "show_black_kija",
            difficulty = Difficulty.WARRIOR,
            rewardCoins = 220,
            rewardXp = 165,
            unlockFighterId = "show_sye",
            preBattleDialogue = listOf(
                DialogueLine("show_benny", "Benny", 0xFFFF4FA3, "Sye! That dark stickman Black Kija just cut off the bridge!"),
                DialogueLine("show_sye", "Sye", 0xFF00F0FF, "Good thing I'm faster! Watch my back with a Hurricane Kick, Benny!"),
                DialogueLine("show_black_kija", "Black Kija", 0xFF94A3B8, "The shadow scythe claims both of you. Step forward!")
            ),
            postBattleQuote = "Black Kija fades into shadow ink: \"Enjoy the bridge... Zavalon is already watching.\""
        ),
        StoryEpisode(
            index = 3,
            episodeTag = "S1 • EPISODE 4",
            title = "Violet Ribbon Waltz",
            showSummary = "Purple fighter Lilly (wearing her signature bow) challenges AK in Nexus Core to earn her spot for the upcoming Clash tournament.",
            stage = ArenaStage.NEXUS_COLOSSEUM,
            playerFighterId = "show_lilly",
            enemyFighterId = "show_ak",
            difficulty = Difficulty.WARRIOR,
            rewardCoins = 250,
            rewardXp = 190,
            unlockFighterId = "show_lilly",
            preBattleDialogue = listOf(
                DialogueLine("show_lilly", "Lilly", 0xFF9333EA, "Don't underestimate the bow, AK. My twin violet blades are sharper than yours!"),
                DialogueLine("show_ak", "AK", 0xFFFF1E38, "Then show me everything you've got before Zavalon makes his move!")
            ),
            postBattleQuote = "Lilly adjusts her ribbon bow: \"Okay team, I'm officially in the Clash!\""
        ),
        StoryEpisode(
            index = 4,
            episodeTag = "S1 • EPISODE 5",
            title = "Gensue's Gravity Rift",
            showSummary = "Pink powerhouse Gensue twists the battlefield into zero-gravity—RK has to survive her Singularity!",
            stage = ArenaStage.GRAVITY_RIFT,
            playerFighterId = "show_rk",
            enemyFighterId = "show_gensue",
            difficulty = Difficulty.MASTER,
            rewardCoins = 320,
            rewardXp = 240,
            unlockFighterId = "show_gensue",
            preBattleDialogue = listOf(
                DialogueLine("show_gensue", "Gensue", 0xFFEC4899, "Up, down, sideways—everything floats when I raise a finger. Ready, RK?"),
                DialogueLine("show_rk", "RK", 0xFFFF6D00, "Zero-G won't save you from a Solar Overdrive slam!")
            ),
            postBattleQuote = "Gensue floats down smiling: \"Alright orange flame... I'll join your side for the big fight.\""
        ),
        StoryEpisode(
            index = 5,
            episodeTag = "S1 • EPISODE 6",
            title = "Shadow Sanctum Gate",
            showSummary = "KJ charges deep into Obsidian Temple for a rematch with Black Kija to break the lock guarding the Forest arena.",
            stage = ArenaStage.OBSIDIAN_TEMPLE,
            playerFighterId = "show_kj",
            enemyFighterId = "show_black_kija",
            difficulty = Difficulty.MASTER,
            rewardCoins = 380,
            rewardXp = 290,
            unlockFighterId = "show_black_kija",
            preBattleDialogue = listOf(
                DialogueLine("show_black_kija", "Black Kija", 0xFF94A3B8, "Back again, Blue Hero? You won't reach the Forest Tournament alive."),
                DialogueLine("show_kj", "KJ", 0xFF1D6BFF, "Not just for me—for RK, AK, Sye, Benny, Lilly, and Gensue. 21-Series, go!!")
            ),
            postBattleQuote = "Black Kija drops the gate shard: \"Go ahead then... the Forest Royale awaits.\""
        ),
        StoryEpisode(
            index = 6,
            episodeTag = "S1 • EPISODE 7",
            title = "The Z-Mark Awakens",
            showSummary = "Right before Episode 8, Zavalon reveals the glowing Z on his head in Inferno Foundry as AK & Benny try to hold him back!",
            stage = ArenaStage.VOLCANIC_FORGE,
            playerFighterId = "show_ak",
            enemyFighterId = "show_zavalon",
            difficulty = Difficulty.MASTER,
            rewardCoins = 440,
            rewardXp = 340,
            unlockFighterId = null,
            preBattleDialogue = listOf(
                DialogueLine("show_zavalon", "Zavalon", 0xFFA855F7, "You fools think the Forest Royale will stop me? Feel the Omega Z-Crest!"),
                DialogueLine("show_benny", "Benny", 0xFFFF4FA3, "AK, watch his forehead mark—when it flashes, dodge!!"),
                DialogueLine("show_ak", "AK", 0xFFFF1E38, "No backing out now! Stand your ground, Benny!")
            ),
            postBattleQuote = "Zavalon laughs and warps away: \"Meet me in the trees... let the Forest Royale decide!\""
        ),
        StoryEpisode(
            index = 7,
            episodeTag = "S1 • EPISODE 8",
            title = "Forest Royale",
            showSummary = "Directly from @nado.studios' Clash Season 1 Episode 8: 'Forest Royale'! Enter the emerald woods Battle Royale against Zavalon & Black Kija!",
            stage = ArenaStage.FOREST_ROYALE,
            playerFighterId = "show_rk",
            enemyFighterId = "show_zavalon",
            extraEnemyIds = listOf("show_black_kija"),
            isOfficialEpisode8 = true,
            difficulty = Difficulty.NIGHTMARE,
            rewardCoins = 750,
            rewardXp = 550,
            unlockFighterId = "show_zavalon",
            preBattleDialogue = listOf(
                DialogueLine("show_zavalon", "Zavalon", 0xFFA855F7, "Welcome to Clash Episode 8: Forest Royale! Two against one in the dark woods—let's end this!"),
                DialogueLine("show_black_kija", "Black Kija", 0xFF94A3B8, "Nowhere to run beneath the canopy, RK!"),
                DialogueLine("show_rk", "RK", 0xFFFF6D00, "KJ, AK, Sye, Benny, Lilly, Gensue—this is our Clash Season 1 moment!! Bring it on!!")
            ),
            postBattleQuote = "Forest Royale Winner — RK! Nado.Studios Season 1 Cleared—stay tuned for Season 2!"
        )
    )

    val loreEntries = listOf(
        "youtube.com/@nado.studios — Clash Series" to "Follows Nado Studios' animated stickman series Clash! Fight through Season 1 rivalries right up to Episode 8: Forest Royale.",
        "Episode 8: Forest Royale" to "Inspired by Clash Season 1 Episode 8 (Forest Battle Royale) on YouTube—a 1v2 woodland showdown against Zavalon & Black Kija inside Forest Royale.",
        "The Stickman Alliance" to "RK (Orange), KJ (Blue), AK (Red), Sye (Cyan), and Benny (Pink) stand united against shadow threats across Neon Dojo, Sakura Bridge, and the Forest.",
        "Lilly & Gensue" to "Lilly (Purple with her iconic ribbon bow) slices with twin blades, while pink elemental Gensue bends gravity wells across the Rift.",
        "Black Kija & Zavalon" to "Black Kija commands shadow blades from Shadow Sanctum under Zavalon, the black mastermind marked with the glowing Z on his head."
    )

    val quests = listOf(
        QuestDef("q_first_win", "Emmanuel's Warmup", "Win your first battle or Story fight", "Emmanuel Quest", 120, 80) { it.totalWins >= 1 },
        QuestDef("q_story_2", "Follow The Show", "Clear Episode 2 of Story Mode", "Story Quest", 220, 140) { it.storyChapter >= 2 },
        QuestDef("q_ko_10", "Heavy Hitter", "Score 10 total KOs across any mode", "Emmanuel Quest", 250, 180) { it.totalKos >= 10 },
        QuestDef("q_finisher_3", "Ultimate Showstopper", "Land 3 Ultimate Finisher KOs", "Combat Quest", 320, 220) { it.totalFinisherKos >= 3 },
        QuestDef("q_mutate", "Power Evolution", "Own at least 2 Mutations or Accessories", "Emmanuel Quest", 260, 160) {
            it.ownedMutations.size + it.ownedAccessories.size >= 4
        },
        QuestDef("q_collector", "Squad Builder", "Collect 8 or more fighters via RNG/Shop", "Collector Quest", 400, 250) {
            it.ownedFighterIds.size >= 8
        }
    )

    val battlePassTiers = listOf(
        BattlePassTier(1, 100, "100 Coins", 100, 0, "1 Healing Potion", 60, 0),
        BattlePassTier(2, 220, "1 Healing Potion", 50, 1, "2x Money Boost", 100, 1),
        BattlePassTier(3, 360, "150 Coins", 150, 0, "Blaze Scarf Accessory", 0, 0, unlockAccessory = AccessoryItem.FLAME_SCARF),
        BattlePassTier(4, 520, "200 Coins", 200, 1, "KJ Overcharged Mutation", 0, 0, unlockMutation = MutationItem.OVERCHARGED),
        BattlePassTier(5, 700, "Unlock Sye", 100, 0, "Unlock Lilly + 2x Strength", 150, 1, unlockFighterId = "show_lilly"),
        BattlePassTier(6, 920, "250 Coins", 250, 1, "Violet Ribbon Bow", 120, 0, unlockAccessory = AccessoryItem.LILLY_BOW),
        BattlePassTier(7, 1180, "300 Coins + Potion", 300, 1, "Gensue Gravity Mutation", 180, 1, unlockMutation = MutationItem.GRAVITY_WARP),
        BattlePassTier(8, 1500, "500 Coins Finale", 500, 2, "Unlock Zavalon + Z-Crest", 400, 2, unlockFighterId = "show_zavalon", unlockAccessory = AccessoryItem.Z_CREST)
    )

    val dailyRewards = listOf(
        DailyRewardDef(1, "Starter Bag", coins = 120),
        DailyRewardDef(2, "Field Medkit", coins = 150, potions = 1),
        DailyRewardDef(3, "Golden Rush", coins = 180, moneyBoosts = 1),
        DailyRewardDef(4, "Power Elixir", coins = 220, strengthBoosts = 1),
        DailyRewardDef(5, "Duelist Cache", coins = 300, potions = 2),
        DailyRewardDef(6, "Double Surge", coins = 350, moneyBoosts = 1, strengthBoosts = 1),
        DailyRewardDef(7, "Mythic Jackpot", coins = 750, potions = 2, moneyBoosts = 2)
    )

    val easterEggs = listOf(
        EasterEggDef("egg_logo_tap", "Nado Secret Knock", "Tap the Nado Studios logo on the Hub 5 times!", 250),
        EasterEggDef("egg_benny_win", "Pink Power Miracle", "Enter battle with Benny equipped!", 200),
        EasterEggDef("egg_nado_prime", "108th Champion", "Inspect Nado Prime in the Roster!", 200),
        EasterEggDef("egg_high_gfx", "Ultra Overdrive", "Enable High Graphics + equip any Mutation!", 180)
    )

    val adminCrewNames = listOf(
        "Abdoullah",
        "Cheikna",
        "Woodson",
        "Cortez",
        "Withlord",
        "Takota",
        "Manny"
    )

    const val ADMIN_ABUSE_SCHEDULE = "Live Events & Admin Abuse: Annually every Saturday \"unless we are buzy\""

    fun currentHolidayBanner(): Triple<String, String, Double> {
        val month = Calendar.getInstance().get(Calendar.MONTH)
        return when (month) {
            Calendar.DECEMBER, Calendar.JANUARY -> Triple("WINTER ECLIPSE EVENT", "Holiday 1.5x Coins + Zavalon Frost Drops • Every Saturday \"unless we are buzy\"", 1.5)
            Calendar.OCTOBER -> Triple("SHADOW HARVEST", "Black Kija Spooky Event + 1.5x Coins • Every Saturday \"unless we are buzy\"", 1.5)
            Calendar.FEBRUARY -> Triple("SAKURA RIBBON FEST", "Lilly & Benny Event + 1.5x Coins • Every Saturday \"unless we are buzy\"", 1.5)
            Calendar.JULY, Calendar.AUGUST -> Triple("SOLAR CLASH ANNIVERSARY", "Annual Clash Update + 2.0x Coins • Every Saturday \"unless we are buzy\"", 2.0)
            else -> Triple("SEASON 1: CLASH SHOW", "Follow the Show Live Update • Every Saturday \"unless we are buzy\"", 1.25)
        }
    }
}

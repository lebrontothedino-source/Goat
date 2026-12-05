package com.example.data

import android.content.Context
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray

class RosterRepository(private val context: Context) {

    @Volatile
    private var cachedRoster: List<FighterConfig>? = null

    @Volatile
    private var rosterMap: Map<String, FighterConfig> = emptyMap()

    suspend fun loadRoster(): List<FighterConfig> {
        cachedRoster?.let { return it }
        return withContext(Dispatchers.IO) {
            cachedRoster?.let { return@withContext it }
            val jsonText = context.assets.open("fighters_roster.json")
                .bufferedReader()
                .use { it.readText() }
            val array = JSONArray(jsonText)
            val list = ArrayList<FighterConfig>(array.length())
            val map = HashMap<String, FighterConfig>(array.length())
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val arch = enumValues<Archetype>().firstOrNull { it.name == obj.getString("archetype") } ?: Archetype.BRAWLER
                val rarityStr = obj.optString("rarity", "")
                val inferredRarity = enumValues<FighterRarity>().firstOrNull { it.name == rarityStr }
                    ?: when {
                        i < 9 -> FighterRarity.EPIC
                        i % 19 == 0 -> FighterRarity.MYTHIC
                        i % 11 == 0 -> FighterRarity.LEGENDARY
                        i % 5 == 0 -> FighterRarity.EPIC
                        i % 2 == 0 -> FighterRarity.RARE
                        else -> FighterRarity.COMMON
                    }
                val fighter = FighterConfig(
                    id = obj.getString("id"),
                    number = i + 1,
                    name = obj.getString("name"),
                    title = obj.getString("title"),
                    archetype = arch,
                    hp = obj.getInt("hp"),
                    speed = obj.getDouble("speed").toFloat(),
                    attack = obj.getDouble("attack").toFloat(),
                    weight = obj.getDouble("weight").toFloat(),
                    primaryColor = parseHexColor(obj.getString("primaryColor")),
                    accentColor = parseHexColor(obj.getString("accentColor")),
                    glowColor = parseHexColor(obj.getString("glowColor")),
                    headgear = enumValues<HeadgearType>().firstOrNull { it.name == obj.getString("headgear") } ?: HeadgearType.NONE,
                    weapon = enumValues<WeaponType>().firstOrNull { it.name == obj.getString("weapon") } ?: WeaponType.FISTS,
                    aura = enumValues<AuraType>().firstOrNull { it.name == obj.getString("aura") } ?: AuraType.NONE,
                    signatureName = obj.getString("signatureName"),
                    signatureType = enumValues<SignatureType>().firstOrNull { it.name == obj.getString("signatureType") } ?: SignatureType.DASH_SLASH,
                    finisherName = obj.getString("finisherName"),
                    finisherStyle = enumValues<FinisherStyle>().firstOrNull { it.name == obj.getString("finisherStyle") } ?: FinisherStyle.OMNISLASH,
                    bio = obj.getString("bio"),
                    rarity = inferredRarity,
                    battleCry = obj.optString("battleCry", "Time to clash!"),
                    koLine = obj.optString("koLine", "Urgh... defeated!"),
                    victoryLine = obj.optString("victoryLine", "Unstoppable!"),
                    isShowCast = obj.optBoolean("isShowCast", false),
                    isOmniMoveSet = obj.optBoolean("isOmniMoveSet", false)
                )
                list.add(fighter)
                map[fighter.id] = fighter
            }
            rosterMap = map
            cachedRoster = list
            list
        }
    }

    fun getById(id: String): FighterConfig? = rosterMap[id]

    private fun parseHexColor(hex: String): Color {
        val clean = hex.removePrefix("#")
        val value = clean.toLong(16)
        return if (clean.length == 6) {
            Color(0xFF000000L or value)
        } else {
            Color(value)
        }
    }
}

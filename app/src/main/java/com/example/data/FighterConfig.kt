package com.example.data

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class Archetype(val displayName: String, val badge: String, val accentHex: Long) {
    BRAWLER("Brawler", "Close-Range Power", 0xFFFF5722),
    SWORDSMAN("Swordsman", "Blade Mastery", 0xFF00F0FF),
    NINJA("Ninja", "Shadow & Kunai", 0xFFA855F7),
    GUNNER("Gunner", "Ranged Firepower", 0xFFFFB800),
    TANK("Tank", "Armored Juggernaut", 0xFF4CAF50),
    SPEEDSTER("Speedster", "Hyper-Velocity", 0xFF38BDF8),
    ELEMENTAL("Elemental", "Arcane Fury", 0xFFFF2A54)
}

enum class HeadgearType {
    NONE,
    HEADBAND_FLOW,
    SAMURAI_HORNS,
    CYBER_VISOR,
    NINJA_HOOD,
    CROWN,
    HALO,
    ONI_MASK,
    Z_MARK,
    RIBBON_BOW
}

enum class WeaponCategory(val label: String) {
    MELEE("Melee"),
    RANGED("Ranged"),
    SPECIAL("Special")
}

enum class WeaponType(val displayName: String, val category: WeaponCategory) {
    FISTS("Fists", WeaponCategory.MELEE),
    GAUNTLETS("Gauntlets", WeaponCategory.MELEE),
    KATANA("Katana", WeaponCategory.MELEE),
    GREATSWORD("Greatsword", WeaponCategory.MELEE),
    DUAL_BLADES("Dual Blades", WeaponCategory.MELEE),
    KUNAI("Kunai", WeaponCategory.RANGED),
    SCYTHE("Scythe", WeaponCategory.MELEE),
    PISTOLS("Pistols", WeaponCategory.RANGED),
    RAILGUN("Railgun", WeaponCategory.RANGED),
    HAMMER("Hammer", WeaponCategory.MELEE),
    SHIELD_AXE("Shield Axe", WeaponCategory.MELEE),
    TONFA("Tonfa", WeaponCategory.MELEE),
    ORB_STAFF("Orb Staff", WeaponCategory.SPECIAL),
    ENERGY_CLAWS("Energy Claws", WeaponCategory.MELEE),
    TURTLE_GUN("Turtle Gun", WeaponCategory.SPECIAL),
    ROCKET_FISTS("Rocket Fists", WeaponCategory.SPECIAL)
}

enum class AuraType {
    NONE,
    FLAME,
    LIGHTNING,
    VOID,
    FROST,
    SOLAR,
    WIND,
    CYBER,
    GRAVITY
}

enum class SignatureType(val displayName: String) {
    DASH_SLASH("Dash Slash"),
    GROUND_SLAM("Ground Slam"),
    PROJECTILE_VOLLEY("Projectile Volley"),
    BLITZ_FLURRY("Blitz Flurry"),
    ELEMENTAL_BEAM("Elemental Beam"),
    UPPERCUT_LAUNCH("Uppercut Launch"),
    NOVA_BURST("Nova Burst"),
    GRAVITY_WELL("Gravity Well")
}

enum class FinisherStyle(val displayName: String) {
    OMNISLASH("Omnislash"),
    METEOR_SLAM("Meteor Slam"),
    HYPER_BEAM("Hyper Beam"),
    SHADOW_EXECUTION("Shadow Execution"),
    ORBITAL_BARRAGE("Orbital Barrage"),
    CHRONO_BREAKER("Chrono Breaker"),
    GRAVITY_CRUSH("Gravity Crush")
}

enum class FighterRarity(
    val label: String,
    val colorHex: Long,
    val pullWeight: Float,
    val duplicateCoins: Int
) {
    COMMON("Common", 0xFF94A3B8, 46f, 35),
    RARE("Rare", 0xFF38BDF8, 28f, 75),
    EPIC("Epic", 0xFFA855F7, 16f, 150),
    LEGENDARY("Legendary", 0xFFFFB800, 7.5f, 300),
    MYTHIC("Mythic", 0xFFFF2A54, 2.5f, 650),
    EVENT("Event", 0xFF00F0FF, 0f, 800)
}

@Immutable
data class FighterConfig(
    val id: String,
    val number: Int,
    val name: String,
    val title: String,
    val archetype: Archetype,
    val hp: Int,
    val speed: Float,
    val attack: Float,
    val weight: Float,
    val primaryColor: Color,
    val accentColor: Color,
    val glowColor: Color,
    val headgear: HeadgearType,
    val weapon: WeaponType,
    val aura: AuraType,
    val signatureName: String,
    val signatureType: SignatureType,
    val finisherName: String,
    val finisherStyle: FinisherStyle,
    val bio: String,
    val rarity: FighterRarity = FighterRarity.COMMON,
    val battleCry: String = "Let's clash!",
    val koLine: String = "Not like this...!",
    val victoryLine: String = "Victory is mine!",
    val isShowCast: Boolean = false,
    val isOmniMoveSet: Boolean = false
) {
    val powerRating: Int
        get() = ((hp / 1.4f) + (speed * 28f) + (attack * 34f) + (weight * 14f)).toInt()
}

package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.data.AccessoryItem
import com.example.data.ArenaStage
import com.example.data.Difficulty
import com.example.data.FighterConfig
import com.example.data.GameMode
import com.example.data.MutationItem
import com.example.data.WeaponType

enum class WeaponStanceStyle {
    BOXER,
    SAMURAI_LOW,
    HEAVY_SHOULDER,
    NINJA_SLANT,
    REAPER_FLOAT,
    GUNSLINGER,
    VANGUARD,
    FERAL_PROWL
}

data class WeaponMovementProfile(
    val styleName: String,
    val stanceStyle: WeaponStanceStyle,
    val speedMult: Float,
    val groundAccel: Float,
    val airAccel: Float,
    val jumpImpulse: Float,
    val gravity: Float,
    val dashSpeedMult: Float,
    val dashDuration: Float
)

fun WeaponType.movementProfile(): WeaponMovementProfile = when (this) {
    WeaponType.FISTS -> WeaponMovementProfile("Boxer Footwork", WeaponStanceStyle.BOXER, 1.04f, 24f, 13f, 1.46f, 3.70f, 1.60f, 0.19f)
    WeaponType.GAUNTLETS -> WeaponMovementProfile("Slugger Drive", WeaponStanceStyle.BOXER, 0.92f, 19f, 10f, 1.34f, 3.95f, 1.48f, 0.21f)
    WeaponType.KATANA -> WeaponMovementProfile("Iaido Glide", WeaponStanceStyle.SAMURAI_LOW, 1.08f, 22f, 13f, 1.50f, 3.55f, 1.84f, 0.18f)
    WeaponType.GREATSWORD -> WeaponMovementProfile("Titan Claymore", WeaponStanceStyle.HEAVY_SHOULDER, 0.83f, 13f, 8f, 1.25f, 4.25f, 1.28f, 0.24f)
    WeaponType.DUAL_BLADES -> WeaponMovementProfile("Twin Blitz", WeaponStanceStyle.NINJA_SLANT, 1.16f, 28f, 15f, 1.56f, 3.45f, 1.88f, 0.16f)
    WeaponType.KUNAI -> WeaponMovementProfile("Shadow Acrobat", WeaponStanceStyle.NINJA_SLANT, 1.18f, 27f, 16f, 1.64f, 3.25f, 1.94f, 0.15f)
    WeaponType.SCYTHE -> WeaponMovementProfile("Reaper Float", WeaponStanceStyle.REAPER_FLOAT, 1.04f, 16f, 14f, 1.54f, 2.95f, 1.76f, 0.22f)
    WeaponType.PISTOLS -> WeaponMovementProfile("Gun-Kata Strafe", WeaponStanceStyle.GUNSLINGER, 1.08f, 23f, 13f, 1.48f, 3.60f, 1.66f, 0.18f)
    WeaponType.RAILGUN -> WeaponMovementProfile("Artillery Brace", WeaponStanceStyle.GUNSLINGER, 0.82f, 12f, 8f, 1.22f, 4.20f, 1.26f, 0.23f)
    WeaponType.HAMMER -> WeaponMovementProfile("Juggernaut Stomp", WeaponStanceStyle.HEAVY_SHOULDER, 0.78f, 11f, 7f, 1.18f, 4.40f, 1.22f, 0.25f)
    WeaponType.SHIELD_AXE -> WeaponMovementProfile("Vanguard March", WeaponStanceStyle.VANGUARD, 0.86f, 15f, 9f, 1.28f, 4.05f, 1.36f, 0.22f)
    WeaponType.TONFA -> WeaponMovementProfile("Wing-Chun Flow", WeaponStanceStyle.BOXER, 1.12f, 26f, 14f, 1.50f, 3.55f, 1.74f, 0.17f)
    WeaponType.ORB_STAFF -> WeaponMovementProfile("Arcane Hover", WeaponStanceStyle.REAPER_FLOAT, 1.02f, 15f, 15f, 1.56f, 2.85f, 1.74f, 0.20f)
    WeaponType.ENERGY_CLAWS -> WeaponMovementProfile("Predator Prowl", WeaponStanceStyle.FERAL_PROWL, 1.15f, 27f, 15f, 1.58f, 3.40f, 1.86f, 0.17f)
    WeaponType.TURTLE_GUN -> WeaponMovementProfile("Shell Cannon", WeaponStanceStyle.GUNSLINGER, 0.94f, 18f, 11f, 1.38f, 3.80f, 1.48f, 0.20f)
    WeaponType.ROCKET_FISTS -> WeaponMovementProfile("Jet Thruster", WeaponStanceStyle.BOXER, 1.12f, 25f, 15f, 1.56f, 3.35f, 1.88f, 0.18f)
}

enum class AdminBotStyle(val label: String) {
    BALANCED("Balanced"),
    AGGRESSIVE("Rushdown"),
    DEFENSIVE("Turtle"),
    RANGED_ZONER("Zoner")
}

enum class AdminBotTargeting(val label: String) {
    PLAYER("Focus P1"),
    CLOSEST("Nearest Foe"),
    PASSIVE("Standby")
}

enum class ProjectileKind {
    STANDARD,
    TURTLE_SHELL,
    ROCKET_FIST
}

data class AdminModsState(
    val infiniteAmmo: Boolean = false,
    val noRecoil: Boolean = false,
    val flyEnabled: Boolean = false,
    val godMode: Boolean = false,
    val damageMultiplier: Float = 1f,
    val gravityScale: Float = 1f,
    val botStyle: AdminBotStyle = AdminBotStyle.BALANCED,
    val botTargeting: AdminBotTargeting = AdminBotTargeting.PLAYER,
    val customWinText: String? = null
)

data class TutorialProgress(
    val stepIndex: Int = 0,
    val moveDistanceAcc: Float = 0f,
    val didMove: Boolean = false,
    val didJump: Boolean = false,
    val didDash: Boolean = false,
    val lightHitsLanded: Int = 0,
    val didHeavy: Boolean = false,
    val didGuardOrSkill: Boolean = false,
    val didFinisher: Boolean = false
) {
    val isComplete: Boolean get() = stepIndex >= 5
}

enum class FighterAction {
    IDLE,
    RUN,
    JUMP,
    DASH,
    BLOCK,
    LIGHT_ATTACK,
    LIGHT_COMBO_2,
    LIGHT_COMBO_3,
    AIR_ATTACK,
    HEAVY_ATTACK,
    UPPERCUT,
    SIGNATURE,
    FINISHER,
    HITSTUN,
    KNOCKDOWN,
    VICTORY
}

data class InputState(
    val moveX: Float = 0f,
    val moveY: Float = 0f,
    val jumpPressed: Boolean = false,
    val dashPressed: Boolean = false,
    val blockHeld: Boolean = false,
    val lightPressed: Boolean = false,
    val heavyPressed: Boolean = false,
    val signaturePressed: Boolean = false,
    val finisherPressed: Boolean = false,
    val healPressed: Boolean = false
)

data class FighterRuntime(
    val slotId: String,
    val config: FighterConfig,
    val isPlayer: Boolean,
    val x: Float,
    val y: Float = 0f,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val facing: Float = 1f,
    val hp: Float = config.hp.toFloat(),
    val maxHp: Float = config.hp.toFloat(),
    val trailingHp: Float = config.hp.toFloat(),
    val energy: Float = 40f,
    val finisherMeter: Float = 0f,
    val action: FighterAction = FighterAction.IDLE,
    val actionTimer: Float = 0f,
    val actionDuration: Float = 0.3f,
    val hasHitCurrentSwing: Boolean = false,
    val comboCount: Int = 0,
    val comboResetTimer: Float = 0f,
    val comboChainStep: Int = 0,
    val comboChainWindow: Float = 0f,
    val parryWindowTimer: Float = 0f,
    val wasBlockHeld: Boolean = false,
    val afterimageTimer: Float = 0f,
    val hitFlashTimer: Float = 0f,
    val aiCooldown: Float = 0.35f,
    val aiIntentMove: Float = 0f,
    val aiBlockTimer: Float = 0f,
    val accessory: AccessoryItem = AccessoryItem.NONE,
    val mutation: MutationItem = MutationItem.NONE,
    val strengthMultiplier: Float = 1f,
    val healingPotionsRemaining: Int = 0
) {
    val actionProgress: Float
        get() = if (actionDuration <= 0f) 1f else (actionTimer / actionDuration).coerceIn(0f, 1f)

    val isAttacking: Boolean
        get() = action == FighterAction.LIGHT_ATTACK ||
            action == FighterAction.LIGHT_COMBO_2 ||
            action == FighterAction.LIGHT_COMBO_3 ||
            action == FighterAction.AIR_ATTACK ||
            action == FighterAction.HEAVY_ATTACK ||
            action == FighterAction.UPPERCUT ||
            action == FighterAction.SIGNATURE ||
            action == FighterAction.FINISHER

    val isControllable: Boolean
        get() = action == FighterAction.IDLE || action == FighterAction.RUN ||
            action == FighterAction.JUMP || action == FighterAction.BLOCK

    val isGrounded: Boolean
        get() = y <= 0.001f

    val isKo: Boolean
        get() = hp <= 0f
}

data class Projectile(
    val id: Int,
    val ownerSlotId: String,
    val isPlayerTeam: Boolean,
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float,
    val damage: Float,
    val knockbackX: Float,
    val knockbackY: Float,
    val color: Color,
    val life: Float = 2.0f,
    val isBeam: Boolean = false,
    val kind: ProjectileKind = ProjectileKind.STANDARD,
    val bouncesRemaining: Int = 0
)

data class HitParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val size: Float,
    val color: Color,
    val life: Float,
    val maxLife: Float
)

data class SlashArc(
    val x: Float,
    val y: Float,
    val facing: Float,
    val radius: Float,
    val startAngle: Float,
    val sweepAngle: Float,
    val color: Color,
    val life: Float,
    val maxLife: Float
)

data class ShockwaveRing(
    val x: Float,
    val y: Float,
    val maxRadius: Float,
    val color: Color,
    val life: Float,
    val maxLife: Float
)

data class AfterimageGhost(
    val snapshot: FighterRuntime,
    val color: Color,
    val life: Float,
    val maxLife: Float
)

data class FloatingDamage(
    val x: Float,
    val y: Float,
    val text: String,
    val color: Color,
    val isCrit: Boolean,
    val life: Float,
    val maxLife: Float
)

data class CombatSnapshot(
    val mode: GameMode,
    val difficulty: Difficulty,
    val player: FighterRuntime,
    val opponents: List<FighterRuntime>,
    val spawnedAllies: List<FighterRuntime> = emptyList(),
    val projectiles: List<Projectile> = emptyList(),
    val particles: List<HitParticle> = emptyList(),
    val slashArcs: List<SlashArc> = emptyList(),
    val shockwaves: List<ShockwaveRing> = emptyList(),
    val afterimages: List<AfterimageGhost> = emptyList(),
    val floatingDamages: List<FloatingDamage> = emptyList(),
    val roundNumber: Int = 1,
    val playerRoundWins: Int = 0,
    val cpuRoundWins: Int = 0,
    val roundTimeSec: Float = 99f,
    val bannerText: String? = "ROUND 1",
    val bannerTimer: Float = 1.4f,
    val finisherOverlayText: String? = null,
    val finisherOverlayTimer: Float = 0f,
    val dramaticTimer: Float = 0f,
    val cutsceneMode: Boolean = false,
    val deathSceneTimer: Float = 0f,
    val koSpeakerQuote: String? = null,
    val dialogueCallout: String? = null,
    val dialogueTimer: Float = 0f,
    val usedHealingPotions: Int = 0,
    val hitStopTimer: Float = 0f,
    val screenShake: Float = 0f,
    val matchEnded: Boolean = false,
    val playerWonMatch: Boolean = false,
    val totalKosInMatch: Int = 0,
    val finisherKoAchieved: Boolean = false,
    val arcadeStageIndex: Int = 0,
    val arcadeTotalStages: Int = 5,
    val showHitboxes: Boolean = false,
    val highGraphics: Boolean = true,
    val arenaStage: ArenaStage = ArenaStage.CYBER_DOJO,
    val elapsedTime: Float = 0f,
    val tutorial: TutorialProgress? = null,
    val adminMods: AdminModsState = AdminModsState()
)

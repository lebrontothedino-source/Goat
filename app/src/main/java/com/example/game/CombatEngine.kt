package com.example.game

import androidx.compose.ui.graphics.Color
import com.example.data.AccessoryItem
import com.example.data.ArenaStage
import com.example.data.Difficulty
import com.example.data.FighterConfig
import com.example.data.FinisherStyle
import com.example.data.GameMode
import com.example.data.MutationItem
import com.example.data.SignatureType
import com.example.data.WeaponType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random

class CombatEngine {

    private var nextProjectileId = 1

    fun createMatch(
        playerConfig: FighterConfig,
        opponentConfigs: List<FighterConfig>,
        mode: GameMode,
        difficulty: Difficulty,
        showHitboxes: Boolean,
        arcadeStageIndex: Int = 0,
        arcadeTotalStages: Int = 5,
        playerAccessory: AccessoryItem = AccessoryItem.NONE,
        playerMutation: MutationItem = MutationItem.NONE,
        strengthMultiplier: Float = 1f,
        healingPotions: Int = 0,
        highGraphics: Boolean = true,
        arenaStage: ArenaStage = ArenaStage.CYBER_DOJO
    ): CombatSnapshot {
        val playerMaxHp = (playerConfig.hp + playerMutation.hpBonus).toFloat()
        val player = FighterRuntime(
            slotId = "p1",
            config = playerConfig,
            isPlayer = true,
            x = -0.45f,
            facing = 1f,
            hp = playerMaxHp,
            maxHp = playerMaxHp,
            trailingHp = playerMaxHp,
            energy = when (mode) {
                GameMode.TRAINING_DOJO, GameMode.TUTORIAL -> 100f
                else -> 45f
            },
            finisherMeter = if (mode == GameMode.TRAINING_DOJO) 100f else 0f,
            accessory = playerAccessory,
            mutation = playerMutation,
            strengthMultiplier = strengthMultiplier,
            healingPotionsRemaining = healingPotions
        )
        val opponents = opponentConfigs.mapIndexed { idx, cfg ->
            FighterRuntime(
                slotId = "cpu_${idx + 1}",
                config = cfg,
                isPlayer = false,
                x = if (opponentConfigs.size == 1) 0.45f else 0.35f + idx * 0.26f,
                facing = -1f,
                energy = 45f
            )
        }
        val banner = when (mode) {
            GameMode.TUTORIAL -> "COMBAT TUTORIAL"
            GameMode.TRAINING_DOJO -> "TRAINING DOJO"
            GameMode.STORY_EPISODE -> "SHOW BATTLE"
            GameMode.ONLINE_DUEL -> "RANKED DUEL"
            GameMode.ARCADE_GAUNTLET -> "STAGE ${arcadeStageIndex + 1} / $arcadeTotalStages"
            GameMode.ARENA_BRAWL -> "1v2 ARENA BRAWL"
            GameMode.DUEL_1V1 -> "ROUND 1"
        }
        val openingDialogue = "${playerConfig.name}: \"${playerConfig.battleCry}\""
        return CombatSnapshot(
            mode = mode,
            difficulty = difficulty,
            player = player,
            opponents = opponents,
            bannerText = banner,
            bannerTimer = if (mode == GameMode.TUTORIAL) 0.9f else 1.3f,
            dialogueCallout = if (mode == GameMode.TUTORIAL) null else openingDialogue,
            dialogueTimer = if (mode == GameMode.TUTORIAL) 0f else 2.2f,
            arcadeStageIndex = arcadeStageIndex,
            arcadeTotalStages = arcadeTotalStages,
            showHitboxes = showHitboxes,
            highGraphics = highGraphics,
            arenaStage = arenaStage,
            tutorial = if (mode == GameMode.TUTORIAL) TutorialProgress(stepIndex = 0) else null
        )
    }

    fun step(
        snapshot: CombatSnapshot,
        input: InputState,
        rawDt: Float,
        onSfx: (SfxType) -> Unit = {}
    ): CombatSnapshot {
        val dt = rawDt.coerceIn(0.001f, 0.04f)
        var state = snapshot.copy(
            elapsedTime = snapshot.elapsedTime + dt,
            screenShake = (snapshot.screenShake - dt * 32f).coerceAtLeast(0f),
            bannerTimer = (snapshot.bannerTimer - dt).coerceAtLeast(0f),
            finisherOverlayTimer = (snapshot.finisherOverlayTimer - dt).coerceAtLeast(0f),
            dramaticTimer = (snapshot.dramaticTimer - dt).coerceAtLeast(0f),
            dialogueTimer = (snapshot.dialogueTimer - dt).coerceAtLeast(0f),
            deathSceneTimer = (snapshot.deathSceneTimer - dt).coerceAtLeast(0f)
        )
        if (state.dramaticTimer <= 0f && state.cutsceneMode) {
            state = state.copy(cutsceneMode = false)
        }
        if (state.bannerTimer <= 0f && state.bannerText != null && !state.matchEnded) {
            state = state.copy(bannerText = null)
        }
        if (state.finisherOverlayTimer <= 0f && state.finisherOverlayText != null) {
            state = state.copy(finisherOverlayText = null)
        }
        if (state.dialogueTimer <= 0f && state.dialogueCallout != null) {
            state = state.copy(dialogueCallout = null)
        }

        if (state.hitStopTimer > 0f) {
            return state.copy(hitStopTimer = (state.hitStopTimer - dt).coerceAtLeast(0f))
        }

        val particles = updateParticles(state.particles, dt)
        val arcs = state.slashArcs.mapNotNull {
            val nl = it.life - dt
            if (nl <= 0f) null else it.copy(life = nl)
        }
        val rings = state.shockwaves.mapNotNull {
            val nl = it.life - dt
            if (nl <= 0f) null else it.copy(life = nl)
        }
        val ghosts = state.afterimages.mapNotNull {
            val nl = it.life - dt
            if (nl <= 0f) null else it.copy(life = nl)
        }
        val damages = state.floatingDamages.mapNotNull {
            val nl = it.life - dt
            if (nl <= 0f) null else it.copy(y = it.y + dt * 0.28f, life = nl)
        }

        state = state.copy(
            particles = particles,
            slashArcs = arcs,
            shockwaves = rings,
            afterimages = ghosts,
            floatingDamages = damages
        )

        if (state.matchEnded) {
            return state
        }

        val isSandbox = state.mode == GameMode.TRAINING_DOJO || state.mode == GameMode.TUTORIAL
        var newRoundTime = state.roundTimeSec
        if (!isSandbox && state.bannerText == null) {
            newRoundTime = (newRoundTime - dt).coerceAtLeast(0f)
        }

        val mods = if (state.mode == GameMode.ONLINE_DUEL) AdminModsState() else state.adminMods
        val activeTarget = state.opponents.firstOrNull { !it.isKo } ?: state.opponents.firstOrNull()
        val activeTargetX = activeTarget?.x ?: (state.player.x + state.player.facing * 0.5f)

        val newProjectiles = state.projectiles.toMutableList()
        val newParticles = state.particles.toMutableList()
        val newArcs = state.slashArcs.toMutableList()
        val newRings = state.shockwaves.toMutableList()
        val newGhosts = state.afterimages.toMutableList()
        val newDamages = state.floatingDamages.toMutableList()
        var potionsUsed = state.usedHealingPotions

        // Step Player
        val prevPlayerAction = state.player.action
        val prevPlayerX = state.player.x
        var player = stepFighterActionAndPhysics(
            fighter = state.player,
            input = input,
            targetX = activeTargetX,
            dt = dt,
            trainingInfinite = state.mode == GameMode.TRAINING_DOJO || mods.infiniteAmmo,
            tutorialImmortality = state.mode == GameMode.TUTORIAL || mods.godMode,
            flyEnabled = mods.flyEnabled,
            noRecoil = mods.noRecoil,
            gravityScale = mods.gravityScale,
            onWallBounce = { bounced, dmgPopup, ring, sparks ->
                newDamages.add(dmgPopup)
                newRings.add(ring)
                newParticles.addAll(sparks)
                onSfx(SfxType.HIT_HEAVY)
                bounced
            }
        )

        // Healing Potion Trigger
        if (input.healPressed && player.healingPotionsRemaining > 0 && player.hp < player.maxHp && !player.isKo) {
            val healAmt = (player.maxHp * 0.42f).coerceAtLeast(28f)
            val newHp = (player.hp + healAmt).coerceAtMost(player.maxHp)
            player = player.copy(
                hp = newHp,
                trailingHp = newHp,
                healingPotionsRemaining = player.healingPotionsRemaining - 1
            )
            potionsUsed += 1
            val healGreen = Color(0xFF38B000)
            newRings.add(ShockwaveRing(player.x, player.y + 0.25f, 0.42f, healGreen, 0.32f, 0.32f))
            newParticles.addAll(spawnSparkBurst(player.x, player.y + 0.26f, healGreen, 16))
            newDamages.add(FloatingDamage(player.x, player.y + 0.50f, "+${healAmt.toInt()} HP", healGreen, true, 0.85f, 0.85f))
            onSfx(SfxType.PARRY)
        }

        if (player.action != prevPlayerAction) {
            when (player.action) {
                FighterAction.DASH, FighterAction.LIGHT_ATTACK, FighterAction.LIGHT_COMBO_2,
                FighterAction.LIGHT_COMBO_3, FighterAction.AIR_ATTACK, FighterAction.HEAVY_ATTACK -> onSfx(SfxType.WHOOSH)
                FighterAction.SIGNATURE -> onSfx(SfxType.ENERGY)
                FighterAction.FINISHER -> onSfx(SfxType.FINISHER)
                else -> Unit
            }
        }
        if ((player.action == FighterAction.DASH || player.action == FighterAction.SIGNATURE || player.action == FighterAction.FINISHER || player.mutation == MutationItem.VOID_PHASE) &&
            player.afterimageTimer <= 0f
        ) {
            val ghostColor = if (player.mutation.auraTint != Color.Transparent) player.mutation.auraTint else player.config.glowColor
            newGhosts.add(AfterimageGhost(player, ghostColor, 0.18f, 0.18f))
            player = player.copy(afterimageTimer = if (player.mutation == MutationItem.VOID_PHASE) 0.06f else 0.045f)
        }

        val playerEvents = collectAttackSpawns(player, activeTarget ?: player, mods.damageMultiplier)
        player = playerEvents.updatedAttacker
        newProjectiles.addAll(playerEvents.projectiles)
        newArcs.addAll(playerEvents.arcs)
        newParticles.addAll(playerEvents.particles)
        newRings.addAll(playerEvents.rings)

        // Step Spawned Allies (Player Team Bots)
        val updatedAllies = state.spawnedAllies.map { ally ->
            val targetForAlly = state.opponents.filter { !it.isKo }.minByOrNull { abs(it.x - ally.x) }
            val (allyInput, nextCooldown, nextBlock) = if (ally.isKo || targetForAlly == null || state.bannerText != null) {
                Triple(InputState(), 0.25f, 0f)
            } else {
                computeAiInput(ally, targetForAlly, Difficulty.MASTER, dt, AdminBotStyle.AGGRESSIVE, AdminBotTargeting.CLOSEST)
            }
            var steppedAlly = stepFighterActionAndPhysics(
                fighter = ally.copy(aiCooldown = nextCooldown, aiBlockTimer = nextBlock),
                input = allyInput,
                targetX = targetForAlly?.x ?: (ally.x + ally.facing * 0.4f),
                dt = dt,
                trainingInfinite = mods.infiniteAmmo,
                tutorialImmortality = false,
                flyEnabled = false,
                noRecoil = mods.noRecoil,
                gravityScale = mods.gravityScale,
                onWallBounce = { bounced, dmgPopup, ring, sparks ->
                    newDamages.add(dmgPopup)
                    newRings.add(ring)
                    newParticles.addAll(sparks)
                    bounced
                }
            )
            val allyEvents = collectAttackSpawns(steppedAlly, targetForAlly ?: steppedAlly, mods.damageMultiplier)
            steppedAlly = allyEvents.updatedAttacker
            newProjectiles.addAll(allyEvents.projectiles)
            newArcs.addAll(allyEvents.arcs)
            newParticles.addAll(allyEvents.particles)
            newRings.addAll(allyEvents.rings)
            steppedAlly
        }.toMutableList()

        // Step AI Opponents
        val tutorialStepIdx = state.tutorial?.stepIndex ?: -1
        val updatedOpponents = state.opponents.map { opp ->
            val targetForOpp = when (mods.botTargeting) {
                AdminBotTargeting.CLOSEST -> (listOf(player) + updatedAllies).filter { !it.isKo }.minByOrNull { abs(it.x - opp.x) } ?: player
                else -> player
            }
            val (aiInput, nextCooldown, nextBlockTimer) = when {
                state.mode == GameMode.TRAINING_DOJO || opp.isKo || state.bannerText != null || mods.botTargeting == AdminBotTargeting.PASSIVE -> {
                    Triple(InputState(), 0.25f, 0f)
                }
                state.mode == GameMode.TUTORIAL -> {
                    computeTutorialDummyInput(opp, player, tutorialStepIdx, dt)
                }
                else -> {
                    computeAiInput(opp, targetForOpp, state.difficulty, dt, mods.botStyle, mods.botTargeting)
                }
            }
            var stepped = stepFighterActionAndPhysics(
                fighter = opp.copy(aiCooldown = nextCooldown, aiBlockTimer = nextBlockTimer),
                input = aiInput,
                targetX = targetForOpp.x,
                dt = dt,
                trainingInfinite = state.mode == GameMode.TRAINING_DOJO,
                tutorialImmortality = state.mode == GameMode.TUTORIAL,
                flyEnabled = false,
                noRecoil = false,
                gravityScale = mods.gravityScale,
                onWallBounce = { bounced, dmgPopup, ring, sparks ->
                    newDamages.add(dmgPopup)
                    newRings.add(ring)
                    newParticles.addAll(sparks)
                    onSfx(SfxType.HIT_HEAVY)
                    bounced
                }
            )
            if ((stepped.action == FighterAction.DASH || stepped.action == FighterAction.SIGNATURE || stepped.action == FighterAction.FINISHER) &&
                stepped.afterimageTimer <= 0f
            ) {
                newGhosts.add(AfterimageGhost(stepped, stepped.config.glowColor, 0.18f, 0.18f))
                stepped = stepped.copy(afterimageTimer = 0.045f)
            }
            val oppEvents = collectAttackSpawns(stepped, targetForOpp, 1f)
            stepped = oppEvents.updatedAttacker
            newProjectiles.addAll(oppEvents.projectiles)
            newArcs.addAll(oppEvents.arcs)
            newParticles.addAll(oppEvents.particles)
            newRings.addAll(oppEvents.rings)
            stepped
        }.toMutableList()

        // Gravity Powers Pull Effect (Gensue / Gravity Signature & Ultimate!)
        if ((player.action == FighterAction.SIGNATURE && player.config.signatureType == SignatureType.GRAVITY_WELL) ||
            (player.action == FighterAction.FINISHER && player.config.finisherStyle == FinisherStyle.GRAVITY_CRUSH)
        ) {
            val isUlt = player.action == FighterAction.FINISHER
            for (i in updatedOpponents.indices) {
                val opp = updatedOpponents[i]
                if (!opp.isKo) {
                    val pullDir = sign(player.x - opp.x)
                    val pullStrength = if (isUlt) 1.85f else 1.15f
                    val liftVy = if (isUlt) 0.55f else 0.35f
                    updatedOpponents[i] = opp.copy(
                        x = (opp.x + pullDir * pullStrength * dt).coerceIn(-0.90f, 0.90f),
                        vy = maxOf(opp.vy, liftVy)
                    )
                }
            }
        }

        // Soft horizontal push-box separation
        for (i in updatedOpponents.indices) {
            val opp = updatedOpponents[i]
            if (opp.isKo || player.isKo) continue
            val minGap = 0.11f
            val dx = opp.x - player.x
            if (abs(dx) < minGap && abs(opp.y - player.y) < 0.24f) {
                val pushDir = if (dx >= 0f) 1f else -1f
                val pushAmt = (minGap - abs(dx)) * 0.5f
                player = player.copy(x = (player.x - pushDir * pushAmt).coerceIn(-0.92f, 0.92f))
                updatedOpponents[i] = opp.copy(x = (opp.x + pushDir * pushAmt).coerceIn(-0.92f, 0.92f))
            }
        }

        var hitStop = 0f
        var shake = state.screenShake
        var dramatic = state.dramaticTimer
        var cutsceneMode = state.cutsceneMode
        var finisherText = state.finisherOverlayText
        var finisherTimer = state.finisherOverlayTimer
        var finisherKo = state.finisherKoAchieved
        var dialogueCallout = state.dialogueCallout
        var dialogueTimer = state.dialogueTimer

        if (player.action == FighterAction.FINISHER && player.actionTimer < 0.06f) {
            finisherText = player.config.finisherName.uppercase()
            finisherTimer = 1.25f
            dramatic = maxOf(dramatic, 1.15f)
            cutsceneMode = true
            dialogueCallout = "${player.config.name}: \"${player.config.finisherName.uppercase()}!!\""
            dialogueTimer = 1.45f
        }

        // Melee Hit Detection: Player & Spawned Allies -> Opponents
        var tutorialMeleeLanded = false
        if (player.isAttacking && !player.hasHitCurrentSwing && isActiveHitWindow(player)) {
            var landedAny = false
            for (i in updatedOpponents.indices) {
                val target = updatedOpponents[i]
                if (target.isKo) continue
                if (checkMeleeHit(player, target)) {
                    landedAny = true
                    tutorialMeleeLanded = true
                    val hitResult = applyMeleeHit(player, target, isSandbox, mods.damageMultiplier)
                    updatedOpponents[i] = hitResult.defender
                    player = hitResult.attacker
                    newParticles.addAll(hitResult.particles)
                    newRings.addAll(hitResult.rings)
                    newDamages.addAll(hitResult.damages)
                    hitStop = maxOf(hitStop, hitResult.hitStop)
                    shake = maxOf(shake, hitResult.shake)
                    onSfx(hitResult.sfx)
                    if (player.action == FighterAction.FINISHER && hitResult.defender.isKo) {
                        finisherKo = true
                    }
                }
            }
            if (landedAny) {
                player = player.copy(hasHitCurrentSwing = true)
            }
        }

        for (aIdx in updatedAllies.indices) {
            var ally = updatedAllies[aIdx]
            if (ally.isKo || !ally.isAttacking || ally.hasHitCurrentSwing || !isActiveHitWindow(ally)) continue
            var allyHit = false
            for (i in updatedOpponents.indices) {
                val target = updatedOpponents[i]
                if (target.isKo) continue
                if (checkMeleeHit(ally, target)) {
                    allyHit = true
                    val hitResult = applyMeleeHit(ally, target, isSandbox, mods.damageMultiplier)
                    updatedOpponents[i] = hitResult.defender
                    ally = hitResult.attacker
                    newParticles.addAll(hitResult.particles)
                    newRings.addAll(hitResult.rings)
                    newDamages.addAll(hitResult.damages)
                    hitStop = maxOf(hitStop, hitResult.hitStop)
                    shake = maxOf(shake, hitResult.shake)
                    onSfx(hitResult.sfx)
                }
            }
            updatedAllies[aIdx] = if (allyHit) ally.copy(hasHitCurrentSwing = true) else ally
        }

        // Melee Hit Detection: Opponents -> Player & Spawned Allies
        for (i in updatedOpponents.indices) {
            val opp = updatedOpponents[i]
            if (opp.isKo) continue
            if (opp.isAttacking && !opp.hasHitCurrentSwing && isActiveHitWindow(opp)) {
                var oppHit = false
                if (!player.isKo && checkMeleeHit(opp, player)) {
                    oppHit = true
                    val hitResult = applyMeleeHit(opp, player, state.mode == GameMode.TRAINING_DOJO || mods.godMode, 1f)
                    player = hitResult.defender
                    updatedOpponents[i] = hitResult.attacker
                    newParticles.addAll(hitResult.particles)
                    newRings.addAll(hitResult.rings)
                    newDamages.addAll(hitResult.damages)
                    hitStop = maxOf(hitStop, hitResult.hitStop)
                    shake = maxOf(shake, hitResult.shake)
                    onSfx(hitResult.sfx)
                } else {
                    for (aIdx in updatedAllies.indices) {
                        val ally = updatedAllies[aIdx]
                        if (ally.isKo) continue
                        if (checkMeleeHit(opp, ally)) {
                            oppHit = true
                            val hitResult = applyMeleeHit(opp, ally, isSandbox, 1f)
                            updatedAllies[aIdx] = hitResult.defender
                            updatedOpponents[i] = hitResult.attacker
                            newParticles.addAll(hitResult.particles)
                            newRings.addAll(hitResult.rings)
                            newDamages.addAll(hitResult.damages)
                            hitStop = maxOf(hitStop, hitResult.hitStop)
                            shake = maxOf(shake, hitResult.shake)
                            onSfx(hitResult.sfx)
                            break
                        }
                    }
                }
                if (oppHit) {
                    updatedOpponents[i] = updatedOpponents[i].copy(hasHitCurrentSwing = true)
                }
            }
        }

        // Projectile updates and collisions (including bouncing Turtle Shells & explosive Rocket Fists!)
        val remainingProjectiles = mutableListOf<Projectile>()
        for (proj in newProjectiles) {
            var nextX = proj.x + proj.vx * dt
            var nextY = proj.y + proj.vy * dt
            var nextVx = proj.vx
            var nextVy = if (proj.kind == ProjectileKind.TURTLE_SHELL) proj.vy - 1.5f * dt else proj.vy
            var nextBounces = proj.bouncesRemaining
            if (proj.kind == ProjectileKind.TURTLE_SHELL) {
                if (nextY <= 0.04f && nextVy < 0f && nextBounces > 0) {
                    nextY = 0.04f
                    nextVy = 0.58f
                    nextBounces -= 1
                }
                if ((nextX <= -0.94f && nextVx < 0f || nextX >= 0.94f && nextVx > 0f) && nextBounces > 0) {
                    nextVx = -nextVx
                    nextX = nextX.coerceIn(-0.94f, 0.94f)
                    nextBounces -= 1
                }
            }
            val moved = proj.copy(
                x = nextX,
                y = nextY,
                vx = nextVx,
                vy = nextVy,
                bouncesRemaining = nextBounces,
                life = proj.life - dt
            )
            if (moved.life <= 0f || moved.x < -1.15f || moved.x > 1.15f) continue

            var consumed = false
            if (moved.isPlayerTeam) {
                for (i in updatedOpponents.indices) {
                    val target = updatedOpponents[i]
                    if (target.isKo) continue
                    if (abs(moved.x - target.x) < moved.radius + 0.08f && abs(moved.y - (target.y + 0.25f)) < 0.28f) {
                        val res = applyProjectileHit(moved, player, target, isSandbox)
                        tutorialMeleeLanded = true
                        updatedOpponents[i] = res.defender
                        player = res.attacker
                        newParticles.addAll(res.particles)
                        newRings.addAll(res.rings)
                        newDamages.addAll(res.damages)
                        hitStop = maxOf(hitStop, 0.04f)
                        shake = maxOf(shake, if (moved.kind == ProjectileKind.ROCKET_FIST) 10f else 6f)
                        onSfx(res.sfx)
                        if (!moved.isBeam) {
                            consumed = true
                            break
                        }
                    }
                }
            } else if (!player.isKo) {
                val firstOpp = updatedOpponents.firstOrNull() ?: player
                if (abs(moved.x - player.x) < moved.radius + 0.08f && abs(moved.y - (player.y + 0.25f)) < 0.28f) {
                    val res = applyProjectileHit(moved, firstOpp, player, isSandbox || mods.godMode)
                    player = res.defender
                    newParticles.addAll(res.particles)
                    newRings.addAll(res.rings)
                    newDamages.addAll(res.damages)
                    hitStop = maxOf(hitStop, 0.04f)
                    shake = maxOf(shake, 6f)
                    onSfx(res.sfx)
                    if (!moved.isBeam) consumed = true
                }
            }

            if (!consumed) {
                remainingProjectiles.add(moved)
            }
        }

        // Tutorial progression
        var nextTutorial = state.tutorial
        if (state.mode == GameMode.TUTORIAL && nextTutorial != null) {
            if (updatedOpponents.isNotEmpty() && updatedOpponents[0].hp < updatedOpponents[0].maxHp * 0.25f) {
                updatedOpponents[0] = updatedOpponents[0].copy(
                    hp = updatedOpponents[0].maxHp,
                    trailingHp = updatedOpponents[0].maxHp
                )
            }
            if (nextTutorial.stepIndex == 4 && player.finisherMeter < 100f) {
                player = player.copy(finisherMeter = 100f)
            }
            nextTutorial = updateTutorialProgress(
                current = nextTutorial,
                player = player,
                prevX = prevPlayerX,
                input = input,
                landedHit = tutorialMeleeLanded
            )
            if (nextTutorial.stepIndex != state.tutorial.stepIndex) {
                newDamages.add(
                    FloatingDamage(
                        x = player.x,
                        y = player.y + 0.65f,
                        text = if (nextTutorial.isComplete) "TUTORIAL CLEAR!" else "STEP CLEAR!",
                        color = Color(0xFFF4A261),
                        isCrit = true,
                        life = 1.0f,
                        maxLife = 1.0f
                    )
                )
                onSfx(SfxType.PARRY)
            }
        }

        // Check Round / Match Outcome + Death Scenes
        val allOpponentsKo = state.mode != GameMode.TUTORIAL && updatedOpponents.isNotEmpty() && updatedOpponents.all { it.isKo }
        val timeOut = newRoundTime <= 0f && !isSandbox

        if (allOpponentsKo || (player.isKo && state.mode != GameMode.TUTORIAL) || timeOut) {
            onSfx(SfxType.KO)
            dramatic = 1.4f
            val playerWonRound = when {
                allOpponentsKo -> true
                player.isKo -> false
                else -> {
                    val avgOppPct = if (updatedOpponents.isEmpty()) 0f else updatedOpponents.map { it.hp / it.maxHp }.average().toFloat()
                    (player.hp / player.maxHp) >= avgOppPct
                }
            }
            val kosEarned = if (playerWonRound) updatedOpponents.size else 0
            val fallenFighter = if (playerWonRound) (updatedOpponents.firstOrNull() ?: player) else player
            val victorFighter = if (playerWonRound) player else (updatedOpponents.firstOrNull() ?: player)

            newParticles.addAll(spawnSparkBurst(fallenFighter.x, fallenFighter.y + 0.28f, fallenFighter.config.glowColor, 34))
            newRings.add(ShockwaveRing(fallenFighter.x, fallenFighter.y + 0.28f, 0.72f, victorFighter.config.accentColor, 0.45f, 0.45f))

            val koQuote = "${fallenFighter.config.name}: \"${fallenFighter.config.koLine}\"  •  ${victorFighter.config.name}: \"${victorFighter.config.victoryLine}\""
            val customWinBanner = if (playerWonRound && !mods.customWinText.isNullOrBlank()) mods.customWinText else null

            val isBestOfThree = state.mode == GameMode.DUEL_1V1 || state.mode == GameMode.ONLINE_DUEL
            if (isBestOfThree) {
                val pWins = state.playerRoundWins + if (playerWonRound) 1 else 0
                val cWins = state.cpuRoundWins + if (!playerWonRound) 1 else 0
                if (pWins >= 2 || cWins >= 2) {
                    return state.copy(
                        player = if (playerWonRound) player.copy(action = FighterAction.VICTORY) else player.copy(action = FighterAction.KNOCKDOWN),
                        opponents = updatedOpponents.map {
                            if (!playerWonRound) it.copy(action = FighterAction.VICTORY) else it.copy(action = FighterAction.KNOCKDOWN)
                        },
                        spawnedAllies = updatedAllies,
                        projectiles = emptyList(),
                        particles = newParticles,
                        slashArcs = newArcs,
                        shockwaves = newRings,
                        afterimages = newGhosts,
                        floatingDamages = newDamages,
                        playerRoundWins = pWins,
                        cpuRoundWins = cWins,
                        roundTimeSec = newRoundTime,
                        matchEnded = true,
                        playerWonMatch = pWins >= 2,
                        totalKosInMatch = state.totalKosInMatch + kosEarned,
                        finisherKoAchieved = finisherKo,
                        bannerText = customWinBanner ?: if (pWins >= 2) "K.O. VICTORY!" else "DEFEAT",
                        bannerTimer = 3f,
                        finisherOverlayText = finisherText,
                        finisherOverlayTimer = finisherTimer,
                        dramaticTimer = dramatic,
                        cutsceneMode = true,
                        deathSceneTimer = 1.45f,
                        koSpeakerQuote = koQuote,
                        usedHealingPotions = potionsUsed,
                        hitStopTimer = 0.22f,
                        screenShake = maxOf(shake, 18f)
                    )
                } else {
                    val nextRound = state.roundNumber + 1
                    return state.copy(
                        player = player.copy(
                            x = -0.45f, y = 0f, vx = 0f, vy = 0f, facing = 1f,
                            hp = player.maxHp, trailingHp = player.maxHp,
                            action = FighterAction.IDLE, actionTimer = 0f, hasHitCurrentSwing = false
                        ),
                        opponents = updatedOpponents.mapIndexed { idx, opp ->
                            opp.copy(
                                x = 0.45f + idx * 0.2f, y = 0f, vx = 0f, vy = 0f, facing = -1f,
                                hp = opp.maxHp, trailingHp = opp.maxHp,
                                action = FighterAction.IDLE, actionTimer = 0f, hasHitCurrentSwing = false
                            )
                        },
                        spawnedAllies = updatedAllies,
                        projectiles = emptyList(),
                        particles = newParticles,
                        slashArcs = newArcs,
                        shockwaves = newRings,
                        afterimages = newGhosts,
                        floatingDamages = newDamages,
                        roundNumber = nextRound,
                        playerRoundWins = pWins,
                        cpuRoundWins = cWins,
                        roundTimeSec = 99f,
                        totalKosInMatch = state.totalKosInMatch + kosEarned,
                        finisherKoAchieved = finisherKo,
                        bannerText = "ROUND $nextRound",
                        bannerTimer = 1.5f,
                        finisherOverlayText = finisherText,
                        finisherOverlayTimer = finisherTimer,
                        dramaticTimer = 0.45f,
                        dialogueCallout = koQuote,
                        dialogueTimer = 1.6f,
                        usedHealingPotions = potionsUsed,
                        hitStopTimer = 0.20f,
                        screenShake = maxOf(shake, 12f)
                    )
                }
            } else {
                return state.copy(
                    player = if (playerWonRound) player.copy(action = FighterAction.VICTORY) else player.copy(action = FighterAction.KNOCKDOWN),
                    opponents = updatedOpponents.map {
                        if (!playerWonRound) it.copy(action = FighterAction.VICTORY) else it.copy(action = FighterAction.KNOCKDOWN)
                    },
                    spawnedAllies = updatedAllies,
                    projectiles = emptyList(),
                    particles = newParticles,
                    slashArcs = newArcs,
                    shockwaves = newRings,
                    afterimages = newGhosts,
                    floatingDamages = newDamages,
                    roundTimeSec = newRoundTime,
                    matchEnded = true,
                    playerWonMatch = playerWonRound,
                    totalKosInMatch = state.totalKosInMatch + kosEarned,
                    finisherKoAchieved = finisherKo,
                    bannerText = customWinBanner ?: if (playerWonRound) "STAGE CLEAR!" else "KNOCKED OUT",
                    bannerTimer = 3f,
                    finisherOverlayText = finisherText,
                    finisherOverlayTimer = finisherTimer,
                    dramaticTimer = dramatic,
                    cutsceneMode = true,
                    deathSceneTimer = 1.45f,
                    koSpeakerQuote = koQuote,
                    usedHealingPotions = potionsUsed,
                    hitStopTimer = 0.22f,
                    screenShake = maxOf(shake, 18f)
                )
            }
        }

        return state.copy(
            player = player,
            opponents = updatedOpponents,
            spawnedAllies = updatedAllies,
            projectiles = remainingProjectiles,
            particles = newParticles,
            slashArcs = newArcs,
            shockwaves = newRings,
            afterimages = newGhosts,
            floatingDamages = newDamages,
            roundTimeSec = newRoundTime,
            finisherOverlayText = finisherText,
            finisherOverlayTimer = finisherTimer,
            dramaticTimer = dramatic,
            cutsceneMode = cutsceneMode,
            dialogueCallout = dialogueCallout,
            dialogueTimer = dialogueTimer,
            usedHealingPotions = potionsUsed,
            hitStopTimer = hitStop,
            screenShake = shake,
            finisherKoAchieved = finisherKo,
            tutorial = nextTutorial
        )
    }

    private inline fun stepFighterActionAndPhysics(
        fighter: FighterRuntime,
        input: InputState,
        targetX: Float,
        dt: Float,
        trainingInfinite: Boolean,
        tutorialImmortality: Boolean = false,
        flyEnabled: Boolean = false,
        noRecoil: Boolean = false,
        gravityScale: Float = 1f,
        onWallBounce: (FighterRuntime, FloatingDamage, ShockwaveRing, List<HitParticle>) -> FighterRuntime
    ): FighterRuntime {
        val weaponProfile = fighter.config.weapon.movementProfile()
        var f = fighter.copy(
            actionTimer = fighter.actionTimer + dt,
            hitFlashTimer = (fighter.hitFlashTimer - dt).coerceAtLeast(0f),
            afterimageTimer = (fighter.afterimageTimer - dt).coerceAtLeast(0f),
            comboChainWindow = (fighter.comboChainWindow - dt).coerceAtLeast(0f),
            parryWindowTimer = (fighter.parryWindowTimer - dt).coerceAtLeast(0f),
            trailingHp = if (fighter.trailingHp > fighter.hp) {
                (fighter.trailingHp - dt * 28f).coerceAtLeast(fighter.hp)
            } else {
                fighter.hp
            },
            comboResetTimer = (fighter.comboResetTimer - dt).coerceAtLeast(0f)
        )
        if (f.comboResetTimer <= 0f && f.comboCount > 0) f = f.copy(comboCount = 0)
        if (f.comboChainWindow <= 0f && f.comboChainStep != 0 && !f.isAttacking) f = f.copy(comboChainStep = 0)

        if (input.blockHeld && !f.wasBlockHeld) {
            f = f.copy(parryWindowTimer = 0.20f, wasBlockHeld = true)
        } else if (!input.blockHeld && f.wasBlockHeld) {
            f = f.copy(wasBlockHeld = false)
        }

        if (trainingInfinite) {
            f = f.copy(
                hp = if (tutorialImmortality) f.maxHp else f.hp,
                trailingHp = if (tutorialImmortality) f.maxHp else f.trailingHp,
                energy = 100f,
                finisherMeter = 100f
            )
        } else if (tutorialImmortality) {
            f = f.copy(
                hp = f.hp.coerceAtLeast(f.maxHp * 0.65f),
                energy = (f.energy + dt * 22f).coerceAtMost(100f)
            )
        } else {
            f = f.copy(energy = (f.energy + dt * 9f).coerceAtMost(100f))
        }

        if (f.isKo && !tutorialImmortality) {
            return f.copy(action = FighterAction.KNOCKDOWN, vx = f.vx * 0.9f)
        }

        if (!f.isControllable && f.actionTimer >= f.actionDuration) {
            f = f.copy(
                action = if (f.isGrounded) FighterAction.IDLE else FighterAction.JUMP,
                actionTimer = 0f,
                hasHitCurrentSwing = false
            )
        }

        val canChainCombo = (f.action == FighterAction.LIGHT_ATTACK || f.action == FighterAction.LIGHT_COMBO_2) &&
            f.actionProgress > (if (noRecoil) 0.28f else 0.55f) && input.lightPressed
        val canDashJump = f.action == FighterAction.DASH && input.jumpPressed && f.isGrounded

        if (f.isControllable || canChainCombo || canDashJump) {
            val faceDir = if (targetX >= f.x) 1f else -1f
            val canFinisher = f.finisherMeter >= 100f || trainingInfinite
            val canSig = f.energy >= 35f || trainingInfinite
            val recoilScale = if (noRecoil) 0f else 1f
            val recTimeScale = if (noRecoil) 0.55f else 1f

            f = when {
                canDashJump -> f.copy(
                    action = FighterAction.JUMP,
                    actionTimer = 0f,
                    vy = weaponProfile.jumpImpulse * 1.03f,
                    vx = f.vx * 0.86f
                )
                input.finisherPressed && canFinisher -> f.copy(
                    action = FighterAction.FINISHER,
                    actionTimer = 0f,
                    actionDuration = 0.72f * recTimeScale,
                    hasHitCurrentSwing = false,
                    facing = faceDir,
                    finisherMeter = if (trainingInfinite) 100f else 0f,
                    vx = faceDir * 0.95f * recoilScale
                )
                input.signaturePressed && canSig -> f.copy(
                    action = FighterAction.SIGNATURE,
                    actionTimer = 0f,
                    actionDuration = 0.45f * recTimeScale,
                    hasHitCurrentSwing = false,
                    facing = faceDir,
                    energy = if (trainingInfinite) 100f else (f.energy - 35f).coerceAtLeast(0f),
                    vx = faceDir * 0.60f * recoilScale
                )
                input.heavyPressed -> f.copy(
                    action = FighterAction.HEAVY_ATTACK,
                    actionTimer = 0f,
                    actionDuration = 0.40f * recTimeScale,
                    hasHitCurrentSwing = false,
                    facing = faceDir,
                    vx = faceDir * 0.30f * recoilScale,
                    comboChainStep = 0
                )
                input.lightPressed && !f.isGrounded && !flyEnabled -> f.copy(
                    action = FighterAction.AIR_ATTACK,
                    actionTimer = 0f,
                    actionDuration = 0.30f * recTimeScale,
                    hasHitCurrentSwing = false,
                    facing = faceDir,
                    vx = faceDir * 0.65f * recoilScale,
                    vy = minOf(f.vy, -0.35f)
                )
                input.lightPressed -> {
                    val nextStep = if (f.comboChainWindow > 0f || canChainCombo) (f.comboChainStep + 1) % 3 else 0
                    val nextAction = when (nextStep) {
                        1 -> FighterAction.LIGHT_COMBO_2
                        2 -> FighterAction.LIGHT_COMBO_3
                        else -> FighterAction.LIGHT_ATTACK
                    }
                    f.copy(
                        action = nextAction,
                        actionTimer = 0f,
                        actionDuration = (if (nextStep == 2) 0.32f else 0.22f) * recTimeScale,
                        hasHitCurrentSwing = false,
                        facing = faceDir,
                        vx = faceDir * (0.20f + nextStep * 0.12f) * recoilScale,
                        comboChainStep = nextStep,
                        comboChainWindow = 0.55f
                    )
                }
                input.dashPressed -> {
                    val dashDir = if (abs(input.moveX) > 0.1f) sign(input.moveX) else faceDir
                    f.copy(
                        action = FighterAction.DASH,
                        actionTimer = 0f,
                        actionDuration = weaponProfile.dashDuration,
                        facing = dashDir,
                        vx = dashDir * weaponProfile.dashSpeedMult * f.config.speed * f.mutation.speedBonus
                    )
                }
                input.blockHeld && f.isGrounded -> f.copy(
                    action = FighterAction.BLOCK,
                    facing = faceDir,
                    vx = f.vx * (1f - 20f * dt).coerceAtLeast(0f)
                )
                else -> {
                    val maxSpeed = 0.88f * f.config.speed * weaponProfile.speedMult * f.mutation.speedBonus * (if (flyEnabled) 1.25f else 1f)
                    val cleanedMove = if (abs(input.moveX) < 0.08f) 0f else input.moveX.coerceIn(-1f, 1f)
                    val targetVx = cleanedMove * maxSpeed
                    val accelRate = if (f.isGrounded) weaponProfile.groundAccel else weaponProfile.airAccel
                    val blend = (accelRate * dt).coerceIn(0f, 1f)
                    val newVx = f.vx + (targetVx - f.vx) * blend
                    val newFacing = if (abs(cleanedMove) > 0.14f) sign(cleanedMove) else faceDir
                    val newVy = if (flyEnabled) {
                        val cleanedY = if (abs(input.moveY) < 0.12f) 0f else -input.moveY.coerceIn(-1f, 1f)
                        when {
                            input.jumpPressed -> 1.15f
                            cleanedY != 0f -> cleanedY * 1.10f
                            else -> 0f
                        }
                    } else {
                        if (input.jumpPressed && f.isGrounded) weaponProfile.jumpImpulse else f.vy
                    }
                    val nextAction = when {
                        !f.isGrounded || input.jumpPressed -> FighterAction.JUMP
                        abs(cleanedMove) > 0.10f -> FighterAction.RUN
                        else -> FighterAction.IDLE
                    }
                    f.copy(
                        action = nextAction,
                        vx = newVx,
                        vy = newVy,
                        facing = newFacing
                    )
                }
            }
        }

        val gravity = if (flyEnabled) 0f else weaponProfile.gravity * f.mutation.gravityMult * gravityScale.coerceIn(0.15f, 2.5f)
        val rawNextX = f.x + f.vx * dt
        var nextX = rawNextX.coerceIn(-0.92f, 0.92f)
        var nextY = (f.y + f.vy * dt).coerceAtMost(if (flyEnabled) 0.98f else 2.2f)
        var nextVy = f.vy - gravity * dt
        if (nextY <= 0f) {
            nextY = 0f
            nextVy = 0f
        }
        var nextVx = if (!f.isControllable) f.vx * (1f - 4.5f * dt).coerceAtLeast(0.65f) else f.vx

        if (f.action == FighterAction.HITSTUN && (rawNextX <= -0.92f || rawNextX >= 0.92f) && abs(f.vx) > 0.48f) {
            val wallX = if (rawNextX <= -0.92f) -0.90f else 0.90f
            nextX = wallX
            nextVx = -f.vx * 0.65f
            nextVy = maxOf(nextVy, 0.62f)
            val wallDmg = if (trainingInfinite) 0f else 8f
            val bounced = f.copy(
                x = nextX,
                y = nextY,
                vx = nextVx,
                vy = nextVy,
                hp = (f.hp - wallDmg).coerceAtLeast(0f),
                hitFlashTimer = 0.12f
            )
            return onWallBounce(
                bounced,
                FloatingDamage(wallX, nextY + 0.42f, "WALL SLAM!", Color(0xFFF4A261), true, 0.7f, 0.7f),
                ShockwaveRing(wallX, nextY + 0.25f, 0.35f, Color(0xFFF4A261), 0.28f, 0.28f),
                spawnSparkBurst(wallX, nextY + 0.25f, Color(0xFFF4A261), 14)
            )
        }

        return f.copy(x = nextX, y = nextY, vx = nextVx, vy = nextVy)
    }

    private fun computeTutorialDummyInput(
        dummy: FighterRuntime,
        player: FighterRuntime,
        tutorialStep: Int,
        dt: Float
    ): Triple<InputState, Float, Float> {
        val dist = abs(player.x - dummy.x)
        val dirToPlayer = if (player.x >= dummy.x) 1f else -1f
        val cooldown = dummy.aiCooldown - dt
        if (cooldown > 0f) {
            val approach = if (tutorialStep == 3 && dist > 0.25f) dirToPlayer * 0.55f else 0f
            return Triple(InputState(moveX = approach), cooldown, 0f)
        }
        return when (tutorialStep) {
            3 -> {
                if (dist <= 0.28f) {
                    Triple(InputState(lightPressed = true), 1.65f, 0f)
                } else {
                    Triple(InputState(moveX = dirToPlayer * 0.7f), 0.35f, 0f)
                }
            }
            else -> {
                val move = when {
                    dist > 0.65f -> dirToPlayer * 0.5f
                    dist < 0.18f -> -dirToPlayer * 0.3f
                    else -> 0f
                }
                Triple(InputState(moveX = move), 0.30f, 0f)
            }
        }
    }

    private fun updateTutorialProgress(
        current: TutorialProgress,
        player: FighterRuntime,
        prevX: Float,
        input: InputState,
        landedHit: Boolean
    ): TutorialProgress {
        if (current.isComplete) return current
        val movedDist = current.moveDistanceAcc + abs(player.x - prevX)
        val didMove = current.didMove || movedDist >= 0.22f
        val didJump = current.didJump || !player.isGrounded || input.jumpPressed
        val didDash = current.didDash || player.action == FighterAction.DASH
        val isLight = player.action == FighterAction.LIGHT_ATTACK ||
            player.action == FighterAction.LIGHT_COMBO_2 ||
            player.action == FighterAction.LIGHT_COMBO_3 ||
            player.action == FighterAction.AIR_ATTACK
        val lightHits = current.lightHitsLanded + if (landedHit && isLight) 1 else 0
        val didHeavy = current.didHeavy || player.action == FighterAction.HEAVY_ATTACK
        val didGuardOrSkill = current.didGuardOrSkill ||
            player.action == FighterAction.BLOCK ||
            player.action == FighterAction.SIGNATURE
        val didFinisher = current.didFinisher || player.action == FighterAction.FINISHER

        val updated = current.copy(
            moveDistanceAcc = movedDist,
            didMove = didMove,
            didJump = didJump,
            didDash = didDash,
            lightHitsLanded = lightHits,
            didHeavy = didHeavy,
            didGuardOrSkill = didGuardOrSkill,
            didFinisher = didFinisher
        )

        val nextStep = when (updated.stepIndex) {
            0 -> if (updated.didMove && updated.didJump) 1 else 0
            1 -> if (updated.didDash) 2 else 1
            2 -> if (updated.lightHitsLanded >= 2 && updated.didHeavy) 3 else 2
            3 -> if (updated.didGuardOrSkill) 4 else 3
            4 -> if (updated.didFinisher) 5 else 4
            else -> updated.stepIndex
        }
        return updated.copy(stepIndex = nextStep)
    }

    private fun computeAiInput(
        ai: FighterRuntime,
        player: FighterRuntime,
        difficulty: Difficulty,
        dt: Float,
        botStyle: AdminBotStyle = AdminBotStyle.BALANCED,
        botTargeting: AdminBotTargeting = AdminBotTargeting.PLAYER
    ): Triple<InputState, Float, Float> {
        if (botTargeting == AdminBotTargeting.PASSIVE) {
            return Triple(InputState(), 0.2f, 0f)
        }
        val dist = abs(player.x - ai.x)
        val dirToPlayer = if (player.x >= ai.x) 1f else -1f
        val cooldown = ai.aiCooldown - dt
        val blockRem = (ai.aiBlockTimer - dt).coerceAtLeast(0f)
        if (cooldown > 0f) {
            val desiredGap = if (botStyle == AdminBotStyle.RANGED_ZONER) 0.56f else 0.34f
            val keepMoving = when {
                botStyle == AdminBotStyle.RANGED_ZONER && dist < 0.36f -> -dirToPlayer * 0.72f
                dist > desiredGap -> dirToPlayer * 0.75f
                else -> ai.aiIntentMove
            }
            return Triple(InputState(moveX = keepMoving, blockHeld = blockRem > 0f), cooldown, blockRem)
        }

        val reactMult = when (botStyle) {
            AdminBotStyle.AGGRESSIVE -> 0.72f
            AdminBotStyle.DEFENSIVE -> 1.15f
            else -> 1f
        }
        val aggro = when (botStyle) {
            AdminBotStyle.AGGRESSIVE -> (difficulty.aggression + 0.22f).coerceAtMost(1f)
            AdminBotStyle.DEFENSIVE -> difficulty.aggression * 0.65f
            else -> difficulty.aggression
        }
        val blockOdds = when (botStyle) {
            AdminBotStyle.DEFENSIVE -> (difficulty.blockChance + 0.35f).coerceAtMost(0.95f)
            AdminBotStyle.AGGRESSIVE -> difficulty.blockChance * 0.45f
            else -> difficulty.blockChance
        }
        val reactSec = (difficulty.reactionMs / 1000f) * reactMult * Random.nextFloat().coerceIn(0.75f, 1.35f)
        val roll = Random.nextFloat()

        if (player.isAttacking && dist < 0.38f && roll < blockOdds) {
            return Triple(InputState(blockHeld = true), reactSec, 0.32f)
        }
        if (ai.finisherMeter >= 100f && dist < 0.45f && roll < aggro) {
            return Triple(InputState(finisherPressed = true), reactSec + 0.2f, 0f)
        }
        if (ai.energy >= 35f && dist in 0.25f..0.78f && roll < aggro * 0.35f) {
            return Triple(InputState(signaturePressed = true), reactSec + 0.15f, 0f)
        }

        val isRanged = ai.config.weapon == WeaponType.PISTOLS ||
            ai.config.weapon == WeaponType.RAILGUN ||
            ai.config.weapon == WeaponType.KUNAI ||
            ai.config.weapon == WeaponType.ORB_STAFF ||
            ai.config.weapon == WeaponType.TURTLE_GUN ||
            ai.config.weapon == WeaponType.ROCKET_FISTS

        if ((isRanged || botStyle == AdminBotStyle.RANGED_ZONER) && dist > 0.38f && roll < aggro * 0.65f) {
            val strafe = if (botStyle == AdminBotStyle.RANGED_ZONER && dist < 0.50f) -dirToPlayer * 0.65f else 0f
            return Triple(InputState(moveX = strafe, lightPressed = true), reactSec, 0f)
        }

        if (dist <= 0.28f) {
            val inp = when {
                roll < aggro * 0.60f -> InputState(lightPressed = true)
                roll < aggro * 0.88f -> InputState(heavyPressed = true)
                roll < 0.94f -> InputState(dashPressed = true, moveX = -dirToPlayer)
                else -> InputState(jumpPressed = true, moveX = -dirToPlayer)
            }
            return Triple(inp, reactSec, 0f)
        }

        val jumpAttempt = roll > 0.93f
        return Triple(InputState(moveX = dirToPlayer, jumpPressed = jumpAttempt), reactSec * 0.65f, 0f)
    }

    private data class SpawnResult(
        val updatedAttacker: FighterRuntime,
        val projectiles: List<Projectile> = emptyList(),
        val arcs: List<SlashArc> = emptyList(),
        val particles: List<HitParticle> = emptyList(),
        val rings: List<ShockwaveRing> = emptyList()
    )

    private fun collectAttackSpawns(
        attacker: FighterRuntime,
        target: FighterRuntime,
        adminDamageMult: Float = 1f
    ): SpawnResult {
        if (!attacker.isAttacking || attacker.actionTimer > 0.045f) {
            return SpawnResult(attacker)
        }
        val projList = mutableListOf<Projectile>()
        val arcList = mutableListOf<SlashArc>()
        val partList = mutableListOf<HitParticle>()
        val ringList = mutableListOf<ShockwaveRing>()
        val f = attacker.facing
        val c = attacker.config
        val atkScale = c.attack * attacker.mutation.attackBonus * attacker.strengthMultiplier * adminDamageMult

        if (attacker.action == FighterAction.LIGHT_ATTACK ||
            attacker.action == FighterAction.LIGHT_COMBO_2 ||
            attacker.action == FighterAction.LIGHT_COMBO_3 ||
            attacker.action == FighterAction.AIR_ATTACK ||
            attacker.action == FighterAction.HEAVY_ATTACK
        ) {
            arcList.add(
                SlashArc(
                    x = attacker.x + f * 0.14f,
                    y = attacker.y + 0.28f,
                    facing = f,
                    radius = if (attacker.action == FighterAction.HEAVY_ATTACK || attacker.action == FighterAction.LIGHT_COMBO_3) 0.28f else 0.19f,
                    startAngle = if (f > 0) -70f else 110f,
                    sweepAngle = 140f,
                    color = c.glowColor,
                    life = 0.16f,
                    maxLife = 0.16f
                )
            )
        }

        if (c.weapon == WeaponType.TURTLE_GUN &&
            (attacker.action == FighterAction.LIGHT_ATTACK || attacker.action == FighterAction.LIGHT_COMBO_2 || attacker.action == FighterAction.HEAVY_ATTACK)
        ) {
            projList.add(
                Projectile(
                    id = nextProjectileId++,
                    ownerSlotId = attacker.slotId,
                    isPlayerTeam = attacker.isPlayer,
                    x = attacker.x + f * 0.14f,
                    y = attacker.y + 0.28f,
                    vx = f * (if (attacker.action == FighterAction.HEAVY_ATTACK) 1.55f else 1.32f),
                    vy = 0.24f,
                    radius = 0.055f,
                    damage = (if (attacker.action == FighterAction.HEAVY_ATTACK) 18f else 11f) * atkScale,
                    knockbackX = f * 0.42f,
                    knockbackY = 0.34f,
                    color = Color(0xFF22C55E),
                    life = 2.6f,
                    kind = ProjectileKind.TURTLE_SHELL,
                    bouncesRemaining = 2
                )
            )
        } else if (c.weapon == WeaponType.ROCKET_FISTS &&
            (attacker.action == FighterAction.LIGHT_COMBO_3 || attacker.action == FighterAction.HEAVY_ATTACK)
        ) {
            projList.add(
                Projectile(
                    id = nextProjectileId++,
                    ownerSlotId = attacker.slotId,
                    isPlayerTeam = attacker.isPlayer,
                    x = attacker.x + f * 0.16f,
                    y = attacker.y + 0.28f,
                    vx = f * 2.15f,
                    vy = 0f,
                    radius = 0.064f,
                    damage = 19f * atkScale,
                    knockbackX = f * 0.65f,
                    knockbackY = 0.48f,
                    color = Color(0xFFFF6D00),
                    life = 1.1f,
                    kind = ProjectileKind.ROCKET_FIST
                )
            )
        } else {
            val firesLightProjectile = (attacker.action == FighterAction.LIGHT_ATTACK) && (
                c.weapon == WeaponType.PISTOLS || c.weapon == WeaponType.RAILGUN ||
                    c.weapon == WeaponType.KUNAI || c.weapon == WeaponType.ORB_STAFF
                )
            if (firesLightProjectile) {
                projList.add(
                    Projectile(
                        id = nextProjectileId++,
                        ownerSlotId = attacker.slotId,
                        isPlayerTeam = attacker.isPlayer,
                        x = attacker.x + f * 0.12f,
                        y = attacker.y + 0.27f,
                        vx = f * (if (c.weapon == WeaponType.RAILGUN) 2.25f else 1.60f),
                        vy = 0f,
                        radius = if (c.weapon == WeaponType.ORB_STAFF) 0.055f else 0.035f,
                        damage = 9f * atkScale,
                        knockbackX = f * 0.22f,
                        knockbackY = 0.18f,
                        color = c.glowColor
                    )
                )
            }
        }

        if (attacker.action == FighterAction.SIGNATURE) {
            ringList.add(ShockwaveRing(attacker.x, attacker.y + 0.22f, 0.36f, c.glowColor, 0.26f, 0.26f))
            when (c.signatureType) {
                SignatureType.PROJECTILE_VOLLEY -> {
                    for (i in -1..1) {
                        projList.add(
                            Projectile(
                                id = nextProjectileId++,
                                ownerSlotId = attacker.slotId,
                                isPlayerTeam = attacker.isPlayer,
                                x = attacker.x + f * 0.12f,
                                y = attacker.y + 0.28f + i * 0.05f,
                                vx = f * 1.70f,
                                vy = i * 0.22f,
                                radius = 0.042f,
                                damage = 11f * atkScale,
                                knockbackX = f * 0.28f,
                                knockbackY = 0.22f,
                                color = c.glowColor
                            )
                        )
                    }
                }
                SignatureType.ELEMENTAL_BEAM -> {
                    projList.add(
                        Projectile(
                            id = nextProjectileId++,
                            ownerSlotId = attacker.slotId,
                            isPlayerTeam = attacker.isPlayer,
                            x = attacker.x + f * 0.16f,
                            y = attacker.y + 0.28f,
                            vx = f * 2.55f,
                            vy = 0f,
                            radius = 0.085f,
                            damage = 22f * atkScale,
                            knockbackX = f * 0.45f,
                            knockbackY = 0.35f,
                            color = c.glowColor,
                            life = 0.45f,
                            isBeam = true
                        )
                    )
                }
                SignatureType.GRAVITY_WELL -> {
                    ringList.add(ShockwaveRing(target.x, target.y + 0.28f, 0.48f, Color(0xFFEC4899), 0.34f, 0.34f))
                    ringList.add(ShockwaveRing(target.x, target.y + 0.28f, 0.28f, Color(0xFFC084FC), 0.28f, 0.28f))
                    partList.addAll(spawnSparkBurst(target.x, target.y + 0.30f, Color(0xFFEC4899), 18))
                }
                else -> {
                    arcList.add(
                        SlashArc(
                            x = attacker.x + f * 0.18f,
                            y = attacker.y + 0.28f,
                            facing = f,
                            radius = 0.34f,
                            startAngle = if (f > 0) -90f else 90f,
                            sweepAngle = 180f,
                            color = c.glowColor,
                            life = 0.26f,
                            maxLife = 0.26f
                        )
                    )
                }
            }
            partList.addAll(spawnSparkBurst(attacker.x + f * 0.14f, attacker.y + 0.25f, c.glowColor, 14))
        }

        if (attacker.action == FighterAction.FINISHER) {
            val burstX = if (c.finisherStyle == FinisherStyle.ORBITAL_BARRAGE ||
                c.finisherStyle == FinisherStyle.HYPER_BEAM ||
                c.finisherStyle == FinisherStyle.GRAVITY_CRUSH
            ) {
                target.x
            } else {
                attacker.x + f * 0.22f
            }
            ringList.add(ShockwaveRing(burstX, target.y + 0.28f, 0.72f, c.accentColor, 0.40f, 0.40f))
            if (c.finisherStyle == FinisherStyle.GRAVITY_CRUSH) {
                ringList.add(ShockwaveRing(burstX, target.y + 0.42f, 0.90f, Color(0xFFEC4899), 0.46f, 0.46f))
            }
            arcList.add(
                SlashArc(
                    x = burstX,
                    y = target.y + 0.28f,
                    facing = f,
                    radius = 0.48f,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    color = c.accentColor,
                    life = 0.36f,
                    maxLife = 0.36f
                )
            )
            partList.addAll(spawnSparkBurst(burstX, target.y + 0.28f, c.glowColor, 28))
        }

        return SpawnResult(attacker, projList, arcList, partList, ringList)
    }

    private fun isActiveHitWindow(f: FighterRuntime): Boolean = f.actionProgress in 0.18f..0.80f

    private fun checkMeleeHit(attacker: FighterRuntime, defender: FighterRuntime): Boolean {
        val reach = when (attacker.action) {
            FighterAction.LIGHT_ATTACK, FighterAction.LIGHT_COMBO_2 -> 0.28f
            FighterAction.LIGHT_COMBO_3, FighterAction.AIR_ATTACK -> 0.33f
            FighterAction.HEAVY_ATTACK -> 0.36f
            FighterAction.UPPERCUT -> 0.29f
            FighterAction.SIGNATURE -> if (attacker.config.signatureType == SignatureType.GRAVITY_WELL) 0.56f else 0.44f
            FighterAction.FINISHER -> 0.65f
            else -> 0.24f
        }
        val dx = (defender.x - attacker.x) * attacker.facing
        val dy = abs(defender.y - attacker.y)
        return dx in -0.07f..reach && dy < 0.38f
    }

    private data class HitOutcome(
        val attacker: FighterRuntime,
        val defender: FighterRuntime,
        val particles: List<HitParticle>,
        val rings: List<ShockwaveRing>,
        val damages: List<FloatingDamage>,
        val hitStop: Float,
        val shake: Float,
        val sfx: SfxType
    )

    private fun applyMeleeHit(
        attacker: FighterRuntime,
        defender: FighterRuntime,
        trainingInfinite: Boolean,
        adminDamageMult: Float = 1f
    ): HitOutcome {
        val isParry = defender.action == FighterAction.BLOCK &&
            defender.parryWindowTimer > 0f &&
            attacker.action != FighterAction.FINISHER

        if (isParry) {
            val parriedAttacker = attacker.copy(
                action = FighterAction.HITSTUN,
                actionTimer = 0f,
                actionDuration = 0.32f,
                vx = -attacker.facing * 0.35f
            )
            val parriedDefender = defender.copy(
                energy = (defender.energy + 25f).coerceAtMost(100f),
                finisherMeter = (defender.finisherMeter + 18f).coerceAtMost(100f),
                hitFlashTimer = 0.10f
            )
            return HitOutcome(
                attacker = parriedAttacker,
                defender = parriedDefender,
                particles = spawnSparkBurst(defender.x, defender.y + 0.26f, Color(0xFFF4A261), 16),
                rings = listOf(ShockwaveRing(defender.x, defender.y + 0.26f, 0.38f, Color(0xFFF4A261), 0.26f, 0.26f)),
                damages = listOf(FloatingDamage(defender.x, defender.y + 0.46f, "PARRY!", Color(0xFFF4A261), true, 0.7f, 0.7f)),
                hitStop = 0.09f,
                shake = 7f,
                sfx = SfxType.PARRY
            )
        }

        val atkMultiplier = attacker.config.attack * attacker.mutation.attackBonus * attacker.strengthMultiplier * adminDamageMult
        val baseDamage = when (attacker.action) {
            FighterAction.LIGHT_ATTACK -> 7.5f
            FighterAction.LIGHT_COMBO_2 -> 9.5f
            FighterAction.LIGHT_COMBO_3 -> 14.5f
            FighterAction.AIR_ATTACK -> 12f
            FighterAction.HEAVY_ATTACK -> 17f
            FighterAction.UPPERCUT -> 15f
            FighterAction.SIGNATURE -> 24f
            FighterAction.FINISHER -> 46f
            else -> 6f
        } * atkMultiplier

        val blocked = defender.action == FighterAction.BLOCK && attacker.action != FighterAction.FINISHER
        val finalDmg = if (blocked) (baseDamage * 0.20f) else baseDamage
        val nextHp = if (trainingInfinite) defender.maxHp else (defender.hp - finalDmg).coerceAtLeast(0f)

        val kbX = attacker.facing * when (attacker.action) {
            FighterAction.LIGHT_COMBO_3, FighterAction.HEAVY_ATTACK, FighterAction.SIGNATURE -> 0.72f
            FighterAction.FINISHER -> 1.05f
            else -> 0.22f
        } / defender.config.weight
        val kbY = when (attacker.action) {
            FighterAction.LIGHT_COMBO_3, FighterAction.UPPERCUT -> 0.85f
            FighterAction.HEAVY_ATTACK -> 0.42f
            FighterAction.FINISHER -> 0.92f
            else -> 0.14f
        } / defender.config.weight

        val nextDefenderAction = when {
            nextHp <= 0f -> FighterAction.KNOCKDOWN
            blocked -> FighterAction.BLOCK
            else -> FighterAction.HITSTUN
        }

        val updatedDefender = defender.copy(
            hp = nextHp,
            vx = if (blocked) kbX * 0.35f else kbX,
            vy = if (blocked) 0f else maxOf(defender.vy, kbY),
            action = nextDefenderAction,
            actionTimer = if (blocked) defender.actionTimer else 0f,
            actionDuration = if (nextHp <= 0f) 1.2f else 0.28f,
            hitFlashTimer = 0.10f,
            finisherMeter = (defender.finisherMeter + finalDmg * 0.72f).coerceAtMost(100f)
        )

        val updatedAttacker = attacker.copy(
            comboCount = attacker.comboCount + 1,
            comboResetTimer = 1.8f,
            energy = (attacker.energy + 12f).coerceAtMost(100f),
            finisherMeter = (attacker.finisherMeter + finalDmg * 0.95f).coerceAtMost(100f)
        )

        val isHeavy = attacker.action == FighterAction.HEAVY_ATTACK ||
            attacker.action == FighterAction.LIGHT_COMBO_3 ||
            attacker.action == FighterAction.SIGNATURE ||
            attacker.action == FighterAction.FINISHER

        val sparkColor = if (blocked) Color(0xFF2EC4B6) else attacker.config.glowColor
        val particles = spawnSparkBurst(
            x = defender.x,
            y = defender.y + 0.25f,
            color = sparkColor,
            count = if (attacker.action == FighterAction.FINISHER) 30 else if (isHeavy) 16 else 10
        )
        val rings = if (!blocked && isHeavy) {
            listOf(
                ShockwaveRing(
                    x = defender.x,
                    y = defender.y + 0.25f,
                    maxRadius = if (attacker.action == FighterAction.FINISHER) 0.58f else 0.30f,
                    color = sparkColor,
                    life = 0.25f,
                    maxLife = 0.25f
                )
            )
        } else emptyList()

        val dmgLabel = if (blocked) "GUARD ${finalDmg.toInt()}" else "${finalDmg.toInt()}"
        val damages = listOf(
            FloatingDamage(
                x = defender.x + (Random.nextFloat() - 0.5f) * 0.08f,
                y = defender.y + 0.44f,
                text = dmgLabel,
                color = if (blocked) Color(0xFF7DD3FC) else if (attacker.action == FighterAction.FINISHER) Color(0xFFF4A261) else Color.White,
                isCrit = isHeavy,
                life = 0.65f,
                maxLife = 0.65f
            )
        )
        val hitStop = when (attacker.action) {
            FighterAction.FINISHER -> 0.16f
            FighterAction.SIGNATURE, FighterAction.HEAVY_ATTACK, FighterAction.LIGHT_COMBO_3 -> 0.065f
            else -> 0.028f
        }
        val shake = when (attacker.action) {
            FighterAction.FINISHER -> 16f
            FighterAction.SIGNATURE, FighterAction.HEAVY_ATTACK, FighterAction.LIGHT_COMBO_3 -> 8.5f
            else -> 3f
        }
        val sfx = if (isHeavy) SfxType.HIT_HEAVY else SfxType.HIT_LIGHT

        return HitOutcome(updatedAttacker, updatedDefender, particles, rings, damages, hitStop, shake, sfx)
    }

    private fun applyProjectileHit(
        proj: Projectile,
        attacker: FighterRuntime,
        defender: FighterRuntime,
        trainingInfinite: Boolean
    ): HitOutcome {
        val blocked = defender.action == FighterAction.BLOCK
        val dmg = if (blocked) proj.damage * 0.25f else proj.damage
        val nextHp = if (trainingInfinite) defender.maxHp else (defender.hp - dmg).coerceAtLeast(0f)

        val updatedDefender = defender.copy(
            hp = nextHp,
            vx = if (blocked) proj.knockbackX * 0.3f else proj.knockbackX,
            vy = if (blocked) 0f else proj.knockbackY,
            action = if (nextHp <= 0f) FighterAction.KNOCKDOWN else if (blocked) FighterAction.BLOCK else FighterAction.HITSTUN,
            actionTimer = 0f,
            actionDuration = 0.22f,
            hitFlashTimer = 0.09f
        )
        val updatedAttacker = attacker.copy(
            comboCount = attacker.comboCount + 1,
            comboResetTimer = 1.8f,
            finisherMeter = (attacker.finisherMeter + dmg * 0.85f).coerceAtMost(100f)
        )
        val particles = spawnSparkBurst(defender.x, defender.y + 0.26f, proj.color, if (proj.kind == ProjectileKind.ROCKET_FIST) 20 else 10)
        val rings = if (proj.isBeam || proj.kind == ProjectileKind.ROCKET_FIST) {
            listOf(ShockwaveRing(defender.x, defender.y + 0.26f, if (proj.kind == ProjectileKind.ROCKET_FIST) 0.48f else 0.35f, proj.color, 0.26f, 0.26f))
        } else emptyList()
        val damages = listOf(
            FloatingDamage(
                x = defender.x,
                y = defender.y + 0.42f,
                text = if (blocked) "GUARD ${dmg.toInt()}" else if (proj.kind == ProjectileKind.TURTLE_SHELL) "SHELL ${dmg.toInt()}" else "${dmg.toInt()}",
                color = if (blocked) Color(0xFF7DD3FC) else proj.color,
                isCrit = proj.isBeam || proj.kind == ProjectileKind.ROCKET_FIST,
                life = 0.55f,
                maxLife = 0.55f
            )
        )
        return HitOutcome(
            updatedAttacker,
            updatedDefender,
            particles,
            rings,
            damages,
            0.04f,
            5f,
            if (proj.isBeam || proj.kind == ProjectileKind.ROCKET_FIST) SfxType.HIT_HEAVY else SfxType.HIT_LIGHT
        )
    }

    private fun spawnSparkBurst(x: Float, y: Float, color: Color, count: Int): List<HitParticle> {
        return List(count) {
            val angle = Random.nextFloat() * 2f * PI.toFloat()
            val speed = 0.45f + Random.nextFloat() * 1.25f
            val life = 0.22f + Random.nextFloat() * 0.26f
            HitParticle(
                x = x,
                y = y,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed,
                size = 2.8f + Random.nextFloat() * 4.5f,
                color = color,
                life = life,
                maxLife = life
            )
        }
    }

    private fun updateParticles(particles: List<HitParticle>, dt: Float): List<HitParticle> {
        return particles.mapNotNull { p ->
            val nl = p.life - dt
            if (nl <= 0f) null
            else p.copy(
                x = p.x + p.vx * dt,
                y = p.y + p.vy * dt,
                vy = p.vy - 1.4f * dt,
                life = nl
            )
        }
    }
}

package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ArenaStage
import com.example.data.GameMode
import com.example.data.MutationItem
import com.example.game.CombatSnapshot
import com.example.game.FighterRuntime
import com.example.game.InputState
import com.example.game.ProjectileKind
import com.example.game.TutorialProgress
import com.example.game.drawAfterimageGhost
import com.example.game.drawStickman
import com.example.game.movementProfile
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CrimsonBlaze
import com.example.ui.theme.CrispBone
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SolarGold
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun BattleScreen(
    snapshot: CombatSnapshot,
    arenaStage: ArenaStage,
    isPaused: Boolean,
    sfxEnabled: Boolean,
    onStepCombat: (InputState, Float) -> Unit,
    onTogglePause: () -> Unit,
    onToggleHitboxes: () -> Unit,
    onToggleHighGraphics: () -> Unit,
    onToggleSfx: () -> Unit,
    onRestartMatch: () -> Unit,
    onAdvanceArcade: () -> Unit,
    onAdvanceTutorialStep: () -> Unit = {},
    onExitBattle: () -> Unit,
    adminMenuUnlocked: Boolean = false,
    onOpenAdminMenu: () -> Unit = {}
) {
    BackHandler {
        if (!snapshot.matchEnded) onTogglePause() else onExitBattle()
    }

    var joyX by remember { mutableFloatStateOf(0f) }
    var joyY by remember { mutableFloatStateOf(0f) }
    var blockHeld by remember { mutableStateOf(false) }
    var jumpQueued by remember { mutableStateOf(false) }
    var dashQueued by remember { mutableStateOf(false) }
    var lightQueued by remember { mutableStateOf(false) }
    var heavyQueued by remember { mutableStateOf(false) }
    var sigQueued by remember { mutableStateOf(false) }
    var finQueued by remember { mutableStateOf(false) }
    var healQueued by remember { mutableStateOf(false) }

    val pausedState by rememberUpdatedState(isPaused)

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos == 0L) lastNanos = frameNanos
                val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.04f)
                lastNanos = frameNanos
                if (!pausedState) {
                    val input = InputState(
                        moveX = joyX,
                        moveY = joyY,
                        jumpPressed = jumpQueued,
                        dashPressed = dashQueued,
                        blockHeld = blockHeld,
                        lightPressed = lightQueued,
                        heavyPressed = heavyQueued,
                        signaturePressed = sigQueued,
                        finisherPressed = finQueued,
                        healPressed = healQueued
                    )
                    jumpQueued = false
                    dashQueued = false
                    lightQueued = false
                    heavyQueued = false
                    sigQueued = false
                    finQueued = false
                    healQueued = false
                    onStepCombat(input, dt)
                }
            }
        }
    }

    // 3D Ultimate / KO Cutscene camera zoom & perspective tilt
    val cutsceneActive = snapshot.cutsceneMode && snapshot.dramaticTimer > 0f
    val camScale = if (cutsceneActive) 1.07f else 1.0f
    val camTiltX = if (cutsceneActive) 4.5f else 0f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = camScale
                    scaleY = camScale
                    rotationX = camTiltX
                    cameraDistance = 14f * density
                }
        ) {
            // Base Stage Backdrop + Atmospheric Tint for all 6 Maps
            val bgRes = when (arenaStage) {
                ArenaStage.CYBER_DOJO, ArenaStage.BLOSSOM_BRIDGE, ArenaStage.VOLCANIC_FORGE, ArenaStage.FOREST_ROYALE ->
                    R.drawable.img_arena_dojo_1796339306354
                ArenaStage.NEXUS_COLOSSEUM, ArenaStage.GRAVITY_RIFT, ArenaStage.OBSIDIAN_TEMPLE ->
                    R.drawable.img_arena_nexus_1796339306419
            }
            Image(
                painter = painterResource(id = bgRes),
                contentDescription = arenaStage.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            val overlayBrush = when (arenaStage) {
                ArenaStage.GRAVITY_RIFT -> Brush.verticalGradient(
                    listOf(Color(0xFF280B3B).copy(alpha = 0.78f), Color(0xFF14071E).copy(alpha = 0.65f))
                )
                ArenaStage.OBSIDIAN_TEMPLE -> Brush.verticalGradient(
                    listOf(Color(0xFF0A0A14).copy(alpha = 0.85f), Color(0xFF1A0F2E).copy(alpha = 0.70f))
                )
                ArenaStage.BLOSSOM_BRIDGE -> Brush.verticalGradient(
                    listOf(Color(0xFF2B122A).copy(alpha = 0.62f), Color(0xFF150C1C).copy(alpha = 0.72f))
                )
                ArenaStage.VOLCANIC_FORGE -> Brush.verticalGradient(
                    listOf(Color(0xFF2A0C08).copy(alpha = 0.74f), Color(0xFF140705).copy(alpha = 0.72f))
                )
                ArenaStage.FOREST_ROYALE -> Brush.verticalGradient(
                    listOf(Color(0xFF0A2416).copy(alpha = 0.74f), Color(0xFF05130B).copy(alpha = 0.78f))
                )
                else -> Brush.verticalGradient(
                    listOf(ObsidianBg.copy(alpha = 0.34f), ObsidianBg.copy(alpha = 0.44f))
                )
            }
            Box(modifier = Modifier.fillMaxSize().background(overlayBrush))

            // 2D/3D-Perspective Combat Canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val shakeX = if (snapshot.screenShake > 0f) sin(snapshot.elapsedTime * 75f) * snapshot.screenShake else 0f
                val shakeY = if (snapshot.screenShake > 0f) cos(snapshot.elapsedTime * 68f) * snapshot.screenShake * 0.6f else 0f

                val groundY = h * 0.78f
                val unitHeight = (h * 0.42f).coerceIn(115f, 230f)
                fun worldToScreenX(wx: Float): Float = w * 0.5f + wx * (w * 0.44f) + shakeX
                fun worldToScreenY(wy: Float): Float = groundY - wy * unitHeight * 1.12f + shakeY

                drawMapLandmarks(arenaStage, snapshot.elapsedTime, groundY, snapshot.highGraphics)

                // Ambient particles per map
                val moteCount = if (snapshot.highGraphics) 22 else 10
                val emberColor = Color(arenaStage.accentHex)
                for (i in 0 until moteCount) {
                    val seed = i * 1.73f
                    val ex = ((snapshot.elapsedTime * (0.04f + (i % 4) * 0.015f) + seed * 0.19f) % 1f) * w
                    val dirY = if (arenaStage == ArenaStage.BLOSSOM_BRIDGE) {
                        ((snapshot.elapsedTime * 0.07f + seed * 0.27f) % 1f) * groundY
                    } else {
                        ((1f - ((snapshot.elapsedTime * 0.06f + seed * 0.31f) % 1f)) * groundY)
                    }
                    drawCircle(
                        emberColor.copy(alpha = if (snapshot.highGraphics) 0.38f else 0.22f),
                        radius = (if (arenaStage == ArenaStage.BLOSSOM_BRIDGE) 2.8f else 1.9f).dp.toPx(),
                        center = Offset(ex, dirY)
                    )
                }

                // 3D Ultimate / KO Cutscene Spotlight & Anime Speedlines
                if (snapshot.dramaticTimer > 0f) {
                    val intensity = (snapshot.dramaticTimer / 1.0f).coerceIn(0f, 0.78f)
                    drawRect(Color.Black.copy(alpha = intensity * 0.65f))
                    val cx = w * 0.5f
                    val cy = h * 0.46f
                    val rays = if (snapshot.highGraphics) 34 else 20
                    for (i in 0 until rays) {
                        val angle = i * (2f * PI.toFloat() / rays) + snapshot.elapsedTime * 4.5f
                        val innerR = w * 0.18f
                        val outerR = w * 0.68f
                        drawLine(
                            color = Color.White.copy(alpha = intensity * 0.30f),
                            start = Offset(cx + cos(angle) * innerR, cy + sin(angle) * innerR),
                            end = Offset(cx + cos(angle) * outerR, cy + sin(angle) * outerR),
                            strokeWidth = 2.2.dp.toPx()
                        )
                    }
                }

                // Grounded 3D Perspective Stage Deck
                val floorTop = when (arenaStage) {
                    ArenaStage.GRAVITY_RIFT -> Color(0xFF231134)
                    ArenaStage.OBSIDIAN_TEMPLE -> Color(0xFF14111F)
                    ArenaStage.BLOSSOM_BRIDGE -> Color(0xFF2B1B27)
                    ArenaStage.VOLCANIC_FORGE -> Color(0xFF26120D)
                    else -> Color(0xFF1A1D24)
                }
                drawRect(
                    brush = Brush.verticalGradient(listOf(floorTop, Color(0xFF0A0B0F))),
                    topLeft = Offset(0f, groundY + shakeY),
                    size = Size(w, h - groundY + 40f)
                )
                drawLine(
                    color = emberColor.copy(alpha = 0.55f),
                    start = Offset(0f, groundY + shakeY),
                    end = Offset(w, groundY + shakeY),
                    strokeWidth = 2.2.dp.toPx()
                )
                for (i in -5..5) {
                    val topX = w * 0.5f + i * (w * 0.10f) + shakeX
                    val botX = w * 0.5f + i * (w * 0.16f) + shakeX
                    drawLine(
                        color = emberColor.copy(alpha = if (snapshot.highGraphics) 0.14f else 0.06f),
                        start = Offset(topX, groundY + shakeY),
                        end = Offset(botX, h),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // Afterimages
                snapshot.afterimages.forEach { ghost ->
                    val a = (ghost.life / ghost.maxLife).coerceIn(0f, 1f) * 0.36f
                    drawAfterimageGhost(
                        runtime = ghost.snapshot,
                        centerX = worldToScreenX(ghost.snapshot.x),
                        groundY = groundY + shakeY,
                        unitHeight = unitHeight,
                        elapsedTime = snapshot.elapsedTime,
                        color = ghost.color,
                        alpha = a
                    )
                }

                // Opponents
                snapshot.opponents.forEach { opp ->
                    drawStickman(
                        runtime = opp,
                        centerX = worldToScreenX(opp.x),
                        groundY = groundY + shakeY,
                        unitHeight = unitHeight,
                        elapsedTime = snapshot.elapsedTime,
                        showHitboxes = snapshot.showHitboxes,
                        highGraphics = snapshot.highGraphics
                    )
                }

                // Spawned Allies
                snapshot.spawnedAllies.forEach { ally ->
                    drawStickman(
                        runtime = ally,
                        centerX = worldToScreenX(ally.x),
                        groundY = groundY + shakeY,
                        unitHeight = unitHeight,
                        elapsedTime = snapshot.elapsedTime,
                        showHitboxes = snapshot.showHitboxes,
                        highGraphics = snapshot.highGraphics
                    )
                }

                // Player
                drawStickman(
                    runtime = snapshot.player,
                    centerX = worldToScreenX(snapshot.player.x),
                    groundY = groundY + shakeY,
                    unitHeight = unitHeight,
                    elapsedTime = snapshot.elapsedTime,
                    showHitboxes = snapshot.showHitboxes,
                    highGraphics = snapshot.highGraphics
                )

                // Shockwaves
                snapshot.shockwaves.forEach { ring ->
                    val prog = 1f - (ring.life / ring.maxLife).coerceIn(0f, 1f)
                    val alpha = (1f - prog).coerceIn(0f, 1f)
                    val r = ring.maxRadius * unitHeight * (0.25f + 0.75f * prog)
                    drawCircle(
                        color = ring.color.copy(alpha = alpha * 0.8f),
                        radius = r,
                        center = Offset(worldToScreenX(ring.x), worldToScreenY(ring.y)),
                        style = Stroke(width = (4.dp.toPx() * alpha).coerceAtLeast(1f))
                    )
                }

                // Weapon Slash Smears
                snapshot.slashArcs.forEach { arc ->
                    val alpha = (arc.life / arc.maxLife).coerceIn(0f, 1f)
                    val cx = worldToScreenX(arc.x)
                    val cy = worldToScreenY(arc.y)
                    val r = arc.radius * unitHeight * 1.05f
                    drawArc(
                        color = Color.White.copy(alpha = alpha * 0.85f),
                        startAngle = arc.startAngle,
                        sweepAngle = arc.sweepAngle,
                        useCenter = false,
                        topLeft = Offset(cx - r, cy - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(width = 3.5.dp.toPx() * alpha, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = arc.color.copy(alpha = alpha * 0.70f),
                        startAngle = arc.startAngle + 8f,
                        sweepAngle = arc.sweepAngle * 0.8f,
                        useCenter = false,
                        topLeft = Offset(cx - r * 0.92f, cy - r * 0.92f),
                        size = Size(r * 1.84f, r * 1.84f),
                        style = Stroke(width = 5.5.dp.toPx() * alpha, cap = StrokeCap.Round)
                    )
                }

                // Projectiles
                snapshot.projectiles.forEach { proj ->
                    val px = worldToScreenX(proj.x)
                    val py = worldToScreenY(proj.y)
                    val r = proj.radius * unitHeight
                    when {
                        proj.kind == ProjectileKind.TURTLE_SHELL -> {
                            drawOval(
                                color = Color(0xFF16A34A),
                                topLeft = Offset(px - r * 1.5f, py - r * 1.1f),
                                size = Size(r * 3.0f, r * 2.2f)
                            )
                            drawOval(
                                color = Color(0xFFFACC15),
                                topLeft = Offset(px - r * 1.5f, py - r * 1.1f),
                                size = Size(r * 3.0f, r * 2.2f),
                                style = Stroke(width = 2.2.dp.toPx())
                            )
                            drawCircle(color = Color(0xFF14532D), radius = r * 0.55f, center = Offset(px, py))
                        }
                        proj.kind == ProjectileKind.ROCKET_FIST -> {
                            val dir = if (proj.vx >= 0f) 1f else -1f
                            drawLine(
                                color = Color(0xFF00F0FF).copy(alpha = 0.85f),
                                start = Offset(px - dir * r * 2.4f, py),
                                end = Offset(px, py),
                                strokeWidth = r * 0.9f,
                                cap = StrokeCap.Round
                            )
                            drawCircle(color = Color(0xFFFF4500), radius = r * 1.35f, center = Offset(px, py))
                            drawCircle(color = Color(0xFFFACC15), radius = r * 0.72f, center = Offset(px, py))
                        }
                        proj.isBeam -> {
                            drawLine(
                                color = proj.color.copy(alpha = 0.85f),
                                start = Offset(px - unitHeight * 0.55f, py),
                                end = Offset(px + unitHeight * 0.55f, py),
                                strokeWidth = r * 1.4f,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = Color.White,
                                start = Offset(px - unitHeight * 0.55f, py),
                                end = Offset(px + unitHeight * 0.55f, py),
                                strokeWidth = r * 0.5f,
                                cap = StrokeCap.Round
                            )
                        }
                        else -> {
                            drawCircle(color = proj.color, radius = r * 1.25f, center = Offset(px, py))
                            drawCircle(color = Color.White, radius = r * 0.65f, center = Offset(px, py))
                        }
                    }
                }

                // Sparks
                snapshot.particles.forEach { pt ->
                    val alpha = (pt.life / pt.maxLife).coerceIn(0f, 1f)
                    drawCircle(
                        color = pt.color.copy(alpha = alpha),
                        radius = pt.size,
                        center = Offset(worldToScreenX(pt.x), worldToScreenY(pt.y))
                    )
                }
            }
        }

        // Floating Damage & Callouts
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val wDp = maxWidth
            val hDp = maxHeight
            snapshot.floatingDamages.forEach { dmg ->
                val alpha = (dmg.life / dmg.maxLife).coerceIn(0f, 1f)
                val xDp = wDp * (0.5f + dmg.x * 0.44f) - 22.dp
                val yDp = hDp * (0.76f - dmg.y * 0.42f)
                Text(
                    text = dmg.text,
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = if (dmg.isCrit) 18.sp else 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = dmg.color.copy(alpha = alpha),
                    modifier = Modifier.padding(start = xDp.coerceAtLeast(0.dp), top = yDp.coerceAtLeast(0.dp))
                )
            }
        }

        // HUD + Controls
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FighterHudBar(
                        fighter = snapshot.player,
                        alignRight = false,
                        roundWins = snapshot.playerRoundWins,
                        showRounds = snapshot.mode == GameMode.DUEL_1V1 || snapshot.mode == GameMode.ONLINE_DUEL,
                        modifier = Modifier.weight(1f)
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = ObsidianBg.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, OutlineSubtle)
                        ) {
                            Text(
                                text = if (snapshot.mode == GameMode.TRAINING_DOJO || snapshot.mode == GameMode.TUTORIAL) {
                                    "INF"
                                } else {
                                    snapshot.roundTimeSec.toInt().toString()
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = CrispBone,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                        IconButton(
                            onClick = onTogglePause,
                            modifier = Modifier
                                .size(34.dp)
                                .background(ObsidianBg.copy(alpha = 0.75f), RoundedCornerShape(4.dp))
                                .testTag("pause_button")
                        ) {
                            Icon(Icons.Filled.Pause, contentDescription = "Pause", tint = CrispBone, modifier = Modifier.size(18.dp))
                        }
                        if (adminMenuUnlocked) {
                            val onlineLocked = snapshot.mode == GameMode.ONLINE_DUEL
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = if (onlineLocked) CrimsonBlaze.copy(alpha = 0.25f) else SolarGold.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, if (onlineLocked) CrimsonBlaze else SolarGold),
                                modifier = Modifier
                                    .height(34.dp)
                                    .clickable(onClick = onOpenAdminMenu)
                                    .testTag("battle_admin_button")
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
                                    Text(
                                        text = if (onlineLocked) "ADM LOCK" else "ADMIN",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (onlineLocked) CrimsonBlaze else SolarGold,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        snapshot.opponents.forEach { opp ->
                            FighterHudBar(
                                fighter = opp,
                                alignRight = true,
                                roundWins = snapshot.cpuRoundWins,
                                showRounds = snapshot.mode == GameMode.DUEL_1V1 || snapshot.mode == GameMode.ONLINE_DUEL
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 3.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (snapshot.player.comboCount >= 2) {
                        Text(
                            text = "${snapshot.player.comboCount} HIT COMBO!",
                            style = MaterialTheme.typography.titleMedium,
                            color = SolarGold,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        val buffTag = buildString {
                            if (snapshot.player.mutation != MutationItem.NONE) append(snapshot.player.mutation.displayName)
                            if (snapshot.player.strengthMultiplier > 1.05f) {
                                if (isNotEmpty()) append(" • ")
                                append("2X ATK")
                            }
                            if (snapshot.mode != GameMode.ONLINE_DUEL) {
                                val mods = snapshot.adminMods
                                if (mods.flyEnabled) { if (isNotEmpty()) append(" • "); append("FLY") }
                                if (mods.infiniteAmmo) { if (isNotEmpty()) append(" • "); append("∞ AMMO") }
                                if (mods.noRecoil) { if (isNotEmpty()) append(" • "); append("NO RECOIL") }
                                if (mods.godMode) { if (isNotEmpty()) append(" • "); append("GOD") }
                                if (mods.damageMultiplier != 1f) { if (isNotEmpty()) append(" • "); append("${mods.damageMultiplier}x DMG") }
                            }
                        }
                        Text(
                            text = buffTag,
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan,
                            fontSize = 10.sp
                        )
                    }
                    Text(
                        text = arenaStage.displayName.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate,
                        fontSize = 9.sp
                    )
                }
            }

            // Center Stage Banner / Dialogue Callout / Tutorial Guide
            Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val activeBanner = snapshot.finisherOverlayText ?: snapshot.bannerText
                val tutorial = snapshot.tutorial
                if (activeBanner != null && !snapshot.matchEnded) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = ObsidianBg.copy(alpha = 0.90f),
                            border = BorderStroke(1.5.dp, if (snapshot.finisherOverlayText != null) SolarGold else CrispBone)
                        ) {
                            Text(
                                text = activeBanner,
                                style = MaterialTheme.typography.displayMedium,
                                color = if (snapshot.finisherOverlayText != null) SolarGold else CrispBone,
                                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                            )
                        }
                        if (snapshot.dialogueCallout != null && snapshot.dialogueTimer > 0f) {
                            DialogueToast(snapshot.dialogueCallout)
                        }
                    }
                } else if (snapshot.dialogueCallout != null && snapshot.dialogueTimer > 0f && !snapshot.matchEnded) {
                    Box(modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp)) {
                        DialogueToast(snapshot.dialogueCallout)
                    }
                } else if (tutorial != null && !snapshot.matchEnded) {
                    TutorialGuideCard(
                        tutorial = tutorial,
                        weaponName = snapshot.player.config.weapon.name.replace('_', ' '),
                        movementStyleName = snapshot.player.config.weapon.movementProfile().styleName,
                        onNextOrSkip = { if (tutorial.isComplete) onExitBattle() else onAdvanceTutorialStep() },
                        modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp)
                    )
                }
            }

            // Analog Virtual Joystick + Arcade Letter Move Pad + Healing Potion
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    VirtualJoystick(
                        onMoveChanged = { nx, ny ->
                            joyX = nx
                            joyY = ny
                        },
                        onFlickJump = { jumpQueued = true },
                        modifier = Modifier.size(120.dp).testTag("movement_joystick")
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(bottom = 4.dp)) {
                        ArcadeLetterButton("J", "JUMP", "Jump", CrispBone, size = 50.dp, onPress = { jumpQueued = true }, modifier = Modifier.testTag("jump_button"))
                        ArcadeLetterButton("D", "DASH", "Dash", ElectricCyan, size = 50.dp, onPress = { dashQueued = true }, modifier = Modifier.testTag("dash_button"))
                    }
                }

                val canSig = snapshot.player.energy >= 35f
                val canFinisher = snapshot.player.finisherMeter >= 100f
                val canHeal = snapshot.player.healingPotionsRemaining > 0 && snapshot.player.hp < snapshot.player.maxHp

                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (snapshot.player.healingPotionsRemaining > 0) {
                            ArcadeLetterButton(
                                letter = "H",
                                hint = "POT x${snapshot.player.healingPotionsRemaining}",
                                description = "Use Healing Potion",
                                accent = if (canHeal) EmeraldPulse else MutedSlate,
                                filled = canHeal,
                                size = 48.dp,
                                onPress = { if (canHeal) healQueued = true },
                                modifier = Modifier.testTag("heal_button")
                            )
                        }
                        if (canFinisher) {
                            ArcadeLetterButton(
                                letter = "F",
                                hint = "ULT",
                                description = "Ultimate Finisher",
                                accent = SolarGold,
                                filled = true,
                                size = 52.dp,
                                onPress = { finQueued = true },
                                modifier = Modifier.testTag("finisher_button")
                            )
                        }
                        ArcadeLetterButton(
                            letter = "Y",
                            hint = "SKILL",
                            description = "Signature Skill",
                            accent = if (canSig) ElectricCyan else MutedSlate,
                            size = 50.dp,
                            onPress = { if (canSig) sigQueued = true },
                            modifier = Modifier.testTag("skill_button")
                        )
                        ArcadeHoldLetterButton(
                            letter = "X",
                            hint = "GUARD",
                            description = "Guard and Parry",
                            accent = ElectricCyan,
                            size = 50.dp,
                            onHoldChanged = { blockHeld = it },
                            modifier = Modifier.testTag("guard_button")
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        ArcadeLetterButton("A", "JAB", "Light Combo Attack", CrispBone, size = 58.dp, onPress = { lightQueued = true }, modifier = Modifier.testTag("jab_button"))
                        ArcadeLetterButton("B", "HEAVY", "Heavy Strike", CrimsonBlaze, size = 58.dp, onPress = { heavyQueued = true }, modifier = Modifier.testTag("heavy_button"))
                    }
                }
            }
        }

        // Pause Overlay
        if (isPaused && !snapshot.matchEnded) {
            Box(
                modifier = Modifier.fillMaxSize().background(ObsidianBg.copy(alpha = 0.78f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CharcoalSurface,
                    border = BorderStroke(1.dp, OutlineSubtle),
                    modifier = Modifier.width(340.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(stringResource(R.string.battle_paused), style = MaterialTheme.typography.headlineMedium, color = CrispBone)
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = ObsidianBg.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, OutlineSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "STICK: Move / Up=Jump • J: Jump • D: Dash\nA: Combo • B: Heavy • X: Guard • Y: Skill • F: Ultimate • H: Potion",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSlate,
                                fontSize = 10.sp,
                                lineHeight = 14.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Sound FX", style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
                            Switch(checked = sfxEnabled, onCheckedChange = { onToggleSfx() })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("High Graphics", style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
                            Switch(checked = snapshot.highGraphics, onCheckedChange = { onToggleHighGraphics() })
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Show Hitboxes", style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
                            Switch(checked = snapshot.showHitboxes, onCheckedChange = { onToggleHitboxes() })
                        }
                        Button(
                            onClick = onTogglePause,
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.battle_resume), fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(onClick = onRestartMatch, shape = RoundedCornerShape(4.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.battle_restart), color = CrispBone)
                        }
                        OutlinedButton(
                            onClick = onExitBattle,
                            border = BorderStroke(1.dp, CrimsonBlaze),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(stringResource(R.string.battle_exit), color = CrimsonBlaze)
                        }
                    }
                }
            }
        }

        // Death Scene Dramatic KO Cutscene -> Match Result Card
        if (snapshot.matchEnded) {
            if (snapshot.deathSceneTimer > 0.15f) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (snapshot.playerWonMatch) "FINISH!" else "KNOCKED OUT!",
                            style = MaterialTheme.typography.displayMedium,
                            color = if (snapshot.playerWonMatch) SolarGold else CrimsonBlaze,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (snapshot.koSpeakerQuote != null) {
                            DialogueToast(snapshot.koSpeakerQuote)
                        }
                    }
                }
            } else {
                val isArcadeNext = snapshot.mode == GameMode.ARCADE_GAUNTLET &&
                    snapshot.playerWonMatch &&
                    snapshot.arcadeStageIndex + 1 < snapshot.arcadeTotalStages

                Box(
                    modifier = Modifier.fillMaxSize().background(ObsidianBg.copy(alpha = 0.76f)),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = CharcoalSurface,
                        border = BorderStroke(1.5.dp, if (snapshot.playerWonMatch) SolarGold else CrimsonBlaze),
                        modifier = Modifier.width(340.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = snapshot.bannerText ?: if (snapshot.playerWonMatch) "VICTORY" else "DEFEAT",
                                style = MaterialTheme.typography.headlineLarge,
                                color = if (snapshot.playerWonMatch) SolarGold else CrimsonBlaze
                            )
                            Text(
                                text = "${snapshot.player.config.name}  •  KOs: ${snapshot.totalKosInMatch}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CrispBone
                            )
                            if (snapshot.koSpeakerQuote != null) {
                                Text(
                                    text = snapshot.koSpeakerQuote,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSlate,
                                    textAlign = TextAlign.Center,
                                    fontSize = 11.sp
                                )
                            }
                            if (isArcadeNext) {
                                Button(
                                    onClick = onAdvanceArcade,
                                    colors = ButtonDefaults.buttonColors(containerColor = SolarGold, contentColor = ObsidianBg),
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(stringResource(R.string.battle_next_stage), fontWeight = FontWeight.Bold)
                                }
                            }
                            Button(
                                onClick = onRestartMatch,
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(stringResource(R.string.battle_restart), fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(onClick = onExitBattle, shape = RoundedCornerShape(4.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(stringResource(R.string.battle_exit), color = CrispBone)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawMapLandmarks(
    stage: ArenaStage,
    time: Float,
    groundY: Float,
    highGraphics: Boolean
) {
    val w = size.width
    val h = size.height
    when (stage) {
        ArenaStage.GRAVITY_RIFT -> {
            val cx = w * 0.5f
            val cy = h * 0.34f
            val pulse = 1f + 0.08f * sin(time * 3f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFEC4899).copy(alpha = 0.45f), Color(0xFFA855F7).copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = h * 0.32f * pulse
                ),
                radius = h * 0.32f * pulse,
                center = Offset(cx, cy)
            )
            if (highGraphics) {
                for (i in 0 until 6) {
                    val a = time * 0.9f + i * (PI.toFloat() / 3f)
                    val bx = cx + cos(a) * w * 0.28f
                    val by = cy + sin(a) * h * 0.14f
                    drawRect(Color(0xFFC084FC).copy(alpha = 0.45f), Offset(bx - 8f, by - 8f), Size(16f, 16f))
                }
            }
        }
        ArenaStage.OBSIDIAN_TEMPLE -> {
            for (i in -2..2) {
                if (i == 0) continue
                val px = w * 0.5f + i * w * 0.19f
                drawRect(
                    color = Color(0xFF0A0812).copy(alpha = 0.72f),
                    topLeft = Offset(px - 18f, h * 0.14f),
                    size = Size(36f, groundY - h * 0.14f)
                )
                drawLine(Color(0xFFA855F7).copy(alpha = 0.42f), Offset(px, h * 0.16f), Offset(px, groundY), strokeWidth = 2.dp.toPx())
            }
        }
        ArenaStage.BLOSSOM_BRIDGE -> {
            val archColor = Color(0xFFF9A8D4).copy(alpha = 0.32f)
            drawRect(archColor, Offset(w * 0.14f, h * 0.22f), Size(16f, groundY - h * 0.22f))
            drawRect(archColor, Offset(w * 0.84f, h * 0.22f), Size(16f, groundY - h * 0.22f))
            drawRect(archColor, Offset(w * 0.10f, h * 0.20f), Size(w * 0.80f, 14f))
        }
        ArenaStage.VOLCANIC_FORGE -> {
            drawRect(
                brush = Brush.verticalGradient(listOf(Color.Transparent, Color(0xFFFF5722).copy(alpha = 0.35f))),
                topLeft = Offset(0f, groundY - h * 0.22f),
                size = Size(w, h * 0.22f)
            )
        }
        ArenaStage.FOREST_ROYALE -> {
            val trunkColor = Color(0xFF0B1E13).copy(alpha = 0.82f)
            val canopyColor = Color(0xFF166534).copy(alpha = 0.42f)
            val positions = listOf(0.08f, 0.22f, 0.78f, 0.92f)
            positions.forEachIndexed { idx, frac ->
                val tx = w * frac
                val topY = h * (0.12f + (idx % 2) * 0.06f)
                drawRect(trunkColor, Offset(tx - 14f, topY), Size(28f, groundY - topY))
                drawCircle(canopyColor, radius = h * 0.16f, center = Offset(tx, topY))
            }
            drawRect(
                brush = Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF22C55E).copy(alpha = 0.22f))),
                topLeft = Offset(0f, groundY - h * 0.14f),
                size = Size(w, h * 0.14f)
            )
        }
        else -> Unit
    }
}

@Composable
private fun DialogueToast(text: String) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = ObsidianBg.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.75f)),
        modifier = Modifier.padding(horizontal = 20.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = CrispBone,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun FighterHudBar(
    fighter: FighterRuntime,
    alignRight: Boolean,
    roundWins: Int,
    showRounds: Boolean,
    modifier: Modifier = Modifier
) {
    val hpFrac = (fighter.hp / fighter.maxHp).coerceIn(0f, 1f)
    val trailFrac = (fighter.trailingHp / fighter.maxHp).coerceIn(0f, 1f)
    val energyFrac = (fighter.energy / 100f).coerceIn(0f, 1f)
    val finFrac = (fighter.finisherMeter / 100f).coerceIn(0f, 1f)

    Column(modifier = modifier, horizontalAlignment = if (alignRight) Alignment.End else Alignment.Start) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = fighter.config.name.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = CrispBone,
                fontSize = 11.sp
            )
            if (showRounds) {
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(2) { idx ->
                        Box(
                            modifier = Modifier.size(7.dp).clip(CircleShape)
                                .background(if (idx < roundWins) SolarGold else OutlineSubtle)
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Box(modifier = Modifier.fillMaxWidth().height(12.dp).background(ObsidianBg.copy(alpha = 0.85f))) {
            Box(
                modifier = Modifier.fillMaxWidth(trailFrac).height(12.dp)
                    .align(if (alignRight) Alignment.CenterEnd else Alignment.CenterStart)
                    .background(SolarGold.copy(alpha = 0.7f))
            )
            Box(
                modifier = Modifier.fillMaxWidth(hpFrac).height(12.dp)
                    .align(if (alignRight) Alignment.CenterEnd else Alignment.CenterStart)
                    .background(if (fighter.isPlayer) ElectricCyan else CrimsonBlaze)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(modifier = Modifier.weight(1f).height(4.dp).background(ObsidianBg.copy(alpha = 0.8f))) {
                Box(modifier = Modifier.fillMaxWidth(energyFrac).height(4.dp).background(EmeraldPulse))
            }
            Box(modifier = Modifier.weight(1f).height(4.dp).background(ObsidianBg.copy(alpha = 0.8f))) {
                Box(modifier = Modifier.fillMaxWidth(finFrac).height(4.dp).background(SolarGold))
            }
        }
    }
}

@Composable
private fun VirtualJoystick(
    onMoveChanged: (Float, Float) -> Unit,
    onFlickJump: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latestOnMove by rememberUpdatedState(onMoveChanged)
    val latestOnJump by rememberUpdatedState(onFlickJump)
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    var active by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .semantics { contentDescription = "Movement Joystick" }
            .pointerInput(Unit) {
                val maxDist = (size.width.coerceAtMost(size.height) * 0.34f).coerceAtLeast(18f)
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val pointerId = down.id
                    val center = Offset(size.width * 0.5f, size.height * 0.5f)
                    var jumpFired = false
                    active = true

                    fun processPos(pos: Offset) {
                        val delta = pos - center
                        val dist = hypot(delta.x, delta.y)
                        val clamped = if (dist > maxDist && dist > 0f) delta * (maxDist / dist) else delta
                        knobOffset = clamped
                        val normX = (clamped.x / maxDist).coerceIn(-1f, 1f)
                        val normY = (clamped.y / maxDist).coerceIn(-1f, 1f)
                        latestOnMove(
                            if (abs(normX) < 0.10f) 0f else normX,
                            if (abs(normY) < 0.10f) 0f else normY
                        )
                        if (normY < -0.58f && !jumpFired) {
                            jumpFired = true
                            latestOnJump()
                        } else if (normY > -0.35f) {
                            jumpFired = false
                        }
                    }

                    try {
                        processPos(down.position)
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            change.consume()
                            processPos(change.position)
                        }
                    } finally {
                        active = false
                        knobOffset = Offset.Zero
                        latestOnMove(0f, 0f)
                    }
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width * 0.5f, size.height * 0.5f)
            val baseRadius = size.minDimension * 0.44f
            val puckRadius = size.minDimension * 0.19f

            drawCircle(ObsidianBg.copy(alpha = 0.62f), radius = baseRadius, center = center)
            drawCircle(
                color = if (active) ElectricCyan.copy(alpha = 0.65f) else CrispBone.copy(alpha = 0.28f),
                radius = baseRadius,
                center = center,
                style = Stroke(width = 1.6.dp.toPx())
            )
            val puckCenter = center + knobOffset
            if (active && knobOffset.getDistance() > 4f) {
                drawLine(ElectricCyan.copy(alpha = 0.45f), center, puckCenter, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
            }
            drawCircle(
                color = if (active) ElectricCyan.copy(alpha = 0.30f) else CharcoalSurface.copy(alpha = 0.85f),
                radius = puckRadius,
                center = puckCenter
            )
            drawCircle(
                color = if (active) ElectricCyan else CrispBone.copy(alpha = 0.72f),
                radius = puckRadius,
                center = puckCenter,
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }
}

@Composable
private fun ArcadeHoldLetterButton(
    letter: String,
    hint: String,
    description: String,
    accent: Color = CrispBone,
    size: Dp = 50.dp,
    onHoldChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestOnHold by rememberUpdatedState(onHoldChanged)
    var pressed by remember { mutableStateOf(false) }
    Surface(
        shape = CircleShape,
        color = if (pressed) accent.copy(alpha = 0.32f) else ObsidianBg.copy(alpha = 0.68f),
        border = BorderStroke(if (pressed) 2.dp else 1.3.dp, if (pressed) accent else accent.copy(alpha = 0.65f)),
        modifier = modifier.size(size).semantics { contentDescription = description }.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val pointerId = down.id
                pressed = true
                latestOnHold(true)
                try {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                    }
                } finally {
                    pressed = false
                    latestOnHold(false)
                }
            }
        }
    ) {
        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(letter, style = MaterialTheme.typography.titleLarge, color = accent, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, lineHeight = 18.sp)
            Text(hint, style = MaterialTheme.typography.labelSmall, color = accent.copy(alpha = 0.65f), fontWeight = FontWeight.Bold, fontSize = 7.sp, lineHeight = 8.sp)
        }
    }
}

@Composable
private fun ArcadeLetterButton(
    letter: String,
    hint: String,
    description: String,
    accent: Color,
    filled: Boolean = false,
    size: Dp = 54.dp,
    onPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latestOnPress by rememberUpdatedState(onPress)
    var pressed by remember { mutableStateOf(false) }
    Surface(
        shape = CircleShape,
        color = when {
            filled -> if (pressed) CrispBone else accent
            pressed -> accent.copy(alpha = 0.32f)
            else -> ObsidianBg.copy(alpha = 0.70f)
        },
        border = BorderStroke(if (pressed || filled) 2.dp else 1.4.dp, accent.copy(alpha = if (filled) 1f else 0.78f)),
        modifier = modifier.size(size).semantics { contentDescription = description }.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val pointerId = down.id
                pressed = true
                latestOnPress()
                try {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (!change.pressed) {
                            change.consume()
                            break
                        }
                    }
                } finally {
                    pressed = false
                }
            }
        }
    ) {
        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            val fg = if (filled) ObsidianBg else accent
            Text(letter, style = MaterialTheme.typography.titleLarge, color = fg, fontWeight = FontWeight.ExtraBold, fontSize = if (size >= 56.dp) 21.sp else 18.sp, lineHeight = if (size >= 56.dp) 21.sp else 18.sp)
            Text(hint, style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = if (filled) 0.85f else 0.65f), fontWeight = FontWeight.Bold, fontSize = 7.sp, lineHeight = 8.sp)
        }
    }
}

@Composable
private fun TutorialGuideCard(
    tutorial: TutorialProgress,
    weaponName: String,
    movementStyleName: String,
    onNextOrSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (stepBadge, title, instruction, progressHint) = when (tutorial.stepIndex) {
        0 -> listOf("STEP 1 / 5", "WEAPON MOVEMENT: $movementStyleName", "Slide the Joystick to move & push Up (or J) to Jump. Your $weaponName sets speed & weight!", "Move [${if (tutorial.didMove) "OK" else ".."}] • Jump [${if (tutorial.didJump) "OK" else ".."}]")
        1 -> listOf("STEP 2 / 5", "WEAPON DASH", "Tap D to Dash! Fast weapons blink rapidly while heavy weapons charge.", "Tap D to Dash [${if (tutorial.didDash) "OK" else ".."}]")
        2 -> listOf("STEP 3 / 5", "3-HIT COMBO & HEAVY", "Tap A repeatedly for a 3-Hit Combo, then tap B for a Heavy Strike!", "Hits (${tutorial.lightHitsLanded.coerceAtMost(2)}/2) • Heavy B [${if (tutorial.didHeavy) "OK" else ".."}]")
        3 -> listOf("STEP 4 / 5", "GUARD, PARRY & SKILL", "Hold X right as the dummy swings to Parry, or tap Y for your Skill!", "Hold X or Tap Y [${if (tutorial.didGuardOrSkill) "OK" else ".."}]")
        4 -> listOf("STEP 5 / 5", "3D ULTIMATE FINISHER", "Your Ultimate meter is full! Tap gold F for a 3D Cutscene Finisher!", "Tap F Ultimate [${if (tutorial.didFinisher) "OK" else ".."}]")
        else -> listOf("COMPLETE", "TUTORIAL MASTERED", "You're ready for Clash! Keep training or return to the Hub.", "All 5 combat drills complete")
    }
    val accentColor = if (tutorial.isComplete) SolarGold else ElectricCyan
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = ObsidianBg.copy(alpha = 0.84f),
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.85f)),
        modifier = modifier.width(460.dp).testTag("tutorial_guide_card")
    ) {
        Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(shape = RoundedCornerShape(3.dp), color = accentColor.copy(alpha = 0.22f)) {
                        Text(stepBadge, style = MaterialTheme.typography.labelSmall, color = accentColor, fontWeight = FontWeight.Bold, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                    Text(title, style = MaterialTheme.typography.labelLarge, color = CrispBone, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
                Text(instruction, style = MaterialTheme.typography.bodySmall, color = CrispBone.copy(alpha = 0.88f), fontSize = 11.sp, lineHeight = 14.sp)
                Text(progressHint, style = MaterialTheme.typography.labelSmall, color = SolarGold, fontSize = 10.sp)
            }
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = accentColor.copy(alpha = 0.20f),
                border = BorderStroke(1.dp, accentColor),
                modifier = Modifier.clickable(onClick = onNextOrSkip).testTag("tutorial_next_button")
            ) {
                Text(if (tutorial.isComplete) "HUB" else "NEXT", style = MaterialTheme.typography.labelSmall, color = accentColor, fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
            }
        }
    }
}

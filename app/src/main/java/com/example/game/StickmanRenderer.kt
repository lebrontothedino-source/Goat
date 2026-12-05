package com.example.game

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.data.AccessoryItem
import com.example.data.AuraType
import com.example.data.FighterConfig
import com.example.data.HeadgearType
import com.example.data.MutationItem
import com.example.data.WeaponType
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class StickPose(
    val head: Offset,
    val neck: Offset,
    val hip: Offset,
    val lShoulder: Offset,
    val lElbow: Offset,
    val lHand: Offset,
    val rShoulder: Offset,
    val rElbow: Offset,
    val rHand: Offset,
    val lKnee: Offset,
    val lFoot: Offset,
    val rKnee: Offset,
    val rFoot: Offset,
    val weaponAngleDeg: Float = 0f
)

@Composable
fun StickmanPreviewCanvas(
    fighter: FighterConfig,
    modifier: Modifier = Modifier,
    facing: Float = 1f,
    action: FighterAction = FighterAction.IDLE,
    accessory: AccessoryItem = AccessoryItem.NONE,
    mutation: MutationItem = MutationItem.NONE,
    highGraphics: Boolean = true
) {
    val transition = rememberInfiniteTransition(label = "preview_anim")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 10f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )
    Canvas(modifier = modifier) {
        val groundY = size.height * 0.86f
        val unit = size.height * 0.72f
        val runtime = FighterRuntime(
            slotId = "preview",
            config = fighter,
            isPlayer = true,
            x = 0f,
            y = 0f,
            facing = facing,
            action = action,
            actionTimer = (phase % 1f) * 0.4f,
            actionDuration = 0.4f,
            accessory = accessory,
            mutation = mutation
        )
        drawStickman(
            runtime = runtime,
            centerX = size.width * 0.5f,
            groundY = groundY,
            unitHeight = unit,
            elapsedTime = phase,
            showHitboxes = false,
            highGraphics = highGraphics
        )
    }
}

fun DrawScope.drawAfterimageGhost(
    runtime: FighterRuntime,
    centerX: Float,
    groundY: Float,
    unitHeight: Float,
    elapsedTime: Float,
    color: Color,
    alpha: Float
) {
    val cfg = runtime.config
    val f = runtime.facing
    val scale = unitHeight * (0.95f + (cfg.weight - 1f) * 0.12f)
    val baseY = groundY - runtime.y * unitHeight * 1.12f
    val pose = computePose(runtime, scale, elapsedTime)
    fun p(local: Offset): Offset = Offset(centerX + local.x * f, baseY + local.y)

    val c = color.copy(alpha = alpha)
    val r = (scale * 0.025f).coerceAtLeast(1.5f)
    drawCircle(c, radius = scale * 0.09f, center = p(pose.head))
    drawTaperedSegment(p(pose.neck), p(pose.hip), r * 1.4f, r, c)
    drawTaperedSegment(p(pose.hip), p(pose.lKnee), r, r * 0.7f, c)
    drawTaperedSegment(p(pose.lKnee), p(pose.lFoot), r * 0.7f, r * 0.5f, c)
    drawTaperedSegment(p(pose.hip), p(pose.rKnee), r, r * 0.7f, c)
    drawTaperedSegment(p(pose.rKnee), p(pose.rFoot), r * 0.7f, r * 0.5f, c)
    drawTaperedSegment(p(pose.rShoulder), p(pose.rElbow), r * 0.8f, r * 0.6f, c)
    drawTaperedSegment(p(pose.rElbow), p(pose.rHand), r * 0.6f, r * 0.5f, c)
}

fun DrawScope.drawStickman(
    runtime: FighterRuntime,
    centerX: Float,
    groundY: Float,
    unitHeight: Float,
    elapsedTime: Float,
    showHitboxes: Boolean,
    highGraphics: Boolean = true
) {
    val cfg = runtime.config
    val f = runtime.facing
    val scale = unitHeight * (0.95f + (cfg.weight - 1f) * 0.12f)
    val baseY = groundY - runtime.y * unitHeight * 1.12f
    val pose = computePose(runtime, scale, elapsedTime)

    fun p(local: Offset): Offset = Offset(centerX + local.x * f, baseY + local.y)

    // Grounded contact shadow & High-Graphics soft floor aura reflection
    val shadowScale = (1f - runtime.y * 0.45f).coerceIn(0.45f, 1f)
    if (highGraphics) {
        val reflColor = if (runtime.mutation.auraTint != Color.Transparent) runtime.mutation.auraTint else cfg.glowColor
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(reflColor.copy(alpha = 0.24f * shadowScale), Color.Transparent),
                center = Offset(centerX, groundY + scale * 0.02f),
                radius = scale * 0.36f * shadowScale
            ),
            topLeft = Offset(centerX - scale * 0.36f * shadowScale, groundY - scale * 0.03f),
            size = Size(scale * 0.72f * shadowScale, scale * 0.12f)
        )
    }
    drawOval(
        color = Color.Black.copy(alpha = 0.50f * shadowScale),
        topLeft = Offset(centerX - scale * 0.25f * shadowScale, groundY - scale * 0.032f),
        size = Size(scale * 0.50f * shadowScale, scale * 0.065f)
    )

    // Continuous Body Aura + intensified Signature/Finisher/Mutation burst!
    val activeAura = if (cfg.aura != AuraType.NONE) {
        cfg.aura
    } else if (runtime.mutation != MutationItem.NONE) {
        AuraType.SOLAR
    } else {
        AuraType.NONE
    }
    if (activeAura != AuraType.NONE) {
        val auraColor = if (runtime.mutation.auraTint != Color.Transparent) runtime.mutation.auraTint else cfg.glowColor
        val powerBoost = if (runtime.action == FighterAction.SIGNATURE || runtime.action == FighterAction.FINISHER) 1.38f else 1.0f
        drawAura(activeAura, auraColor, p(pose.hip), scale * powerBoost, elapsedTime, highGraphics)
    }

    val bodyColor = if (runtime.hitFlashTimer > 0f) Color.White else cfg.primaryColor
    val backLimbColor = if (runtime.hitFlashTimer > 0f) {
        Color.White
    } else {
        Color(
            red = (bodyColor.red * 0.72f).coerceIn(0f, 1f),
            green = (bodyColor.green * 0.72f).coerceIn(0f, 1f),
            blue = (bodyColor.blue * 0.72f).coerceIn(0f, 1f),
            alpha = 1f
        )
    }
    val rimColor = Color(0xFF090A0E)

    val headPos = p(pose.head)
    val neckPos = p(pose.neck)
    val hipPos = p(pose.hip)
    val lSh = p(pose.lShoulder)
    val lEl = p(pose.lElbow)
    val lHa = p(pose.lHand)
    val rSh = p(pose.rShoulder)
    val rEl = p(pose.rElbow)
    val rHa = p(pose.rHand)
    val lKn = p(pose.lKnee)
    val lFo = p(pose.lFoot)
    val rKn = p(pose.rKnee)
    val rFo = p(pose.rFoot)

    val thighR = (scale * 0.036f).coerceAtLeast(2.2f)
    val kneeR = (scale * 0.026f).coerceAtLeast(1.7f)
    val ankleR = (scale * 0.017f).coerceAtLeast(1.2f)
    val armR = (scale * 0.026f).coerceAtLeast(1.8f)
    val wristR = (scale * 0.016f).coerceAtLeast(1.2f)
    val chestR = (scale * 0.044f).coerceAtLeast(2.8f)
    val waistR = (scale * 0.030f).coerceAtLeast(2.0f)
    val headRadius = scale * 0.095f

    // 1. Back limbs (dark ink outline pass then shaded fill)
    drawTaperedSegment(hipPos, lKn, thighR + 1.5f, kneeR + 1.5f, rimColor)
    drawTaperedSegment(lKn, lFo, kneeR + 1.5f, ankleR + 1.5f, rimColor)
    drawTaperedSegment(lSh, lEl, armR + 1.5f, wristR + 1.5f, rimColor)
    drawTaperedSegment(lEl, lHa, wristR + 1.5f, wristR + 1.2f, rimColor)

    drawTaperedSegment(hipPos, lKn, thighR, kneeR, backLimbColor)
    drawTaperedSegment(lKn, lFo, kneeR, ankleR, backLimbColor)
    drawTaperedSegment(lSh, lEl, armR, wristR * 1.1f, backLimbColor)
    drawTaperedSegment(lEl, lHa, wristR * 1.1f, wristR, backLimbColor)

    // 2. Torso & Shoulders
    drawTaperedSegment(neckPos, hipPos, chestR + 1.6f, waistR + 1.6f, rimColor)
    drawTaperedSegment(lSh, rSh, armR + 1.5f, armR + 1.5f, rimColor)
    drawTaperedSegment(neckPos, hipPos, chestR, waistR, bodyColor)
    drawTaperedSegment(lSh, rSh, armR, armR, bodyColor)

    // Martial-arts waist sash accent
    drawLine(
        color = cfg.accentColor,
        start = Offset(hipPos.x - waistR * 0.9f, hipPos.y - waistR * 0.25f),
        end = Offset(hipPos.x + waistR * 0.9f, hipPos.y - waistR * 0.25f),
        strokeWidth = (scale * 0.022f).coerceAtLeast(2f),
        cap = StrokeCap.Round
    )

    // 3. Head + sharp expressive visor/eye slit
    drawCircle(color = rimColor, radius = headRadius + 1.6f, center = headPos)
    drawCircle(color = bodyColor, radius = headRadius, center = headPos)

    // Angled determined eye/brow slit
    val eyeStart = Offset(headPos.x + f * headRadius * 0.16f, headPos.y - headRadius * 0.18f)
    val eyeEnd = Offset(headPos.x + f * headRadius * 0.72f, headPos.y - headRadius * 0.04f)
    drawLine(
        color = cfg.accentColor,
        start = eyeStart,
        end = eyeEnd,
        strokeWidth = (headRadius * 0.24f).coerceAtLeast(2f),
        cap = StrokeCap.Round
    )

    // 4. Headgear + Equipped Accessory Overlay
    drawHeadgear(cfg.headgear, headPos, headRadius, f, cfg.accentColor, cfg.glowColor, elapsedTime)
    drawEquippedAccessory(runtime.accessory, cfg.headgear, headPos, neckPos, headRadius, f, elapsedTime)

    // 5. Front leg
    drawTaperedSegment(hipPos, rKn, thighR + 1.5f, kneeR + 1.5f, rimColor)
    drawTaperedSegment(rKn, rFo, kneeR + 1.5f, ankleR + 1.5f, rimColor)
    drawTaperedSegment(hipPos, rKn, thighR, kneeR, bodyColor)
    drawTaperedSegment(rKn, rFo, kneeR, ankleR, bodyColor)

    // 6. Weapon behind/in front hand
    drawWeapon(
        weapon = cfg.weapon,
        rHand = rHa,
        lHand = lHa,
        facing = f,
        angleDeg = pose.weaponAngleDeg,
        scale = scale,
        primary = cfg.primaryColor,
        accent = cfg.accentColor,
        glow = cfg.glowColor
    )

    // 7. Front arm
    drawTaperedSegment(rSh, rEl, armR + 1.5f, wristR + 1.5f, rimColor)
    drawTaperedSegment(rEl, rHa, wristR + 1.5f, wristR + 1.2f, rimColor)
    drawTaperedSegment(rSh, rEl, armR, wristR * 1.1f, bodyColor)
    drawTaperedSegment(rEl, rHa, wristR * 1.1f, wristR, bodyColor)
    drawCircle(color = bodyColor, radius = wristR * 1.25f, center = rHa)

    // Crisp Parry / Guard Barrier
    if (runtime.action == FighterAction.BLOCK) {
        drawArc(
            color = Color(0xFF2EC4B6).copy(alpha = 0.75f),
            startAngle = if (f > 0) -60f else 120f,
            sweepAngle = 120f,
            useCenter = false,
            topLeft = Offset(centerX - scale * 0.36f, baseY - scale * 0.86f),
            size = Size(scale * 0.72f, scale * 0.72f),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )
    }

    // Optional live hitbox / hurtbox debug overlay
    if (showHitboxes) {
        drawRect(
            color = Color(0xFF38B000).copy(alpha = 0.75f),
            topLeft = Offset(centerX - scale * 0.20f, baseY - scale * 0.90f),
            size = Size(scale * 0.40f, scale * 0.90f),
            style = Stroke(width = 1.5.dp.toPx())
        )
        if (runtime.isAttacking) {
            val reach = scale * when (runtime.action) {
                FighterAction.HEAVY_ATTACK, FighterAction.SIGNATURE -> 0.56f
                FighterAction.FINISHER -> 0.74f
                else -> 0.42f
            }
            val boxLeft = if (f > 0) centerX + scale * 0.08f else centerX - scale * 0.08f - reach
            drawRect(
                color = Color(0xFFE63946).copy(alpha = 0.85f),
                topLeft = Offset(boxLeft, baseY - scale * 0.74f),
                size = Size(reach, scale * 0.42f),
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }
}

private fun DrawScope.drawTaperedSegment(
    start: Offset,
    end: Offset,
    startRadius: Float,
    endRadius: Float,
    color: Color
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val len = hypot(dx, dy)
    if (len < 0.5f) {
        drawCircle(color = color, radius = startRadius, center = start)
        return
    }
    val nx = -dy / len
    val ny = dx / len
    val path = Path().apply {
        moveTo(start.x + nx * startRadius, start.y + ny * startRadius)
        lineTo(end.x + nx * endRadius, end.y + ny * endRadius)
        lineTo(end.x - nx * endRadius, end.y - ny * endRadius)
        lineTo(start.x - nx * startRadius, start.y - ny * startRadius)
        close()
    }
    drawPath(path, color = color)
    drawCircle(color = color, radius = startRadius, center = start)
    drawCircle(color = color, radius = endRadius, center = end)
}

private fun computePose(runtime: FighterRuntime, s: Float, time: Float): StickPose {
    val prog = runtime.actionProgress
    val breath = sin(time * 4.2f) * 0.012f * s
    val stance = runtime.config.weapon.movementProfile().stanceStyle

    return when (runtime.action) {
        FighterAction.IDLE -> when (stance) {
            WeaponStanceStyle.HEAVY_SHOULDER -> StickPose(
                head = Offset(0.02f * s, -0.78f * s + breath),
                neck = Offset(0.00f * s, -0.66f * s + breath),
                hip = Offset(-0.02f * s, -0.37f * s),
                lShoulder = Offset(-0.06f * s, -0.64f * s + breath),
                lElbow = Offset(0.06f * s, -0.56f * s + breath),
                lHand = Offset(0.14f * s, -0.66f * s + breath),
                rShoulder = Offset(0.06f * s, -0.64f * s + breath),
                rElbow = Offset(0.02f * s, -0.74f * s + breath),
                rHand = Offset(-0.08f * s, -0.70f * s + breath),
                lKnee = Offset(-0.16f * s, -0.19f * s),
                lFoot = Offset(-0.24f * s, 0f),
                rKnee = Offset(0.16f * s, -0.18f * s),
                rFoot = Offset(0.22f * s, 0f),
                weaponAngleDeg = -134f
            )
            WeaponStanceStyle.SAMURAI_LOW -> StickPose(
                head = Offset(0.09f * s, -0.74f * s + breath),
                neck = Offset(0.04f * s, -0.62f * s + breath),
                hip = Offset(-0.04f * s, -0.35f * s),
                lShoulder = Offset(-0.04f * s, -0.60f * s + breath),
                lElbow = Offset(-0.12f * s, -0.46f * s + breath),
                lHand = Offset(0.02f * s, -0.40f * s + breath),
                rShoulder = Offset(0.08f * s, -0.60f * s + breath),
                rElbow = Offset(0.04f * s, -0.46f * s + breath),
                rHand = Offset(0.14f * s, -0.41f * s + breath),
                lKnee = Offset(-0.17f * s, -0.18f * s),
                lFoot = Offset(-0.25f * s, 0f),
                rKnee = Offset(0.18f * s, -0.18f * s),
                rFoot = Offset(0.24f * s, 0f),
                weaponAngleDeg = 16f
            )
            WeaponStanceStyle.NINJA_SLANT -> StickPose(
                head = Offset(0.10f * s, -0.71f * s + breath),
                neck = Offset(0.05f * s, -0.60f * s + breath),
                hip = Offset(-0.04f * s, -0.34f * s),
                lShoulder = Offset(-0.02f * s, -0.58f * s + breath),
                lElbow = Offset(-0.16f * s, -0.50f * s + breath),
                lHand = Offset(-0.22f * s, -0.40f * s + breath),
                rShoulder = Offset(0.09f * s, -0.58f * s + breath),
                rElbow = Offset(0.20f * s, -0.48f * s + breath),
                rHand = Offset(0.14f * s, -0.39f * s + breath),
                lKnee = Offset(-0.17f * s, -0.17f * s),
                lFoot = Offset(-0.26f * s, 0f),
                rKnee = Offset(0.19f * s, -0.17f * s),
                rFoot = Offset(0.25f * s, 0f),
                weaponAngleDeg = 152f
            )
            WeaponStanceStyle.REAPER_FLOAT -> {
                val floatY = -0.055f * s + sin(time * 3.4f) * 0.024f * s
                StickPose(
                    head = Offset(0.02f * s, -0.80f * s + floatY),
                    neck = Offset(0.00f * s, -0.68f * s + floatY),
                    hip = Offset(-0.02f * s, -0.40f * s + floatY),
                    lShoulder = Offset(-0.06f * s, -0.66f * s + floatY),
                    lElbow = Offset(-0.14f * s, -0.54f * s + floatY),
                    lHand = Offset(-0.04f * s, -0.48f * s + floatY),
                    rShoulder = Offset(0.06f * s, -0.66f * s + floatY),
                    rElbow = Offset(0.16f * s, -0.52f * s + floatY),
                    rHand = Offset(0.22f * s, -0.58f * s + floatY),
                    lKnee = Offset(-0.09f * s, -0.22f * s + floatY),
                    lFoot = Offset(-0.14f * s, -0.05f * s + floatY),
                    rKnee = Offset(0.10f * s, -0.20f * s + floatY),
                    rFoot = Offset(0.06f * s, -0.04f * s + floatY),
                    weaponAngleDeg = -58f
                )
            }
            WeaponStanceStyle.GUNSLINGER -> StickPose(
                head = Offset(0.03f * s, -0.80f * s + breath),
                neck = Offset(0.01f * s, -0.68f * s + breath),
                hip = Offset(-0.02f * s, -0.38f * s),
                lShoulder = Offset(-0.05f * s, -0.65f * s + breath),
                lElbow = Offset(0.06f * s, -0.60f * s + breath),
                lHand = Offset(0.22f * s, -0.62f * s + breath),
                rShoulder = Offset(0.06f * s, -0.65f * s + breath),
                rElbow = Offset(0.18f * s, -0.58f * s + breath),
                rHand = Offset(0.32f * s, -0.58f * s + breath),
                lKnee = Offset(-0.12f * s, -0.19f * s),
                lFoot = Offset(-0.18f * s, 0f),
                rKnee = Offset(0.14f * s, -0.19f * s),
                rFoot = Offset(0.20f * s, 0f),
                weaponAngleDeg = 0f
            )
            WeaponStanceStyle.VANGUARD -> StickPose(
                head = Offset(0.03f * s, -0.78f * s + breath),
                neck = Offset(0.01f * s, -0.66f * s + breath),
                hip = Offset(-0.04f * s, -0.37f * s),
                lShoulder = Offset(0.04f * s, -0.64f * s + breath),
                lElbow = Offset(0.16f * s, -0.56f * s + breath),
                lHand = Offset(0.24f * s, -0.58f * s + breath),
                rShoulder = Offset(-0.04f * s, -0.63f * s + breath),
                rElbow = Offset(-0.12f * s, -0.50f * s + breath),
                rHand = Offset(0.06f * s, -0.48f * s + breath),
                lKnee = Offset(-0.14f * s, -0.19f * s),
                lFoot = Offset(-0.21f * s, 0f),
                rKnee = Offset(0.16f * s, -0.19f * s),
                rFoot = Offset(0.22f * s, 0f),
                weaponAngleDeg = -48f
            )
            WeaponStanceStyle.FERAL_PROWL -> StickPose(
                head = Offset(0.12f * s, -0.68f * s + breath),
                neck = Offset(0.06f * s, -0.57f * s + breath),
                hip = Offset(-0.05f * s, -0.33f * s),
                lShoulder = Offset(0.00f * s, -0.56f * s + breath),
                lElbow = Offset(0.10f * s, -0.44f * s + breath),
                lHand = Offset(0.24f * s, -0.42f * s + breath),
                rShoulder = Offset(0.10f * s, -0.56f * s + breath),
                rElbow = Offset(0.22f * s, -0.45f * s + breath),
                rHand = Offset(0.32f * s, -0.48f * s + breath),
                lKnee = Offset(-0.18f * s, -0.16f * s),
                lFoot = Offset(-0.27f * s, 0f),
                rKnee = Offset(0.20f * s, -0.17f * s),
                rFoot = Offset(0.26f * s, 0f),
                weaponAngleDeg = 14f
            )
            WeaponStanceStyle.BOXER -> {
                val boxerBob = sin(time * 7.2f) * 0.015f * s
                StickPose(
                    head = Offset(0.06f * s, -0.77f * s + boxerBob),
                    neck = Offset(0.02f * s, -0.65f * s + boxerBob),
                    hip = Offset(-0.03f * s, -0.37f * s),
                    lShoulder = Offset(-0.02f * s, -0.63f * s + boxerBob),
                    lElbow = Offset(0.08f * s, -0.52f * s + boxerBob),
                    lHand = Offset(0.16f * s, -0.68f * s + boxerBob),
                    rShoulder = Offset(0.07f * s, -0.63f * s + boxerBob),
                    rElbow = Offset(0.17f * s, -0.52f * s + boxerBob),
                    rHand = Offset(0.26f * s, -0.66f * s + boxerBob),
                    lKnee = Offset(-0.14f * s, -0.19f * s),
                    lFoot = Offset(-0.21f * s, 0f),
                    rKnee = Offset(0.15f * s, -0.18f * s),
                    rFoot = Offset(0.20f * s, 0f),
                    weaponAngleDeg = -28f
                )
            }
        }
        FighterAction.RUN -> when (stance) {
            WeaponStanceStyle.NINJA_SLANT, WeaponStanceStyle.SAMURAI_LOW -> {
                val cyc = time * 17f
                val legSwing = sin(cyc) * 0.25f * s
                val bob = kotlin.math.abs(sin(cyc)) * 0.025f * s
                StickPose(
                    head = Offset(0.21f * s, -0.68f * s + bob),
                    neck = Offset(0.13f * s, -0.57f * s + bob),
                    hip = Offset(-0.05f * s, -0.35f * s),
                    lShoulder = Offset(0.07f * s, -0.56f * s + bob),
                    lElbow = Offset(-0.09f * s, -0.50f * s),
                    lHand = Offset(-0.24f * s, -0.44f * s),
                    rShoulder = Offset(0.14f * s, -0.56f * s + bob),
                    rElbow = Offset(-0.03f * s, -0.50f * s),
                    rHand = Offset(-0.20f * s, -0.44f * s),
                    lKnee = Offset(-0.04f * s + legSwing * 0.6f, -0.18f * s),
                    lFoot = Offset(-0.06f * s + legSwing, -0.02f * s + (sin(cyc).coerceAtLeast(0f)) * 0.08f * s),
                    rKnee = Offset(0.04f * s - legSwing * 0.6f, -0.18f * s),
                    rFoot = Offset(0.06f * s - legSwing, -0.02f * s + ((-sin(cyc)).coerceAtLeast(0f)) * 0.08f * s),
                    weaponAngleDeg = if (stance == WeaponStanceStyle.SAMURAI_LOW) 168f else 160f
                )
            }
            WeaponStanceStyle.REAPER_FLOAT -> {
                val floatY = -0.07f * s + sin(time * 5.2f) * 0.025f * s
                StickPose(
                    head = Offset(0.13f * s, -0.76f * s + floatY),
                    neck = Offset(0.07f * s, -0.64f * s + floatY),
                    hip = Offset(-0.05f * s, -0.38f * s + floatY),
                    lShoulder = Offset(0.01f * s, -0.62f * s + floatY),
                    lElbow = Offset(-0.10f * s, -0.52f * s + floatY),
                    lHand = Offset(-0.18f * s, -0.46f * s + floatY),
                    rShoulder = Offset(0.10f * s, -0.62f * s + floatY),
                    rElbow = Offset(0.20f * s, -0.52f * s + floatY),
                    rHand = Offset(0.24f * s, -0.58f * s + floatY),
                    lKnee = Offset(-0.13f * s, -0.22f * s + floatY),
                    lFoot = Offset(-0.24f * s, -0.07f * s + floatY),
                    rKnee = Offset(-0.04f * s, -0.24f * s + floatY),
                    rFoot = Offset(-0.16f * s, -0.11f * s + floatY),
                    weaponAngleDeg = -55f
                )
            }
            WeaponStanceStyle.HEAVY_SHOULDER -> {
                val cyc = time * 10.5f
                val legSwing = sin(cyc) * 0.19f * s
                val bob = kotlin.math.abs(sin(cyc)) * 0.032f * s
                StickPose(
                    head = Offset(0.09f * s, -0.75f * s + bob),
                    neck = Offset(0.04f * s, -0.63f * s + bob),
                    hip = Offset(-0.03f * s, -0.36f * s),
                    lShoulder = Offset(-0.02f * s, -0.61f * s + bob),
                    lElbow = Offset(0.08f * s, -0.54f * s),
                    lHand = Offset(0.16f * s, -0.62f * s),
                    rShoulder = Offset(0.08f * s, -0.61f * s + bob),
                    rElbow = Offset(0.03f * s, -0.72f * s + bob),
                    rHand = Offset(-0.06f * s, -0.68f * s + bob),
                    lKnee = Offset(-0.04f * s + legSwing * 0.6f, -0.18f * s),
                    lFoot = Offset(-0.06f * s + legSwing, -0.01f * s + (sin(cyc).coerceAtLeast(0f)) * 0.05f * s),
                    rKnee = Offset(0.04f * s - legSwing * 0.6f, -0.18f * s),
                    rFoot = Offset(0.06f * s - legSwing, -0.01f * s + ((-sin(cyc)).coerceAtLeast(0f)) * 0.05f * s),
                    weaponAngleDeg = -138f
                )
            }
            WeaponStanceStyle.GUNSLINGER -> {
                val cyc = time * 14f
                val legSwing = sin(cyc) * 0.22f * s
                val bob = kotlin.math.abs(sin(cyc)) * 0.022f * s
                StickPose(
                    head = Offset(0.09f * s, -0.77f * s + bob),
                    neck = Offset(0.05f * s, -0.65f * s + bob),
                    hip = Offset(-0.03f * s, -0.37f * s),
                    lShoulder = Offset(0.00f * s, -0.63f * s + bob),
                    lElbow = Offset(0.12f * s, -0.58f * s),
                    lHand = Offset(0.25f * s, -0.60f * s),
                    rShoulder = Offset(0.08f * s, -0.63f * s + bob),
                    rElbow = Offset(0.20f * s, -0.57f * s),
                    rHand = Offset(0.33f * s, -0.57f * s),
                    lKnee = Offset(-0.04f * s + legSwing * 0.6f, -0.19f * s),
                    lFoot = Offset(-0.06f * s + legSwing, -0.02f * s + (sin(cyc).coerceAtLeast(0f)) * 0.06f * s),
                    rKnee = Offset(0.04f * s - legSwing * 0.6f, -0.19f * s),
                    rFoot = Offset(0.06f * s - legSwing, -0.02f * s + ((-sin(cyc)).coerceAtLeast(0f)) * 0.06f * s),
                    weaponAngleDeg = 2f
                )
            }
            WeaponStanceStyle.VANGUARD -> {
                val cyc = time * 12f
                val legSwing = sin(cyc) * 0.20f * s
                val bob = kotlin.math.abs(sin(cyc)) * 0.026f * s
                StickPose(
                    head = Offset(0.11f * s, -0.74f * s + bob),
                    neck = Offset(0.06f * s, -0.62f * s + bob),
                    hip = Offset(-0.04f * s, -0.36f * s),
                    lShoulder = Offset(0.08f * s, -0.60f * s + bob),
                    lElbow = Offset(0.20f * s, -0.54f * s),
                    lHand = Offset(0.28f * s, -0.56f * s),
                    rShoulder = Offset(0.00f * s, -0.60f * s + bob),
                    rElbow = Offset(-0.10f * s, -0.49f * s),
                    rHand = Offset(0.06f * s, -0.46f * s),
                    lKnee = Offset(-0.04f * s + legSwing * 0.6f, -0.18f * s),
                    lFoot = Offset(-0.06f * s + legSwing, -0.02f * s + (sin(cyc).coerceAtLeast(0f)) * 0.06f * s),
                    rKnee = Offset(0.04f * s - legSwing * 0.6f, -0.18f * s),
                    rFoot = Offset(0.06f * s - legSwing, -0.02f * s + ((-sin(cyc)).coerceAtLeast(0f)) * 0.06f * s),
                    weaponAngleDeg = -38f
                )
            }
            WeaponStanceStyle.FERAL_PROWL -> {
                val cyc = time * 16.5f
                val legSwing = sin(cyc) * 0.25f * s
                val armSwing = cos(cyc) * 0.14f * s
                val bob = kotlin.math.abs(sin(cyc)) * 0.025f * s
                StickPose(
                    head = Offset(0.20f * s, -0.63f * s + bob),
                    neck = Offset(0.11f * s, -0.53f * s + bob),
                    hip = Offset(-0.07f * s, -0.33f * s),
                    lShoulder = Offset(0.05f * s, -0.52f * s + bob),
                    lElbow = Offset(0.14f * s - armSwing * 0.4f, -0.41f * s),
                    lHand = Offset(0.26f * s - armSwing, -0.37f * s),
                    rShoulder = Offset(0.13f * s, -0.52f * s + bob),
                    rElbow = Offset(0.22f * s + armSwing * 0.4f, -0.41f * s),
                    rHand = Offset(0.32f * s + armSwing, -0.39f * s),
                    lKnee = Offset(-0.05f * s + legSwing * 0.6f, -0.17f * s),
                    lFoot = Offset(-0.07f * s + legSwing, -0.02f * s + (sin(cyc).coerceAtLeast(0f)) * 0.07f * s),
                    rKnee = Offset(0.04f * s - legSwing * 0.6f, -0.17f * s),
                    rFoot = Offset(0.06f * s - legSwing, -0.02f * s + ((-sin(cyc)).coerceAtLeast(0f)) * 0.07f * s),
                    weaponAngleDeg = 18f
                )
            }
            WeaponStanceStyle.BOXER -> {
                val cyc = time * 15f
                val legSwing = sin(cyc) * 0.23f * s
                val armSwing = cos(cyc) * 0.14f * s
                val bob = kotlin.math.abs(sin(cyc)) * 0.028f * s
                StickPose(
                    head = Offset(0.12f * s, -0.75f * s + bob),
                    neck = Offset(0.07f * s, -0.63f * s + bob),
                    hip = Offset(-0.04f * s, -0.37f * s),
                    lShoulder = Offset(0.02f * s, -0.61f * s + bob),
                    lElbow = Offset(0.10f * s - armSwing * 0.3f, -0.50f * s),
                    lHand = Offset(0.18f * s - armSwing * 0.6f, -0.62f * s),
                    rShoulder = Offset(0.09f * s, -0.61f * s + bob),
                    rElbow = Offset(0.16f * s + armSwing * 0.3f, -0.50f * s),
                    rHand = Offset(0.24f * s + armSwing * 0.6f, -0.60f * s),
                    lKnee = Offset(-0.04f * s + legSwing * 0.6f, -0.19f * s),
                    lFoot = Offset(-0.06f * s + legSwing, -0.02f * s + (sin(cyc).coerceAtLeast(0f)) * 0.07f * s),
                    rKnee = Offset(0.04f * s - legSwing * 0.6f, -0.19f * s),
                    rFoot = Offset(0.06f * s - legSwing, -0.02f * s + ((-sin(cyc)).coerceAtLeast(0f)) * 0.07f * s),
                    weaponAngleDeg = -22f
                )
            }
        }
        FighterAction.JUMP -> when (stance) {
            WeaponStanceStyle.NINJA_SLANT, WeaponStanceStyle.FERAL_PROWL -> StickPose(
                head = Offset(0.10f * s, -0.76f * s),
                neck = Offset(0.06f * s, -0.64f * s),
                hip = Offset(-0.02f * s, -0.42f * s),
                lShoulder = Offset(0.00f * s, -0.62f * s),
                lElbow = Offset(-0.14f * s, -0.58f * s),
                lHand = Offset(-0.26f * s, -0.56f * s),
                rShoulder = Offset(0.10f * s, -0.62f * s),
                rElbow = Offset(0.22f * s, -0.54f * s),
                rHand = Offset(0.16f * s, -0.44f * s),
                lKnee = Offset(0.08f * s, -0.28f * s),
                lFoot = Offset(-0.08f * s, -0.16f * s),
                rKnee = Offset(0.20f * s, -0.32f * s),
                rFoot = Offset(0.06f * s, -0.18f * s),
                weaponAngleDeg = 148f
            )
            WeaponStanceStyle.HEAVY_SHOULDER -> StickPose(
                head = Offset(0.04f * s, -0.79f * s),
                neck = Offset(0.02f * s, -0.67f * s),
                hip = Offset(-0.02f * s, -0.40f * s),
                lShoulder = Offset(-0.04f * s, -0.65f * s),
                lElbow = Offset(0.08f * s, -0.58f * s),
                lHand = Offset(0.16f * s, -0.66f * s),
                rShoulder = Offset(0.07f * s, -0.65f * s),
                rElbow = Offset(0.03f * s, -0.76f * s),
                rHand = Offset(-0.06f * s, -0.70f * s),
                lKnee = Offset(-0.12f * s, -0.24f * s),
                lFoot = Offset(-0.18f * s, -0.06f * s),
                rKnee = Offset(0.16f * s, -0.25f * s),
                rFoot = Offset(0.12f * s, -0.07f * s),
                weaponAngleDeg = -130f
            )
            else -> StickPose(
                head = Offset(0.06f * s, -0.79f * s),
                neck = Offset(0.03f * s, -0.67f * s),
                hip = Offset(-0.02f * s, -0.41f * s),
                lShoulder = Offset(-0.03f * s, -0.65f * s),
                lElbow = Offset(-0.16f * s, -0.58f * s),
                lHand = Offset(-0.20f * s, -0.72f * s),
                rShoulder = Offset(0.08f * s, -0.65f * s),
                rElbow = Offset(0.18f * s, -0.56f * s),
                rHand = Offset(0.24f * s, -0.68f * s),
                lKnee = Offset(-0.10f * s, -0.24f * s),
                lFoot = Offset(-0.18f * s, -0.08f * s),
                rKnee = Offset(0.16f * s, -0.26f * s),
                rFoot = Offset(0.08f * s, -0.10f * s),
                weaponAngleDeg = if (stance == WeaponStanceStyle.GUNSLINGER) 0f else -50f
            )
        }
        FighterAction.DASH -> when (stance) {
            WeaponStanceStyle.VANGUARD, WeaponStanceStyle.HEAVY_SHOULDER -> StickPose(
                head = Offset(0.18f * s, -0.69f * s),
                neck = Offset(0.10f * s, -0.58f * s),
                hip = Offset(-0.07f * s, -0.35f * s),
                lShoulder = Offset(0.12f * s, -0.56f * s),
                lElbow = Offset(0.24f * s, -0.54f * s),
                lHand = Offset(0.32f * s, -0.56f * s),
                rShoulder = Offset(0.04f * s, -0.56f * s),
                rElbow = Offset(-0.08f * s, -0.50f * s),
                rHand = Offset(-0.18f * s, -0.48f * s),
                lKnee = Offset(-0.20f * s, -0.18f * s),
                lFoot = Offset(-0.32f * s, -0.02f * s),
                rKnee = Offset(0.14f * s, -0.18f * s),
                rFoot = Offset(0.26f * s, 0f),
                weaponAngleDeg = -135f
            )
            else -> StickPose(
                head = Offset(0.22f * s, -0.66f * s),
                neck = Offset(0.13f * s, -0.56f * s),
                hip = Offset(-0.08f * s, -0.35f * s),
                lShoulder = Offset(0.07f * s, -0.55f * s),
                lElbow = Offset(-0.09f * s, -0.49f * s),
                lHand = Offset(-0.24f * s, -0.44f * s),
                rShoulder = Offset(0.15f * s, -0.54f * s),
                rElbow = Offset(-0.02f * s, -0.48f * s),
                rHand = Offset(-0.20f * s, -0.41f * s),
                lKnee = Offset(-0.21f * s, -0.18f * s),
                lFoot = Offset(-0.33f * s, -0.02f * s),
                rKnee = Offset(0.13f * s, -0.17f * s),
                rFoot = Offset(0.24f * s, 0f),
                weaponAngleDeg = if (stance == WeaponStanceStyle.REAPER_FLOAT) -60f else 165f
            )
        }
        FighterAction.BLOCK -> {
            StickPose(
                head = Offset(-0.03f * s, -0.70f * s),
                neck = Offset(-0.02f * s, -0.59f * s),
                hip = Offset(-0.05f * s, -0.33f * s),
                lShoulder = Offset(-0.05f * s, -0.58f * s),
                lElbow = Offset(0.11f * s, -0.53f * s),
                lHand = Offset(0.16f * s, -0.70f * s),
                rShoulder = Offset(0.06f * s, -0.57f * s),
                rElbow = Offset(0.17f * s, -0.51f * s),
                rHand = Offset(0.20f * s, -0.68f * s),
                lKnee = Offset(-0.16f * s, -0.17f * s),
                lFoot = Offset(-0.22f * s, 0f),
                rKnee = Offset(0.15f * s, -0.17f * s),
                rFoot = Offset(0.21f * s, 0f),
                weaponAngleDeg = -85f
            )
        }
        FighterAction.LIGHT_ATTACK -> {
            val thrust = sin(prog * PI.toFloat()).coerceIn(0f, 1f)
            StickPose(
                head = Offset(0.10f * s, -0.76f * s),
                neck = Offset(0.06f * s, -0.64f * s),
                hip = Offset(-0.03f * s, -0.37f * s),
                lShoulder = Offset(0.00f * s, -0.62f * s),
                lElbow = Offset(-0.12f * s, -0.51f * s),
                lHand = Offset(-0.05f * s, -0.46f * s),
                rShoulder = Offset(0.10f * s, -0.62f * s),
                rElbow = Offset(0.22f * s + thrust * 0.14f * s, -0.60f * s),
                rHand = Offset(0.32f * s + thrust * 0.25f * s, -0.59f * s),
                lKnee = Offset(-0.16f * s, -0.19f * s),
                lFoot = Offset(-0.24f * s, 0f),
                rKnee = Offset(0.18f * s, -0.19f * s),
                rFoot = Offset(0.26f * s, 0f),
                weaponAngleDeg = -8f + thrust * 20f
            )
        }
        FighterAction.LIGHT_COMBO_2 -> {
            // Dynamic roundhouse high kick + reverse slash
            val ext = sin(prog * PI.toFloat()).coerceIn(0f, 1f)
            StickPose(
                head = Offset(-0.08f * s, -0.76f * s),
                neck = Offset(-0.05f * s, -0.64f * s),
                hip = Offset(0.02f * s, -0.40f * s),
                lShoulder = Offset(-0.10f * s, -0.62f * s),
                lElbow = Offset(-0.22f * s, -0.54f * s),
                lHand = Offset(-0.26f * s, -0.44f * s),
                rShoulder = Offset(0.04f * s, -0.62f * s),
                rElbow = Offset(0.16f * s, -0.68f * s),
                rHand = Offset(0.28f * s, -0.74f * s),
                lKnee = Offset(-0.03f * s, -0.20f * s),
                lFoot = Offset(-0.06f * s, 0f),
                rKnee = Offset(0.16f * s + ext * 0.12f * s, -0.48f * s - ext * 0.08f * s),
                rFoot = Offset(0.28f * s + ext * 0.26f * s, -0.54f * s - ext * 0.14f * s),
                weaponAngleDeg = -48f + ext * 70f
            )
        }
        FighterAction.LIGHT_COMBO_3 -> {
            // Explosive rising launcher kick + heavy overhead arc
            val launch = sin(prog * PI.toFloat()).coerceIn(0f, 1f)
            StickPose(
                head = Offset(-0.06f * s, -0.82f * s - launch * 0.05f * s),
                neck = Offset(-0.04f * s, -0.69f * s - launch * 0.04f * s),
                hip = Offset(0.03f * s, -0.44f * s),
                lShoulder = Offset(-0.12f * s, -0.66f * s),
                lElbow = Offset(-0.20f * s, -0.52f * s),
                lHand = Offset(-0.14f * s, -0.42f * s),
                rShoulder = Offset(0.06f * s, -0.67f * s),
                rElbow = Offset(0.20f * s, -0.74f * s - launch * 0.10f * s),
                rHand = Offset(0.32f * s, -0.84f * s - launch * 0.14f * s),
                lKnee = Offset(-0.06f * s, -0.22f * s),
                lFoot = Offset(-0.10f * s, 0f),
                rKnee = Offset(0.20f * s, -0.58f * s - launch * 0.12f * s),
                rFoot = Offset(0.34f * s + launch * 0.18f * s, -0.76f * s - launch * 0.18f * s),
                weaponAngleDeg = -95f + launch * 45f
            )
        }
        FighterAction.AIR_ATTACK -> {
            // Flying angled dive-kick / aerial slash
            StickPose(
                head = Offset(-0.14f * s, -0.72f * s),
                neck = Offset(-0.10f * s, -0.60f * s),
                hip = Offset(-0.02f * s, -0.38f * s),
                lShoulder = Offset(-0.16f * s, -0.58f * s),
                lElbow = Offset(-0.28f * s, -0.54f * s),
                lHand = Offset(-0.34f * s, -0.62f * s),
                rShoulder = Offset(-0.02f * s, -0.58f * s),
                rElbow = Offset(0.14f * s, -0.52f * s),
                rHand = Offset(0.32f * s, -0.44f * s),
                lKnee = Offset(-0.12f * s, -0.22f * s),
                lFoot = Offset(-0.24f * s, -0.14f * s),
                rKnee = Offset(0.18f * s, -0.28f * s),
                rFoot = Offset(0.42f * s, -0.16f * s),
                weaponAngleDeg = 28f
            )
        }
        FighterAction.HEAVY_ATTACK -> {
            val swing = (prog * 1.2f).coerceIn(0f, 1f)
            val handY = (-0.88f + swing * 0.54f) * s
            val handX = (0.12f + sin(swing * PI.toFloat()) * 0.34f) * s
            StickPose(
                head = Offset(0.12f * s, -0.74f * s),
                neck = Offset(0.07f * s, -0.62f * s),
                hip = Offset(-0.04f * s, -0.35f * s),
                lShoulder = Offset(0.02f * s, -0.60f * s),
                lElbow = Offset(0.14f * s, -0.54f * s),
                lHand = Offset(handX - 0.04f * s, handY),
                rShoulder = Offset(0.10f * s, -0.60f * s),
                rElbow = Offset(handX * 0.65f, (handY - 0.60f * s) * 0.5f),
                rHand = Offset(handX, handY),
                lKnee = Offset(-0.17f * s, -0.18f * s),
                lFoot = Offset(-0.26f * s, 0f),
                rKnee = Offset(0.20f * s, -0.18f * s),
                rFoot = Offset(0.28f * s, 0f),
                weaponAngleDeg = -105f + swing * 165f
            )
        }
        FighterAction.UPPERCUT -> {
            val rise = sin(prog * PI.toFloat()).coerceIn(0f, 1f)
            StickPose(
                head = Offset(0.06f * s, -0.80f * s - rise * 0.05f * s),
                neck = Offset(0.03f * s, -0.68f * s - rise * 0.04f * s),
                hip = Offset(-0.02f * s, -0.39f * s),
                lShoulder = Offset(-0.03f * s, -0.66f * s),
                lElbow = Offset(-0.14f * s, -0.52f * s),
                lHand = Offset(-0.08f * s, -0.43f * s),
                rShoulder = Offset(0.08f * s, -0.66f * s),
                rElbow = Offset(0.20f * s, -0.62f * s - rise * 0.14f * s),
                rHand = Offset(0.24f * s, -0.75f * s - rise * 0.24f * s),
                lKnee = Offset(-0.13f * s, -0.20f * s),
                lFoot = Offset(-0.20f * s, 0f),
                rKnee = Offset(0.15f * s, -0.20f * s),
                rFoot = Offset(0.18f * s, 0f),
                weaponAngleDeg = -85f
            )
        }
        FighterAction.SIGNATURE, FighterAction.FINISHER -> {
            val burst = sin(prog * PI.toFloat()).coerceIn(0f, 1f)
            StickPose(
                head = Offset(0.14f * s, -0.72f * s),
                neck = Offset(0.08f * s, -0.61f * s),
                hip = Offset(-0.05f * s, -0.35f * s),
                lShoulder = Offset(0.02f * s, -0.59f * s),
                lElbow = Offset(-0.14f * s, -0.54f * s),
                lHand = Offset(-0.22f * s, -0.50f * s),
                rShoulder = Offset(0.12f * s, -0.59f * s),
                rElbow = Offset(0.26f * s + burst * 0.14f * s, -0.58f * s),
                rHand = Offset(0.42f * s + burst * 0.20f * s, -0.58f * s),
                lKnee = Offset(-0.19f * s, -0.17f * s),
                lFoot = Offset(-0.29f * s, 0f),
                rKnee = Offset(0.22f * s, -0.17f * s),
                rFoot = Offset(0.31f * s, 0f),
                weaponAngleDeg = -5f + burst * 40f
            )
        }
        FighterAction.HITSTUN -> {
            StickPose(
                head = Offset(-0.13f * s, -0.72f * s),
                neck = Offset(-0.08f * s, -0.61f * s),
                hip = Offset(0.02f * s, -0.36f * s),
                lShoulder = Offset(-0.10f * s, -0.59f * s),
                lElbow = Offset(-0.22f * s, -0.50f * s),
                lHand = Offset(-0.28f * s, -0.41f * s),
                rShoulder = Offset(-0.02f * s, -0.59f * s),
                rElbow = Offset(0.10f * s, -0.48f * s),
                rHand = Offset(0.14f * s, -0.38f * s),
                lKnee = Offset(-0.12f * s, -0.18f * s),
                lFoot = Offset(-0.18f * s, 0f),
                rKnee = Offset(0.14f * s, -0.18f * s),
                rFoot = Offset(0.20f * s, 0f),
                weaponAngleDeg = 45f
            )
        }
        FighterAction.KNOCKDOWN -> {
            StickPose(
                head = Offset(-0.40f * s, -0.12f * s),
                neck = Offset(-0.29f * s, -0.10f * s),
                hip = Offset(0.02f * s, -0.08f * s),
                lShoulder = Offset(-0.29f * s, -0.12f * s),
                lElbow = Offset(-0.37f * s, -0.04f * s),
                lHand = Offset(-0.46f * s, -0.02f * s),
                rShoulder = Offset(-0.25f * s, -0.09f * s),
                rElbow = Offset(-0.14f * s, -0.04f * s),
                rHand = Offset(-0.04f * s, -0.02f * s),
                lKnee = Offset(0.18f * s, -0.10f * s),
                lFoot = Offset(0.34f * s, -0.02f * s),
                rKnee = Offset(0.22f * s, -0.07f * s),
                rFoot = Offset(0.38f * s, -0.02f * s),
                weaponAngleDeg = 85f
            )
        }
        FighterAction.VICTORY -> {
            val cheer = sin(time * 5f) * 0.02f * s
            StickPose(
                head = Offset(0f, -0.82f * s),
                neck = Offset(0f, -0.69f * s),
                hip = Offset(0f, -0.40f * s),
                lShoulder = Offset(-0.07f * s, -0.67f * s),
                lElbow = Offset(-0.18f * s, -0.78f * s),
                lHand = Offset(-0.20f * s, -0.92f * s + cheer),
                rShoulder = Offset(0.07f * s, -0.67f * s),
                rElbow = Offset(0.18f * s, -0.80f * s),
                rHand = Offset(0.22f * s, -0.96f * s - cheer),
                lKnee = Offset(-0.12f * s, -0.20f * s),
                lFoot = Offset(-0.17f * s, 0f),
                rKnee = Offset(0.12f * s, -0.20f * s),
                rFoot = Offset(0.17f * s, 0f),
                weaponAngleDeg = -90f
            )
        }
    }
}

private fun DrawScope.drawAura(
    aura: AuraType,
    glow: Color,
    center: Offset,
    scale: Float,
    time: Float,
    highGraphics: Boolean
) {
    if (aura == AuraType.NONE) return
    val pulse = 0.90f + 0.10f * sin(time * 7f)
    val radius = scale * 0.56f * pulse
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(glow.copy(alpha = if (highGraphics) 0.26f else 0.16f), Color.Transparent),
            center = center,
            radius = radius
        ),
        radius = radius,
        center = center
    )
    if (!highGraphics) return

    when (aura) {
        AuraType.FLAME, AuraType.SOLAR -> {
            for (i in 0 until 5) {
                val offsetAngle = i * 1.25f + time * 4.5f
                val rise = ((time * 1.4f + i * 0.21f) % 1f)
                val fx = center.x + sin(offsetAngle) * scale * 0.18f
                val fy = center.y + scale * (0.20f - rise * 0.72f)
                drawCircle(
                    color = glow.copy(alpha = (1f - rise) * 0.42f),
                    radius = scale * (0.045f * (1f - rise * 0.5f)),
                    center = Offset(fx, fy)
                )
            }
        }
        AuraType.LIGHTNING, AuraType.CYBER -> {
            val pts = 4
            for (i in 0 until pts) {
                val a = time * 6f + i * (PI.toFloat() / 2f)
                val r1 = scale * 0.24f
                val r2 = scale * 0.36f
                val p1 = Offset(center.x + cos(a) * r1, center.y - scale * 0.1f + sin(a) * r1)
                val p2 = Offset(center.x + cos(a + 0.4f) * r2, center.y - scale * 0.1f + sin(a + 0.4f) * r2)
                drawLine(glow.copy(alpha = 0.55f), p1, p2, strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
            }
        }
        AuraType.GRAVITY -> {
            // Orbiting pink/violet gravity rings & suspended debris cubes
            drawOval(
                color = glow.copy(alpha = 0.42f),
                topLeft = Offset(center.x - scale * 0.36f, center.y - scale * 0.08f),
                size = Size(scale * 0.72f, scale * 0.16f),
                style = Stroke(width = 1.8.dp.toPx())
            )
            for (i in 0 until 4) {
                val a = time * 3.4f + i * (PI.toFloat() / 2f)
                val ox = center.x + cos(a) * scale * 0.33f
                val oy = center.y - scale * 0.16f + sin(a * 1.5f) * scale * 0.18f
                drawRect(
                    color = if (i % 2 == 0) glow.copy(alpha = 0.8f) else Color(0xFFC084FC).copy(alpha = 0.8f),
                    topLeft = Offset(ox - scale * 0.025f, oy - scale * 0.025f),
                    size = Size(scale * 0.05f, scale * 0.05f)
                )
            }
        }
        AuraType.VOID, AuraType.FROST, AuraType.WIND -> {
            for (i in 0 until 3) {
                val a = time * 4f + i * 2.1f
                val ox = center.x + cos(a) * scale * 0.28f
                val oy = center.y - scale * 0.12f + sin(a) * scale * 0.28f
                drawCircle(
                    color = glow.copy(alpha = 0.45f),
                    radius = scale * 0.028f,
                    center = Offset(ox, oy)
                )
            }
        }
        AuraType.NONE -> Unit
    }
}

private fun DrawScope.drawHeadgear(
    headgear: HeadgearType,
    headCenter: Offset,
    r: Float,
    facing: Float,
    accent: Color,
    glow: Color,
    time: Float
) {
    when (headgear) {
        HeadgearType.NONE -> Unit
        HeadgearType.HEADBAND_FLOW -> {
            drawLine(
                color = accent,
                start = Offset(headCenter.x - r * 0.98f, headCenter.y - r * 0.28f),
                end = Offset(headCenter.x + r * 0.98f, headCenter.y - r * 0.28f),
                strokeWidth = (r * 0.28f).coerceAtLeast(2.5f),
                cap = StrokeCap.Butt
            )
            val w1 = sin(time * 8f) * r * 0.32f
            val w2 = cos(time * 9.5f) * r * 0.26f
            val tailPath = Path().apply {
                moveTo(headCenter.x - facing * r * 0.9f, headCenter.y - r * 0.34f)
                lineTo(headCenter.x - facing * r * 2.0f, headCenter.y - r * 0.12f + w1)
                lineTo(headCenter.x - facing * r * 2.6f, headCenter.y + r * 0.08f + w2)
                lineTo(headCenter.x - facing * r * 1.9f, headCenter.y + r * 0.10f + w1)
                lineTo(headCenter.x - facing * r * 0.9f, headCenter.y - r * 0.18f)
                close()
            }
            drawPath(tailPath, color = accent)
        }
        HeadgearType.SAMURAI_HORNS -> {
            val crest = Path().apply {
                moveTo(headCenter.x, headCenter.y - r * 0.95f)
                lineTo(headCenter.x - facing * r * 0.95f, headCenter.y - r * 1.85f)
                lineTo(headCenter.x - facing * r * 0.35f, headCenter.y - r * 1.0f)
                lineTo(headCenter.x + facing * r * 0.45f, headCenter.y - r * 1.0f)
                lineTo(headCenter.x + facing * r * 1.05f, headCenter.y - r * 1.85f)
                close()
            }
            drawPath(crest, color = accent)
        }
        HeadgearType.CYBER_VISOR -> {
            val visor = Path().apply {
                moveTo(headCenter.x + facing * r * 0.15f, headCenter.y - r * 0.32f)
                lineTo(headCenter.x + facing * r * 1.06f, headCenter.y - r * 0.25f)
                lineTo(headCenter.x + facing * r * 0.98f, headCenter.y + r * 0.06f)
                lineTo(headCenter.x + facing * r * 0.10f, headCenter.y - r * 0.05f)
                close()
            }
            drawPath(visor, color = glow)
        }
        HeadgearType.NINJA_HOOD -> {
            drawArc(
                color = accent,
                startAngle = 190f,
                sweepAngle = 160f,
                useCenter = false,
                topLeft = Offset(headCenter.x - r * 1.02f, headCenter.y - r * 1.02f),
                size = Size(r * 2.04f, r * 2.04f),
                style = Stroke(width = (r * 0.22f).coerceAtLeast(2f))
            )
        }
        HeadgearType.CROWN -> {
            val baseY = headCenter.y - r * 0.92f
            val path = Path().apply {
                moveTo(headCenter.x - r * 0.78f, baseY)
                lineTo(headCenter.x - r * 0.85f, baseY - r * 0.78f)
                lineTo(headCenter.x - r * 0.32f, baseY - r * 0.32f)
                lineTo(headCenter.x, baseY - r * 0.95f)
                lineTo(headCenter.x + r * 0.32f, baseY - r * 0.32f)
                lineTo(headCenter.x + r * 0.85f, baseY - r * 0.78f)
                lineTo(headCenter.x + r * 0.78f, baseY)
                close()
            }
            drawPath(path, color = Color(0xFFF4A261))
        }
        HeadgearType.HALO -> {
            drawOval(
                color = glow,
                topLeft = Offset(headCenter.x - r * 0.92f, headCenter.y - r * 1.60f),
                size = Size(r * 1.84f, r * 0.34f),
                style = Stroke(width = (r * 0.18f).coerceAtLeast(2f))
            )
        }
        HeadgearType.ONI_MASK -> {
            val jaw = Path().apply {
                moveTo(headCenter.x + facing * r * 0.12f, headCenter.y + r * 0.05f)
                lineTo(headCenter.x + facing * r * 0.96f, headCenter.y + r * 0.08f)
                lineTo(headCenter.x + facing * r * 0.78f, headCenter.y + r * 0.65f)
                lineTo(headCenter.x + facing * r * 0.18f, headCenter.y + r * 0.55f)
                close()
            }
            drawPath(jaw, color = accent)
            val horn = Path().apply {
                moveTo(headCenter.x + facing * r * 0.35f, headCenter.y - r * 0.75f)
                lineTo(headCenter.x + facing * r * 1.05f, headCenter.y - r * 1.48f)
                lineTo(headCenter.x + facing * r * 0.65f, headCenter.y - r * 0.72f)
                close()
            }
            drawPath(horn, color = accent)
        }
        HeadgearType.Z_MARK -> {
            // Glowing 'Z' crest directly on Zavalon's forehead!
            val zx = headCenter.x + facing * r * 0.22f
            val zy = headCenter.y - r * 0.46f
            val zw = r * 0.44f
            val zh = r * 0.36f
            val zPath = Path().apply {
                moveTo(zx - zw * 0.5f, zy - zh * 0.5f)
                lineTo(zx + zw * 0.5f, zy - zh * 0.5f)
                lineTo(zx - zw * 0.5f, zy + zh * 0.5f)
                lineTo(zx + zw * 0.5f, zy + zh * 0.5f)
            }
            drawPath(zPath, color = glow, style = Stroke(width = (r * 0.22f).coerceAtLeast(2.2f), cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(zPath, color = Color.White, style = Stroke(width = (r * 0.08f).coerceAtLeast(1f), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        HeadgearType.RIBBON_BOW -> {
            // Lilly's iconic bow perched neatly on top of her head!
            val bx = headCenter.x - facing * r * 0.10f
            val by = headCenter.y - r * 0.98f
            val leftWing = Path().apply {
                moveTo(bx, by)
                lineTo(bx - r * 0.78f, by - r * 0.45f)
                lineTo(bx - r * 0.66f, by + r * 0.24f)
                close()
            }
            val rightWing = Path().apply {
                moveTo(bx, by)
                lineTo(bx + r * 0.78f, by - r * 0.45f)
                lineTo(bx + r * 0.66f, by + r * 0.24f)
                close()
            }
            drawPath(leftWing, color = accent)
            drawPath(rightWing, color = accent)
            drawCircle(color = glow, radius = r * 0.22f, center = Offset(bx, by))
        }
    }
}

private fun DrawScope.drawEquippedAccessory(
    accessory: AccessoryItem,
    nativeHeadgear: HeadgearType,
    headPos: Offset,
    neckPos: Offset,
    r: Float,
    facing: Float,
    time: Float
) {
    when (accessory) {
        AccessoryItem.NONE -> Unit
        AccessoryItem.LILLY_BOW -> if (nativeHeadgear != HeadgearType.RIBBON_BOW) {
            drawHeadgear(HeadgearType.RIBBON_BOW, headPos, r, facing, accessory.accentColor, Color(0xFF9333EA), time)
        }
        AccessoryItem.Z_CREST -> if (nativeHeadgear != HeadgearType.Z_MARK) {
            drawHeadgear(HeadgearType.Z_MARK, headPos, r, facing, accessory.accentColor, accessory.accentColor, time)
        }
        AccessoryItem.GOLD_CROWN -> if (nativeHeadgear != HeadgearType.CROWN) {
            drawHeadgear(HeadgearType.CROWN, headPos, r, facing, accessory.accentColor, accessory.accentColor, time)
        }
        AccessoryItem.CYBER_SHADES -> if (nativeHeadgear != HeadgearType.CYBER_VISOR) {
            drawHeadgear(HeadgearType.CYBER_VISOR, headPos, r, facing, accessory.accentColor, accessory.accentColor, time)
        }
        AccessoryItem.HALO_RING -> if (nativeHeadgear != HeadgearType.HALO) {
            drawHeadgear(HeadgearType.HALO, headPos, r, facing, accessory.accentColor, accessory.accentColor, time)
        }
        AccessoryItem.FLAME_SCARF -> {
            val w1 = sin(time * 9f) * r * 0.35f
            val scarf = Path().apply {
                moveTo(neckPos.x - facing * r * 0.2f, neckPos.y)
                lineTo(neckPos.x - facing * r * 1.9f, neckPos.y + r * 0.25f + w1)
                lineTo(neckPos.x - facing * r * 1.7f, neckPos.y + r * 0.55f + w1)
                lineTo(neckPos.x, neckPos.y + r * 0.25f)
                close()
            }
            drawPath(scarf, color = accessory.accentColor)
        }
    }
}

private fun DrawScope.drawWeapon(
    weapon: WeaponType,
    rHand: Offset,
    lHand: Offset,
    facing: Float,
    angleDeg: Float,
    scale: Float,
    primary: Color,
    accent: Color,
    glow: Color
) {
    val rad = Math.toRadians(angleDeg.toDouble()).toFloat()
    val dir = Offset(cos(rad) * facing, sin(rad))
    val perp = Offset(-dir.y, dir.x)
    val darkSteel = Color(0xFF1F2430)

    when (weapon) {
        WeaponType.FISTS -> Unit
        WeaponType.GAUNTLETS -> {
            val gloveR = Path().apply {
                moveTo(rHand.x - perp.x * scale * 0.032f, rHand.y - perp.y * scale * 0.032f)
                lineTo(rHand.x + dir.x * scale * 0.10f - perp.x * scale * 0.042f, rHand.y + dir.y * scale * 0.10f - perp.y * scale * 0.042f)
                lineTo(rHand.x + dir.x * scale * 0.10f + perp.x * scale * 0.042f, rHand.y + dir.y * scale * 0.10f + perp.y * scale * 0.042f)
                lineTo(rHand.x + perp.x * scale * 0.032f, rHand.y + perp.y * scale * 0.032f)
                close()
            }
            drawPath(gloveR, color = accent)
        }
        WeaponType.KATANA -> {
            val hiltStart = rHand - dir * (scale * 0.12f)
            val guard = rHand + dir * (scale * 0.02f)
            val tip = rHand + dir * (scale * 0.56f) - perp * (scale * 0.028f)
            val midBack = rHand + dir * (scale * 0.30f) - perp * (scale * 0.024f)
            val midEdge = rHand + dir * (scale * 0.30f) + perp * (scale * 0.012f)

            drawLine(darkSteel, hiltStart, guard, strokeWidth = scale * 0.022f, cap = StrokeCap.Butt)
            val blade = Path().apply {
                moveTo(guard.x - perp.x * scale * 0.014f, guard.y - perp.y * scale * 0.014f)
                lineTo(midBack.x, midBack.y)
                lineTo(tip.x, tip.y)
                lineTo(midEdge.x, midEdge.y)
                lineTo(guard.x + perp.x * scale * 0.014f, guard.y + perp.y * scale * 0.014f)
                close()
            }
            drawPath(blade, color = accent)
            drawLine(primary, guard - perp * (scale * 0.045f), guard + perp * (scale * 0.045f), strokeWidth = scale * 0.022f)
        }
        WeaponType.GREATSWORD -> {
            val hiltStart = rHand - dir * (scale * 0.15f)
            val guard = rHand + dir * (scale * 0.02f)
            val tip = rHand + dir * (scale * 0.70f)
            val blade = Path().apply {
                moveTo(guard.x - perp.x * scale * 0.036f, guard.y - perp.y * scale * 0.036f)
                lineTo(tip.x - dir.x * scale * 0.08f - perp.x * scale * 0.028f, tip.y - dir.y * scale * 0.08f - perp.y * scale * 0.028f)
                lineTo(tip.x, tip.y)
                lineTo(tip.x - dir.x * scale * 0.08f + perp.x * scale * 0.028f, tip.y - dir.y * scale * 0.08f + perp.y * scale * 0.028f)
                lineTo(guard.x + perp.x * scale * 0.036f, guard.y + perp.y * scale * 0.036f)
                close()
            }
            drawLine(darkSteel, hiltStart, guard, strokeWidth = scale * 0.026f)
            drawPath(blade, color = accent)
            drawLine(primary, guard - perp * (scale * 0.085f), guard + perp * (scale * 0.085f), strokeWidth = scale * 0.028f)
        }
        WeaponType.DUAL_BLADES -> {
            fun drawDagger(origin: Offset, d: Offset, c: Color) {
                val p = Offset(-d.y, d.x)
                val tip = origin + d * (scale * 0.40f)
                val path = Path().apply {
                    moveTo(origin.x - p.x * scale * 0.018f, origin.y - p.y * scale * 0.018f)
                    lineTo(tip.x, tip.y)
                    lineTo(origin.x + p.x * scale * 0.018f, origin.y + p.y * scale * 0.018f)
                    close()
                }
                drawPath(path, color = c)
            }
            drawDagger(rHand, dir, accent)
            drawDagger(lHand, Offset(-dir.x, dir.y), glow)
        }
        WeaponType.KUNAI -> {
            val tip = rHand + dir * (scale * 0.22f)
            val path = Path().apply {
                moveTo(rHand.x - perp.x * scale * 0.018f, rHand.y - perp.y * scale * 0.018f)
                lineTo(tip.x, tip.y)
                lineTo(rHand.x + perp.x * scale * 0.018f, rHand.y + perp.y * scale * 0.018f)
                close()
            }
            drawPath(path, color = accent)
            drawCircle(glow, radius = scale * 0.024f, center = rHand - dir * (scale * 0.04f), style = Stroke(width = 1.8.dp.toPx()))
        }
        WeaponType.SCYTHE -> {
            val shaftStart = rHand - dir * (scale * 0.20f)
            val shaftEnd = rHand + dir * (scale * 0.64f)
            val bladeTip = shaftEnd - perp * (scale * 0.30f) - dir * (scale * 0.14f)
            drawLine(darkSteel, shaftStart, shaftEnd, strokeWidth = scale * 0.024f, cap = StrokeCap.Round)
            val crescent = Path().apply {
                moveTo(shaftEnd.x, shaftEnd.y)
                quadraticTo(
                    shaftEnd.x - perp.x * scale * 0.24f + dir.x * scale * 0.06f,
                    shaftEnd.y - perp.y * scale * 0.24f + dir.y * scale * 0.06f,
                    bladeTip.x,
                    bladeTip.y
                )
                quadraticTo(
                    shaftEnd.x - perp.x * scale * 0.14f - dir.x * scale * 0.06f,
                    shaftEnd.y - perp.y * scale * 0.14f - dir.y * scale * 0.06f,
                    shaftEnd.x - dir.x * scale * 0.05f,
                    shaftEnd.y - dir.y * scale * 0.05f
                )
                close()
            }
            drawPath(crescent, color = accent)
        }
        WeaponType.PISTOLS -> {
            fun drawGun(origin: Offset) {
                val fDir = Offset(facing, 0f)
                val up = Offset(0f, -1f)
                val muzzle = origin + fDir * (scale * 0.15f) + up * (scale * 0.03f)
                drawLine(darkSteel, origin - up * (scale * 0.04f), origin + up * (scale * 0.02f), strokeWidth = scale * 0.024f)
                drawLine(accent, origin + up * (scale * 0.02f), muzzle, strokeWidth = scale * 0.030f, cap = StrokeCap.Butt)
            }
            drawGun(rHand)
            drawGun(lHand)
        }
        WeaponType.RAILGUN -> {
            val fDir = Offset(facing, 0f)
            val bodyStart = rHand - fDir * (scale * 0.14f)
            val barrelEnd = rHand + fDir * (scale * 0.44f)
            drawLine(darkSteel, bodyStart, barrelEnd, strokeWidth = scale * 0.052f, cap = StrokeCap.Butt)
            drawLine(glow, rHand, barrelEnd, strokeWidth = scale * 0.018f, cap = StrokeCap.Butt)
        }
        WeaponType.HAMMER -> {
            val handleEnd = rHand + dir * (scale * 0.54f)
            drawLine(darkSteel, rHand - dir * (scale * 0.14f), handleEnd, strokeWidth = scale * 0.026f, cap = StrokeCap.Round)
            val h1 = handleEnd - perp * (scale * 0.13f) - dir * (scale * 0.07f)
            val h2 = handleEnd + perp * (scale * 0.13f) - dir * (scale * 0.07f)
            val h3 = handleEnd + perp * (scale * 0.13f) + dir * (scale * 0.07f)
            val h4 = handleEnd - perp * (scale * 0.13f) + dir * (scale * 0.07f)
            val head = Path().apply {
                moveTo(h1.x, h1.y)
                lineTo(h2.x, h2.y)
                lineTo(h3.x, h3.y)
                lineTo(h4.x, h4.y)
                close()
            }
            drawPath(head, color = accent)
        }
        WeaponType.SHIELD_AXE -> {
            val axeEnd = rHand + dir * (scale * 0.44f)
            drawLine(darkSteel, rHand - dir * (scale * 0.10f), axeEnd, strokeWidth = scale * 0.024f)
            val axeBlade = Path().apply {
                moveTo(axeEnd.x, axeEnd.y)
                lineTo(axeEnd.x + perp.x * scale * 0.13f + dir.x * scale * 0.04f, axeEnd.y + perp.y * scale * 0.13f + dir.y * scale * 0.04f)
                lineTo(axeEnd.x + perp.x * scale * 0.10f - dir.x * scale * 0.09f, axeEnd.y + perp.y * scale * 0.10f - dir.y * scale * 0.09f)
                close()
            }
            drawPath(axeBlade, color = accent)
            // Kite shield on off-hand
            val shield = Path().apply {
                moveTo(lHand.x - scale * 0.06f, lHand.y - scale * 0.14f)
                lineTo(lHand.x + scale * 0.06f, lHand.y - scale * 0.14f)
                lineTo(lHand.x + scale * 0.07f, lHand.y + scale * 0.04f)
                lineTo(lHand.x, lHand.y + scale * 0.16f)
                lineTo(lHand.x - scale * 0.07f, lHand.y + scale * 0.04f)
                close()
            }
            drawPath(shield, color = primary)
            drawPath(shield, color = accent, style = Stroke(width = 1.6.dp.toPx()))
        }
        WeaponType.TONFA -> {
            drawLine(accent, rHand - dir * (scale * 0.16f), rHand + dir * (scale * 0.20f), strokeWidth = scale * 0.028f, cap = StrokeCap.Butt)
            drawLine(accent, lHand - dir * (scale * 0.14f), lHand + dir * (scale * 0.18f), strokeWidth = scale * 0.028f, cap = StrokeCap.Butt)
        }
        WeaponType.ORB_STAFF -> {
            val tip = rHand + dir * (scale * 0.50f)
            drawLine(darkSteel, rHand - dir * (scale * 0.14f), tip, strokeWidth = scale * 0.022f, cap = StrokeCap.Round)
            val d = scale * 0.062f
            val diamond = Path().apply {
                moveTo(tip.x, tip.y - d)
                lineTo(tip.x + d * 0.75f, tip.y)
                lineTo(tip.x, tip.y + d)
                lineTo(tip.x - d * 0.75f, tip.y)
                close()
            }
            drawPath(diamond, color = glow)
        }
        WeaponType.ENERGY_CLAWS -> {
            for (i in -1..1) {
                val offset = perp * (i * scale * 0.022f)
                val start = rHand + offset
                val end = rHand + dir * (scale * 0.22f) + offset * 0.6f
                drawLine(glow, start, end, strokeWidth = scale * 0.014f, cap = StrokeCap.Round)
            }
        }
        WeaponType.TURTLE_GUN -> {
            val fDir = Offset(facing, 0f)
            val shellGreen = Color(0xFF22C55E)
            val shellGold = Color(0xFFFACC15)
            val start = rHand - fDir * (scale * 0.10f)
            val muzzle = rHand + fDir * (scale * 0.34f)
            drawLine(darkSteel, start, muzzle, strokeWidth = scale * 0.056f, cap = StrokeCap.Round)
            drawOval(
                color = shellGreen,
                topLeft = Offset(rHand.x - scale * 0.06f, rHand.y - scale * 0.09f),
                size = Size(scale * 0.20f, scale * 0.13f)
            )
            drawCircle(shellGold, radius = scale * 0.032f, center = muzzle)
        }
        WeaponType.ROCKET_FISTS -> {
            val flameOrange = Color(0xFFFF6D00)
            val thrusterCyan = Color(0xFF00E5FF)
            fun drawRocketGlove(hand: Offset) {
                val glove = Path().apply {
                    moveTo(hand.x - perp.x * scale * 0.044f, hand.y - perp.y * scale * 0.044f)
                    lineTo(hand.x + dir.x * scale * 0.14f - perp.x * scale * 0.052f, hand.y + dir.y * scale * 0.14f - perp.y * scale * 0.052f)
                    lineTo(hand.x + dir.x * scale * 0.14f + perp.x * scale * 0.052f, hand.y + dir.y * scale * 0.14f + perp.y * scale * 0.052f)
                    lineTo(hand.x + perp.x * scale * 0.044f, hand.y + perp.y * scale * 0.044f)
                    close()
                }
                drawPath(glove, color = flameOrange)
                drawPath(glove, color = thrusterCyan, style = Stroke(width = 1.6.dp.toPx()))
                drawCircle(thrusterCyan.copy(alpha = 0.85f), radius = scale * 0.026f, center = hand - dir * (scale * 0.04f))
            }
            drawRocketGlove(rHand)
            drawRocketGlove(lHand)
        }
    }
}

package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FighterConfig
import com.example.game.FighterAction
import com.example.game.StickmanPreviewCanvas
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CrimsonBlaze
import com.example.ui.theme.CrispBone
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SolarGold
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class UnboxResult(
    val fighter: FighterConfig,
    val isDuplicate: Boolean,
    val refundCoins: Int
)

@Composable
fun RngUnboxScreen(
    coins: Int,
    ownedCount: Int,
    totalCount: Int,
    lastResult: UnboxResult?,
    infiniteCoins: Boolean = false,
    infiniteLuck: Boolean = false,
    crateLuckMultiplier: Int = 1,
    forcedFighterName: String? = null,
    onRollCrate: (tier: Int, cost: Int) -> Unit,
    onEquipRolled: (FighterConfig) -> Unit,
    onCustomizeLightningRk: () -> Unit = {},
    onDismissCutscene: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var statusMsg by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.size(38.dp).testTag("rng_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CrispBone)
                    }
                    Text("RNG UNBOXING CRATES", style = MaterialTheme.typography.headlineSmall, color = CrispBone, fontWeight = FontWeight.Bold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (infiniteLuck || crateLuckMultiplier > 1) {
                        Surface(shape = RoundedCornerShape(4.dp), color = NeonViolet.copy(alpha = 0.22f), border = BorderStroke(1.dp, NeonViolet)) {
                            Text(
                                text = if (infiniteLuck) "∞ LUCK" else "${crateLuckMultiplier}x LUCK",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonViolet,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (!forcedFighterName.isNullOrBlank()) {
                        Surface(shape = RoundedCornerShape(4.dp), color = ElectricCyan.copy(alpha = 0.20f), border = BorderStroke(1.dp, ElectricCyan)) {
                            Text("NEXT: $forcedFighterName", style = MaterialTheme.typography.labelSmall, color = ElectricCyan, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                    Text("UNLOCKED: $ownedCount / $totalCount", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                    Surface(shape = RoundedCornerShape(4.dp), color = CharcoalSurface, border = BorderStroke(1.dp, SolarGold)) {
                        Text(
                            text = if (infiniteCoins) "∞ COINS" else "$coins COINS",
                            style = MaterialTheme.typography.labelLarge,
                            color = SolarGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (statusMsg != null) {
                Text(statusMsg!!, style = MaterialTheme.typography.bodySmall, color = CrimsonBlaze)
            }

            Row(
                modifier = Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CrateCard(
                    title = "STREET CRATE",
                    subtitle = "Common • Rare • Epic chance",
                    odds = "0.1% Lightning RK • Core Roster",
                    cost = 100,
                    coins = coins,
                    infiniteCoins = infiniteCoins,
                    accent = ElectricCyan,
                    tag = "crate_standard",
                    modifier = Modifier.weight(1f).fillMaxHeight()
                ) {
                    if (!infiniteCoins && coins < 100) statusMsg = "Need 100 coins!" else { statusMsg = null; onRollCrate(0, 100) }
                }
                CrateCard(
                    title = "ELITE DOJO CAPSULE",
                    subtitle = "Boosted Epic & Legendary odds",
                    odds = "0.1% Lightning RK • AK / Lilly / Sye",
                    cost = 250,
                    coins = coins,
                    infiniteCoins = infiniteCoins,
                    accent = NeonViolet,
                    tag = "crate_elite",
                    modifier = Modifier.weight(1f).fillMaxHeight()
                ) {
                    if (!infiniteCoins && coins < 250) statusMsg = "Need 250 coins!" else { statusMsg = null; onRollCrate(1, 250) }
                }
                CrateCard(
                    title = "MYTHIC SHOW VAULT",
                    subtitle = "Guaranteed Epic+ • Mythic Boost",
                    odds = "0.1% Lightning RK • Gensue / Zavalon",
                    cost = 480,
                    coins = coins,
                    infiniteCoins = infiniteCoins,
                    accent = SolarGold,
                    tag = "crate_mythic",
                    modifier = Modifier.weight(1f).fillMaxHeight()
                ) {
                    if (!infiniteCoins && coins < 480) statusMsg = "Need 480 coins!" else { statusMsg = null; onRollCrate(2, 480) }
                }
            }
        }

        // Animated Character Roll Cutscene!
        if (lastResult != null) {
            RollCutsceneOverlay(
                result = lastResult,
                onEquip = {
                    onEquipRolled(lastResult.fighter)
                    onDismissCutscene()
                },
                onCustomizeLightningRk = {
                    onEquipRolled(lastResult.fighter)
                    onDismissCutscene()
                    onCustomizeLightningRk()
                },
                onClose = onDismissCutscene
            )
        }
    }
}

@Composable
private fun CrateCard(
    title: String,
    subtitle: String,
    odds: String,
    cost: Int,
    coins: Int,
    infiniteCoins: Boolean,
    accent: Color,
    tag: String,
    modifier: Modifier,
    onOpen: () -> Unit
) {
    val canAfford = infiniteCoins || coins >= cost
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = CharcoalSurface,
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = accent, modifier = Modifier.size(44.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge, color = accent, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = CrispBone, textAlign = TextAlign.Center)
                Text(odds, style = MaterialTheme.typography.labelSmall, color = SolarGold, textAlign = TextAlign.Center)
            }
            Button(
                onClick = onOpen,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (canAfford) accent else OutlineSubtle,
                    contentColor = ObsidianBg
                ),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.fillMaxWidth().height(44.dp).testTag(tag)
            ) {
                Text(if (infiniteCoins) "OPEN • FREE (∞)" else "OPEN • $cost COINS", fontWeight = FontWeight.ExtraBold, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun RollCutsceneOverlay(
    result: UnboxResult,
    onEquip: () -> Unit,
    onCustomizeLightningRk: () -> Unit,
    onClose: () -> Unit
) {
    var revealed by remember(result) { mutableStateOf(false) }
    val charge = remember(result) { Animatable(0f) }
    val revealScale = remember(result) { Animatable(0.4f) }
    val rarityColor = Color(result.fighter.rarity.colorHex)

    LaunchedEffect(result) {
        charge.animateTo(1f, tween(780, easing = FastOutSlowInEasing))
        revealed = true
        revealScale.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
    }

    Box(
        modifier = Modifier.fillMaxSize().background(ObsidianBg.copy(alpha = 0.94f)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width * 0.5f, size.height * 0.5f)
            if (!revealed) {
                val r = size.minDimension * 0.42f * charge.value
                drawCircle(
                    brush = Brush.radialGradient(listOf(rarityColor.copy(alpha = 0.8f), Color.Transparent), c, r.coerceAtLeast(10f)),
                    radius = r.coerceAtLeast(10f),
                    center = c
                )
            } else {
                for (i in 0 until 24) {
                    val a = i * (2f * PI.toFloat() / 24f)
                    drawLine(
                        color = rarityColor.copy(alpha = 0.35f),
                        start = Offset(c.x + cos(a) * 60f, c.y + sin(a) * 60f),
                        end = Offset(c.x + cos(a) * size.width * 0.6f, c.y + sin(a) * size.width * 0.6f),
                        strokeWidth = 3f
                    )
                }
            }
        }

        if (!revealed) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("ROLLING ENERGY CORE...", style = MaterialTheme.typography.headlineMedium, color = rarityColor, fontWeight = FontWeight.ExtraBold)
                Spacer(Modifier.height(6.dp))
                Text("${result.fighter.rarity.label.uppercase()} SIGNAL DETECTED", style = MaterialTheme.typography.labelLarge, color = CrispBone)
            }
        } else {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CharcoalSurface,
                border = BorderStroke(2.dp, rarityColor),
                modifier = Modifier.width(490.dp).graphicsLayer {
                    scaleX = revealScale.value
                    scaleY = revealScale.value
                }
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    StickmanPreviewCanvas(
                        fighter = result.fighter,
                        action = FighterAction.VICTORY,
                        modifier = Modifier.size(130.dp, 155.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (result.fighter.isOmniMoveSet) "0.1% ULTRA RARE MYTHIC" else result.fighter.rarity.label.uppercase(),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (result.fighter.isOmniMoveSet) ElectricCyan else rarityColor,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(result.fighter.name.uppercase(), style = MaterialTheme.typography.headlineMedium, color = CrispBone, fontWeight = FontWeight.ExtraBold)
                        Text(result.fighter.title, style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
                        Text("\"${result.fighter.battleCry}\"", style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                        if (result.isDuplicate) {
                            Text("DUPLICATE -> +${result.refundCoins} COINS REFUNDED!", style = MaterialTheme.typography.labelSmall, color = SolarGold)
                        } else {
                            Text("NEW FIGHTER UNLOCKED!", style = MaterialTheme.typography.labelSmall, color = SolarGold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onEquip,
                                colors = ButtonDefaults.buttonColors(containerColor = rarityColor, contentColor = ObsidianBg),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text("EQUIP P1", fontWeight = FontWeight.Bold)
                            }
                            if (result.fighter.isOmniMoveSet) {
                                Button(
                                    onClick = onCustomizeLightningRk,
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBg),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text("MOVES", fontWeight = FontWeight.Bold)
                                }
                            }
                            OutlinedButton(onClick = onClose, shape = RoundedCornerShape(4.dp)) {
                                Text("OK", color = CrispBone)
                            }
                        }
                    }
                }
            }
        }
    }
}

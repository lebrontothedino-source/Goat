package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.Archetype
import com.example.data.FighterConfig
import com.example.game.FighterAction
import com.example.game.StickmanPreviewCanvas
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CrimsonBlaze
import com.example.ui.theme.CrispBone
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SolarGold

@Composable
fun RosterScreen(
    roster: List<FighterConfig>,
    currentPlayerId: String?,
    currentOpponentId: String?,
    favoriteIds: Set<String>,
    ownedFighterIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
    onAssignPlayer: (FighterConfig) -> Unit,
    onAssignOpponent: (FighterConfig) -> Unit,
    onInspectNadoPrime: () -> Unit = {},
    onCustomizeLightningRk: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var searchQuery by remember { mutableStateOf("") }
    var selectedArchetype by remember { mutableStateOf<Archetype?>(null) }
    var showCastOnly by remember { mutableStateOf(false) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var inspectedFighter by remember(roster, currentPlayerId) {
        mutableStateOf(roster.find { it.id == currentPlayerId } ?: roster.firstOrNull())
    }

    val filtered = remember(roster, searchQuery, selectedArchetype, showCastOnly, favoritesOnly, favoriteIds) {
        roster.filter { f ->
            val matchesQuery = searchQuery.isBlank() ||
                f.name.contains(searchQuery, ignoreCase = true) ||
                f.title.contains(searchQuery, ignoreCase = true) ||
                f.weapon.name.contains(searchQuery, ignoreCase = true)
            val matchesArch = selectedArchetype == null || f.archetype == selectedArchetype
            val matchesShow = !showCastOnly || f.isShowCast
            val matchesFav = !favoritesOnly || f.id in favoriteIds
            matchesQuery && matchesArch && matchesShow && matchesFav
        }
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // LEFT PANE: Back Header + Inspected Fighter Showcase
        Column(modifier = Modifier.weight(0.42f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onBack, modifier = Modifier.size(40.dp).testTag("roster_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Hub", tint = CrispBone)
                }
                Text(stringResource(R.string.roster_title), style = MaterialTheme.typography.titleLarge, color = CrispBone)
            }

            inspectedFighter?.let { f ->
                val isOwned = f.id in ownedFighterIds
                val rarityColor = Color(f.rarity.colorHex)
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = CharcoalSurface,
                    border = BorderStroke(1.dp, rarityColor.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth().weight(1f)
                ) {
                    Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "#${f.number.toString().padStart(3, '0')} ${f.name.uppercase()}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = CrispBone,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${f.rarity.label} • ${f.title}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = rarityColor,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onToggleFavorite(f.id) }, modifier = Modifier.size(36.dp)) {
                                val isFav = f.id in favoriteIds
                                Icon(
                                    imageVector = if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = "Favorite Fighter",
                                    tint = if (isFav) CrimsonBlaze else MutedSlate,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        StickmanPreviewCanvas(
                            fighter = f,
                            facing = 1f,
                            action = FighterAction.IDLE,
                            modifier = Modifier.fillMaxWidth().weight(1f)
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            StatMiniRow("HP", (f.hp / 180f).coerceIn(0f, 1f), ElectricCyan)
                            StatMiniRow("ATK", (f.attack / 1.5f).coerceIn(0f, 1f), CrimsonBlaze)
                            StatMiniRow("SPD", (f.speed / 1.6f).coerceIn(0f, 1f), SolarGold)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (f.isOmniMoveSet) "OMNI: ${f.weapon.displayName} • ${f.signatureName}" else "${f.signatureName} / ${f.finisherName}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (f.isOmniMoveSet) ElectricCyan else MutedSlate,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (f.isOmniMoveSet && isOwned) {
                            OutlinedButton(
                                onClick = onCustomizeLightningRk,
                                border = BorderStroke(1.dp, SolarGold),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = SolarGold),
                                shape = RoundedCornerShape(4.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier.fillMaxWidth().height(32.dp).testTag("customize_lightning_rk_button")
                            ) {
                                Text("CUSTOMIZE ALL MOVES", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = { if (isOwned) onAssignPlayer(f) },
                                enabled = isOwned,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isOwned) ElectricCyan else OutlineSubtle,
                                    contentColor = ObsidianBg
                                ),
                                shape = RoundedCornerShape(4.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier.weight(1f).height(38.dp).testTag("set_p1_button")
                            ) {
                                Text(
                                    text = if (!isOwned) "RNG/STORY LOCK" else if (f.id == currentPlayerId) "P1 SET" else stringResource(R.string.roster_assign_p1),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            OutlinedButton(
                                onClick = { onAssignOpponent(f) },
                                border = BorderStroke(1.dp, CrimsonBlaze),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonBlaze),
                                shape = RoundedCornerShape(4.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier.weight(1f).height(38.dp).testTag("set_cpu_button")
                            ) {
                                Text(
                                    text = if (f.id == currentOpponentId) "CPU SET" else stringResource(R.string.roster_assign_p2),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // RIGHT PANE: Search, Show Cast Filter, Archetype Tabs, and Grid
        Column(modifier = Modifier.weight(0.58f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(R.string.roster_search_hint), style = MaterialTheme.typography.bodyMedium, fontSize = 12.sp) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = MutedSlate, modifier = Modifier.size(18.dp)) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = ElectricCyan, unfocusedBorderColor = OutlineSubtle, focusedTextColor = CrispBone, unfocusedTextColor = CrispBone),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.weight(1f)
                )
                Text("${filtered.size}/${roster.size}", style = MaterialTheme.typography.labelLarge, color = MutedSlate)
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item { ArchetypeTab("SHOW CAST", showCastOnly, SolarGold) { showCastOnly = !showCastOnly } }
                item { ArchetypeTab("FAV", favoritesOnly, CrimsonBlaze) { favoritesOnly = !favoritesOnly } }
                item { ArchetypeTab("ALL", selectedArchetype == null && !showCastOnly, CrispBone) { selectedArchetype = null; showCastOnly = false } }
                items(Archetype.entries) { arch ->
                    ArchetypeTab(arch.displayName.uppercase(), selectedArchetype == arch, Color(arch.accentHex)) {
                        selectedArchetype = if (selectedArchetype == arch) null else arch
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 98.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
                items(filtered, key = { it.id }) { fighter ->
                    val isP1 = fighter.id == currentPlayerId
                    val isCpu = fighter.id == currentOpponentId
                    val isOwned = fighter.id in ownedFighterIds
                    val isInspected = fighter.id == inspectedFighter?.id
                    val borderColor = when {
                        isInspected -> SolarGold
                        isP1 -> ElectricCyan
                        isCpu -> CrimsonBlaze
                        else -> OutlineSubtle
                    }

                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (isInspected) ElevatedCard else CharcoalSurface,
                        border = BorderStroke(if (isInspected || isP1 || isCpu) 1.5.dp else 1.dp, borderColor),
                        modifier = Modifier.fillMaxWidth().clickable {
                            inspectedFighter = fighter
                            if (fighter.name == "Nado Prime") onInspectNadoPrime()
                        }
                    ) {
                        Column(modifier = Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (fighter.isShowCast) "SHOW" else "#${fighter.number}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (fighter.isShowCast) SolarGold else MutedSlate,
                                    fontSize = 9.sp
                                )
                                if (!isOwned) {
                                    Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = MutedSlate, modifier = Modifier.size(11.dp))
                                } else if (isP1 || isCpu) {
                                    Text(
                                        text = if (isP1 && isCpu) "P1/CPU" else if (isP1) "P1" else "CPU",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isP1) ElectricCyan else CrimsonBlaze,
                                        fontSize = 9.sp
                                    )
                                }
                            }
                            StickmanPreviewCanvas(fighter = fighter, facing = 1f, action = FighterAction.IDLE, modifier = Modifier.fillMaxWidth().height(54.dp))
                            Text(fighter.name, style = MaterialTheme.typography.titleMedium, color = CrispBone, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArchetypeTab(label: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = if (selected) accent.copy(alpha = 0.2f) else CharcoalSurface,
        border = BorderStroke(1.dp, if (selected) accent else OutlineSubtle),
        modifier = Modifier.height(30.dp).clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = if (selected) CrispBone else MutedSlate, fontSize = 10.sp)
        }
    }
}

@Composable
private fun StatMiniRow(label: String, fraction: Float, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MutedSlate, fontSize = 10.sp, modifier = Modifier.width(28.dp))
        LinearProgressIndicator(progress = { fraction }, color = color, trackColor = OutlineSubtle, modifier = Modifier.weight(1f).height(4.dp))
    }
}

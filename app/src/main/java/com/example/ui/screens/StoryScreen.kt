package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FighterConfig
import com.example.data.ShowLoreCatalog
import com.example.data.StoryEpisode
import com.example.game.FighterAction
import com.example.game.StickmanPreviewCanvas
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CrimsonBlaze
import com.example.ui.theme.CrispBone
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SolarGold

@Composable
fun StoryScreen(
    roster: List<FighterConfig>,
    completedChapterCount: Int,
    onLaunchEpisode: (StoryEpisode) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var showLoreTab by remember { mutableStateOf(false) }
    var selectedEp by remember { mutableStateOf(ShowLoreCatalog.storyEpisodes.first()) }
    var activeCutsceneEp by remember { mutableStateOf<StoryEpisode?>(null) }
    var dialogueIndex by remember { mutableIntStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.size(38.dp).testTag("story_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CrispBone)
                    }
                    Column {
                        Text("CLASH STORY MODE", style = MaterialTheme.typography.headlineSmall, color = CrispBone, fontWeight = FontWeight.Bold)
                        Text("youtube.com/@nado.studios • Clash Season 1 Episodes", style = MaterialTheme.typography.labelSmall, color = ElectricCyan, fontSize = 10.sp)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TabPill("SHOW EPISODES", !showLoreTab, ElectricCyan) { showLoreTab = false }
                    TabPill("LORE CODEX", showLoreTab, SolarGold) { showLoreTab = true }
                }
            }

            if (showLoreTab) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(ShowLoreCatalog.loreEntries) { (title, body) ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = CharcoalSurface,
                            border = BorderStroke(1.dp, OutlineSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Filled.AutoStories, contentDescription = null, tint = SolarGold, modifier = Modifier.size(16.dp))
                                    Text(title.uppercase(), style = MaterialTheme.typography.titleMedium, color = SolarGold, fontWeight = FontWeight.Bold)
                                }
                                Text(body, style = MaterialTheme.typography.bodyMedium, color = CrispBone.copy(alpha = 0.9f), fontSize = 13.sp)
                            }
                        }
                    }
                }
            } else {
                Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LazyColumn(
                        modifier = Modifier.weight(0.46f).fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(ShowLoreCatalog.storyEpisodes) { ep ->
                            val cleared = ep.index < completedChapterCount
                            val selected = ep.index == selectedEp.index
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (selected) ElevatedCard else CharcoalSurface,
                                border = BorderStroke(1.2.dp, if (selected) ElectricCyan else OutlineSubtle),
                                modifier = Modifier.fillMaxWidth().clickable { selectedEp = ep }
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${ep.episodeTag} • ${ep.stage.displayName}", style = MaterialTheme.typography.labelSmall, color = ElectricCyan, fontSize = 10.sp)
                                        Text(ep.title, style = MaterialTheme.typography.titleMedium, color = CrispBone, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("Reward: ${ep.rewardCoins}c + ${ep.rewardXp} XP", style = MaterialTheme.typography.bodySmall, color = SolarGold, fontSize = 10.sp)
                                    }
                                    if (cleared) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = "Cleared", tint = EmeraldPulse, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    // Selected Episode Briefing + Cast Preview
                    val pFighter = roster.find { it.id == selectedEp.playerFighterId } ?: roster.firstOrNull()
                    val eFighter = roster.find { it.id == selectedEp.enemyFighterId } ?: roster.lastOrNull()
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = CharcoalSurface,
                        border = BorderStroke(1.dp, OutlineSubtle),
                        modifier = Modifier.weight(0.54f).fillMaxHeight()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("${selectedEp.episodeTag}: ${selectedEp.title.uppercase()}", style = MaterialTheme.typography.titleLarge, color = SolarGold, fontWeight = FontWeight.Bold)
                                    if (selectedEp.isOfficialEpisode8) {
                                        Surface(shape = RoundedCornerShape(4.dp), color = EmeraldPulse.copy(alpha = 0.2f), border = BorderStroke(1.dp, EmeraldPulse)) {
                                            Text("YOUTUBE EP. 8", style = MaterialTheme.typography.labelSmall, color = EmeraldPulse, fontWeight = FontWeight.ExtraBold, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                        }
                                    }
                                }
                                Text(selectedEp.showSummary, style = MaterialTheme.typography.bodyMedium, color = CrispBone, fontSize = 12.sp)
                                val battleFormat = if (selectedEp.extraEnemyIds.isNotEmpty()) "1v${1 + selectedEp.extraEnemyIds.size} Forest Battle Royale" else "1v1 Show Duel"
                                Text("Map: ${selectedEp.stage.displayName} • $battleFormat • CPU: ${selectedEp.difficulty.label}", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (pFighter != null) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f).fillMaxHeight()) {
                                        StickmanPreviewCanvas(pFighter, modifier = Modifier.weight(1f).fillMaxWidth(), facing = 1f)
                                        Text(pFighter.name, style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                                    }
                                }
                                Text("VS", style = MaterialTheme.typography.headlineMedium, color = SolarGold, fontWeight = FontWeight.ExtraBold)
                                if (eFighter != null) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f).fillMaxHeight()) {
                                        StickmanPreviewCanvas(eFighter, modifier = Modifier.weight(1f).fillMaxWidth(), facing = -1f, action = FighterAction.HEAVY_ATTACK)
                                        Text(eFighter.name, style = MaterialTheme.typography.labelLarge, color = CrimsonBlaze)
                                    }
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        dialogueIndex = 0
                                        activeCutsceneEp = selectedEp
                                    },
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier.weight(1f).height(44.dp)
                                ) {
                                    Text("WATCH CUTSCENE", color = CrispBone, fontSize = 11.sp)
                                }
                                Button(
                                    onClick = {
                                        dialogueIndex = 0
                                        activeCutsceneEp = selectedEp
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonBlaze, contentColor = CrispBone),
                                    shape = RoundedCornerShape(4.dp),
                                    modifier = Modifier.weight(1.1f).height(44.dp).testTag("story_fight_button")
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("ENTER FIGHT", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Pre-Fight Cutscene Dialogue Modal
        val cutEp = activeCutsceneEp
        if (cutEp != null) {
            val line = cutEp.preBattleDialogue[dialogueIndex.coerceIn(0, cutEp.preBattleDialogue.lastIndex)]
            val speaker = roster.find { it.id == line.speakerId }
            Box(
                modifier = Modifier.fillMaxSize().background(ObsidianBg.copy(alpha = 0.88f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = CharcoalSurface,
                    border = BorderStroke(1.5.dp, Color(line.speakerColorHex)),
                    modifier = Modifier.width(520.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (speaker != null) {
                            StickmanPreviewCanvas(
                                fighter = speaker,
                                modifier = Modifier.size(110.dp, 130.dp),
                                facing = 1f,
                                action = FighterAction.LIGHT_COMBO_2
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("${cutEp.episodeTag} CUTSCENE", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                            Text(line.speakerName.uppercase(), style = MaterialTheme.typography.titleLarge, color = Color(line.speakerColorHex), fontWeight = FontWeight.ExtraBold)
                            Text("\"${line.text}\"", style = MaterialTheme.typography.bodyLarge, color = CrispBone, fontSize = 14.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = {
                                    activeCutsceneEp = null
                                    onLaunchEpisode(cutEp)
                                }, shape = RoundedCornerShape(4.dp)) {
                                    Text("SKIP TO FIGHT", color = MutedSlate, fontSize = 11.sp)
                                }
                                Button(
                                    onClick = {
                                        if (dialogueIndex + 1 < cutEp.preBattleDialogue.size) {
                                            dialogueIndex++
                                        } else {
                                            activeCutsceneEp = null
                                            onLaunchEpisode(cutEp)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(line.speakerColorHex), contentColor = ObsidianBg),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(if (dialogueIndex + 1 < cutEp.preBattleDialogue.size) "NEXT" else "CLASH NOW!", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TabPill(label: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = if (selected) accent.copy(alpha = 0.22f) else CharcoalSurface,
        border = BorderStroke(1.dp, if (selected) accent else OutlineSubtle),
        modifier = Modifier.height(34.dp).clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = if (selected) accent else MutedSlate, fontWeight = FontWeight.Bold)
        }
    }
}

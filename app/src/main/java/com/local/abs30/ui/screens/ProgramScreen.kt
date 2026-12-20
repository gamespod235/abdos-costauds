package com.local.abs30.ui.screens

import com.local.abs30.ui.components.AppLogo
import com.local.abs30.ui.components.programBrush
import com.local.abs30.ui.components.programColor
import com.local.abs30.ui.components.ColorPicker
import com.local.abs30.data.Stats
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.graphics.toArgb
import com.local.abs30.ui.theme.Bg
import com.local.abs30.ui.theme.Line
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.local.abs30.data.Program
import com.local.abs30.ui.components.BigButton
import com.local.abs30.ui.components.rememberRepo
import com.local.abs30.ui.theme.Ink
import com.local.abs30.ui.theme.Muted
import com.local.abs30.ui.theme.Surface2
import kotlinx.coroutines.launch

@Composable
fun ProgramScreen(programId: Long, onBack: () -> Unit, onOpenDay: (Int) -> Unit, onOpenProgram: (Long) -> Unit) {
    val repo = rememberRepo()
    val scope = rememberCoroutineScope()
    val program by repo.program(programId).collectAsState(initial = null)
    val items by repo.items(programId).collectAsState(initial = emptyList())
    val logs by repo.logsFor(programId).collectAsState(initial = emptyList())
    val p = program ?: return

    val doneDays = Stats.doneDays(logs, p.id, p.cycleLogId)
    val trainingDays = items.map { it.day }.toSet()
    val current = (1..p.totalDays).firstOrNull { it !in doneDays }
    val color = programColor(p)
    var menu by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    Column(Modifier.fillMaxSize().background(Bg)) {
        Box(Modifier.fillMaxWidth().background(programBrush(p)).statusBarsPadding()) {
            AppLogo(Modifier.align(Alignment.TopEnd).padding(top = 44.dp, end = 20.dp).size(64.dp))
            Column(Modifier.padding(bottom = 20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour", tint = Color.White) }
                    Spacer(Modifier.weight(1f))
                    Box {
                        IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "Menu", tint = Color.White) }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = { Text("Réglages du programme") }, onClick = { menu = false; showSettings = true })
                            DropdownMenuItem(text = { Text("Dupliquer en programme perso") }, onClick = {
                                menu = false
                                scope.launch { onOpenProgram(repo.duplicate(p)) }
                            })
                            DropdownMenuItem(text = { Text("Réinitialiser la progression") }, onClick = {
                                menu = false
                                confirm = "Recommencer ce programme au jour 1 ? Tes séances restent dans l'historique, le calendrier et la flamme." to { scope.launch { repo.resetProgress(p.id) } }
                            })
                            if (p.builtIn) DropdownMenuItem(text = { Text("Restaurer le plan d'origine") }, onClick = {
                                menu = false
                                confirm = "Remettre les exercices et répétitions d'origine ? Tes ajustements seront perdus." to { scope.launch { repo.restoreBuiltIn(p) } }
                            })
                            else DropdownMenuItem(text = { Text("Supprimer le programme") }, onClick = {
                                menu = false
                                confirm = "Supprimer « ${p.name} » ? Les séances déjà faites restent dans l'historique et le calendrier." to { scope.launch { repo.deleteProgram(p.id); onBack() } }
                            })
                        }
                    }
                }
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Text(p.subtitle.uppercase(), color = Color.White.copy(alpha = 0.85f), fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 1.sp)
                    Text(p.name, Modifier.padding(end = 76.dp), color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${p.totalDays - doneDays.size.coerceAtMost(p.totalDays)} jours restants", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("${(doneDays.size * 100 / p.totalDays).coerceAtMost(100)} %", color = Color.White, fontWeight = FontWeight.ExtraBold)
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { doneDays.size.toFloat() / p.totalDays },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = Color.White, trackColor = Color.White.copy(alpha = 0.3f), strokeCap = StrokeCap.Round, drawStopIndicator = {},
                    )
                    if (p.autoAdjust) {
                        Spacer(Modifier.height(8.dp))
                        Text("Ajustement auto activé : +${p.progressionPct} % quand l'objectif est atteint", color = Color.White.copy(alpha = 0.9f), fontSize = 12.sp)
                    }
                }
            }
        }

        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp)) {
            val weeks = (p.totalDays + 6) / 7
            items(weeks) { w ->
                Column(Modifier.padding(vertical = 8.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Surface2).padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Semaine ${w + 1}", fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.weight(1f))
                        val weekDays = (w * 7 + 1..minOf(p.totalDays, w * 7 + 7))
                        val weekDone = weekDays.count { it in doneDays }
                        Text("$weekDone/${weekDays.count()}", color = color, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (i in 1..7) {
                            val day = w * 7 + i
                            Box(Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                                if (day <= p.totalDays) {
                                    DayCircle(day, day in doneDays, day == current, day !in trainingDays, color) { onOpenDay(day) }
                                } else if (day == p.totalDays + 1) {
                                    Icon(Icons.Default.EmojiEvents, null, tint = if (current == null) color else Muted)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (current != null) {
            Box(Modifier.padding(20.dp).navigationBarsPadding()) {
                BigButton(if (current in trainingDays) "Commencer • Jour $current" else "Jour $current • Repos", color = color) { onOpenDay(current) }
            }
        } else {
            Text("Programme terminé, bravo !", Modifier.padding(24.dp).navigationBarsPadding().fillMaxWidth(), color = color, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
        }
    }

    if (showSettings) ProgramSettingsDialog(p, onDismiss = { showSettings = false }) { updated, days ->
        showSettings = false
        scope.launch {
            repo.updateProgram(updated.copy(totalDays = p.totalDays))
            if (days != p.totalDays) repo.setTotalDays(updated.copy(totalDays = p.totalDays), days)
        }
    }
    confirm?.let { (msg, action) ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            text = { Text(msg) },
            confirmButton = { TextButton(onClick = { confirm = null; action() }) { Text("Confirmer") } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Annuler") } },
        )
    }
}

@Composable
private fun DayCircle(day: Int, done: Boolean, current: Boolean, rest: Boolean, color: Color, onClick: () -> Unit) {
    val bg = when {
        done -> color
        else -> Bg
    }
    Box(
        Modifier.fillMaxSize().clip(CircleShape).background(bg)
            .border(if (current) 3.dp else 1.dp, if (current) color else Line, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        when {
            done -> Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
            rest -> Icon(Icons.Default.LocalCafe, "Repos", tint = if (current) color else Muted, modifier = Modifier.size(16.dp))
            else -> Text("$day", fontWeight = FontWeight.Bold, color = if (current) color else Ink, fontSize = 14.sp)
        }
    }
}

@Composable
private fun ProgramSettingsDialog(p: Program, onDismiss: () -> Unit, onSave: (Program, Int) -> Unit) {
    var name by remember { mutableStateOf(p.name) }
    var days by remember { mutableStateOf(p.totalDays.toString()) }
    var pct by remember { mutableStateOf(p.progressionPct.toFloat()) }
    var auto by remember { mutableStateOf(p.autoAdjust) }
    var color by remember { mutableStateOf(programColor(p).toArgb()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Réglages du programme") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(name, { name = it }, label = { Text("Nom") }, singleLine = true)
                if (!p.builtIn) {
                    Spacer(Modifier.height(12.dp))
                    Text("Couleur")
                    Spacer(Modifier.height(8.dp))
                    ColorPicker(color, { color = it })
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    days, { days = it.filter(Char::isDigit).take(3) }, label = { Text("Nombre de jours") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Ajuster selon mes résultats", Modifier.weight(1f))
                    Switch(auto, { auto = it })
                }
                Text("Progression quand l'objectif est atteint : +${pct.toInt()} %", fontSize = 14.sp, color = Muted)
                Slider(pct, { pct = it }, valueRange = 0f..25f, steps = 24, enabled = auto)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val d = days.toIntOrNull()?.coerceIn(1, 365) ?: p.totalDays
                onSave(p.copy(name = name.ifBlank { p.name }, progressionPct = pct.toInt(), autoAdjust = auto, color = if (p.builtIn) p.color else color), d)
            }) { Text("Enregistrer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
    )
}

package com.local.abs30.ui.screens

import com.local.abs30.ui.components.programBrush
import com.local.abs30.ui.components.programColor
import com.local.abs30.ui.components.rememberToday
import com.local.abs30.data.Section
import com.local.abs30.data.Stats
import com.local.abs30.data.Calories
import com.local.abs30.data.estimateSeconds
import com.local.abs30.ui.theme.Bg
import com.local.abs30.ui.theme.Line
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.local.abs30.data.DayItem
import com.local.abs30.data.ExerciseCatalog
import com.local.abs30.data.Mode
import com.local.abs30.data.Repository
import androidx.compose.material.icons.filled.Restore
import com.local.abs30.ui.components.BigButton
import com.local.abs30.ui.components.ExerciseImage
import com.local.abs30.ui.components.ExerciseShape
import com.local.abs30.ui.components.Stepper
import com.local.abs30.ui.components.formatTarget
import com.local.abs30.ui.components.rememberRepo
import com.local.abs30.ui.theme.Ink
import com.local.abs30.ui.theme.Muted
import com.local.abs30.ui.theme.Surface2
import kotlinx.coroutines.launch

/** "x12", "2 × 00:30" in a circuit (full duration each round), or "3 × 00:30 par côté" for programs made of sets. */
fun formatPlan(item: DayItem, rounds: Int): String {
    val one = formatTarget(item.mode, item.target)
    if (item.section != Section.MAIN) return one
    if (rounds >= 2) return if (item.mode == Mode.TIME) "2 × $one" else one
    val sets = if (item.sets > 1) "${item.sets} × $one" else one
    return if (item.perSide) "$sets par côté" else sets
}

@Composable
fun DayScreen(programId: Long, day: Int, onBack: () -> Unit, onStart: () -> Unit, onOpenExercise: (Int) -> Unit) {
    val repo = rememberRepo()
    val scope = rememberCoroutineScope()
    val program by repo.program(programId).collectAsState(initial = null)
    val items by repo.dayItems(programId, day).collectAsState(initial = null)
    val logs by repo.logsFor(programId).collectAsState(initial = emptyList())
    val settings by repo.settings.collectAsState()
    val today = rememberToday()
    var weight by remember { mutableStateOf(Calories.DEFAULT_KG) }
    LaunchedEffect(Unit) { weight = repo.currentWeight() }
    val p = program ?: return
    val list = items ?: return

    var editing by remember { mutableStateOf(false) }
    val draft = remember { mutableStateListOf<DayItem>() }
    var picker by remember { mutableStateOf(false) }
    var saveChoice by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    LaunchedEffect(editing) { if (editing) { draft.clear(); draft.addAll(list) } }

    val color = programColor(p)
    val shown = if (editing) draft else list
    // A daily program is done once per date, the others once per day number.
    val done = if (p.daily) logs.any { it.epochDay == today.toEpochDay() } else day in Stats.doneDays(logs, p.id, p.cycleLogId)

    Column(Modifier.fillMaxSize().background(Bg)) {
        Box(Modifier.fillMaxWidth().background(programBrush(p)).statusBarsPadding()) {
            Column(Modifier.padding(bottom = 18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { if (editing) editing = false else onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour", tint = Color.White)
                    }
                    Spacer(Modifier.weight(1f))
                    if (!editing) TextButton(onClick = { editing = true }) {
                        Icon(Icons.Default.Tune, null, tint = Color.White)
                        Spacer(Modifier.width(6.dp))
                        Text("AFFINER", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Text(p.name.uppercase(), color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text((if (p.daily) "Aujourd'hui" else "Jour $day") + if (done) " ✓" else "", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                    if (shown.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                            HeaderStat("${(estimateSeconds(shown, settings.restSec, p.rounds) + 59) / 60} min", "Durée")
                            HeaderStat("${shown.size}", "Exercices")
                            HeaderStat("≈ ${Calories.kcal(Calories.plannedMetSeconds(shown, p.rounds, settings.restSec, ExerciseCatalog::met), weight)}", "kcal")
                        }
                    }
                }
            }
        }

        if (shown.isEmpty() && !editing) {
            Column(Modifier.weight(1f).fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Icon(Icons.Default.LocalCafe, null, tint = color, modifier = Modifier.size(72.dp))
                Spacer(Modifier.height(12.dp))
                Text("Jour de repos", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
                Text("Tes muscles se reconstruisent. Hydrate-toi et dors bien.", color = Muted)
                Spacer(Modifier.height(24.dp))
                OutlinedButton(onClick = { editing = true }) { Text("Ajouter des exercices à ce jour") }
            }
            Box(Modifier.padding(20.dp).navigationBarsPadding()) {
                BigButton(if (done) "Déjà fait" else "Marquer comme fait", color = color, enabled = !done) {
                    scope.launch { repo.completeRestDay(p, day); onBack() }
                }
            }
            return@Column
        }

        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(vertical = 8.dp)) {
            itemsIndexed(shown, key = { i, it -> if (editing) "e$i-${it.exerciseId}" else it.id }) { i, item ->
                val ex = ExerciseCatalog[item.exerciseId]
                if (i == 0 || shown[i - 1].section != item.section) SectionLabel(item.section, p.rounds, shown.any { it.section != Section.MAIN })
                if (!editing) {
                    Row(
                        Modifier.fillMaxWidth().clickable { onOpenExercise(item.exerciseId) }.padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ExerciseImage(ex, size = 64.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(ex?.name ?: "Exercice #${item.exerciseId}", fontWeight = FontWeight.Bold, color = Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(formatPlan(item, p.rounds), color = color, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                } else {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().clip(ExerciseShape).background(Surface2).padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ExerciseImage(ex, size = 48.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(ex?.name ?: "#${item.exerciseId}", Modifier.weight(1f), fontWeight = FontWeight.Bold, color = Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            IconButton(onClick = { draft.add(i - 1, draft.removeAt(i)) }, enabled = i > 0 && draft[i - 1].section == item.section) { Icon(Icons.Default.KeyboardArrowUp, "Monter") }
                            IconButton(onClick = { draft.add(i + 1, draft.removeAt(i)) }, enabled = i < draft.lastIndex && draft[i + 1].section == item.section) { Icon(Icons.Default.KeyboardArrowDown, "Descendre") }
                            IconButton(onClick = { draft.removeAt(i) }) { Icon(Icons.Default.Delete, "Supprimer", tint = Color(0xFFE5484D)) }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = {
                                val m = if (item.mode == Mode.REPS) Mode.TIME else Mode.REPS
                                draft[i] = item.copy(mode = m, target = if (m == Mode.TIME) (item.target * 3).coerceIn(10, 120) / 5 * 5 else (item.target / 3).coerceAtLeast(5))
                            }) {
                                Icon(if (item.mode == Mode.REPS) Icons.Default.Repeat else Icons.Default.Timer, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (item.mode == Mode.REPS) "Répétitions" else "Durée")
                            }
                            Spacer(Modifier.weight(1f))
                            Stepper(item.target, item.mode, { draft[i] = item.copy(target = it) })
                        }
                        // Programs made of sets (no circuit) can also change the number of sets.
                        if (p.rounds == 1) Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(if (item.perSide) "Séries (par côté)" else "Séries", Modifier.padding(start = 12.dp), color = Ink)
                            Spacer(Modifier.weight(1f))
                            Stepper(item.sets, Mode.REPS, { draft[i] = item.copy(sets = it.coerceIn(1, 20)) }, format = { "$it" })
                        }
                    }
                }
            }
            if (editing) item {
                OutlinedButton(onClick = { picker = true }, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Icon(Icons.Default.Add, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Ajouter un exercice")
                }
                if (p.level == Repository.POSTURE_LEVEL) {
                    TextButton(onClick = { confirmReset = true }, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                        Icon(Icons.Default.Restore, null)
                        Spacer(Modifier.width(6.dp))
                        Text("Revenir aux valeurs par défaut")
                    }
                }
            }
        }

        Box(Modifier.padding(20.dp).navigationBarsPadding()) {
            if (editing) BigButton("Enregistrer", color = color) {
                // A daily program has a single day: save it directly.
                if (p.daily) {
                    editing = false
                    val snapshot = draft.toList()
                    scope.launch { repo.saveDay(programId, day, snapshot) }
                } else saveChoice = true
            }
            else BigButton(if (done) "Refaire" else "Commencer", color = color) { onStart() }
        }
    }

    if (picker) ExercisePickerDialog(onDismiss = { picker = false }) { ids ->
        picker = false
        ids.forEach { id -> 
            // Before the cool-down, which always closes the session.
            val at = draft.indexOfFirst { it.section == Section.COOLDOWN }.let { if (it < 0) draft.size else it }
            draft.add(at, ExerciseCatalog.newItem(id, programId, day, at))
        }
    }
    if (confirmReset) AlertDialog(
        onDismissRequest = { confirmReset = false },
        title = { Text("Valeurs par défaut") },
        text = { Text("Remettre chaque exercice à 1 série de 90 s (massage : 90 s par côté, mur : 5 min) ? Tes réglages actuels seront remplacés.") },
        confirmButton = {
            TextButton(onClick = {
                confirmReset = false; editing = false
                scope.launch { repo.resetPosture(programId) }
            }) { Text("Rétablir") }
        },
        dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("Annuler") } },
    )
    if (saveChoice) AlertDialog(
        onDismissRequest = { saveChoice = false },
        title = { Text("Appliquer les modifications") },
        text = {
            Text(
                if (p.builtIn) "Modifier seulement le jour $day, ou reporter aussi tes changements (répétitions, durées, exercices retirés) sur les prochains jours qui contiennent les mêmes exercices ?"
                else "Modifier seulement le jour $day, ou aussi tous les jours d'entraînement suivants (les répétitions déjà ajustées des autres jours sont conservées) ?"
            )
        },
        confirmButton = {
            TextButton(onClick = {
                saveChoice = false; editing = false
                val snapshot = draft.toList()
                scope.launch { repo.applyDayToFollowing(p, day, snapshot) }
            }) { Text("Ce jour et suivants") }
        },
        dismissButton = {
            TextButton(onClick = {
                saveChoice = false; editing = false
                val snapshot = draft.toList()
                scope.launch { repo.saveDay(programId, day, snapshot) }
            }) { Text("Ce jour seulement") }
        },
    )
}

@Composable
private fun SectionLabel(section: Int, rounds: Int, visible: Boolean) {
    if (!visible) return
    Text(
        when (section) {
            Section.WARMUP -> "ÉCHAUFFEMENT"
            Section.COOLDOWN -> "RETOUR AU CALME"
            else -> if (rounds >= 2) "CIRCUIT • 2 TOURS" else "EXERCICES"
        },
        Modifier.padding(start = 20.dp, top = 12.dp, bottom = 2.dp), color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp,
    )
}

@Composable
private fun HeaderStat(value: String, label: String) {
    Column {
        Text(value, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp)
        Text(label, color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
    }
}

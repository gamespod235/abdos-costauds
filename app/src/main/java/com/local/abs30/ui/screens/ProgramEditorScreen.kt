package com.local.abs30.ui.screens

import com.local.abs30.ui.components.ColorPicker
import com.local.abs30.ui.components.ProgramColors
import androidx.compose.ui.graphics.toArgb
import com.local.abs30.ui.theme.Bg
import com.local.abs30.ui.theme.Line
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import com.local.abs30.ui.components.BigButton
import com.local.abs30.ui.components.ExerciseImage
import com.local.abs30.ui.components.ExerciseShape
import com.local.abs30.ui.components.Stepper
import com.local.abs30.ui.components.rememberRepo
import com.local.abs30.ui.theme.Ink
import com.local.abs30.ui.theme.Muted
import com.local.abs30.ui.theme.Purple
import com.local.abs30.ui.theme.Surface2
import kotlinx.coroutines.launch

@Composable
fun ProgramEditorScreen(onBack: () -> Unit, onCreated: (Long) -> Unit) {
    val repo = rememberRepo()
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var days by remember { mutableFloatStateOf(30f) }
    var restEvery by remember { mutableIntStateOf(4) }
    var ramp by remember { mutableFloatStateOf(3f) }
    var progression by remember { mutableFloatStateOf(10f) }
    var autoAdjust by remember { mutableStateOf(true) }
    var color by remember { mutableIntStateOf(ProgramColors.first().toArgb()) }
    var warmUp by remember { mutableStateOf(true) }
    val slots = remember { mutableStateListOf<DayItem>() }
    var picker by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(Bg).statusBarsPadding()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour") }
            Text("Nouveau programme", style = MaterialTheme.typography.titleLarge, color = Ink)
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = 16.dp)) {
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Nom du programme") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Label("Couleur")
                    Spacer(Modifier.height(8.dp))
                    ColorPicker(color, { color = it })
                    Spacer(Modifier.height(16.dp))
                    Label("Durée : ${days.toInt()} jours")
                    Slider(days, { days = it }, valueRange = 7f..90f)
                    Label("Jour de repos")
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Purple, selectedLabelColor = Color.White)
                        listOf(0 to "Aucun", 2 to "1 sur 2", 3 to "1 sur 3", 4 to "1 sur 4", 7 to "1 sur 7").forEach { (v, l) ->
                            FilterChip(restEvery == v, { restEvery = v }, label = { Text(l, fontSize = 12.sp) }, colors = colors)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Label("Progression prévue : +${ramp.toInt()} % par séance")
                    Slider(ramp, { ramp = it }, valueRange = 0f..10f, steps = 9)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Label("Ajuster selon mes résultats")
                            Text("Après chaque séance, chaque exercice est recalculé selon l'objectif atteint.", color = Muted, fontSize = 12.sp)
                        }
                        Switch(autoAdjust, { autoAdjust = it })
                    }
                    if (autoAdjust) {
                        Label("Bonus quand l'objectif est atteint : +${progression.toInt()} %")
                        Slider(progression, { progression = it }, valueRange = 0f..25f, steps = 24)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Label("Échauffement et retour au calme")
                            Text("Sauts en étoile au début, cobra et position de l'enfant à la fin, une seule fois.", color = Muted, fontSize = 12.sp)
                        }
                        Switch(warmUp, { warmUp = it })
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Exercices (jour 1)", style = MaterialTheme.typography.titleMedium, color = Ink)
                    Text("Ils sont répétés chaque jour d'entraînement. Tu pourras affiner chaque jour séparément ensuite.", color = Muted, fontSize = 12.sp)
                }
            }
            itemsIndexed(slots, key = { i, it -> "$i-${it.exerciseId}" }) { i, item ->
                val ex = ExerciseCatalog[item.exerciseId]
                Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().clip(ExerciseShape).background(Surface2).padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ExerciseImage(ex, size = 48.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(ex?.name ?: "", Modifier.weight(1f), fontWeight = FontWeight.Bold, color = Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        IconButton(onClick = { slots.add(i - 1, slots.removeAt(i)) }, enabled = i > 0) { Icon(Icons.Default.KeyboardArrowUp, "Monter") }
                        IconButton(onClick = { slots.add(i + 1, slots.removeAt(i)) }, enabled = i < slots.lastIndex) { Icon(Icons.Default.KeyboardArrowDown, "Descendre") }
                        IconButton(onClick = { slots.removeAt(i) }) { Icon(Icons.Default.Delete, "Supprimer", tint = Color(0xFFE5484D)) }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = {
                            slots[i] = if (item.mode == Mode.REPS) item.copy(mode = Mode.TIME, target = 30) else item.copy(mode = Mode.REPS, target = 12)
                        }) {
                            Icon(if (item.mode == Mode.REPS) Icons.Default.Repeat else Icons.Default.Timer, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (item.mode == Mode.REPS) "Répétitions" else "Durée")
                        }
                        Spacer(Modifier.weight(1f))
                        Stepper(item.target, item.mode, { slots[i] = item.copy(target = it) })
                    }
                }
            }
            item {
                OutlinedButton(onClick = { picker = true }, modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Icon(Icons.Default.Add, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Ajouter des exercices")
                }
            }
        }
        Box(Modifier.padding(20.dp).navigationBarsPadding()) {
            BigButton("Créer le programme", color = Purple, enabled = slots.isNotEmpty()) {
                val snapshot = slots.toList()
                scope.launch {
                    val id = repo.createCustom(
                        name = name, totalDays = days.toInt(), restEvery = restEvery, rampPct = ramp.toInt(),
                        progressionPct = progression.toInt(), autoAdjust = autoAdjust, color = color,
                        warmUpAndCoolDown = warmUp, slots = snapshot,
                    )
                    onCreated(id)
                }
            }
        }
    }

    if (picker) ExercisePickerDialog(onDismiss = { picker = false }) { ids ->
        picker = false
        ids.forEach { slots += ExerciseCatalog.newItem(it, 0, 1, slots.size) }
    }
}

@Composable
private fun Label(text: String) {
    Text(text, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.padding(top = 8.dp))
}

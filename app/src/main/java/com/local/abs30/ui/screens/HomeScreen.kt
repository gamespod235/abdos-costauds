package com.local.abs30.ui.screens

import androidx.compose.ui.text.style.TextOverflow
import com.local.abs30.ui.components.AppLogo
import com.local.abs30.ui.components.rememberToday
import com.local.abs30.ui.components.programBrush
import com.local.abs30.data.Stats
import androidx.compose.runtime.remember
import kotlinx.coroutines.flow.flowOf
import com.local.abs30.ui.theme.Bg
import com.local.abs30.ui.theme.Line
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.local.abs30.data.Program
import com.local.abs30.data.WorkoutLog
import com.local.abs30.ui.components.rememberRepo
import com.local.abs30.ui.theme.Blue
import com.local.abs30.ui.theme.Ink
import com.local.abs30.ui.theme.Muted
import com.local.abs30.ui.theme.Orange
import com.local.abs30.ui.theme.Purple
import com.local.abs30.ui.theme.Surface2
import com.local.abs30.ui.theme.levelBrush
import com.local.abs30.ui.components.ExerciseShape
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.CheckCircle
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun HomeScreen(onOpenProgram: (Long) -> Unit, onCreateProgram: () -> Unit, onOpenDaily: (Long) -> Unit, onOpenStreak: () -> Unit) {
    val repo = rememberRepo()
    val programs by repo.programs().collectAsState(initial = emptyList())
    val logs by repo.logs().collectAsState(initial = emptyList())
    val today = rememberToday()

    // Goal of the week: the rest days of the program in use are left out.
    val active = logs.firstOrNull { l -> Stats.isValid(l) && programs.any { it.id == l.programId } }?.let { l -> programs.first { it.id == l.programId } }
        ?: programs.firstOrNull { it.builtIn && !it.daily }
    val activeItems by remember(active?.id) { active?.let { repo.items(it.id) } ?: flowOf(emptyList()) }.collectAsState(initial = emptyList())
    val goal = active?.let { Stats.weekGoal(activeItems.map { i -> i.day }.distinct().size, it.totalDays) } ?: 7

    LazyColumn(Modifier.fillMaxSize().background(Bg).statusBarsPadding(), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)) {
        item {
            Row(Modifier.fillMaxWidth().padding(20.dp, 16.dp, 20.dp, 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("ABDOS", style = MaterialTheme.typography.headlineLarge, color = Ink)
                    Text("COSTAUDS", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Blue, letterSpacing = 3.sp)
                }
                StreakBadge(Stats.streak(logs, today), onOpenStreak)
            }
        }
        item { WeekCard(logs, today, goal) }
        programs.firstOrNull { it.daily }?.let { daily ->
            item { SectionTitle("Tous les jours") }
            item(key = "daily") {
                val doneToday = logs.any { it.programId == daily.id && it.epochDay == today.toEpochDay() }
                PostureCard(doneToday) { onOpenDaily(daily.id) }
            }
        }
        item { SectionTitle("Défis 30 jours") }
        items(programs.filter { it.builtIn && !it.daily }, key = { it.id }) { p ->
            ProgramCard(p, logs.filter { it.programId == p.id }) { onOpenProgram(p.id) }
        }
        item { SectionTitle("Mes programmes") }
        items(programs.filter { !it.builtIn && !it.daily }, key = { it.id }) { p ->
            ProgramCard(p, logs.filter { it.programId == p.id }) { onOpenProgram(p.id) }
        }
        item {
            Row(
                Modifier.padding(horizontal = 20.dp, vertical = 8.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp))
                    .border(2.dp, Purple.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                    .clickable(onClick = onCreateProgram).padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(Purple.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Add, null, tint = Purple)
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("Créer un programme", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Ink)
                    Text("Choisis tes exercices, tes répétitions et ta durée", color = Muted, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, Modifier.padding(start = 20.dp, top = 20.dp, bottom = 8.dp), style = MaterialTheme.typography.titleLarge, color = Ink)
}

@Composable
private fun StreakBadge(streak: Int, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(20.dp)).background(Orange.copy(alpha = 0.12f)).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.LocalFireDepartment, "Ma flamme", tint = Orange, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(4.dp))
        Text("$streak", fontWeight = FontWeight.ExtraBold, color = Orange)
    }
}

@Composable
private fun WeekCard(logs: List<WorkoutLog>, today: LocalDate, goal: Int) {
    val monday = Stats.monday(today)
    val done = Stats.weekDays(logs, today)
    val count = done.size
    Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Surface2).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Objectif de la semaine", fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.weight(1f))
            Text("$count/$goal" + if (count >= goal) " ✓" else "", fontWeight = FontWeight.ExtraBold, color = Blue)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            for (i in 0..6) {
                val date = monday.plusDays(i.toLong())
                val isDone = date.toEpochDay() in done
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.FRENCH), color = Muted, fontSize = 12.sp)
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier.size(34.dp).clip(CircleShape)
                            .background(if (isDone) Blue else Bg)
                            .border(if (date == today && !isDone) 2.dp else 0.dp, Blue, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isDone) Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        else Text("${date.dayOfMonth}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
                    }
                }
            }
        }
    }
}

@Composable
fun ProgramCard(p: Program, logs: List<WorkoutLog>, onClick: () -> Unit) {
    val done = Stats.doneDays(logs, p.id, p.cycleLogId).size.coerceAtMost(p.totalDays)
    val progress = done.toFloat() / p.totalDays
    Box(
        Modifier.padding(horizontal = 20.dp, vertical = 8.dp).fillMaxWidth().height(150.dp)
            .clip(RoundedCornerShape(20.dp)).background(programBrush(p)).clickable(onClick = onClick),
    ) {
        AppLogo(Modifier.align(Alignment.CenterEnd).padding(end = 22.dp).size(88.dp))
        Column(Modifier.padding(20.dp).fillMaxSize()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                repeat(if (p.level <= 2) p.level + 1 else 1) {
                    Icon(Icons.Default.Bolt, null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(6.dp))
                Text(p.subtitle.uppercase(), color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                p.name, Modifier.padding(end = 110.dp), color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.weight(1f))
            Text("$done/${p.totalDays} jours", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth(0.6f).height(6.dp).clip(RoundedCornerShape(3.dp)),
                color = Color.White, trackColor = Color.White.copy(alpha = 0.3f), strokeCap = StrokeCap.Round,
                drawStopIndicator = {},
            )
        }
    }
}

/** Entry card of the daily "Correction de posture" program. */
@Composable
private fun PostureCard(doneToday: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.padding(horizontal = 20.dp, vertical = 8.dp).fillMaxWidth().clip(ExerciseShape)
            .background(levelBrush(4)).clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.AccessibilityNew, null, tint = Color.White, modifier = Modifier.size(36.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text("CORRECTION DE POSTURE", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
            Text("Tous les jours • séries et durées réglables", color = Color.White.copy(alpha = 0.9f), fontSize = 12.sp)
        }
        if (doneToday) Icon(Icons.Default.CheckCircle, "Fait aujourd'hui", tint = Color.White)
    }
}

package com.local.abs30.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.material.icons.outlined.Info
import com.local.abs30.ui.components.programBrush
import com.local.abs30.ui.components.programColor
import com.local.abs30.data.Calories
import com.local.abs30.data.Section
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.ui.graphics.Brush
import com.local.abs30.ui.theme.Bg
import com.local.abs30.ui.theme.Line
import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.local.abs30.data.DayItem
import com.local.abs30.data.ExerciseCatalog
import com.local.abs30.data.Mode
import com.local.abs30.data.ResultInput
import com.local.abs30.data.Step
import com.local.abs30.data.buildSteps
import com.local.abs30.data.label
import com.local.abs30.data.plannedTotals
import com.local.abs30.ui.components.BigButton
import com.local.abs30.ui.components.ExerciseImage
import com.local.abs30.ui.components.ExerciseShape
import com.local.abs30.ui.components.Stepper
import com.local.abs30.ui.components.formatClock
import com.local.abs30.ui.components.formatTarget
import com.local.abs30.ui.components.rememberRepo
import com.local.abs30.ui.theme.Green
import com.local.abs30.ui.theme.Ink
import com.local.abs30.ui.theme.Muted
import com.local.abs30.ui.theme.Orange
import com.local.abs30.ui.theme.Red
import com.local.abs30.ui.theme.Surface2
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class Phase { READY, EXERCISE, REST, FINISH }

@Composable
fun WorkoutScreen(programId: Long, day: Int, onExit: () -> Unit, onFinished: () -> Unit) {
    val repo = rememberRepo()
    val program by repo.program(programId).collectAsState(initial = null)
    val settings by repo.settings.collectAsState()
    var items by remember { mutableStateOf<List<DayItem>?>(null) }
    LaunchedEffect(Unit) { items = repo.dayItemsNow(programId, day) }
    val p = program ?: return
    val list = items ?: return
    if (list.isEmpty()) { LaunchedEffect(Unit) { onExit() }; return }

    val ctx = LocalContext.current
    val feedbackFx = remember { Fx(ctx) }
    DisposableEffect(Unit) { onDispose { feedbackFx.release() } }
    val view = LocalView.current
    DisposableEffect(Unit) { view.keepScreenOn = true; onDispose { view.keepScreenOn = false } }

    var phase by remember { mutableStateOf(Phase.READY) }
    var index by remember { mutableIntStateOf(0) }
    var remaining by remember { mutableIntStateOf(settings.countdownSec) }
    var elapsedInExercise by remember { mutableIntStateOf(0) }
    var paused by remember { mutableStateOf(false) }
    var totalSec by remember { mutableIntStateOf(0) }
    // Effort so far, in MET × seconds, and seconds spent in the current rest.
    var metSeconds by remember { mutableDoubleStateOf(0.0) }
    var restElapsed by remember { mutableIntStateOf(0) }
    var weight by remember { mutableStateOf(Calories.DEFAULT_KG) }
    LaunchedEffect(Unit) { weight = repo.currentWeight() }
    var quit by remember { mutableStateOf(false) }
    // Circuit (2 rounds of half targets) or classic sets, depending on the program.
    val steps = remember(list) { buildSteps(list, p.rounds) }
    val totals = remember(list) { plannedTotals(list, steps) }
    val stepActual = remember { mutableStateListOf<Int>().apply { addAll(steps.map { 0 }) } }
    // Per exercise totals shown and edited on the finish screen; filled when the session ends.
    val actual = remember { mutableStateListOf<Int>() }

    fun finish() {
        actual.clear()
        actual.addAll(list.indices.map { i -> steps.indices.filter { steps[it].itemIndex == i }.sumOf { stepActual[it] } })
        phase = Phase.FINISH
    }

    fun startExercise(i: Int) {
        index = i
        phase = Phase.EXERCISE
        elapsedInExercise = 0
        remaining = steps[i].target
        feedbackFx.go(settings)
    }

    /** Time already held on a timed exercise when the session is ended early. */
    fun keepPartial() {
        if (phase == Phase.EXERCISE && steps[index].item.mode == Mode.TIME) stepActual[index] = maxOf(stepActual[index], elapsedInExercise)
    }

    /** [done] is false when the user skips: only the time really held counts, and no reps. */
    fun completeExercise(done: Boolean) {
        val step = steps[index]
        if (step.item.mode == Mode.TIME) stepActual[index] = maxOf(stepActual[index], if (remaining <= 0) step.target else elapsedInExercise)
        else if (done) stepActual[index] = step.target
        if (index >= steps.lastIndex) {
            finish()
            feedbackFx.done(settings)
        } else {
            phase = Phase.REST
            restElapsed = 0
            remaining = settings.restSec
            feedbackFx.go(settings)
        }
    }

    // One ticking loop for every timed phase.
    // Exercise whose tips are open: the timer stops until they are closed.
    var info by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(phase, index, paused, quit, info) {
        if (paused || quit || info != null || phase == Phase.FINISH) return@LaunchedEffect
        while (true) {
            delay(1000)
            if (phase != Phase.READY) totalSec++
            when (phase) {
                Phase.READY, Phase.REST -> {
                    if (phase == Phase.REST) metSeconds += Calories.restMet(++restElapsed)
                    remaining--
                    if (remaining in 1..3) feedbackFx.tick(settings)
                    if (remaining <= 0) { startExercise(if (phase == Phase.READY) 0 else index + 1); break }
                }
                Phase.EXERCISE -> {
                    elapsedInExercise++
                    metSeconds += Calories.stepMet(steps[index], elapsedInExercise, ExerciseCatalog.met(steps[index].item.exerciseId))
                    if (steps[index].item.mode == Mode.TIME) {
                        remaining--
                        if (remaining in 1..3) feedbackFx.tick(settings)
                        if (remaining <= 0) { completeExercise(done = true); break }
                    }
                }
                Phase.FINISH -> break
            }
        }
    }

    BackHandler(enabled = phase != Phase.FINISH) { quit = true }
    val color = programColor(p)

    when (phase) {
        Phase.READY -> ReadyView(
            steps[0].item, steps[0].label(), remaining, settings.countdownSec, color,
            onSkip = { startExercise(0) }, onClose = { quit = true }, onInfo = { info = steps[0].item.exerciseId },
        )
        Phase.REST -> RestView(
            next = steps[index + 1], remaining = remaining, color = color,
            onAdd = { remaining += 20 }, onSkip = { startExercise(index + 1) }, onClose = { quit = true },
            onInfo = { info = steps[index + 1].item.exerciseId },
        )
        Phase.EXERCISE -> ExerciseView(
            step = steps[index], index = index, total = steps.size, remaining = remaining, paused = paused, color = color,
            onPause = { paused = !paused },
            onDone = { completeExercise(done = true) },
            onPrev = { if (index > 0) startExercise(index - 1) },
            onNext = { completeExercise(done = false) },
            onClose = { quit = true },
            onInfo = { info = steps[index].item.exerciseId },
        )
        Phase.FINISH -> FinishView(
            brush = programBrush(p), kcal = Calories.kcal(metSeconds, weight), items = list.mapIndexed { i, it -> it.copy(target = totals[i]) }, actual = actual, totalSec = totalSec, color = color, autoAdjust = p.autoAdjust,
            onSave = { fb ->
                // Totals over both rounds / all sets: the history keeps the same numbers as before.
                val results = list.mapIndexed { i, it -> ResultInput(it, planned = totals[i], actual = actual[i]) }
                // Run on the app scope so leaving the screen cannot cancel the save.
                (ctx.applicationContext as com.local.abs30.AbsApp).appScope.launch {
                    repo.finishWorkout(p, day, results, totalSec, Calories.kcal(metSeconds, weight), fb)
                }
                onFinished()
            },
        )
    }

    info?.let { ExerciseInfoDialog(it, color, onResume = { info = null }) }

    if (quit) AlertDialog(
        onDismissRequest = { quit = false },
        title = { Text("Quitter la séance ?") },
        text = { Text("Ta progression de cette séance ne sera pas enregistrée.") },
        confirmButton = { TextButton(onClick = { quit = false; onExit() }) { Text("Quitter") } },
        dismissButton = {
            Row {
                TextButton(onClick = { quit = false; keepPartial(); finish() }) { Text("Terminer ici") }
                TextButton(onClick = { quit = false }) { Text("Continuer") }
            }
        },
    )
}

/** Short sounds and vibrations; both can be turned off in the settings. */
private class Fx(context: Context) {
    private val tone = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 80) }.getOrNull()
    @Suppress("DEPRECATION")
    private val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator

    fun tick(s: com.local.abs30.data.Settings) { if (s.sound) tone?.startTone(ToneGenerator.TONE_PROP_BEEP, 120) }
    fun go(s: com.local.abs30.data.Settings) {
        if (s.sound) tone?.startTone(ToneGenerator.TONE_PROP_BEEP2, 250)
        if (s.vibration) vibrator?.vibrate(VibrationEffect.createOneShot(200, VibrationEffect.DEFAULT_AMPLITUDE))
    }
    fun done(s: com.local.abs30.data.Settings) {
        if (s.sound) tone?.startTone(ToneGenerator.TONE_CDMA_CONFIRM, 600)
        if (s.vibration) vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 150, 100, 150), -1))
    }
    fun release() = tone?.release()
}

@Composable
private fun TopProgress(index: Int, total: Int, color: Color, onClose: () -> Unit) {
    Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onClose) { Icon(Icons.Default.Close, "Quitter") }
        Row(Modifier.weight(1f).padding(end = 16.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            repeat(total) { i ->
                Box(Modifier.weight(1f).height(5.dp).clip(RoundedCornerShape(3.dp)).background(if (i <= index) color else Line))
            }
        }
    }
}

@Composable
private fun Ring(progress: Float, color: Color, modifier: Modifier, content: @Composable () -> Unit) {
    val track = Line
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = 14.dp.toPx()
            drawArc(track, 0f, 360f, false, topLeft = Offset(w / 2, w / 2), size = Size(size.width - w, size.height - w), style = Stroke(w))
            drawArc(color, -90f, 360f * progress, false, topLeft = Offset(w / 2, w / 2), size = Size(size.width - w, size.height - w), style = Stroke(w, cap = StrokeCap.Round))
        }
        content()
    }
}

@Composable
private fun ReadyView(first: DayItem, label: String?, remaining: Int, total: Int, color: Color, onSkip: () -> Unit, onClose: () -> Unit, onInfo: () -> Unit) {
    val ex = ExerciseCatalog[first.exerciseId]
    Column(Modifier.fillMaxSize().background(Bg), horizontalAlignment = Alignment.CenterHorizontally) {
        TopProgress(-1, 1, color, onClose)
        Spacer(Modifier.height(16.dp))
        ExerciseImage(ex, modifier = Modifier.fillMaxWidth().height(260.dp).padding(horizontal = 24.dp).clickable(onClick = onInfo), size = null)
        Spacer(Modifier.height(24.dp))
        Text("PRÊT ?", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = color)
        if (label != null) RoundChip(label, color)
        Text(ex?.name ?: "", fontSize = 18.sp, color = Ink, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp))
        InfoLink(color, onInfo)
        Spacer(Modifier.weight(1f))
        Ring(remaining / total.toFloat().coerceAtLeast(1f), color, Modifier.size(150.dp)) {
            Text("$remaining", fontSize = 48.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
        }
        Spacer(Modifier.weight(1f))
        Box(Modifier.padding(24.dp).navigationBarsPadding()) { BigButton("C'est parti", color = color, onClick = onSkip) }
    }
}

@Composable
private fun ExerciseView(
    step: Step, index: Int, total: Int, remaining: Int, paused: Boolean, color: Color,
    onPause: () -> Unit, onDone: () -> Unit, onPrev: () -> Unit, onNext: () -> Unit, onClose: () -> Unit, onInfo: () -> Unit,
) {
    val item = step.item.copy(target = step.target)
    val ex = ExerciseCatalog[item.exerciseId]
    Column(Modifier.fillMaxSize().background(Bg), horizontalAlignment = Alignment.CenterHorizontally) {
        TopProgress(index, total, color, onClose)
        Spacer(Modifier.height(12.dp))
        ExerciseImage(ex, modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 24.dp).clickable(onClick = onInfo), size = null)
        Spacer(Modifier.height(16.dp))
        Text(
            ex?.name ?: "", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Ink, textAlign = TextAlign.Center,
            maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 24.dp).clickable(onClick = onInfo),
        )
        InfoLink(color, onInfo)
        Row(verticalAlignment = Alignment.CenterVertically) {
            step.label()?.let { RoundChip(it, color); Spacer(Modifier.width(8.dp)) }
            Text("${step.position}/${step.perRound}", color = Muted)
        }
        Spacer(Modifier.height(12.dp))
        if (item.mode == Mode.TIME) {
            Text(formatClock(remaining.coerceAtLeast(0)), fontSize = 56.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
        } else {
            Text("x${item.target}", fontSize = 64.sp, fontWeight = FontWeight.ExtraBold, color = Ink)
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = 24.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrev, enabled = index > 0) { Icon(Icons.Default.SkipPrevious, "Précédent", modifier = Modifier.size(32.dp)) }
            Spacer(Modifier.width(12.dp))
            if (item.mode == Mode.TIME) {
                FilledIconButton(onClick = onPause, modifier = Modifier.weight(1f).height(60.dp), shape = RoundedCornerShape(30.dp), colors = IconButtonDefaults.filledIconButtonColors(containerColor = color)) {
                    Icon(if (paused) Icons.Default.PlayArrow else Icons.Default.Pause, if (paused) "Reprendre" else "Pause", tint = Color.White, modifier = Modifier.size(32.dp))
                }
            } else {
                FilledIconButton(onClick = onDone, modifier = Modifier.weight(1f).height(60.dp), shape = RoundedCornerShape(30.dp), colors = IconButtonDefaults.filledIconButtonColors(containerColor = color)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Check, null, tint = Color.White)
                        Spacer(Modifier.width(6.dp))
                        Text("TERMINÉ", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            IconButton(onClick = onNext) { Icon(Icons.Default.SkipNext, "Suivant", modifier = Modifier.size(32.dp)) }
        }
    }
}

@Composable
private fun RestView(next: Step, remaining: Int, color: Color, onAdd: () -> Unit, onSkip: () -> Unit, onClose: () -> Unit, onInfo: () -> Unit) {
    val ex = ExerciseCatalog[next.item.exerciseId]
    Column(Modifier.fillMaxSize().background(color), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().statusBarsPadding()) {
            IconButton(onClick = onClose) { Icon(Icons.Default.Close, "Quitter", tint = Color.White) }
        }
        Spacer(Modifier.weight(1f))
        Text("REPOS", fontSize = 30.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        if (next.item.section == Section.COOLDOWN && next.position == 1) {
            Text("Retour au calme", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
        } else if (next.rounds >= 2 && next.round > 1 && next.position == 1) {
            Text("Début du tour ${next.round}/${next.rounds}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
        Text(formatClock(remaining.coerceAtLeast(0)), fontSize = 72.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            OutlinedButton(onClick = onAdd, shape = RoundedCornerShape(24.dp)) { Text("+20 s", color = Color.White, fontWeight = FontWeight.Bold) }
            androidx.compose.material3.Button(
                onClick = onSkip, shape = RoundedCornerShape(24.dp),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Color.White),
            ) { Text("PASSER", color = color, fontWeight = FontWeight.ExtraBold) }
        }
        Spacer(Modifier.weight(1f))
        Row(
            Modifier.fillMaxWidth().background(Bg, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).clickable(onClick = onInfo).navigationBarsPadding().padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ExerciseImage(ex, size = 72.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    listOfNotNull("SUIVANT ${next.position}/${next.perRound}", next.label()?.uppercase()).joinToString(" • "),
                    color = Muted, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                )
                Text(ex?.name ?: "", fontWeight = FontWeight.Bold, color = Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(formatTarget(next.item.mode, next.target), color = color, fontWeight = FontWeight.ExtraBold)
            }
        }
    }
}

/** "Indications" link under the exercise name; the image and the name open the tips too. */
@Composable
private fun InfoLink(color: Color, onClick: () -> Unit) {
    TextButton(onClick = onClick) {
        Icon(Icons.Outlined.Info, null, tint = color, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text("Indications", color = color, fontWeight = FontWeight.Bold)
    }
}

/** Small coloured pill showing the current round or set, e.g. "Tour 1/2". */
@Composable
private fun RoundChip(text: String, color: Color) {
    Text(
        text.uppercase(), Modifier.clip(RoundedCornerShape(12.dp)).background(color.copy(alpha = 0.12f)).padding(horizontal = 10.dp, vertical = 3.dp),
        color = color, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp,
    )
}

@Composable
private fun FinishView(
    brush: Brush, kcal: Int, items: List<DayItem>, actual: MutableList<Int>, totalSec: Int, color: Color, autoAdjust: Boolean,
    onSave: (Int) -> Unit,
) {
    var feedback by remember { mutableIntStateOf(0) }
    LazyColumn(Modifier.fillMaxSize().background(Bg), contentPadding = PaddingValues(bottom = 24.dp)) {
        item {
            Column(Modifier.fillMaxWidth().background(brush).statusBarsPadding().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("BRAVO !", fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                Text("Séance terminée", color = Color.White.copy(alpha = 0.9f))
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                    Stat("${actual.count { it > 0 }}", "Exercices")
                    Stat(formatClock(totalSec), "Durée")
                    Stat("$kcal", "kcal")
                }
            }
        }
        item {
            Text("Ce que tu as réellement fait", Modifier.padding(20.dp, 20.dp, 20.dp, 4.dp), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Ink)
            Text(
                if (autoAdjust) "Ajuste chaque exercice : les jours suivants seront recalculés exercice par exercice selon l'objectif atteint ou non."
                else "L'ajustement automatique est désactivé pour ce programme.",
                Modifier.padding(horizontal = 20.dp), color = Muted, fontSize = 13.sp,
            )
        }
        itemsIndexed(items) { i, item ->
            val ex = ExerciseCatalog[item.exerciseId]
            val reached = actual[i] >= item.target
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).clip(ExerciseShape).background(Surface2).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(if (reached) Green else Orange))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(ex?.name ?: "", fontWeight = FontWeight.Bold, color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 14.sp)
                    Text("Objectif ${formatTarget(item.mode, item.target)}", color = Muted, fontSize = 12.sp)
                }
                Stepper(actual[i], item.mode, { actual[i] = it }, min = 0)
            }
        }
        item {
            Text("Comment c'était ?", Modifier.padding(20.dp, 20.dp, 20.dp, 8.dp), fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Ink)
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FeedbackChip("Trop dur", -1, feedback, Red, Modifier.weight(1f)) { feedback = it }
                FeedbackChip("Parfait", 0, feedback, Green, Modifier.weight(1f)) { feedback = it }
                FeedbackChip("Trop facile", 1, feedback, color, Modifier.weight(1f)) { feedback = it }
            }
            Box(Modifier.padding(20.dp).navigationBarsPadding()) { BigButton(if (actual.any { it > 0 }) "Enregistrer" else "Quitter sans enregistrer", color = color) { onSave(feedback) } }
        }
    }
}

@Composable
private fun FeedbackChip(label: String, value: Int, selected: Int, color: Color, modifier: Modifier, onSelect: (Int) -> Unit) {
    val on = value == selected
    androidx.compose.material3.Button(
        onClick = { onSelect(value) }, modifier = modifier.height(48.dp), shape = RoundedCornerShape(24.dp),
        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = if (on) color else Surface2, contentColor = if (on) Color.White else Ink),
        contentPadding = PaddingValues(horizontal = 4.dp),
    ) { Text(label, fontWeight = FontWeight.Bold, fontSize = 13.sp) }
}

@Composable
private fun Stat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp)
        Text(label, color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
    }
}

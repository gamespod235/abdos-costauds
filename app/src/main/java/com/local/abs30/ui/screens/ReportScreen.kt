package com.local.abs30.ui.screens

import com.local.abs30.data.Metric
import com.local.abs30.ui.components.ExpandRow
import com.local.abs30.ui.components.programColor
import com.local.abs30.ui.components.rememberToday
import com.local.abs30.data.LogKind
import com.local.abs30.data.Program
import com.local.abs30.data.Stats
import androidx.compose.runtime.saveable.rememberSaveable
import com.local.abs30.ui.theme.Bg
import com.local.abs30.ui.theme.Line
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material.icons.filled.CalendarMonth
import java.time.Instant
import java.time.ZoneOffset
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle as ComposeTextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import com.local.abs30.data.ExerciseCatalog
import com.local.abs30.data.ExerciseResult
import com.local.abs30.ui.components.ExerciseImage
import com.local.abs30.ui.components.ExerciseShape
import com.local.abs30.ui.components.formatTarget
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.local.abs30.data.WeightEntry
import com.local.abs30.data.WorkoutLog
import com.local.abs30.ui.components.formatClock
import com.local.abs30.ui.components.rememberRepo
import com.local.abs30.ui.theme.Blue
import com.local.abs30.ui.theme.Green
import com.local.abs30.ui.theme.Ink
import com.local.abs30.ui.theme.Muted
import com.local.abs30.ui.theme.Orange
import com.local.abs30.ui.theme.Red
import com.local.abs30.ui.theme.Surface2
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private val dayFmt = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.FRENCH)

@Composable
fun ReportScreen() {
    val repo = rememberRepo()
    val scope = rememberCoroutineScope()
    val logs by repo.logs().collectAsState(initial = emptyList())
    val weights by repo.weights().collectAsState(initial = emptyList())
    val settings by repo.settings.collectAsState()
    val programs by repo.programs().collectAsState(initial = emptyList())
    val today = rememberToday()
    // The calendar opens on the current month, and moves there when a new month starts.
    var month by remember(YearMonth.from(today)) { mutableStateOf(YearMonth.from(today)) }
    var selectedDay by remember(today) { mutableStateOf<LocalDate?>(today) }
    var allWeights by rememberSaveable { mutableStateOf(false) }
    var allLogs by rememberSaveable { mutableStateOf(false) }
    val colorOf = { log: WorkoutLog -> logColor(log, programs) }
    var sheetDay by remember { mutableStateOf<LocalDate?>(null) }
    var addWeight by remember { mutableStateOf(false) }
    var deleteLog by remember { mutableStateOf<WorkoutLog?>(null) }
    var metric by rememberSaveable { mutableStateOf(Metric.KCAL) }

    // Counters of the current month only; nothing is erased when the month changes.
    val totals = Stats.month(logs, YearMonth.from(today), today)

    LazyColumn(Modifier.fillMaxSize().background(Bg).statusBarsPadding(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { Text("Rapport", Modifier.padding(20.dp, 16.dp, 20.dp, 8.dp), style = MaterialTheme.typography.headlineMedium, color = Ink) }
        item {
            Text(
                today.month.getDisplayName(TextStyle.FULL, Locale.FRENCH).replaceFirstChar { it.uppercase() } + " ${today.year}",
                Modifier.padding(start = 20.dp, bottom = 8.dp), color = Muted, fontWeight = FontWeight.Bold,
            )
            Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                for ((m, value, color) in listOf(Triple(Metric.SESSIONS, totals.sessions, Blue), Triple(Metric.KCAL, totals.kcal, Orange), Triple(Metric.MINUTES, totals.minutes, Green))) {
                    StatTile("$value", m.label, color, Modifier.weight(1f), selected = metric == m) { metric = m }
                }
            }
        }
        // Touching a counter shows it in the bar chart.
        item { BarChartCard(logs, today, metric, metricColor(metric)) }

        // ---------------------------------------------------------- calendar
        item { Header("Calendrier") }
        item {
            CalendarCard(
                month = month, logs = logs, selected = selectedDay, today = today, colorOf = colorOf,
                onPrev = { month = month.minusMonths(1) }, onNext = { month = month.plusMonths(1) },
                onSelect = { selectedDay = it; sheetDay = it },
            )
        }

        // ---------------------------------------------------------- weight
        item {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Poids", style = MaterialTheme.typography.titleLarge, color = Ink, modifier = Modifier.weight(1f))
                FilledTonalButton(onClick = { addWeight = true }) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Ajouter")
                }
            }
        }
        item { WeightCard(weights, settings.heightCm) }
        val recentWeights = weights.reversed()
        items(if (allWeights) recentWeights else recentWeights.take(FOLDED), key = { "w${it.epochDay}" }) { w ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(LocalDate.ofEpochDay(w.epochDay).format(dayFmt), color = Muted, modifier = Modifier.weight(1f))
                Text("%.1f kg".format(w.kg), fontWeight = FontWeight.Bold, color = Ink)
                IconButton(onClick = { scope.launch { repo.deleteWeight(w.epochDay) } }) { Icon(Icons.Default.Delete, "Supprimer", tint = Muted) }
            }
        }

        if (weights.size > FOLDED) item { ExpandRow(allWeights, weights.size - FOLDED) { allWeights = !allWeights } }

        // ---------------------------------------------------------- history
        item { Header("Historique") }
        if (logs.isEmpty()) item { Text("Aucune séance pour l'instant.", Modifier.padding(horizontal = 20.dp), color = Muted) }
        items(if (allLogs) logs else logs.take(FOLDED), key = { "h${it.id}" }) { log -> LogRow(log, colorOf(log)) { deleteLog = log } }
        if (logs.size > FOLDED) item { ExpandRow(allLogs, logs.size - FOLDED) { allLogs = !allLogs } }
    }

    sheetDay?.let { d -> DaySheet(d, logs.filter { it.epochDay == d.toEpochDay() }, colorOf, onDismiss = { sheetDay = null }) }

    if (addWeight) WeightDialog(weights.lastOrNull()?.kg, onDismiss = { addWeight = false }) { date, kg ->
        addWeight = false
        scope.launch { repo.saveWeight(date.toEpochDay(), kg) }
    }
    deleteLog?.let { log ->
        AlertDialog(
            onDismissRequest = { deleteLog = null },
            text = {
                Text(
                    if (log.kind == LogKind.POSTURE) "Supprimer cette séance de posture de l'historique ?"
                    else "Supprimer cette séance de l'historique ? Le jour ${log.day} redeviendra à faire."
                )
            },
            confirmButton = { TextButton(onClick = { deleteLog = null; scope.launch { repo.deleteLog(log.id) } }) { Text("Supprimer") } },
            dismissButton = { TextButton(onClick = { deleteLog = null }) { Text("Annuler") } },
        )
    }
}

private fun metricColor(m: Metric) = when (m) { Metric.SESSIONS -> Blue; Metric.KCAL -> Orange; Metric.MINUTES -> Green }

/** Number of entries shown before unfolding a history. */
private const val FOLDED = 3

private fun logTitle(log: WorkoutLog) = if (log.kind == LogKind.POSTURE) log.programName else "${log.programName} • Jour ${log.day}"

/** Current colour of the program, or the one saved with the session if the program was deleted. */
private fun logColor(log: WorkoutLog, programs: List<Program>): Color =
    programs.firstOrNull { it.id == log.programId }?.let { programColor(it) } ?: if (log.color != 0) Color(log.color) else Blue

@Composable
private fun Header(text: String) {
    Text(text, Modifier.padding(start = 20.dp, top = 24.dp, bottom = 8.dp), style = MaterialTheme.typography.titleLarge, color = Ink)
}

@Composable
private fun StatTile(value: String, label: String, color: Color, modifier: Modifier, selected: Boolean = false, onClick: (() -> Unit)? = null) {
    Column(
        modifier.clip(RoundedCornerShape(16.dp)).background(color.copy(alpha = if (selected) 0.22f else 0.1f))
            .border(if (selected) 2.dp else 0.dp, if (selected) color else Color.Transparent, RoundedCornerShape(16.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(14.dp),
    ) {
        Text(value, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = color)
        Text(label, color = Ink, fontSize = 13.sp)
    }
}

@Composable
private fun LogRow(log: WorkoutLog, color: Color, onDelete: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp).clip(RoundedCornerShape(14.dp)).background(Surface2).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(color.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.FitnessCenter, null, tint = color, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(logTitle(log), fontWeight = FontWeight.Bold, color = Ink)
            Text(
                if (log.kind == LogKind.REST) "Repos • " + LocalDate.ofEpochDay(log.epochDay).format(dayFmt)
                else "${formatClock(log.durationSec)} • ${log.kcal} kcal • ${log.exercises} exos • " + LocalDate.ofEpochDay(log.epochDay).format(dayFmt),
                color = Muted, fontSize = 12.sp,
            )
        }
        IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, "Supprimer", tint = Muted) }
    }
}

@Composable
private fun CalendarCard(month: YearMonth, logs: List<WorkoutLog>, selected: LocalDate?, today: LocalDate, colorOf: (WorkoutLog) -> Color, onPrev: () -> Unit, onNext: () -> Unit, onSelect: (LocalDate) -> Unit) {
    // Blue for a day with a training session, whatever the program; green dot for the posture correction.
    val past = logs.filter { it.epochDay <= today.toEpochDay() }
    val trained = past.filter { Stats.isValid(it) }.map { it.epochDay }.toSet()
    val posture = past.filter { it.kind == LogKind.POSTURE && it.durationSec > 0 }.map { it.epochDay }.toSet()
    val rest = past.filter { it.kind == LogKind.REST }.map { it.epochDay }.toSet()
    Column(Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Surface2).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrev) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Mois précédent") }
            Text(
                month.month.getDisplayName(TextStyle.FULL, Locale.FRENCH).replaceFirstChar { it.uppercase() } + " ${month.year}",
                Modifier.weight(1f), fontWeight = FontWeight.Bold, color = Ink, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            IconButton(onClick = onNext) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Mois suivant") }
        }
        Row {
            listOf("L", "M", "M", "J", "V", "S", "D").forEach {
                Text(it, Modifier.weight(1f), color = Muted, fontSize = 12.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
        val first = month.atDay(1)
        val offset = first.dayOfWeek.value - 1
        val cells = offset + month.lengthOfMonth()
        val rows = (cells + 6) / 7
        for (r in 0 until rows) {
            Row {
                for (c in 0..6) {
                    val dayNum = r * 7 + c - offset + 1
                    Box(Modifier.weight(1f).aspectRatio(1f).padding(3.dp), contentAlignment = Alignment.Center) {
                        if (dayNum in 1..month.lengthOfMonth()) {
                            val date = month.atDay(dayNum)
                            val e = date.toEpochDay()
                            val isActive = e in trained
                            val isSel = date == selected
                            Box(
                                Modifier.fillMaxSize().clip(CircleShape)
                                    .background(if (isActive) Blue else Color.Transparent)
                                    .border(if (isSel) 2.dp else if (date == today) 1.dp else 0.dp, if (isSel) Orange else Blue, CircleShape)
                                    .clickable { onSelect(date) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("$dayNum", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (isActive) Color.White else Ink)
                                if (e in posture) Box(
                                    Modifier.align(Alignment.BottomCenter).padding(bottom = 2.dp).size(8.dp).clip(CircleShape)
                                        .background(if (isActive) Color.White else Color.Transparent).padding(1.dp).clip(CircleShape).background(Green),
                                )
                                else if (e in rest && !isActive) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 3.dp).size(4.dp).clip(CircleShape).background(Muted))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeightCard(weights: List<WeightEntry>, heightCm: Int) {
    Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Surface2).padding(16.dp)) {
        if (weights.isEmpty()) {
            Text("Ajoute ton poids pour suivre ton évolution.", color = Muted)
            return@Column
        }
        val current = weights.last().kg
        val first = weights.first().kg
        val diff = current - first
        val bmi = current / ((heightCm / 100.0) * (heightCm / 100.0))
        Row {
            Column(Modifier.weight(1f)) {
                Text("Actuel", color = Muted, fontSize = 12.sp)
                Text("%.1f kg".format(current), fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = Ink)
            }
            Column(Modifier.weight(1f)) {
                Text("Évolution", color = Muted, fontSize = 12.sp)
                Text("%+.1f kg".format(diff), fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = if (diff <= 0) Green else Orange)
            }
            Column(Modifier.weight(1f)) {
                Text("IMC", color = Muted, fontSize = 12.sp)
                Text("%.1f".format(bmi), fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = bmiColor(bmi))
            }
        }
        Text(bmiLabel(bmi) + " • taille $heightCm cm (modifiable dans Réglages)", color = Muted, fontSize = 12.sp)
        if (weights.size >= 2) {
            Spacer(Modifier.height(12.dp))
            WeightChart(weights.takeLast(30), Modifier.fillMaxWidth().height(160.dp))
        }
    }
}

private fun bmiLabel(b: Double) = when {
    b < 18.5 -> "Insuffisance pondérale"
    b < 25 -> "Poids normal"
    b < 30 -> "Surpoids"
    else -> "Obésité"
}

private fun bmiColor(b: Double) = when {
    b < 18.5 -> Blue
    b < 25 -> Green
    b < 30 -> Orange
    else -> Red
}

@Composable
private fun WeightChart(points: List<WeightEntry>, modifier: Modifier) {
    val min = points.minOf { it.kg } - 1
    val max = points.maxOf { it.kg } + 1
    val firstDay = points.first().epochDay
    val span = (points.last().epochDay - firstDay).coerceAtLeast(1)
    // Index of the point touched by the user; cleared by a tap away from every point.
    var selected by remember(points) { mutableStateOf<Int?>(null) }
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    // Theme colours read here: the Canvas drawing block below is not composable.
    val gridColor = Line
    val tipBg = Ink
    val tipText = Bg
    Column(modifier) {
        Row(Modifier.fillMaxWidth()) {
            Text("%.0f".format(max), color = Muted, fontSize = 10.sp, modifier = Modifier.weight(1f))
        }
        fun pos(w: WeightEntry, width: Float, height: Float) = Offset(
            (w.epochDay - firstDay).toFloat() / span * width,
            height - ((w.kg - min) / (max - min)).toFloat() * height,
        )
        Canvas(
            Modifier.fillMaxWidth().weight(1f).pointerInput(points) {
                detectTapGestures { tap ->
                    val radius = with(density) { 28.dp.toPx() }
                    val w = size.width.toFloat()
                    val h = size.height.toFloat()
                    val nearest = points.indices.minByOrNull { (pos(points[it], w, h) - tap).getDistance() }
                    selected = nearest?.takeIf { (pos(points[it], w, h) - tap).getDistance() <= radius }
                }
            },
        ) {
            fun pos(w: WeightEntry) = pos(w, size.width, size.height)
            for (i in 0..3) {
                val y = size.height * i / 3f
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            }
            val line = Path()
            val fill = Path()
            points.forEachIndexed { i, w ->
                val o = pos(w)
                if (i == 0) { line.moveTo(o.x, o.y); fill.moveTo(o.x, size.height); fill.lineTo(o.x, o.y) } else { line.lineTo(o.x, o.y); fill.lineTo(o.x, o.y) }
            }
            fill.lineTo(pos(points.last()).x, size.height)
            fill.close()
            drawPath(fill, Brush.verticalGradient(listOf(Blue.copy(alpha = 0.25f), Color.Transparent)))
            drawPath(line, Blue, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
            points.forEach { drawCircle(Color.White, 5.dp.toPx(), pos(it)); drawCircle(Blue, 3.5.dp.toPx(), pos(it)) }

            selected?.let { i ->
                val w = points[i]
                val o = pos(w)
                drawLine(Blue.copy(alpha = 0.4f), Offset(o.x, 0f), Offset(o.x, size.height), strokeWidth = 1.5.dp.toPx())
                drawCircle(Blue, 7.dp.toPx(), o)
                drawCircle(Color.White, 3.dp.toPx(), o)
                val label = "%.1f kg".format(w.kg) + "\n" + LocalDate.ofEpochDay(w.epochDay).format(dayFmt)
                val layout = textMeasurer.measure(label, ComposeTextStyle(color = tipText, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                val pad = 8.dp.toPx()
                val bw = layout.size.width + pad * 2
                val bh = layout.size.height + pad * 2
                val bx = (o.x - bw / 2).coerceIn(0f, (size.width - bw).coerceAtLeast(0f))
                // Above the point when there is room, below otherwise.
                val gap = 10.dp.toPx()
                val by = if (o.y - bh - gap >= 0f) o.y - bh - gap else o.y + gap
                drawRoundRect(tipBg, Offset(bx, by), Size(bw, bh), CornerRadius(8.dp.toPx()))
                drawText(layout, topLeft = Offset(bx + pad, by + pad))
            }
        }
        Row(Modifier.fillMaxWidth()) {
            Text(LocalDate.ofEpochDay(firstDay).format(DateTimeFormatter.ofPattern("d MMM", Locale.FRENCH)), color = Muted, fontSize = 10.sp, modifier = Modifier.weight(1f))
            Text(LocalDate.ofEpochDay(points.last().epochDay).format(DateTimeFormatter.ofPattern("d MMM", Locale.FRENCH)), color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun WeightDialog(last: Double?, onDismiss: () -> Unit, onSave: (LocalDate, Double) -> Unit) {
    var text by remember { mutableStateOf(last?.let { "%.1f".format(Locale.US, it) } ?: "") }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var picker by remember { mutableStateOf(false) }
    val kg = text.replace(',', '.').toDoubleOrNull()
    if (picker) WeightDatePicker(date, onDismiss = { picker = false }) { date = it; picker = false }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ajouter un poids") },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { date = date.minusDays(1) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Jour précédent") }
                    // Tapping the date opens a calendar to jump straight to any past day.
                    Row(
                        Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { picker = true }.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Default.CalendarMonth, "Choisir la date", tint = Blue, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(date.format(dayFmt), fontWeight = FontWeight.Bold, color = Blue)
                    }
                    IconButton(onClick = { if (date < LocalDate.now()) date = date.plusDays(1) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Jour suivant") }
                }
                OutlinedTextField(
                    text, { text = it }, label = { Text("Poids (kg)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
            }
        },
        confirmButton = { TextButton(onClick = { kg?.let { onSave(date, it) } }, enabled = kg != null && kg in 20.0..400.0) { Text("Enregistrer") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
    )
}

/** Material date picker limited to today and earlier. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WeightDatePicker(initial: LocalDate, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    val todayMillis = LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val state = rememberDatePickerState(
        initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= todayMillis
            override fun isSelectableYear(year: Int) = year <= LocalDate.now().year
        },
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) } ?: onDismiss()
            }) { Text("OK") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
    ) { DatePicker(state = state) }
}

/** Bottom sheet with everything done on [day]: sessions, exercises with reps or time, kcal and minutes. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DaySheet(day: LocalDate, logs: List<WorkoutLog>, colorOf: (WorkoutLog) -> Color, onDismiss: () -> Unit) {
    val repo = rememberRepo()
    var results by remember { mutableStateOf<List<ExerciseResult>>(emptyList()) }
    LaunchedEffect(logs) { results = repo.resultsFor(logs.map { it.id }) }
    val workouts = logs.filter { Stats.isSession(it) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Bg) {
        LazyColumn(Modifier.fillMaxWidth(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp)) {
            item {
                Text(
                    day.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH)).replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.titleLarge, color = Ink,
                )
                Spacer(Modifier.height(12.dp))
            }
            if (logs.isEmpty()) {
                item {
                    Column(Modifier.fillMaxWidth().padding(vertical = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.FitnessCenter, null, tint = Muted, modifier = Modifier.size(40.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("Aucune séance ce jour-là", fontWeight = FontWeight.Bold, color = Ink)
                        Text("Les séances terminées apparaîtront ici.", color = Muted, fontSize = 13.sp)
                    }
                }
                return@LazyColumn
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("${workouts.size}", "Séances", Blue, Modifier.weight(1f))
                    StatTile("${workouts.sumOf { it.kcal }}", "kcal", Orange, Modifier.weight(1f))
                    StatTile("${(workouts.sumOf { it.durationSec } + 59) / 60}", "Minutes", Green, Modifier.weight(1f))
                }
            }
            items(logs, key = { it.id }) { log ->
                Column(Modifier.padding(top = 12.dp).fillMaxWidth().clip(ExerciseShape).background(Surface2).padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(12.dp).clip(CircleShape).background(colorOf(log)))
                        Spacer(Modifier.width(8.dp))
                        Text(logTitle(log), fontWeight = FontWeight.Bold, color = Ink)
                    }
                    if (log.kind == LogKind.REST) {
                        Text("Jour de repos validé", color = Muted, fontSize = 13.sp)
                    } else {
                        Text("${(log.durationSec + 59) / 60} min • ${log.kcal} kcal • ${log.exercises} exercices", color = Muted, fontSize = 13.sp)
                        results.filter { it.logId == log.id }.forEach { r ->
                            val ex = ExerciseCatalog[r.exerciseId]
                            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                ExerciseImage(ex, size = 40.dp)
                                Spacer(Modifier.width(10.dp))
                                Text(ex?.name ?: "Exercice #${r.exerciseId}", Modifier.weight(1f), color = Ink, fontSize = 14.sp, maxLines = 2)
                                Text(formatTarget(r.mode, r.actual), color = if (r.actual >= r.target) Green else Orange, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

package com.local.abs30.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.local.abs30.data.Bar
import com.local.abs30.data.Charts
import com.local.abs30.data.Metric
import com.local.abs30.data.Period
import com.local.abs30.data.WorkoutLog
import com.local.abs30.ui.theme.Ink
import com.local.abs30.ui.theme.Line
import com.local.abs30.ui.theme.Muted
import com.local.abs30.ui.theme.Surface2
import java.time.LocalDate

/**
 * Bar chart of the sessions, kcal or minutes; the arrows go from one week, month or year to the previous or next.
 * The metric is chosen with the counters above it.
 */
@Composable
fun BarChartCard(logs: List<WorkoutLog>, today: LocalDate, metric: Metric, color: Color) {
    var period by rememberSaveable { mutableStateOf(Period.WEEK) }
    var offset by rememberSaveable(period) { mutableIntStateOf(0) }
    val start = Charts.shift(period, today, offset)
    val bars = remember(logs, period, start, metric, today) { Charts.bars(logs, period, start, metric, today) }
    var selected by remember(bars) { mutableStateOf<Int?>(null) }
    val total = bars.sumOf { it.value }

    Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Surface2).padding(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val chip = FilterChipDefaults.filterChipColors(selectedContainerColor = color, selectedLabelColor = Color.White)
            Period.entries.forEach { p -> FilterChip(period == p, { period = p }, label = { Text(p.label) }, colors = chip) }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { offset-- }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Période précédente", tint = Ink) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(Charts.title(period, start), fontWeight = FontWeight.Bold, color = Ink, textAlign = TextAlign.Center)
                Text("$total ${metric.label.lowercase()}", color = color, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
            }
            IconButton(onClick = { offset++ }, enabled = offset < 0) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Période suivante", tint = if (offset < 0) Ink else Line)
            }
        }
        Text(
            selected?.let { "${bars[it].title} : ${bars[it].value} ${metric.label.lowercase()}" } ?: " ",
            Modifier.fillMaxWidth(), color = Muted, fontSize = 12.sp, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Bars(bars, color, showValues = period != Period.MONTH, selected = selected) { selected = it }
    }
}

@Composable
private fun Bars(bars: List<Bar>, color: Color, showValues: Boolean, selected: Int?, onSelect: (Int?) -> Unit) {
    val measurer = rememberTextMeasurer()
    val muted = Muted
    val ink = Ink
    val track = Line
    val max = (bars.maxOfOrNull { it.value } ?: 0).coerceAtLeast(1)
    Canvas(
        Modifier.fillMaxWidth().height(170.dp).pointerInput(bars) {
            detectTapGestures { tap ->
                val i = (tap.x / (size.width / bars.size)).toInt().coerceIn(0, bars.lastIndex)
                onSelect(if (selected == i) null else i)
            }
        },
    ) {
        val slot = size.width / bars.size
        val labelH = 18.dp.toPx()
        val valueH = if (showValues) 16.dp.toPx() else 4.dp.toPx()
        val chartH = size.height - labelH - valueH
        val barW = (slot * 0.62f).coerceAtMost(28.dp.toPx())
        val small = TextStyle(fontSize = 10.sp, color = muted)
        bars.forEachIndexed { i, b ->
            val cx = slot * i + slot / 2
            val h = if (b.value == 0) 0f else (chartH * b.value / max).coerceAtLeast(3.dp.toPx())
            drawRoundRect(track, Offset(cx - barW / 2, valueH), Size(barW, chartH), CornerRadius(barW / 2))
            if (h > 0f) drawRoundRect(
                if (selected == null || selected == i) color else color.copy(alpha = 0.45f),
                Offset(cx - barW / 2, valueH + chartH - h), Size(barW, h), CornerRadius(barW / 2),
            )
            // Day numbers of a month: one in five, plus the touched one, so that they stay readable.
            val showLabel = bars.size <= 12 || i == 0 || (i + 1) % 5 == 0 || i == selected
            if (showLabel) {
                val l = measurer.measure(b.label, if (i == selected) small.copy(color = ink, fontWeight = FontWeight.Bold) else small)
                drawText(l, topLeft = Offset(cx - l.size.width / 2, size.height - labelH + 4.dp.toPx()))
            }
            if (showValues && b.value > 0) {
                val v = measurer.measure("${b.value}", TextStyle(fontSize = 10.sp, color = ink, fontWeight = FontWeight.Bold))
                drawText(v, topLeft = Offset(cx - v.size.width / 2, valueH + chartH - h - v.size.height))
            }
        }
    }
}
